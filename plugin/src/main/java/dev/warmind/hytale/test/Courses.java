package dev.warmind.hytale.test;

import dev.warmind.hytale.test.Course.Area;
import dev.warmind.hytale.test.Course.Layout;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The test courses, in the order the owner works through them (movement first). Each checks one ability with one
 * mob, the player standing where the mob has to get to. See {@link Judge} for how a run passes.
 */
public final class Courses {
    private Courses() { }

    public static final Map<String, Course> ALL = new LinkedHashMap<>();

    static void add(Course c) { ALL.put(c.name(), c); }

    static {
        add(new Course("step1", "1-block step (baseline)",
                "The skeleton should simply walk up the 1-block step to you (vanilla can do this).",
                new Layout().floor(-1).box(8, 0, 1, 13, 0, 7).solids, List.of(),
                new double[]{3.5, 0, 4.5}, new double[]{10.5, 1, 4.5}, new Area(8, 13, 1, 7, 1), 30, null));

        Layout l = new Layout().floor(-1).box(8, 0, 0, 10, 4, 8).ladder(7, 0, 4, 4);
        add(new Course("ladder", "Ladder next to it",
                "You're on top of a 5-block wall. The ladder is 3 blocks in front of the skeleton. It should climb up to you.",
                l.solids, l.ladders, new double[]{4.5, 0, 4.5}, new double[]{9.5, 5, 4.5}, new Area(8, 10, 0, 8, 5), 45, null));

        Layout f = new Layout().floor(-1).box(8, 0, 0, 10, 4, 8).ladder(7, 0, 4, 8);
        add(new Course("farladder", "Ladder further away",
                "Same wall, but the only ladder is 8 blocks along it. The skeleton should go to the ladder and climb up.",
                f.solids, f.ladders, new double[]{4.5, 0, 0.5}, new double[]{9.5, 5, 0.5}, new Area(8, 10, 0, 8, 5), 60, null));

        Layout h = new Layout().floor(-1).box(3, -6, 2, 9, -1, 6).hole(4, -5, 3, 8, -1, 5).ladder(4, -5, -1, 4);
        add(new Course("hole", "Out of a hole by its ladder",
                "The skeleton starts at the bottom of a 5-deep pit. One wall has a ladder. It should climb out and come to you.",
                h.solids, h.ladders, new double[]{7.5, -5, 4.5}, new double[]{12.5, 0, 4.5}, new Area(10, 15, -1, 9, 0), 45, null));

        Layout d = new Layout().floor(-1).box(8, 0, 0, 10, 6, 8).ladder(7, 0, 6, 4);
        add(new Course("downladder", "Down a ladder from a 7-block wall",
                "The skeleton starts on top of a 7-block wall (too high to jump down), you're on the ground. It should climb down the ladder.",
                d.solids, d.ladders, new double[]{9.5, 7, 4.5}, new double[]{2.5, 0, 4.5}, new Area(-1, 6, -1, 9, 0), 45, null));

        // 5 high (owner, run 3). Drops are now limited by health risk, not height (see tallpillar).
        Layout p = new Layout().floor(-1).box(4, 0, 4, 4, 4, 4);
        add(new Course("pillar", "Down off a 5-block pillar",
                "The skeleton starts on top of a 5-block pillar, you're on the ground. It should jump down (taking some damage) and come for you.",
                p.solids, p.ladders, new double[]{4.5, 5, 4.5}, new double[]{10.5, 0, 4.5}, new Area(5, 15, -1, 9, 0), 30, null));

        // Risk-based drops (owner, run 3). Run 4: 8 blocks cost nothing (estimate 9, actual 0), so 12 to see real damage.
        // The pass grades a live landing; check drop_start hpBefore/hpAfterEstimate against the health shown.
        Layout tp = new Layout().floor(-1).box(4, 0, 4, 4, 11, 4);
        add(new Course("tallpillar", "Down off a 12-block pillar (should cost health)",
                "The skeleton starts on top of a 12-block pillar with no other way down. It should weigh the fall damage against its health and drop if it's survivable.",
                tp.solids, tp.ladders, new double[]{4.5, 12, 4.5}, new double[]{10.5, 0, 4.5}, new Area(5, 15, -1, 9, 0), 30,
                null));

        Layout g = new Layout().floor(-1).box(0, 0, 2, 5, 2, 6).box(8, 0, 2, 13, 2, 6);
        add(new Course("gap", "Jump a 2-block gap",
                "Two platforms 3 high with a 2-block gap. You're on the far one. The skeleton should jump across, not fall in.",
                g.solids, g.ladders, new double[]{3.5, 3, 4.5}, new double[]{11.5, 3, 4.5}, new Area(8, 13, 2, 6, 3), 30,
                // Only the gap columns (x6..7, plus body radius) count as falling in. Dropping off the far
                // side after crossing is judged by Judge's followed-you-off rule.
                s -> s.t() > 0.5 && s.y() < 2 && s.x() > 5.6 && s.x() < 8.4 ? "fell into the gap" : null));

        Layout t = new Layout().floor(-1).box(8, 0, 1, 13, 1, 7);
        add(new Course("step2", "Jump up a 2-block ledge",
                "You're on a 2-block ledge with no ladder. The skeleton should jump up to you.",
                t.solids, t.ladders, new double[]{3.5, 0, 4.5}, new double[]{10.5, 2, 4.5}, new Area(8, 13, 1, 7, 2), 30, null));
        add(Switchback.course());
        for(int rise:new int[]{3,4}) {
            Layout rim=new Layout().floor(-1).box(8,0,1,13,rise-1,7);
            add(new Course(rise==3?"mantle":"mantle4","Grab a "+rise+"-block ledge",
                "Stay on the platform. Watch for a jump, a catch at the rim, then a pull onto the top.",
                rim.solids,rim.ladders,new double[]{4.5,0,4.5},new double[]{10.5,rise,4.5},
                new Area(8,13,1,7,rise),35,null));
        }
        add(RooftopFork.course(false));
        add(RooftopFork.course(true));
    }
}
