package dev.warmind.hytale.perceive;

import java.util.HashMap;
import java.util.Map;

/**
 * Game-free rules for Warmind's extra senses (see {@link PerceptionSystem}). Both only ever make an idle mob
 * <i>investigate</i> (vanilla's own Under_Attack → Investigate path); its own sight still decides whether it fights.
 *
 * Hearing: vanilla hearing is 8 blocks whatever you do. Sprinting is heard up to {@link #SPRINT}, running up to
 * {@link #RUN}; walking, standing and crouching add nothing (vanilla still applies). More than {@link #FLOOR_DY}
 * blocks of height difference halves the range (sound through floors).
 *
 * Memory: a mob that lost a player it was fighting goes back to Idle after vanilla's search (~13-15 s in trial 2).
 * If that player is still within {@link #MEMORY_RANGE} and was last a target less than {@link #MEMORY_TIME} s ago,
 * the mob goes to look once more, once per lost fight.
 */
public final class Perception {
    public static final double SPRINT = 16, RUN = 11, FLOOR_DY = 4;
    public static final double MEMORY_RANGE = 24, MEMORY_TIME = 30;
    /** Same mob, same player: at most one nudge (heard or remembered) per this many seconds. */
    public static final double COOLDOWN = 20;

    private Perception() { }

    public static double hearRange(String stance, double dyAbs) {
        double r = switch (stance == null ? "" : stance) {
            case "sprint" -> SPRINT;
            case "run" -> RUN;
            default -> 0;
        };
        return dyAbs > FLOOR_DY ? r / 2 : r;
    }

    public static boolean hears(String stance, double dist, double dyAbs) {
        double r = hearRange(stance, dyAbs);
        return r > 0 && dist <= r;
    }

    public static boolean isIdle(String s) { return s != null && (s.equals("Idle") || s.startsWith("Idle.")); }
    static boolean isCombat(String s) { return s != null && (s.equals("Combat") || s.startsWith("Combat.")); }

    static boolean isEngaged(String s) {
        return s != null && (s.startsWith("Combat") || s.startsWith("Search") || s.startsWith("Alerted")
                || s.startsWith("Investigate"));
    }

    /** Per-mob memory of the last player it fought, and nudge cooldowns. */
    public static final class Mind<P> {
        private P lastFoe;
        private double lastFoeT = -1e18;
        private boolean remembered = true; // nothing to remember yet
        private String state;
        private final Map<P, Double> nudged = new HashMap<>();

        /**
         * Call every observation with the mob's state and its current player target (or null). Only an actual
         * fight arms memory: a player target while in a Combat state. A mark that lingers in Idle, or a target set by
         * our own Investigate nudge, does not (Astra's review of 502cbdc).
         */
        public void observe(double now, String newState, P playerTarget) {
            if (playerTarget != null && isCombat(newState)) { lastFoe = playerTarget; lastFoeT = now; remembered = false; }
            state = newState;
        }

        /** Should the mob go and look for its last foe now? (it is idle, foe recent, foe still near) */
        public P recall(double now, double foeDist) {
            if (remembered || lastFoe == null || !isIdle(state)) return null;
            if (now - lastFoeT > MEMORY_TIME) { remembered = true; return null; }
            if (!(foeDist <= MEMORY_RANGE)) return null;
            return lastFoe;
        }

        public P lastFoe() { return lastFoe; }

        public boolean mayNudge(P player, double now) {
            nudged.values().removeIf(t -> now - t >= COOLDOWN);
            return !nudged.containsKey(player);
        }

        public void nudged(P player, double now, boolean fromMemory) {
            nudged.put(player, now);
            if (fromMemory) remembered = true;
        }
    }
}
