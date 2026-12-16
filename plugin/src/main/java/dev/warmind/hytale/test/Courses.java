package dev.warmind.hytale.test;

import dev.warmind.hytale.test.Course.Layout;
import dev.warmind.hytale.test.Course.Sample;
import dev.warmind.hytale.test.Course.Verdict;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * The test courses, in the order the owner works through them (movement first). Each one checks one ability with
 * one mob and the player standing where the mob has to get to. Pass/fail is decided by the mob's own position.
 */
public final class Courses {
    private Courses() { }

    static final double EPS = 0.1;

    public static final Map<String, Course> ALL = new LinkedHashMap<>();

    static void add(Course c) { ALL.put(c.name(), c); }

    /** Pass when the mob stands at or above height y (relative) and alive. */
    static Function<Sample, Verdict> reachHeight(double y, String what) {
        return s -> !s.alive() ? Verdict.fail("the mob died or despawned")
                : s.y() >= y - EPS ? Verdict.pass(what + " after " + secs(s.t())) : Verdict.PENDING;
    }

    static String secs(double t) { return String.format(java.util.Locale.ROOT, "%.1f s", t); }

    static {
        // 1. step1: baseline, vanilla can do this on its own
        add(new Course("step1", "1-block step (baseline)",
                "The skeleton should simply walk up the 1-block step to you.",
                new Layout().floor(-1).box(8, 0, 1, 13, 0, 7).solids, java.util.List.of(),
                new double[]{3.5, 0, 4.5}, new double[]{10.5, 1, 4.5}, 30, reachHeight(1, "climbed the step")));

        // 2. ladder right next to it
        Layout l = new Layout().floor(-1).box(8, 0, 0, 10, 4, 8).ladder(7, 0, 4, 4);
        add(new Course("ladder", "Ladder next to it",
                "You're on top of a 5-block wall. The ladder is 3 blocks in front of the skeleton. It should climb up to you.",
                l.solids, l.ladders, new double[]{4.5, 0, 4.5}, new double[]{9.5, 5, 4.5}, 45,
                reachHeight(5, "climbed the ladder")));

        // 3. ladder further along the wall
        Layout f = new Layout().floor(-1).box(8, 0, 0, 10, 4, 8).ladder(7, 0, 4, 8);
        add(new Course("farladder", "Ladder further away",
                "Same wall, but the only ladder is 8 blocks along it. The skeleton should go to the ladder and climb up.",
                f.solids, f.ladders, new double[]{4.5, 0, 0.5}, new double[]{9.5, 5, 0.5}, 60,
                reachHeight(5, "found the ladder and climbed")));

        // 4. hole with a ladder
        Layout h = new Layout().floor(-1).box(3, -6, 2, 9, -1, 6).hole(4, -5, 3, 8, -1, 5).ladder(4, -5, -1, 4);
        add(new Course("hole", "Out of a hole by its ladder",
                "The skeleton starts at the bottom of a 5-deep pit. One wall has a ladder. It should climb out to you.",
                h.solids, h.ladders, new double[]{7.5, -5, 4.5}, new double[]{12.5, 0, 4.5}, 45,
                reachHeight(0, "climbed out of the hole")));

        // 5. down off a pillar
        Layout p = new Layout().floor(-1).box(4, 0, 4, 4, 3, 4);
        add(new Course("pillar", "Down off a 4-block pillar",
                "The skeleton starts on top of a 4-block pillar, you're on the ground. It should drop down (some damage is OK) and come for you.",
                p.solids, p.ladders, new double[]{4.5, 4, 4.5}, new double[]{10.5, 0, 4.5}, 30,
                s -> !s.alive() ? Verdict.fail("the mob died or despawned (fall too hard?)")
                        : s.y() <= EPS && s.t() > 0.5 ? Verdict.pass("got down after " + secs(s.t())
                        + (s.maxHealth() > 0 ? String.format(java.util.Locale.ROOT, ", health %.0f/%.0f", s.health(), s.maxHealth()) : ""))
                        : Verdict.PENDING));

        // 6. jump a 2-block gap between raised platforms
        Layout g = new Layout().floor(-1).box(0, 0, 2, 5, 2, 6).box(8, 0, 2, 13, 2, 6);
        add(new Course("gap", "Jump a 2-block gap",
                "Two platforms 3 high with a 2-block gap. You're on the far one. The skeleton should jump across, not fall in.",
                g.solids, g.ladders, new double[]{3.5, 3, 4.5}, new double[]{11.5, 3, 4.5}, 30,
                s -> !s.alive() ? Verdict.fail("the mob died or despawned")
                        : s.y() < 2 && s.t() > 0.5 ? Verdict.fail("fell into the gap after " + secs(s.t()))
                        : s.x() >= 8 && s.y() >= 3 - EPS ? Verdict.pass("jumped the gap after " + secs(s.t()))
                        : Verdict.PENDING));

        // 7. jump up a 2-block ledge
        Layout t = new Layout().floor(-1).box(8, 0, 1, 13, 1, 7);
        add(new Course("step2", "Jump up a 2-block ledge",
                "You're on a 2-block ledge with no ladder. The skeleton should jump up (needs your own jumps over 2 blocks first, see notes).",
                t.solids, t.ladders, new double[]{3.5, 0, 4.5}, new double[]{10.5, 2, 4.5}, 30,
                reachHeight(2, "jumped up the ledge")));
    }
}
