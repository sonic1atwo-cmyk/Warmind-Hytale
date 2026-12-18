import dev.warmind.hytale.test.Course;
import dev.warmind.hytale.test.Course.Sample;
import dev.warmind.hytale.test.Courses;
import dev.warmind.hytale.test.Judge;

import java.util.HashSet;
import java.util.Set;

/** Every course is buildable and standable; grading passes only a real, stable, alive landing (Astra's review). */
public class CourseTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    static String k(int x, int y, int z) { return x + "," + y + "," + z; }
    static Sample s(double t, boolean grounded, double x, double y, double z, double hp) { return new Sample(t, true, grounded, x, y, z, hp, 50); }

    /** Feed the same position from t0 to t1 every 0.05 s; return the final verdict. */
    static Course.Verdict hold(Course c, double t0, double t1, boolean grounded, double x, double y, double z, double hp) {
        Judge j = new Judge(c);
        if(c.name().equals("switchback")) {
            j.judge(s(.1,true,1.5,0,4.5,50));
            j.judge(s(.2,true,5.5,4,7.5,50));
            j.judge(s(.3,true,11.5,4,4.5,50));
        }
        if(c.name().startsWith("fork")) j.judge(s(.2,true,7.5,4,7.5,50));
        Course.Verdict v = Course.Verdict.PENDING;
        for (double t = t0; t <= t1 + 1e-9 && v.result() == Course.Result.PENDING; t += 0.05) v = j.judge(s(t, grounded, x, y, z, hp));
        return v;
    }

    /** Land on the gap's far platform, stay {@code stay} s, then run off past x13 and fall. */
    static Course.Verdict followOff(double stay) {
        Judge j = new Judge(Courses.ALL.get("gap"));
        Course.Verdict v = Course.Verdict.PENDING;
        double t = 3;
        for (; t < 3 + stay - 1e-9 && v.result() == Course.Result.PENDING; t += 0.05) v = j.judge(s(t, true, 10.5, 3, 4.5, 40));
        for (double y = 3; y >= 0 && v.result() == Course.Result.PENDING; y -= 0.25, t += 0.05) v = j.judge(s(t, y == 3, 14.6, y, 6.6, 40));
        for (int k = 0; k < 20 && v.result() == Course.Result.PENDING; k++, t += 0.05) v = j.judge(s(t, true, 15.5, 0, 6.6, 40));
        return v;
    }
    static Course.Verdict followOffStep2() {
        Judge j = new Judge(Courses.ALL.get("step2"));
        Course.Verdict v = Course.Verdict.PENDING;
        double t = 3;
        for (; t < 3.7 && v.result() == Course.Result.PENDING; t += 0.05) v = j.judge(s(t, true, 10.5, 2, 4.5, 40));
        for (int k = 0; k < 20 && v.result() == Course.Result.PENDING; k++, t += 0.05) v = j.judge(s(t, true, 14.5, 0, 4.5, 40));
        return v;
    }

    public static void main(String[] a) {
        int[] b = Course.CLEAR;
        for (Course c : Courses.ALL.values()) {
            Set<String> solid = new HashSet<>();
            boolean inside = true;
            for (int[] q : c.solids()) { solid.add(k(q[0], q[1], q[2])); inside &= q[0] >= b[0] && q[0] <= b[3] && q[1] >= b[1] && q[1] <= b[4] && q[2] >= b[2] && q[2] <= b[5]; }
            for (int[] q : c.ladders()) inside &= q[0] >= b[0] && q[0] <= b[3] && q[1] >= b[1] && q[1] <= b[4] && q[2] >= b[2] && q[2] <= b[5];
            check(c.name() + ": everything inside the cleared box", inside);
            for (String who : new String[]{"mob", "player"}) {
                double[] p = who.equals("mob") ? c.mob() : c.player();
                int x = (int) Math.floor(p[0]), y = (int) Math.floor(p[1]), z = (int) Math.floor(p[2]);
                check(c.name() + ": " + who + " starts on solid with 2 free blocks",
                        solid.contains(k(x, y - 1, z)) && !solid.contains(k(x, y, z)) && !solid.contains(k(x, y + 1, z)));
            }
            boolean ladderOk = true;
            for (int[] q : c.ladders())
                ladderOk &= !solid.contains(k(q[0], q[1], q[2])) && (solid.contains(k(q[0] + 1, q[1], q[2])) || solid.contains(k(q[0] - 1, q[1], q[2]))
                        || solid.contains(k(q[0], q[1], q[2] + 1)) || solid.contains(k(q[0], q[1], q[2] - 1)));
            check(c.name() + ": every ladder block is in air against a wall", ladderOk);
            Course.Area l = c.landing();
            boolean landable = false;
            for (int x = l.x0(); x <= l.x1(); x++) for (int z = l.z0(); z <= l.z1(); z++)
                landable |= solid.contains(k(x, l.y() - 1, z)) && !solid.contains(k(x, l.y(), z)) && !solid.contains(k(x, l.y() + 1, z));
            check(c.name() + ": landing area has standable cells", landable);
            check(c.name() + ": mob does not start in its landing area", !l.contains(c.mob()[0], c.mob()[1], c.mob()[2]));
            double[] goal = c.player();
            check(c.name() + ": standing still at the goal for 1 s passes",
                    hold(c, 3, 5, true, goal[0] - 1, goal[1], goal[2], 40).result() == Course.Result.PASS);
            check(c.name() + ": at the goal for under 1 s is still pending",
                    hold(c, 3, 3.9, true, goal[0] - 1, goal[1], goal[2], 40).result() == Course.Result.PENDING);
            check(c.name() + ": at the goal but off the ground never passes",
                    hold(c, 3, 6, false, goal[0] - 1, goal[1], goal[2], 40).result() == Course.Result.PENDING);
            check(c.name() + ": arriving only after the limit fails",
                    hold(c, c.limit() - 0.2, c.limit() + 2, true, goal[0] - 1, goal[1], goal[2], 40).result() == Course.Result.FAIL);
            check(c.name() + ": at the goal with 0 HP fails",
                    hold(c, 3, 5, true, goal[0] - 1, goal[1], goal[2], 0).result() == Course.Result.FAIL);
            check(c.name() + ": mob gone fails",
                    new Judge(c).judge(new Sample(3, false, false, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN)).result() == Course.Result.FAIL);
        }
        // Astra's false-pass samples must not pass
        check("step2 short of the ledge (7.4, 2.04) does not pass", hold(Courses.ALL.get("step2"), 3, 6, true, 7.4, 2.04, 4.5, 40).result() != Course.Result.PASS);
        check("ladder still on the rung (7.5, 4.96) does not pass", hold(Courses.ALL.get("ladder"), 3, 6, false, 7.5, 4.96, 4.5, 40).result() != Course.Result.PASS);
        check("ladder at rung position even if 'grounded' does not pass", hold(Courses.ALL.get("ladder"), 3, 6, true, 7.5, 4.96, 4.5, 40).result() != Course.Result.PASS);
        check("gap mid-air over the far platform (8.1, 3.7) does not pass", hold(Courses.ALL.get("gap"), 3, 6, false, 8.1, 3.7, 4.5, 40).result() != Course.Result.PASS);
        check("pillar on the ground with 0/50 HP fails", hold(Courses.ALL.get("pillar"), 3, 6, true, 5.5, 0, 4.5, 0).result() == Course.Result.FAIL);
        check("hole: standing inside the pit footprint at ground height does not pass", hold(Courses.ALL.get("hole"), 3, 6, true, 6.5, 0, 4.5, 40).result() != Course.Result.PASS);
        check("gap: falling in fails at once", hold(Courses.ALL.get("gap"), 3, 3.1, false, 6.5, 1, 4.5, 40).result() == Course.Result.FAIL);
        check("leaving the landing area resets the 1 s hold", leaveAndReturn());
        // Owner run 2026-12-16 21:05: crossed the gap, then followed the player off the far side (x14.7 y1.9).
        check("gap: crossing then following off the far side passes", followOff(0.7).result() == Course.Result.PASS);
        check("gap: follow-off verdict says so", String.valueOf(followOff(0.7).why()).contains("followed you off"));
        check("gap: brushing the landing for 0.3 s then dropping off does not pass", followOff(0.3).result() != Course.Result.PASS);
        check("gap: falling off the far side is not 'fell into the gap'", followOff(0.3).result() != Course.Result.FAIL);
        check("gap: in the gap columns (7.9, 1.5) still fails", hold(Courses.ALL.get("gap"), 3, 3.1, false, 7.9, 1.5, 4.5, 40).result() == Course.Result.FAIL);
        check("step2: on the ledge 0.7 s then back down at ground height passes only as follow-off",
                followOffStep2().result() == Course.Result.PASS && String.valueOf(followOffStep2().why()).contains("followed you off"));
        check("courses in order: step1, ladder, farladder, hole, downladder, pillar, tallpillar, gap, step2, switchback, mantle, mantle4, fork, fork-blocked",
                String.join(",", Courses.ALL.keySet()).equals("step1,ladder,farladder,hole,downladder,pillar,tallpillar,gap,step2,switchback,mantle,mantle4,fork,fork-blocked"));
        System.exit(fails == 0 ? 0 : 1);
    }

    static boolean leaveAndReturn() {
        Course c = Courses.ALL.get("step2");
        Judge j = new Judge(c);
        boolean ok = j.judge(s(3.0, true, 10.5, 2, 4.5, 40)).result() == Course.Result.PENDING;
        ok &= j.judge(s(3.6, false, 10.5, 2.6, 4.5, 40)).result() == Course.Result.PENDING; // hopped
        ok &= j.judge(s(4.2, true, 10.5, 2, 4.5, 40)).result() == Course.Result.PENDING;   // back: clock restarted
        ok &= j.judge(s(5.0, true, 10.5, 2, 4.5, 40)).result() == Course.Result.PENDING;
        ok &= j.judge(s(5.3, true, 10.5, 2, 4.5, 40)).result() == Course.Result.PASS;
        return ok;
    }
}
