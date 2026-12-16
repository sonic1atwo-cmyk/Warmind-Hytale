import dev.warmind.hytale.test.Course;
import dev.warmind.hytale.test.Course.Sample;
import dev.warmind.hytale.test.Courses;
import dev.warmind.hytale.test.Grading;

import java.util.HashSet;
import java.util.Set;

/** Every test course is buildable and standable, and its grading does what its title says. */
public class CourseTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    static String k(int x, int y, int z) { return x + "," + y + "," + z; }
    static Sample at(double t, double x, double y, double z) { return new Sample(t, true, x, y, z, 80, 100); }

    public static void main(String[] a) {
        int[] b = Course.CLEAR;
        for (Course c : Courses.ALL.values()) {
            Set<String> solid = new HashSet<>(), ladder = new HashSet<>();
            boolean inside = true;
            for (int[] s : c.solids()) { solid.add(k(s[0], s[1], s[2])); inside &= s[0] >= b[0] && s[0] <= b[3] && s[1] >= b[1] && s[1] <= b[4] && s[2] >= b[2] && s[2] <= b[5]; }
            for (int[] s : c.ladders()) { ladder.add(k(s[0], s[1], s[2])); inside &= s[0] >= b[0] && s[0] <= b[3] && s[1] >= b[1] && s[1] <= b[4] && s[2] >= b[2] && s[2] <= b[5]; }
            check(c.name() + ": everything inside the cleared box", inside);
            for (String who : new String[]{"mob", "player"}) {
                double[] p = who.equals("mob") ? c.mob() : c.player();
                int x = (int) Math.floor(p[0]), y = (int) Math.floor(p[1]), z = (int) Math.floor(p[2]);
                boolean stands = solid.contains(k(x, y - 1, z)) && !solid.contains(k(x, y, z)) && !solid.contains(k(x, y + 1, z));
                check(c.name() + ": " + who + " starts standing on solid with 2 free blocks", stands);
            }
            boolean ladderOk = true;
            for (int[] s : c.ladders()) {
                boolean wall = solid.contains(k(s[0] + 1, s[1], s[2])) || solid.contains(k(s[0] - 1, s[1], s[2]))
                        || solid.contains(k(s[0], s[1], s[2] + 1)) || solid.contains(k(s[0], s[1], s[2] - 1));
                ladderOk &= wall && !solid.contains(k(s[0], s[1], s[2]));
            }
            check(c.name() + ": every ladder block is in air against a wall", ladderOk);
            Course.Verdict start = Grading.judge(c, at(0.1, c.mob()[0], c.mob()[1], c.mob()[2]));
            check(c.name() + ": standing at the start is still pending", start.result() == Course.Result.PENDING);
            Course.Verdict goal = Grading.judge(c, at(5, c.player()[0] - 1, c.player()[1], c.player()[2]));
            check(c.name() + ": reaching the player's spot passes: " + goal.why(), goal.result() == Course.Result.PASS);
            Course.Verdict late = Grading.judge(c, at(c.limit() + 1, c.mob()[0], c.mob()[1], c.mob()[2]));
            check(c.name() + ": still at the start after the limit fails", late.result() == Course.Result.FAIL);
            check(c.name() + ": mob gone fails", Grading.judge(c, new Sample(3, false, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN)).result() == Course.Result.FAIL);
        }
        Course gap = Courses.ALL.get("gap");
        check("gap: falling in fails at once", Grading.judge(gap, at(4, 6.5, 0, 4.5)).result() == Course.Result.FAIL);
        Course pillar = Courses.ALL.get("pillar");
        check("pillar: health shown on pass", Grading.judge(pillar, at(3, 5.5, 0, 4.5)).why().contains("80/100"));
        check("courses run movement first: step1, ladder, farladder, hole, pillar, gap, step2",
                String.join(",", Courses.ALL.keySet()).equals("step1,ladder,farladder,hole,pillar,gap,step2"));
        System.exit(fails == 0 ? 0 : 1);
    }
}
