import dev.warmind.hytale.test.Course;
import dev.warmind.hytale.test.Courses;
import dev.warmind.hytale.test.LadderFacing;

import java.util.HashSet;
import java.util.Set;

/** Course ladders get a yaw per wall side; ladder/farladder and hole face opposite ways (Astra, run 2). */
public class LadderFacingTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    static int yawOf(Course c) {
        Set<String> s = new HashSet<>();
        for (int[] q : c.solids()) s.add(q[0] + "," + q[1] + "," + q[2]);
        int[] l = c.ladders().get(0);
        return LadderFacing.yaw(s.contains((l[0] + 1) + "," + l[1] + "," + l[2]), s.contains((l[0] - 1) + "," + l[1] + "," + l[2]),
                s.contains(l[0] + "," + l[1] + "," + (l[2] + 1)), s.contains(l[0] + "," + l[1] + "," + (l[2] - 1)));
    }
    public static void main(String[] a) {
        check("four wall sides give four different yaws", Set.of(LadderFacing.yaw(true,false,false,false), LadderFacing.yaw(false,true,false,false),
                LadderFacing.yaw(false,false,true,false), LadderFacing.yaw(false,false,false,true)).size() == 4);
        int ladder = yawOf(Courses.ALL.get("ladder")), far = yawOf(Courses.ALL.get("farladder")),
            hole = yawOf(Courses.ALL.get("hole")), down = yawOf(Courses.ALL.get("downladder"));
        check("ladder and farladder face the same way (wall at +X): " + ladder + "/" + far, ladder == far && ladder == 270);
        check("hole ladder faces the opposite way (wall at -X): " + hole, (hole - ladder + 360) % 360 == 180);
        check("downladder same wall side as ladder: " + down, down == ladder);
        System.exit(fails == 0 ? 0 : 1);
    }
}
