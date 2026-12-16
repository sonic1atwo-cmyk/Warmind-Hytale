import dev.warmind.hytale.telemetry.BlockedBoard;
import dev.warmind.hytale.telemetry.Episodes;

/** Read-only blocked signal fed by Episodes (Astra 22:44: reset on target change). */
public class BlockedBoardTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    static void feed(Episodes ep, BlockedBoard<String> b, double t0, double t1, String tgt, double dist) {
        for (double t = t0; t <= t1 + 1e-9; t += 0.1)
            for (Episodes.Event e : ep.update(t, 0, 84, 0, false, false, tgt, dist)) b.apply("npc", e, tgt, t, 0, 84, 0, -5);
    }
    public static void main(String[] a) {
        Episodes ep = new Episodes(); BlockedBoard<String> b = new BlockedBoard<>();
        feed(ep, b, 0, 3, "player:A", 9);
        check("not blocked before 4 s", b.of("npc").isEmpty());
        feed(ep, b, 3.1, 6, "player:A", 9);
        check("blocked on A after 4 s", b.blockedOn("npc", "player:A"));
        check("signal carries start time ~0 and dy", b.of("npc").map(s -> s.since() < 0.5 && s.dy() == -5).orElse(false));
        check("not reported as blocked on another target", !b.blockedOn("npc", "player:B"));
        feed(ep, b, 6.1, 6.2, "player:B", 9);
        check("target change clears the signal", b.of("npc").isEmpty());
        feed(ep, b, 6.3, 11, "player:B", 9);
        check("re-raised for the new target only after its own 4 s", b.blockedOn("npc", "player:B"));
        feed(ep, b, 11.1, 11.2, null, Double.NaN);
        check("target lost clears it", b.of("npc").isEmpty());
        b.raise("gone", new BlockedBoard.Signal("player:A", 0, 0, 0, 0, 0));
        b.prune(k -> !k.equals("gone"));
        check("removed NPCs are pruned", b.of("gone").isEmpty());

        // stuck with a target also signals (vanilla pressing into the pit wall)
        Episodes st = new Episodes(); BlockedBoard<String> sb = new BlockedBoard<>();
        for (double t = 0; t <= 6; t += 0.1)
            for (Episodes.Event e : st.update(t, 0, 80, 0, true, true, "player:A", 2)) sb.apply("npc", e, "player:A", t, 0, 80, 0, 5);
        check("stuck pushing at a target 2 away (in reach) still signals: " + sb.of("npc"), sb.blockedOn("npc", "player:A") && "stuck".equals(sb.of("npc").get().kind()));
        sb.retarget("npc", "player:B");
        check("stuck signal cleared on target change", sb.of("npc").isEmpty());
        Episodes nt = new Episodes(); BlockedBoard<String> nb = new BlockedBoard<>();
        for (double t = 0; t <= 6; t += 0.1)
            for (Episodes.Event e : nt.update(t, 0, 80, 0, true, true, null, Double.NaN)) nb.apply("npc", e, null, t, 0, 80, 0, 0);
        check("stuck with no target (patrol) does not signal", nb.of("npc").isEmpty());
        System.exit(fails == 0 ? 0 : 1);
    }
}
