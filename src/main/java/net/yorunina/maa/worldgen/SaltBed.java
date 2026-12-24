package net.yorunina.maa.worldgen;

import static java.lang.Math.*;

final class SaltBed {
    static final int DATUM = 63;

    private SaltBed() {}

    private static double knot(long seed, int x, int z) {
        long n = seed + 341873128712L * x + 132897987541L * z;
        n = (n ^ (n >>> 30)) * 0xbf58476d1ce4e5b9L;
        n = (n ^ (n >>> 27)) * 0x94d049bb133111ebL;
        return ((n ^ (n >>> 31)) >>> 11) * 0x1.0p-52 - 1;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double noise(long seed, double x, double z) {
        int a = (int) floor(x), b = (int) floor(z);
        double u = smooth(x - a), v = smooth(z - b);
        double left = (1 - v) * knot(seed, a, b) + v * knot(seed, a, b + 1);
        double right = (1 - v) * knot(seed, a + 1, b) + v * knot(seed, a + 1, b + 1);
        return left + (right - left) * u;
    }

    private static double outside(int x, int z, int west, int north, int east, int south) {
        int dx = max(0, max(west - x, x - east));
        int dz = max(0, max(north - z, z - south));
        return sqrt((double) dx * dx + (double) dz * dz);
    }

    private static double margin(int x, int z, HarborLayout site) {
        if (site == null) return 28;
        final int r = site.radius();
        return outside(x, z, site.x() - r, site.z() - r, site.x() + r, site.z() + r);
    }

    static int surface(long seed, int x, int z, HarborLayout site) {
        double gap = margin(x, z, site);
        if (gap <= 1) return DATUM;
        double drift = noise(seed, x / 86.0, z / 86.0);
        double across = (z + x * 0.31 + drift * 18) / 46.0;
        double along = (x - z * 0.31) / 63.0;
        double sand = noise(seed + 1, along, across);
        double trough = abs(noise(seed + 2, along * 0.74, across * 0.52));
        double bank = max(0, 1 - trough * 2.85);
        double ridge = max(0, min(1, (sand + 0.04) * 1.45));
        double ripple = noise(seed + 3, x / 24.0, z / 20.0);
        double relief = 1.5 + 4 * drift + 3.3 * sand + 1.35 * ripple + 8.2 * smooth(ridge) - 7.7 * smooth(bank);
        if (relief > 10) relief = min(relief, 11.35 + 1.3 * ripple);
        if (relief < -6) relief = max(relief, -7.5 + ripple);
        double bound = min(12, (gap - 1) * 0.67);
        double blend = min(1, gap / 19);
        return DATUM + (int) round(max(-min(8, bound), min(bound, relief * blend)));
    }

    enum Cap { SAND, SALT, MARL, OCHRE, LOAM, SLATE, SHALE, TUFF, LIME, REEF }

    static Cap cap(long seed, int x, int z, int y) {
        double beds = noise(seed + 4, x / 25.0, z / 18.0);
        double grain = noise(seed + 5, x / 6.0, z / 5.0);
        double layer = y - DATUM + beds * 1.7 + grain * 0.63;
        if (layer < -4.7) return grain > 0.63 ? Cap.REEF : Cap.SLATE;
        if (layer < -2.8) return beds < 0 ? Cap.TUFF : Cap.LOAM;
        if (layer < -1.7) return Cap.SALT;
        if (layer < 1.6) return grain + beds > 0.73 ? Cap.MARL : Cap.SAND;
        if (layer < 3.9) return Cap.MARL;
        if (layer < 5.5) return Cap.OCHRE;
        if (layer < 7.7) return beds > 0.32 ? Cap.MARL : Cap.LOAM;
        if (layer < 9.8) return beds + grain * 0.42 < -0.41 ? Cap.SHALE : Cap.TUFF;
        return beds + grain > 0.44 ? Cap.SALT : Cap.LIME;
    }
}
