package net.yorunina.maa.worldgen;

import net.minecraft.util.Mth;

/**
 * 以原点为圆心的地形偏置。
 *
 * <p>内圈把 Tectonic 的大陆性、地形高度与平坦度推向"纯陆地且平缓"，之后随距离平滑衰减回
 * {@code tectonic.json} 里的预设值。边界叠了一层值噪声，避免出现正圆的接缝。
 */
public final class OriginTerrainBias {
    /** 内圈半径：此范围内完全使用偏置值。 */
    private static final int INNER_RADIUS = 1000;

    /** 衰减终点：此距离之外完全回到预设值。 */
    private static final int FADE_RADIUS = 2500;

    /** 值噪声的网格间距；只用于把过渡边界打散，不改变内外圈半径。 */
    private static final double EDGE_NOISE_FREQUENCY = 1.0D / 128.0D;

    /** 边界抖动幅度，占内圈半径的 8%，不会撕裂地形。 */
    private static final double EDGE_NOISE_AMPLITUDE = 80.0D;

    /**
     * 内圈大陆性下限。取 -0.10 而不是 0.0：
     * 0.0 会把整个内圈压进 Tectonic 的内陆高原地形（实测中心区块平均地表 ~177），
     * -0.10 落在近内陆低地，同时仍高于出生点判定门槛 -0.11，保证出生点一定是陆地。
     */
    private static final double INNER_OCEAN_OFFSET = -0.10D;

    /** Tectonic vertical_scale 的内圈值，降低垂直起伏。 */
    private static final double INNER_VERTICAL_SCALE = 0.35D;

    /** Tectonic flat_terrain_skew 的内圈值，提高平缓地形的权重。 */
    private static final double INNER_FLAT_TERRAIN_SKEW = 0.8D;

    private OriginTerrainBias() {
    }

    /**
     * 内圈应取的值。不适用的键返回 {@link Double#NaN}；真实取值不会是 NaN，因此可以直接当哨兵。
     */
    public static double innerValue(String knob) {
        return switch (knob) {
            case "ocean_offset" -> INNER_OCEAN_OFFSET;
            case "vertical_scale" -> INNER_VERTICAL_SCALE;
            case "flat_terrain_skew" -> INNER_FLAT_TERRAIN_SKEW;
            default -> Double.NaN;
        };
    }

    /** 原点附近的偏置权重：1 表示完全使用内圈值，0 表示完全是预设值。 */
    public static double weight(int x, int z) {
        double distance = Math.sqrt((double) x * x + (double) z * z);
        // 远离过渡带时不必采样边界噪声，省掉大部分世界的 8 次哈希。
        if (distance <= INNER_RADIUS - EDGE_NOISE_AMPLITUDE) {
            return 1.0D;
        }
        if (distance >= FADE_RADIUS + EDGE_NOISE_AMPLITUDE) {
            return 0.0D;
        }

        distance += edgeNoise(x, z);
        if (distance <= INNER_RADIUS) {
            return 1.0D;
        }
        if (distance >= FADE_RADIUS) {
            return 0.0D;
        }
        // smoothstep 让过渡两端的一阶变化率为 0，避免形成环状断崖。
        double t = (distance - INNER_RADIUS) / (double) (FADE_RADIUS - INNER_RADIUS);
        t = t * t * (3.0D - 2.0D * t);
        return 1.0D - t;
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
