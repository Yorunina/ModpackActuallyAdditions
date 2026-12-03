package net.yorunina.maa.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * 以世界出生点为圆心的地形门控。
 *
 * <p>内圈把 Tectonic 的大陆性、地形高度与平坦度推向"纯陆地且平缓"，之后随距离平滑衰减回
 * {@code tectonic.json} 里的预设值。边界叠了一层值噪声，避免出现正圆的接缝。
 */
public final class SpawnZone {
    /** 内圈半径：此范围内完全使用门控值。 */
    private static final int INNER_RADIUS = 1000;

    /** 衰减终点：此距离之外完全回到预设值。 */
    private static final int FADE_RADIUS = 2500;

    private static final double EDGE_NOISE_FREQUENCY = 1.0D / 128.0D;

    /** 边界抖动幅度，相对内圈半径只有 8%，不会撕裂地形。 */
    private static final double EDGE_NOISE_AMPLITUDE = 80.0D;

    /**
     * 内圈大陆性下限。取 -0.10 而不是 0.0：
     * 0.0 会把整个内圈压进 Tectonic 的内陆高原地形（实测中心区块平均地表 ~177），
     * -0.10 落在近内陆低地，同时仍高于出生点判定门槛 -0.11，保证出生点一定是陆地。
     */
    private static final double INNER_OCEAN_OFFSET = -0.10D;

    private static final double INNER_VERTICAL_SCALE = 0.35D;

    private static final double INNER_FLAT_TERRAIN_SKEW = 0.8D;

    private static volatile BlockPos spawn;

    private SpawnZone() {
    }

    /** 只有这三个键会被替换成距离函数，其余常量保持 Tectonic 原样。 */
    public static boolean isGated(String knob) {
        return switch (knob) {
            case "ocean_offset", "vertical_scale", "flat_terrain_skew" -> true;
            default -> false;
        };
    }

    public static double compute(String knob, double original, int x, int z) {
        double weight = weight(x, z);
        if (weight <= 0.0D) {
            return original;
        }
        return original + (innerValue(knob, original) - original) * weight;
    }

    /** 门控值与原始值构成区间的下界，供密度函数的 minValue 使用。 */
    public static double minValue(String knob, double original) {
        return Math.min(original, innerValue(knob, original));
    }

    public static double maxValue(String knob, double original) {
        return Math.max(original, innerValue(knob, original));
    }

    private static double innerValue(String knob, double original) {
        return switch (knob) {
            case "ocean_offset" -> INNER_OCEAN_OFFSET;
            case "vertical_scale" -> INNER_VERTICAL_SCALE;
            case "flat_terrain_skew" -> INNER_FLAT_TERRAIN_SKEW;
            default -> original;
        };
    }

    private static double weight(int x, int z) {
        BlockPos origin = spawn();
        double dx = x - origin.getX();
        double dz = z - origin.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz) + edgeNoise(x, z);

        if (distance <= INNER_RADIUS) {
            return 1.0D;
        }
        if (distance >= FADE_RADIUS) {
            return 0.0D;
        }
        double t = (distance - INNER_RADIUS) / (double) (FADE_RADIUS - INNER_RADIUS);
        t = t * t * (3.0D - 2.0D * t);
        return 1.0D - t;
    }

    private static BlockPos spawn() {
        BlockPos cached = spawn;
        if (cached != null) {
            return cached;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return BlockPos.ZERO;
        }
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return BlockPos.ZERO;
        }
        BlockPos resolved = overworld.getSharedSpawnPos();
        spawn = resolved;
        return resolved;
    }

    private static double edgeNoise(int x, int z) {
        double nx = x * EDGE_NOISE_FREQUENCY;
        double nz = z * EDGE_NOISE_FREQUENCY;
        double value = valueNoise(nx, nz) * 0.6D + valueNoise(nx * 2.0D, nz * 2.0D) * 0.4D;
        return (value * 2.0D - 1.0D) * EDGE_NOISE_AMPLITUDE;
    }

    private static double valueNoise(double x, double z) {
        int x0 = Mth.floor(x);
        int z0 = Mth.floor(z);
        double tx = x - x0;
        double tz = z - z0;
        tx = tx * tx * (3.0D - 2.0D * tx);
        tz = tz * tz * (3.0D - 2.0D * tz);

        double a = Mth.lerp(tx, hash(x0, z0), hash(x0 + 1, z0));
        double b = Mth.lerp(tx, hash(x0, z0 + 1), hash(x0 + 1, z0 + 1));
        return Mth.lerp(tz, a, b);
    }

    private static double hash(int x, int z) {
        int h = x * 0x27D4EB2D ^ z * 0x165667B1;
        h ^= h >>> 15;
        h *= 0x2545F491;
        h ^= h >>> 13;
        return (h >>> 8) * 0x1.0P-24;
    }
}
