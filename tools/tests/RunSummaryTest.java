import dev.warmind.hytale.telemetry.RunSummary;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The gauntlet summary counts what the reviewers asked for (MOBILITY.md M1) and stops at its own test_end. */
public class RunSummaryTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    static Map<String, Object> kv(Object... a) { Map<String, Object> m = new HashMap<>(); for (int i = 0; i + 1 < a.length; i += 2) m.put((String) a[i], a[i + 1]); return m; }

    public static void main(String[] a) {
        List<String> printed = new ArrayList<>();
        RunSummary r = new RunSummary("fork", printed::add);
        check("events before our test_start are ignored (old course's test_end)",
                r.on("test_end", kv("course", "fork", "result", "INTERRUPTED")) == null && !r.done());
        r.on("jump", kv());
        r.on("test_start", kv("course", "gap"));
        r.on("jump", kv());
        r.on("test_start", kv("course", "fork"));
        r.on("test_checkpoint", kv("course", "fork", "point", "landing"));
        r.on("route_choice", kv("chosen", "JUMP", "rejected", "RAMP:slower|MANTLE:no_runup"));
        r.on("route_cost", kv("us", 120));
        r.on("jump", kv());
        r.on("landing_resume", kv("dt", 0.05));
        r.on("route_choice", kv("chosen", "MANTLE", "rejected", ""));
        r.on("route_cost", kv("us", 300));
        r.on("mantle_start", kv());
        r.on("mantle_end", kv("reason", "landed"));
        r.on("landing_resume", kv("dt", 0.25));
        r.on("route_choice", kv("chosen", "MANTLE"));
        r.on("route_cost", kv("us", 80));
        r.on("drop_start", kv()); r.on("drop_abort", kv());
        r.on("fall", kv("damage", 7));
        r.on("unblocked", kv("after", 1.6)); r.on("unstuck", kv("after", 0.4));
        check("another course's test_end is ignored", r.on("test_end", kv("course", "gap", "result", "PASS")) == null && !r.done());
        List<String> out = r.on("test_end", kv("course", "fork", "result", "PASS", "elapsed", 6.2, "why", "made it"));
        check("own test_end returns the summary and prints it", out != null && out.equals(printed) && r.done());
        String all = String.join("\n", out);
        check("headline has result and time: " + out.get(0), out.get(0).contains("PASS in 6.2 s"));
        check("chosen moves counted", all.contains("JUMP=1") && all.contains("MANTLE=2"));
        check("rejections with reasons counted", all.contains("RAMP:slower=1") && all.contains("MANTLE:no_runup=1"));
        check("one replan (JUMP -> MANTLE), none for repeats", all.contains("replans 1"));
        check("moves and misses", all.contains("1 jumps, 1 mantles, 1 drops, 1 misses, fall damage 7"));
        check("resume median 0.05 and max 0.25", all.contains("median 0.05 s, max 0.25 s"));
        check("longest stall 1.6", all.contains("Longest stall 1.6 s"));
        check("search cost p95 and peak", all.contains("p95 300 us, peak 300 us over 3 searches"));
        Map<String, Object> f = r.fields();
        check("route actually taken is reported", all.contains("Took: the jump"));
        check("fields for analyze.py", f.get("replans").equals(1) && f.get("misses").equals(1) && f.get("searches").equals(3));
        check("events after test_end are ignored", r.on("jump", kv()) == null && r.fields().get("jumps").equals(1));
        // M2 hard gates and transitions
        RunSummary c = new RunSummary("chain", null);
        c.on("test_start", kv("course", "chain"));
        c.on("jump", kv()); c.on("jump_end", kv()); c.on("jump", kv()); c.on("jump_end", kv());
        c.on("transition", kv("kind", "JUMP_JUMP", "ok", true));
        c.on("transition", kv("kind", "LADDER_JUMP", "ok", false, "reason", "low_ceiling"));
        List<String> cl = c.on("test_end", kv("course", "chain", "result", "PASS", "elapsed", 9.0));
        String ca = String.join("\n", cl);
        check("transitions counted with failure reasons", ca.contains("Transitions: 1/2 ok") && ca.contains("LADDER_JUMP:low_ceiling=1"));
        check("clean run has no hard-gate line", !ca.contains("HARD GATE"));
        RunSummary bad = new RunSummary("chain", null);
        bad.on("test_start", kv("course", "chain"));
        bad.on("jump", kv()); bad.on("jump", kv());
        bad.on("mantle_start", kv()); bad.on("rim_slide", kv()); bad.on("mantle_attack", kv()); bad.on("mantle_end", kv("reason", "landed"));
        bad.on("mantle_attack", kv());
        String ba = String.join("\n", bad.on("test_end", kv("course", "chain", "result", "PASS", "elapsed", 9.0)));
        check("mid-air jump, rim slide and grip swing all flagged: " + ba, ba.contains("HARD GATE FAIL: 1 mid-air jumps, 1 rim slides, 1 swings while gripping"));
        RunSummary empty = new RunSummary("fork", null);
        empty.on("test_start", kv("course", "fork"));
        List<String> e = empty.on("test_end", kv("course", "fork", "result", "FAIL", "elapsed", 35));
        check("an empty run still summarises without errors", e != null && String.join(" ", e).contains("no route_choice events")
                && String.join(" ", e).contains("median n/a"));
        System.exit(fails == 0 ? 0 : 1);
    }
}
