package net.yorunina.maa.worldgen;

import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

record HarborLayout(String template, int x, int z, int radius) {
    private static final String[][] DISTRICTS = {
        {"guild", "arsenal", "feast", "clinic", "guild", "arsenal"},
        {"lab", "dynamo", "rose", "nursery", "clinic", "guild", "feast", "lab", "arsenal"},
        {"factory", "nursery", "dynamo", "rose", "lab", "guild", "clinic", "arsenal", "feast", "factory", "reconstruction"},
        {"dock", "factory", "nursery", "dynamo", "rose", "lab", "guild", "clinic", "feast", "dock", "arsenal"}
    };
    private static final HarborLayout LANDING = new HarborLayout("landing", 0, 0, 40);

    static HarborLayout district(long seed, int chunkX, int chunkZ) {
        final int u = Math.floorDiv(chunkX + 4, 8);
        final int v = Math.floorDiv(chunkZ + 4, 8);
        final int ring = Math.max(Math.abs(u), Math.abs(v));
        if (ring == 0) return LANDING;
        final Random rng = new Random(seed ^ u * 341873128712L ^ v * 132897987541L);
        final int x = u * 128 + rng.nextInt(17) - 8;
        final int z = v * 128 + rng.nextInt(17) - 8;
        if (ring <= DISTRICTS.length) {
            final String[] deck = Arrays.copyOf(DISTRICTS[ring - 1], 8 * ring);
            Collections.shuffle(Arrays.asList(deck), new Random(seed ^ ring * 0x9E3779B97F4A7C15L));
            final int index;
            if (v == -ring) index = u + ring;
            else if (u == ring) index = 3 * ring + v;
            else if (v == ring) index = 5 * ring - u;
            else index = 7 * ring - v;
            if (deck[index] != null) return new HarborLayout(deck[index], x, z, 40);
        } else if (rng.nextInt(100) < 24) {
            final String[] pool = DISTRICTS[DISTRICTS.length - 1];
            return new HarborLayout(pool[rng.nextInt(pool.length)], x, z, 40);
        }
        final int roll = rng.nextInt(100);
        if (ring > DISTRICTS.length && roll >= 70) return null;
        String type = switch (rng.nextInt(5)) {
            case 0 -> "shelter";
            case 1 -> "ribs";
            case 2 -> "garage";
            case 3 -> "wreck";
            default -> "kiln";
        };
        if (rng.nextBoolean()) type += "_b";
        return new HarborLayout(type, x, z, 12);
    }

    boolean intersects(int left, int north) {
        return left + 15 >= x - radius && left <= x + radius && north + 15 >= z - radius && north <= z + radius;
    }

    String typeWithin(int blockX, int blockZ, int range) {
        final long dx = blockX - x, dz = blockZ - z;
        if (range < 0 || dx * dx + dz * dz > (long) range * range) return "";
        return template.endsWith("_b") ? template.substring(0, template.length() - 2) : template;
    }

    String address(int blockX, int blockZ) {
        return template + ":" + (blockX - x) + "," + (blockZ - z);
    }
}
