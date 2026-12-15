import dev.warmind.hytale.anim.ClimbPose;

public class ClimbPoseTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    public static void main(String[] a) {
        check("going up a ladder", ClimbPose.climbing(true, true, false, false, 2.0));
        check("hanging on a ladder, off the ground", ClimbPose.climbing(true, false, false, false, 0));
        check("coming down a ladder while touching ground edge", ClimbPose.climbing(true, true, true, false, -1.5));
        check("standing at the foot of a ladder is not climbing", !ClimbPose.climbing(true, true, true, false, 0));
        check("jumping with no ladder is not climbing", !ClimbPose.climbing(false, false, false, false, 3));
        check("ladder in water is not climbing", !ClimbPose.climbing(true, true, false, true, 1));
        check("head in ladder only, going up", ClimbPose.climbing(false, true, false, false, 1));
        System.exit(fails == 0 ? 0 : 1);
    }
}
