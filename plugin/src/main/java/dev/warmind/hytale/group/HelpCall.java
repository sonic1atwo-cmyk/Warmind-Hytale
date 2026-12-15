package dev.warmind.hytale.group;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Who gets told when a mob calls for help. Game-free, so it can be tested; {@link CallForHelpSystem} feeds it.
 *
 * A call happens when a mob's state turns into Combat (any sub-state) with a player target, at most once per
 * {@link #COOLDOWN} s per caller. Receivers must be: not the caller, within {@link #RANGE} of the caller, in the
 * Idle state (the only state whose vanilla instructions listen for Under_Attack), Friendly or Revered toward the
 * caller, and Hostile toward the player. Nearest first, at most {@link #MAX_RECEIVERS}.
 */
public final class HelpCall {
    public static final double RANGE = 24, COOLDOWN = 10, RECALL = 60; // RECALL: same caller, same player
    public static final int MAX_RECEIVERS = 6;

    /** One nearby mob as seen at the moment of the call. */
    public record Candidate<R>(R ref, String state, double dist, boolean friendlyToCaller, boolean hostileToTarget) { }

    private HelpCall() { }

    /**
     * One caller's call history: at most one call per {@link #COOLDOWN} s overall, and per player at most one per
     * {@link #RECALL} s (vanilla drops and re-acquires an unreachable target every ~10 s; same fight). Per-player
     * entries expire after RECALL, so the map stays small. Keyed by any target identity (a Ref in game).
     */
    public static final class Memory<T> {
        private double lastAny = -1e18;
        private final java.util.Map<T, Double> lastFor = new java.util.HashMap<>();

        public boolean allow(T target, double now) {
            lastFor.values().removeIf(t -> now - t >= RECALL);
            if (now - lastAny < COOLDOWN) return false;
            Double t = lastFor.get(target);
            return t == null || now - t >= RECALL;
        }

        public void called(T target, double now) { lastAny = now; lastFor.put(target, now); }

        public int remembered() { return lastFor.size(); }
    }

    /** Did the state change just now count as "entered combat"? */
    public static boolean enteredCombat(String from, String to) {
        return isCombat(to) && !isCombat(from);
    }

    static boolean isCombat(String s) { return s != null && (s.equals("Combat") || s.startsWith("Combat.")); }

    static boolean isIdle(String s) { return s != null && (s.equals("Idle") || s.startsWith("Idle.")); }

    public static <R> List<R> receivers(R caller, List<Candidate<R>> nearby) {
        List<Candidate<R>> ok = new ArrayList<>();
        for (Candidate<R> c : nearby) {
            if (c.ref() == null || c.ref().equals(caller)) continue;
            if (!(c.dist() <= RANGE) || !isIdle(c.state()) || !c.friendlyToCaller() || !c.hostileToTarget()) continue;
            ok.add(c);
        }
        ok.sort(Comparator.comparingDouble(Candidate::dist));
        List<R> out = new ArrayList<>();
        for (int i = 0; i < ok.size() && i < MAX_RECEIVERS; i++) out.add(ok.get(i).ref());
        return out;
    }
}
