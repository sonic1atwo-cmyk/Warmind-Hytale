import dev.warmind.hytale.group.HelpCall;
import dev.warmind.hytale.group.HelpCall.Candidate;

import java.util.ArrayList;
import java.util.List;

/** Who hears a call for help. */
public class HelpCallTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    static Candidate<String> c(String id, String state, double d, boolean friend, boolean hostile) {
        return new Candidate<>(id, state, d, friend, hostile);
    }

    public static void main(String[] a) {
        check("Idle -> Combat.Chase is entering combat", HelpCall.enteredCombat("Idle", "Combat.Chase"));
        check("Alerted -> Combat is entering combat", HelpCall.enteredCombat("Alerted", "Combat"));
        check("Combat.Chase -> Combat.Default is not a new call", !HelpCall.enteredCombat("Combat.Chase", "Combat.Default"));
        check("Combatant-like names don't count", !HelpCall.enteredCombat("Idle", "CombatantX"));

        List<Candidate<String>> near = List.of(
                c("me", "Idle", 0, true, true),
                c("idleAlly", "Idle", 10, true, true),
                c("idleAllySub", "Idle.Patrol", 5, true, true),
                c("busyAlly", "Combat.Default", 4, true, true),
                c("farAlly", "Idle", 30, true, true),
                c("goblin", "Idle", 6, false, true),
                c("tamePet", "Idle", 3, true, false),
                c("sleeper", "Sleep", 2, true, true));
        List<String> r = HelpCall.receivers("me", near);
        check("only idle, in range, friendly, hostile-to-player, not self, nearest first: " + r,
                r.equals(List.of("idleAllySub", "idleAlly")));

        List<Candidate<String>> crowd = new ArrayList<>();
        for (int i = 0; i < 10; i++) crowd.add(c("s" + i, "Idle", 20 - i, true, true));
        List<String> capped = HelpCall.receivers("me", crowd);
        check("capped at " + HelpCall.MAX_RECEIVERS + " nearest: " + capped,
                capped.size() == HelpCall.MAX_RECEIVERS && capped.get(0).equals("s9") && !capped.contains("s0"));
        check("NaN distance never receives", HelpCall.receivers("me", List.of(c("x", "Idle", Double.NaN, true, true))).isEmpty());

        // per-player memory (Astra's review of d75ef35)
        HelpCall.Memory<String> m = new HelpCall.Memory<>();
        check("first call for A allowed", m.allow("A", 0)); m.called("A", 0);
        check("anything within 10 s blocked by the global guard", !m.allow("B", 5));
        check("B at 11 s allowed", m.allow("B", 11)); m.called("B", 11);
        check("A again at 22 s (A->B->A) not allowed: same fight", !m.allow("A", 22));
        check("same-player re-acquire at 30 s not allowed", !m.allow("A", 30));
        check("A allowed again at 60 s", m.allow("A", 60));
        check("B still remembered at 60 s (called at 11)", !m.allow("B", 60));
        check("expired entries are dropped: at 71.5 s nothing remembered", m.allow("B", 71.5) && m.remembered() == 0);
        System.exit(fails == 0 ? 0 : 1);
    }
}
