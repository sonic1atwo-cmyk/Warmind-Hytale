import dev.warmind.hytale.anim.ClimbPose;

import java.util.*;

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
        // despawn cleanup (Astra's review): repeated spawn/despawn leaves nothing behind
        Map<String, Integer> last = new HashMap<>(); Set<String> posed = new HashSet<>(); Set<String> alive = new HashSet<>();
        for (int round = 0; round < 100; round++) {
            String id = "npc" + round; alive.add(id); last.put(id, round); posed.add(id);
            alive.remove(id); // despawned before its next tick
            ClimbPose.prune(last, posed, alive::contains);
        }
        check("100 spawn/despawn rounds leave no stale entries", last.isEmpty() && posed.isEmpty());
        alive.add("keep"); last.put("keep", 1); posed.add("keep");
        ClimbPose.prune(last, posed, alive::contains);
        check("live NPC kept", last.containsKey("keep") && posed.contains("keep"));
        check("rising off the ground is a jump", ClimbPose.jumping(false, false, false, false, 4));
        check("falling is not a jump", !ClimbPose.jumping(false, false, false, false, -3));
        check("on the ground is not a jump", !ClimbPose.jumping(true, false, false, false, 4));
        check("on a ladder is not a jump", !ClimbPose.jumping(false, true, false, false, 4));
        check("wall at +X: face +X", java.util.Arrays.equals(ClimbPose.wallDirection(true, false, false, false), new int[]{1, 0}));
        check("wall at -Z: face -Z", java.util.Arrays.equals(ClimbPose.wallDirection(false, false, false, true), new int[]{0, -1}));
        check("no wall: no facing", ClimbPose.wallDirection(false, false, false, false) == null);
        System.exit(fails == 0 ? 0 : 1);
    }
}
