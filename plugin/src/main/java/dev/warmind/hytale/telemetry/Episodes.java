package dev.warmind.hytale.telemetry;

import java.util.ArrayList;
import java.util.List;

/**
 * The two "going nowhere" detectors for one NPC, kept free of game classes so they can be tested on their own.
 *
 * <b>stuck</b>: the AI asks to move (raw intent) for {@link #WINDOW} s but the body moves less than {@link #DISTANCE}.
 * Ends as "moved" when it gets away, or "interrupted" when it stops asking to move (Astra: an episode must not stay
 * open across a deliberate stop).
 *
 * <b>blocked</b>: the silent stall from trial 2 (the skeleton on the pillar): it has a target, the target is beyond
 * {@link #REACH} (or {@link #REACH_DY} above/below it), the AI is <i>not</i> asking to move (debounced intent), and the body moves less than
 * {@link #DISTANCE} for {@link #WINDOW} s while the target stays the same. Ends as "moved", "intent" (it started
 * asking to move again; a stuck episode may follow), "reach" (target came within reach), "target_changed" or
 * "target_lost".
 *
 * Intent is used as on/off only; its size is not a speed.
 */
public final class Episodes {
    public static final double WINDOW = 4.0, DISTANCE = 0.5, REACH = 4.5; // 3.0 flagged melee fighting at 3.1-3.9 in trial 2
    /** A target this much higher (or lower) is out of reach however close (run 3: step2 mob 3.96 away, 2 below the player). */
    public static final double REACH_DY = 1.5;
    /** Blocked window when the target is out of reach vertically. Pausing below or above a target is never
     *  melee spacing, so there's no need to wait {@link #WINDOW} s. Owner run 2026-12-16 21:05: after a step2
     *  walk-off the mob stood 4.0 s under the player (dy 2) before blocked fired and recovery started. */
    public static final double VERTICAL_WINDOW = 1.0;

    public record Event(String kind, String reason, double after) { }

    private boolean stuck, blocked;
    private double sT, sx, sy, sz;
    private double bT, bx, by, bz;
    private String bTarget;
    private boolean started;

    public boolean stuck() { return stuck; }
    public boolean blocked() { return blocked; }

    /**
     * @param rawWantsMove   intent above threshold this tick (stuck)
     * @param movingDebounced the debounced move/pause flag (blocked: must be paused)
     * @param target         current target name or null
     * @param targetDist     distance to it (NaN if unknown)
     */
    public List<Event> update(double now, double x, double y, double z, boolean rawWantsMove, boolean movingDebounced,
                              String target, double targetDist) {
        return update(now, x, y, z, rawWantsMove, movingDebounced, target, targetDist, 0);
    }

    /** @param targetDy target height minus mob height (0 if unknown) */
    public List<Event> update(double now, double x, double y, double z, boolean rawWantsMove, boolean movingDebounced,
                              String target, double targetDist, double targetDy) {
        List<Event> out = new ArrayList<>(1);
        if (!started) { started = true; resetS(now, x, y, z); resetB(now, x, y, z, target); }

        // stuck
        if (d(x, y, z, sx, sy, sz) > DISTANCE) {
            if (stuck) out.add(new Event("unstuck", "moved", now - sT));
            stuck = false; resetS(now, x, y, z);
        } else if (!rawWantsMove) {
            if (stuck) out.add(new Event("unstuck", "interrupted", now - sT));
            stuck = false; resetS(now, x, y, z);
        } else if (!stuck && now - sT > WINDOW) {
            stuck = true; out.add(new Event("stuck", null, now - sT));
        }

        // blocked
        boolean vertical = !Double.isNaN(targetDy) && Math.abs(targetDy) >= REACH_DY;
        boolean far = target != null && !Double.isNaN(targetDist) && (targetDist > REACH || vertical);
        String why = null;
        if (target == null) why = "target_lost";
        else if (!target.equals(bTarget)) why = "target_changed";
        else if (!far) why = "reach";
        // A target out of reach vertically: wanting to move doesn't count as progress, only actually moving does.
        // Owner run 2026-12-17 20:01 ("bug"): a skeleton pressed at a roof edge 6 above the player, intent 1.05, for
        // 11+ s. It only ever went "stuck", never "blocked", so no recovery route started.
        else if (movingDebounced && !vertical) why = "intent";
        else if (d(x, y, z, bx, by, bz) > DISTANCE) why = "moved";
        if (why != null) {
            if (blocked) out.add(new Event("unblocked", why, now - bT));
            blocked = false; resetB(now, x, y, z, target);
        } else if (!blocked && now - bT > (vertical ? VERTICAL_WINDOW : WINDOW)) {
            blocked = true; out.add(new Event("blocked", null, now - bT));
        }
        return out;
    }

    private void resetS(double t, double x, double y, double z) { sT = t; sx = x; sy = y; sz = z; }
    private void resetB(double t, double x, double y, double z, String target) {
        bT = t; bx = x; by = y; bz = z; bTarget = target;
    }
    private static double d(double x, double y, double z, double a, double b, double c) {
        double dx = x - a, dy = y - b, dz = z - c;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
