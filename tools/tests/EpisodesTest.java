import dev.warmind.hytale.telemetry.Episodes;
import dev.warmind.hytale.telemetry.Episodes.Event;

import java.util.ArrayList;
import java.util.List;

/** Stuck/blocked episodes, including the trial-2 pillar stall and Astra's "interrupted" case. */
public class EpisodesTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }

    /** Feed 10 ticks a second from t0 to t1 with a fixed input; collect events. */
    static List<Event> run(Episodes e, double t0, double t1, double x, boolean raw, boolean deb, String tgt, double dist) {
        List<Event> all = new ArrayList<>();
        for (double t = t0; t <= t1 + 1e-9; t += 0.1) all.addAll(e.update(t, x, 84, 0, raw, deb, tgt, dist));
        return all;
    }
    static String kinds(List<Event> l) {
        StringBuilder b = new StringBuilder();
        for (Event e : l) b.append(e.kind()).append(e.reason() == null ? "" : "(" + e.reason() + ")").append(' ');
        return b.toString().trim();
    }

    public static void main(String[] a) {
        // pillar: target 9 blocks away, no intent, not moving, for 12 s → one blocked, then target lost
        Episodes p = new Episodes();
        List<Event> ev = run(p, 0, 12, 0, false, false, "player:P", 9);
        check("pillar stall gives exactly one blocked: " + kinds(ev), kinds(ev).equals("blocked") && p.blocked());
        check("and no stuck (it isn't asking to move)", !p.stuck());
        ev = run(p, 12.1, 13, 0, false, false, null, Double.NaN);
        check("losing the target closes it as target_lost: " + kinds(ev), kinds(ev).equals("unblocked(target_lost)"));

        // in reach is not blocked (standing and hitting)
        Episodes r = new Episodes();
        check("target within reach never blocked", run(r, 0, 10, 0, false, false, "player:P", 2).isEmpty());

        // pushing into a wall: stuck, then stops asking to move → interrupted
        Episodes w = new Episodes();
        ev = run(w, 0, 6, 0, true, true, null, Double.NaN);
        check("pushing into a wall is stuck: " + kinds(ev), kinds(ev).equals("stuck"));
        ev = run(w, 6.1, 7, 0, false, false, null, Double.NaN);
        check("stopping closes it as interrupted: " + kinds(ev), kinds(ev).equals("unstuck(interrupted)") && !w.stuck());

        // stuck then actually gets away → moved
        Episodes m = new Episodes();
        run(m, 0, 6, 0, true, true, null, Double.NaN);
        ev = run(m, 6.1, 6.2, 2, true, true, null, Double.NaN);
        check("getting away closes it as moved: " + kinds(ev), kinds(ev).equals("unstuck(moved)"));

        // blocked, then intent comes back → unblocked(intent)
        Episodes i = new Episodes();
        run(i, 0, 6, 0, false, false, "player:P", 9);
        ev = run(i, 6.1, 6.2, 0, true, true, "player:P", 9);
        check("intent returning closes blocked as intent: " + kinds(ev), kinds(ev).equals("unblocked(intent)"));

        // switching target restarts the clock: 3 s on A + 3 s on B = no blocked
        Episodes s = new Episodes();
        ev = run(s, 0, 3, 0, false, false, "player:A", 9);
        ev.addAll(run(s, 3.1, 6, 0, false, false, "player:B", 9));
        check("target switch restarts the window", ev.isEmpty());

        // a short pause on a patrol (no target) is neither
        check("patrol pause without target is nothing", run(new Episodes(), 0, 10, 0, false, false, null, Double.NaN).isEmpty());

        // run 3 step2: 3.96 away but 2 below the player (standing at the ledge face) is blocked
        Episodes ledge = new Episodes();
        List<Event> lv = new ArrayList<>();
        for (double t = 0; t <= 6; t += 0.1) lv.addAll(ledge.update(t, 0, 80, 0, false, false, "player:P", 3.96, 2.0));
        check("target 2 above within 4.5 is still blocked: " + kinds(lv), kinds(lv).equals("blocked"));
        Episodes melee = new Episodes();
        List<Event> mv = new ArrayList<>();
        for (double t = 0; t <= 6; t += 0.1) mv.addAll(melee.update(t, 0, 80, 0, false, false, "player:P", 2.0, 1.0));
        check("target 1 above at 2 blocks (normal melee) is not blocked", mv.isEmpty());

        // owner run 2026-12-16 21:05: standing 4 s under a target 2 above. Vertical stalls fire after 1 s.
        Episodes under = new Episodes();
        List<Event> uv = new ArrayList<>();
        for (double t = 0; t <= 1.5; t += 0.1) uv.addAll(under.update(t, 0, 80, 0, false, false, "player:P", 6.2, 2.0));
        check("target 2 above at 6.2: blocked within 1.1 s: " + kinds(uv), kinds(uv).equals("blocked") && uv.get(0).after() <= 1.15);
        Episodes flat = new Episodes();
        List<Event> fv = new ArrayList<>();
        for (double t = 0; t <= 3.5; t += 0.1) fv.addAll(flat.update(t, 0, 80, 0, false, false, "player:P", 6.2, 0.0));
        check("same distance on flat ground still waits the full 4 s", fv.isEmpty());
        Episodes below = new Episodes();
        List<Event> bv = new ArrayList<>();
        for (double t = 0; t <= 1.5; t += 0.1) bv.addAll(below.update(t, 0, 82, 0, false, false, "player:P", 3.0, -2.0));
        check("target 2 below: blocked within 1.1 s", kinds(bv).equals("blocked"));

        // owner run 2026-12-17 20:01: pressing toward a target 6 below (intent on, not moving) must still go blocked
        Episodes edge = new Episodes();
        List<Event> ev2 = new ArrayList<>();
        for (double t = 0; t <= 1.5; t += 0.1) ev2.addAll(edge.update(t, 12, 86, 3.27, true, true, "player:P", 11.2, -6.0));
        check("wants to move but stands at an edge, target 6 below: blocked within 1.1 s: " + kinds(ev2), kinds(ev2).contains("blocked"));
        Episodes walking = new Episodes();
        List<Event> ev3 = new ArrayList<>();
        for (double t = 0; t <= 3; t += 0.1) ev3.addAll(walking.update(t, t * 3, 80, 0, true, true, "player:P", 8, 6.0));
        check("actually walking toward a ramp under a high target is never blocked", !kinds(ev3).contains("blocked"));
        Episodes flatPress = new Episodes();
        List<Event> ev4 = new ArrayList<>();
        for (double t = 0; t <= 3.5; t += 0.1) ev4.addAll(flatPress.update(t, 0, 80, 0, true, true, "player:P", 8, 0.0));
        check("flat ground: wanting to move still keeps it unblocked (unchanged)", !kinds(ev4).contains("blocked"));
        System.exit(fails == 0 ? 0 : 1);
    }
}
