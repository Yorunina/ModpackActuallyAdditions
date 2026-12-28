package net.yorunina.maa.compat.kubejs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class MAAPos {
    public final double x, y, z;

    private MAAPos(Vec3 pos) {
        x = pos.x;
        y = pos.y;
        z = pos.z;
    }

    public static MAAPos xyz(Object pos) {
        return pos instanceof MAAPos point ? point : new MAAPos(vec(pos));
    }

    public static Vec3 vec(Object pos) {
        if (pos instanceof Vec3 v) return v;
        if (pos instanceof Vec3i grid) return Vec3.atLowerCornerOf(grid);
        if (pos instanceof Entity entity) return entity.position();
        if (pos instanceof MAAPos point) return new Vec3(point.x, point.y, point.z);
        throw new IllegalArgumentException("Expected BlockPos, Vec3i, Vec3d, entity or MAAPos.xyz result");
    }

    public static Vec3 normalize(Object pos) {
        return vec(pos).normalize();
    }

    public static Vec3 multiply(Object pos, double x, double y, double z) {
        return vec(pos).multiply(x, y, z);
    }

    public static BlockPos block(Object pos) {
        if (pos instanceof BlockPos grid) return grid.immutable();
        if (pos instanceof Vec3i grid) return new BlockPos(grid);
        return BlockPos.containing(vec(pos));
    }

    public static Vec3 center(Object pos) {
        return Vec3.atCenterOf(block(pos));
    }
}