package dev.worldkeepers.world;

/** Random numbers that depend only on where and what, so that every thread and every chunk agrees. */
final class Rnd {
    private Rnd() {}

    static long mix(long a) {
        a = (a ^ a >>> 33) * 0xff51afd7ed558ccdL;
        a = (a ^ a >>> 33) * 0xc4ceb9fe1a85ec53L;
        return a ^ a >>> 33;
    }

    static long hash(long seed, int x, int z, int salt) {
        return mix(seed + x * 0x9E3779B97F4A7C15L ^ mix(z * 0xC2B2AE3D27D4EB4FL + salt));
    }

    /** 0 to 1. */
    static double unit(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }
}
