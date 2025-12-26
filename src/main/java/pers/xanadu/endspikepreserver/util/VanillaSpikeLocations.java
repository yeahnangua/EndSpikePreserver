package pers.xanadu.endspikepreserver.util;

/**
 * Contains the fixed coordinates and dimensions of vanilla End spikes.
 * These are used to clear vanilla-generated spikes after dragon respawn.
 *
 * Vanilla spikes are arranged in a 43-block radius circle around the exit portal (0, 0).
 * Each spike has a fixed center coordinate, radius, and height.
 */
public class VanillaSpikeLocations {

    /**
     * Center coordinates (X, Z) of the 10 vanilla End spikes.
     * These are fixed and do not depend on world seed.
     */
    public static final int[][] SPIKE_CENTERS = {
            {42, 0},
            {0, 42},
            {-42, 0},
            {0, -42},
            {35, 24},
            {24, 35},
            {-24, 35},
            {-35, 24},
            {-35, -24},
            {-24, -35}
    };

    /**
     * Spike data: {radius, height, hasCage}
     * - radius: the radius of the obsidian pillar (2-4 blocks)
     * - height: the Y level of the top of the spike (76-103)
     * - hasCage: 1 if the spike has iron bar cage, 0 otherwise
     *
     * Note: Heights are approximate and may vary slightly.
     * The spikes are ordered by height (shortest to tallest).
     */
    public static final int[][] SPIKE_DATA = {
            {3, 76, 0},   // Spike 0: shortest, no cage
            {3, 79, 1},   // Spike 1: has cage
            {3, 82, 1},   // Spike 2: has cage
            {2, 85, 0},   // Spike 3
            {2, 88, 0},   // Spike 4
            {2, 91, 0},   // Spike 5
            {2, 94, 0},   // Spike 6
            {2, 97, 0},   // Spike 7
            {2, 100, 0},  // Spike 8
            {3, 103, 0}   // Spike 9: tallest
    };

    /**
     * Get the number of spikes.
     */
    public static int getSpikeCount() {
        return SPIKE_CENTERS.length;
    }

    /**
     * Get the center X coordinate of a spike.
     */
    public static int getCenterX(int index) {
        return SPIKE_CENTERS[index][0];
    }

    /**
     * Get the center Z coordinate of a spike.
     */
    public static int getCenterZ(int index) {
        return SPIKE_CENTERS[index][1];
    }

    /**
     * Get the radius of a spike.
     */
    public static int getRadius(int index) {
        return SPIKE_DATA[index][0];
    }

    /**
     * Get the height (top Y level) of a spike.
     */
    public static int getHeight(int index) {
        return SPIKE_DATA[index][1];
    }

    /**
     * Check if a spike has an iron bar cage.
     */
    public static boolean hasCage(int index) {
        return SPIKE_DATA[index][2] == 1;
    }
}
