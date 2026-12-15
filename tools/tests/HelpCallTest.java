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
        System.exit(fails == 0 ? 0 : 1);
    }
}
