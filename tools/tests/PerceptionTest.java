import dev.warmind.hytale.perceive.Perception;
import dev.warmind.hytale.perceive.Perception.Mind;

/** Hearing ranges by stance and target memory. */
public class PerceptionTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    public static void main(String[] a) {
        check("sprinting heard at 15", Perception.hears("sprint", 15, 0));
        check("sprinting not heard at 17", !Perception.hears("sprint", 17, 0));
        check("running heard at 10", Perception.hears("run", 10, 0));
        check("running not heard at 12", !Perception.hears("run", 12, 0));
        check("walking adds nothing (vanilla's 8 still applies)", !Perception.hears("walk", 3, 0));
        check("crouching adds nothing", !Perception.hears("crouch", 1, 0));
        check("sprint through a floor (dy 6) halves: heard at 7", Perception.hears("sprint", 7, 6));
        check("sprint through a floor (dy 6) halves: not at 9", !Perception.hears("sprint", 9, 6));
        check("unknown stance heard by nobody", !Perception.hears(null, 1, 0));

        Mind<String> m = new Mind<>();
        m.observe(0, "Combat.Chase", "P");
        check("no recall while still fighting", m.recall(5, 10) == null);
        m.observe(10, "Search", null);
        check("no recall while searching", m.recall(10, 10) == null);
        m.observe(20, "Idle.Default", null);
        check("idle 20 s after last seeing P, P 10 away: recall P", "P".equals(m.recall(20, 10)));
        check("may nudge P", m.mayNudge("P", 20));
        m.nudged("P", 20, true);
        check("recall used once per lost fight", m.recall(21, 10) == null);
        check("cooldown: no second nudge for P within 20 s", !m.mayNudge("P", 30));
        check("cooldown expires", m.mayNudge("P", 40.5));

        Mind<String> far = new Mind<>();
        far.observe(0, "Combat", "P"); far.observe(15, "Idle", null);
        check("foe 30 away: no recall", far.recall(15, 30) == null);
        check("foe comes back within 24 before 30 s: recall", "P".equals(far.recall(25, 20)));
        Mind<String> late = new Mind<>();
        late.observe(0, "Combat", "P"); late.observe(40, "Idle", null);
        check("more than 30 s since last seen: forgotten", late.recall(40, 5) == null && late.recall(41, 5) == null);
        Mind<String> again = new Mind<>();
        again.observe(0, "Combat", "P"); again.observe(15, "Idle", null); again.nudged("P", 15, true);
        again.observe(16, "Combat", "P"); again.observe(30, "Idle", null);
        check("a new fight can be remembered again", "P".equals(again.recall(30, 5)));

        // Astra's review: only real combat arms memory
        Mind<String> idleMark = new Mind<>();
        idleMark.observe(0, "Idle.Default", "P");
        check("Idle with a lingering mark: nothing to recall", idleMark.recall(0, 5) == null && idleMark.recall(20, 5) == null);
        Mind<String> inv = new Mind<>();
        inv.observe(0, "Combat.Chase", "P"); inv.observe(14, "Idle", null);
        check("lost fight: recall", "P".equals(inv.recall(14, 5)));
        inv.nudged("P", 14, true);
        inv.observe(15, "Investigate", "P"); inv.observe(25, "Idle", "P");
        check("our own Investigate (and Idle with the mark after it) does not rearm", inv.recall(25, 5) == null && inv.recall(40, 5) == null);
        inv.observe(41, "Combat.Default", "P"); inv.observe(55, "Idle", null);
        check("the next real fight rearms", "P".equals(inv.recall(55, 5)));
        System.exit(fails == 0 ? 0 : 1);
    }
}
