package net.yorunina.maa.compat.kubejs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BiConsumer;


public final class BlockQuery {
    private BlockQuery() {}

    private enum Order { NEAR, BOX, NEAR_LOAD }

    private record Range(int x, int y, int z) {
        static Range of(Object radius) {
            if (radius instanceof Number) {
                int n = axis(radius);
                return new Range(n, n, n);
            }
            if (radius instanceof List<?> a && a.size() == 3) {
                return new Range(axis(a.get(0)), axis(a.get(1)), axis(a.get(2)));
            }
            throw new IllegalArgumentException("Expected radius or [x, y, z]");
        }

        private static int axis(Object value) {
            if (value instanceof Number n && n.intValue() >= 0 && n.intValue() <= 512 && n.doubleValue() == n.intValue()) {
                return n.intValue();
            }
            throw new IllegalArgumentException("Expected integer block radius in [0, 512]");
        }
    }

    public static int forEach(ServerLevel level, Object center, Object radius, BlockFilter filter,
                              BiConsumer<BlockPos, BlockState> action) {
        return forEach(level, center, radius, filter, Integer.MAX_VALUE, action);
    }

    public static int forEach(ServerLevel level, Object center, Object radius, BlockFilter filter, int limit,
                              BiConsumer<BlockPos, BlockState> action) {
        return scan(level, MAAPos.block(center), Range.of(radius), Order.NEAR, filter, limit, action);
    }

    public static int forEachBox(ServerLevel level, Object center, Object radius, BlockFilter filter,
                                 BiConsumer<BlockPos, BlockState> action) {
        return scan(level, MAAPos.block(center), Range.of(radius), Order.BOX, filter, Integer.MAX_VALUE, action);
    }

    public static int forEachIncludingUnloaded(ServerLevel level, Object center, Object radius, BlockFilter filter,
                                               int limit, BiConsumer<BlockPos, BlockState> action) {
        return scan(level, MAAPos.block(center), Range.of(radius), Order.NEAR_LOAD, filter, limit, action);
    }

    public static void forEachRing(ServerLevel level, Object center, int radius, BlockFilter filter,
                                   BiConsumer<BlockPos, BlockState> action) {
        Range.axis(radius);
        BlockPos origin = MAAPos.block(center);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int ring = 0; ring <= radius; ring++) {
            for (int x = 0; x <= ring; x = nextOffset(x)) {
                int startZ = Math.abs(x) == ring ? 0 : ring;
                for (int z = startZ; z <= ring; z = nextOffset(z)) {
                    pos.setWithOffset(origin, x, 0, z);
                    BlockState state = match(level, pos, false, filter);
                    if (state != null) action.accept(pos.immutable(), state);
                }
            }
        }
    }

    private static int nextOffset(int value) {
        return value > 0 ? -value : 1 - value;
    }

    public static boolean exists(ServerLevel level, Object center, Object radius, BlockFilter filter) {
        return scan(level, MAAPos.block(center), Range.of(radius), Order.NEAR, filter, 1, null) != 0;
    }

    public static int count(ServerLevel level, Object center, Object radius, BlockFilter filter) {
        return scan(level, MAAPos.block(center), Range.of(radius), Order.NEAR, filter, Integer.MAX_VALUE, null);
    }

    public static BlockPos nearest(ServerLevel level, Object center, Object radius, BlockFilter filter) {
        Vec3 point = center instanceof Vec3i grid ? Vec3.atCenterOf(grid) : MAAPos.vec(center);
        return closest(level, point, Range.of(radius), filter, null);
    }

    public static BlockPos nearestForMob(Mob mob, Object radius, BlockFilter filter) {
        if (!(mob.level() instanceof ServerLevel level)) return null;
        return closest(level, mob.position(), Range.of(radius), filter, mob);
    }

    private static BlockPos closest(ServerLevel level, Vec3 point, Range r, BlockFilter filter, Mob mob) {
        BlockPos origin = BlockPos.containing(point);
        BlockPos nearest = null;
        double best = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.withinManhattan(origin, r.x, r.y, r.z)) {
            double distance = pos.distToCenterSqr(point);
            if (distance >= best || (mob != null && !mob.isWithinRestriction(pos))) continue;
            if (match(level, pos, mob != null, filter) == null) continue;
            nearest = pos.immutable();
            if (origin.equals(pos)) break;
            best = distance;
        }
        return nearest;
    }

    private static int scan(ServerLevel level, BlockPos center, Range r, Order order, BlockFilter filter, int limit,
                            BiConsumer<BlockPos, BlockState> action) {
        if (limit <= 0) return 0;
        int hits = 0;
        // betweenClosed advances X first. Swap the axes to keep the fan's original X/Y/Z loops.
        boolean box = order == Order.BOX;
        Iterable<BlockPos> positions = box ? BlockPos.betweenClosed(-r.z, -r.y, -r.x, r.z, r.y, r.x)
                : BlockPos.withinManhattan(center, r.x, r.y, r.z);
        BlockPos.MutableBlockPos cursor = box ? new BlockPos.MutableBlockPos() : null;
        for (BlockPos step : positions) {
            BlockPos pos = box ? cursor.setWithOffset(center, step.getZ(), step.getY(), step.getX()) : step;
            BlockState state = match(level, pos, order == Order.NEAR_LOAD, filter);
            if (state == null) continue;
            if (action != null) action.accept(pos.immutable(), state);
            if (++hits >= limit) break;
        }
        return hits;
    }

    private static BlockState match(ServerLevel level, BlockPos pos, boolean load, BlockFilter filter) {
        if (level.isOutsideBuildHeight(pos) || (!load && !level.hasChunkAt(pos))) return null;
        BlockState state = level.getBlockState(pos);
        return filter.matches(level, pos, state) ? state : null;
    }
}
