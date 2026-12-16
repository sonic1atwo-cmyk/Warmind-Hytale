package dev.warmind.hytale.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * One in-game test course, described game-free: block layout relative to an origin, where the mob and the player
 * start, the landing area the mob must reach, and any instant-fail rule. {@link CourseRunner} builds and restores it;
 * {@link Judge} grades it.
 *
 * Coordinates are relative to the origin block: the course lives in x 0..15, z 0..8; y 0 is ground level (the floor is
 * laid at y -1). Everything in the {@link #CLEAR} box is cleared to air first, so the course is the same wherever it
 * is built. A course may dig down to y -6.
 */
public record Course(String name, String title, String watch, List<int[]> solids, List<int[]> ladders,
                     double[] mob, double[] player, Area landing, double limit, Function<Sample, String> failFast) {

    /** Clearing box: {minX, minY, minZ, maxX, maxY, maxZ} relative to the origin. */
    public static final int[] CLEAR = {-1, -6, -1, 15, 14, 9}; // up to 14: tallpillar's mob stands at 12

    /** Block columns x0..x1, z0..z1 (inclusive) where the mob must stand, feet at height y. */
    public record Area(int x0, int x1, int z0, int z1, int y) {
        public boolean contains(double x, double y, double z) {
            return x >= x0 && x < x1 + 1 && z >= z0 && z < z1 + 1 && Math.abs(y - this.y) <= 0.2;
        }
        public String describe() { return "x" + x0 + ".." + x1 + " z" + z0 + ".." + z1 + " at height " + y; }
    }

    /** What the runner observes about the test mob each tick, relative to the origin. */
    public record Sample(double t, boolean alive, boolean grounded, double x, double y, double z, double health,
                         double maxHealth) { }

    public enum Result { PENDING, PASS, FAIL }

    public record Verdict(Result result, String why) {
        public static final Verdict PENDING = new Verdict(Result.PENDING, null);
        public static Verdict pass(String why) { return new Verdict(Result.PASS, why); }
        public static Verdict fail(String why) { return new Verdict(Result.FAIL, why); }
    }

    /** Small layout helper. */
    static final class Layout {
        final List<int[]> solids = new ArrayList<>(), ladders = new ArrayList<>();

        Layout floor(int y) { return box(-1, y, -1, 15, y, 9); }

        Layout box(int x0, int y0, int z0, int x1, int y1, int z1) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++)
                solids.add(new int[]{x, y, z});
            return this;
        }

        Layout hole(int x0, int y0, int z0, int x1, int y1, int z1) {
            solids.removeIf(c -> c[0] >= x0 && c[0] <= x1 && c[1] >= y0 && c[1] <= y1 && c[2] >= z0 && c[2] <= z1);
            return this;
        }

        Layout ladder(int x, int y0, int y1, int z) {
            for (int y = y0; y <= y1; y++) ladders.add(new int[]{x, y, z});
            return this;
        }
    }
}
