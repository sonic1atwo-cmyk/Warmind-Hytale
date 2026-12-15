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

    public static boolean climbing(boolean feetClimbable, boolean headClimbable, boolean onGround, boolean inFluid,
                                   double verticalSpeed) {
        if (inFluid || !(feetClimbable || headClimbable)) return false;
        return !onGround || Math.abs(verticalSpeed) > MIN_VERTICAL;
    }
}
