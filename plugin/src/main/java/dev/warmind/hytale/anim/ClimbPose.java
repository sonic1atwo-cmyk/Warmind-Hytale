package dev.warmind.hytale.anim;

/**
 * Game-free rule for "this NPC should look like it's climbing". The body is in a climbable block (feet or the
 * block above), it is off the ground or moving vertically faster than {@link #MIN_VERTICAL} blocks/s, and it isn't
 * in fluid. Hytale's walk controller only sets the climbing movement state for its own small step-ups, so a mob
 * that goes up a ladder (via Warmind pursuit or anything else) otherwise shows its jump/fall pose.
 */
public final class ClimbPose {
    public static final double MIN_VERTICAL = 0.3;

    private ClimbPose() { }

    /** Drop per-NPC entries whose NPC no longer exists (ClimbPoseSystem's periodic sweep). */
    public static <K> void prune(java.util.Map<K, ?> last, java.util.Set<K> posed, java.util.function.Predicate<K> alive) {
        last.keySet().removeIf(k -> !alive.test(k));
        posed.removeIf(k -> !alive.test(k));
    }

    /** Airborne and still going up faster than this (blocks/s): show the jump pose (owner, run 4). */
    public static final double JUMP_RISE = 1.0;

    /** A mob launched by a jump or hop: off the ground, rising, not on a ladder, not swimming or flying. */
    public static boolean jumping(boolean onGround, boolean onLadder, boolean inFluid, boolean flying, double verticalSpeed) {
        return !onGround && !onLadder && !inFluid && !flying && verticalSpeed > JUMP_RISE;
    }

    /**
     * Unit direction (dx, dz) from a ladder cell to its wall, so a climber faces the wall (owner, run 4: "mobs don't
     * face forward when climbing ladders"). Null when no side has a wall. Same flag order as LadderFacing.
     */
    public static int[] wallDirection(boolean wallPlusX, boolean wallMinusX, boolean wallPlusZ, boolean wallMinusZ) {
        if (wallPlusX) return new int[]{1, 0};
        if (wallMinusX) return new int[]{-1, 0};
        if (wallPlusZ) return new int[]{0, 1};
        if (wallMinusZ) return new int[]{0, -1};
        return null;
    }

    public static boolean climbing(boolean feetClimbable, boolean headClimbable, boolean onGround, boolean inFluid,
                                   double verticalSpeed) {
        if (inFluid || !(feetClimbable || headClimbable)) return false;
        return !onGround || Math.abs(verticalSpeed) > MIN_VERTICAL;
    }
}
