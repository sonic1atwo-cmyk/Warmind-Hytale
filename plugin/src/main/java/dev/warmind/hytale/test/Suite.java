package dev.warmind.hytale.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Game-free back-to-back course runner (MOBILITY.md M1d: regression of existing courses in one owner pass).
 * CourseRunner reports each verdict with {@link #ended}. {@link #due} hands it the next course name once a short
 * pause has passed, and {@link #table} prints one row per course when the queue is empty.
 */
public final class Suite {
    /** The M1 acceptance set: existing courses that must keep working, then both forks.
     * Switchback is deferred to the detection milestone (agreed 2026-12-18, C35): its wall blocks line of sight by design,
     * and vanilla drops the target 1.4 s in, so passing needs last-known-position pursuit. It stays runnable on its own,
     * and its recorded FAILs stand; it is not counted as passed. */
    public static final List<String> M1 = List.of("gap", "step2", "ladder", "downladder",
            "mantle", "mantle4", "fork", "fork-blocked");
    /** Outstanding regressions owned by a later milestone. Not in any suite; run directly. */
    public static final List<String> DEFERRED = List.of("switchback");
    public static final double PAUSE = 4.0;

    private final Deque<String> queue;
    private final List<String> rows = new ArrayList<>();
    private int pass, total;
    private double nextAt = Double.NaN;
    private boolean waiting;

    public Suite(List<String> courses) { queue = new ArrayDeque<>(courses); }

    /** The first course to start right away, or null when there's nothing to run. */
    public String first() { waiting = true; return queue.poll(); }

    /** A course ended (PASS, FAIL or INTERRUPTED). Schedules the next one {@link #PAUSE} s later. */
    public void ended(String course, String result, double elapsed, String why, double now) {
        if (!waiting) return;
        waiting = false;
        total++;
        if ("PASS".equals(result)) pass++;
        rows.add(String.format(Locale.ROOT, "%-13s %-11s %5.1f s  %s", course, result, elapsed, why == null ? "" : why));
        nextAt = queue.isEmpty() ? Double.NaN : now + PAUSE;
    }

    /** The next course to start now, or null if it isn't time yet or the suite is finished. */
    public String due(double now) {
        if (waiting || Double.isNaN(nextAt) || now < nextAt) return null;
        nextAt = Double.NaN;
        waiting = true;
        return queue.poll();
    }

    public boolean finished() { return !waiting && queue.isEmpty() && Double.isNaN(nextAt) && total > 0; }
    public int remaining() { return queue.size(); }

    public List<String> table() {
        List<String> out = new ArrayList<>();
        out.add(String.format(Locale.ROOT, "SUITE: %d/%d passed", pass, total));
        out.addAll(rows);
        return out;
    }
}
