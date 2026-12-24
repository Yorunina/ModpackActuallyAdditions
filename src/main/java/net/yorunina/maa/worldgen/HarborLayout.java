package net.yorunina.maa.worldgen;

import java.util.Random;

record HarborLayout(String template, int x, int z) {
    static boolean port(int x, int z) {
        return x >= -2 && x <= 28 && ((z >= -3 && z <= 2) || (x >= 22 && z >= -7 && z <= 7));
    }

    static HarborLayout district(long seed, int chunkX, int chunkZ) {
        int u = Math.floorDiv(chunkX, 6);
        int v = Math.floorDiv(chunkZ, 6);
        final Random rng = new Random(seed ^ (u * 341873128712L + v * 132897987541L));
        int x = u * 96 + 48 + rng.nextInt(21) - 10;
        int z = v * 96 + 48 + rng.nextInt(21) - 10;
        double r = Math.hypot(x, z);
        if (r < 84) return null;
        for (int i = (x - 12) >> 4; i <= (x + 12) >> 4; i++) {
            for (int j = (z - 12) >> 4; j <= (z + 12) >> 4; j++) {
                if (port(i, j)) return null;
            }
        }
        int roll = rng.nextInt(100);
        String type;
        if (r < 160) type = roll < 70 ? "shelter" : "ribs";
        else if (r < 320) type = roll < 56 ? "garage" : roll < 80 ? "shelter" : "wreck";
        else if (r < 640) type = roll < 50 ? "kiln" : roll < 76 ? "garage" : "wreck";
        else type = roll < 37 ? "ribs" : roll < 60 ? "wreck" : roll < 65 ? "shelter" : null;
        if (type == null) return null;
        if (rng.nextBoolean()) type += "_b";
        return new HarborLayout(type, x - 12, z - 12);
    }

    boolean intersects(int i, int j) {
        return i + 15 >= x && i <= x + 24 && j + 15 >= z && j <= z + 24;
    }
}
