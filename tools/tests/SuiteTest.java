import dev.warmind.hytale.test.Suite;

import java.util.List;

/** The suite runs courses in order, one at a time, with a pause between, and tabulates verdicts. */
public class SuiteTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }

    public static void main(String[] a) {
        Suite s = new Suite(List.of("gap", "step2", "fork"));
        check("first course starts at once", "gap".equals(s.first()));
        check("nothing else starts while the first is running", s.due(100) == null);
        s.ended("gap", "PASS", 3.6, "made it", 10);
        check("next waits for the pause", s.due(10 + Suite.PAUSE - 0.1) == null);
        check("next starts after the pause", "step2".equals(s.due(10 + Suite.PAUSE)));
        check("only once", s.due(20) == null);
        s.ended("step2", "FAIL", 30, "too slow", 50);
        s.ended("step2", "PASS", 1, "duplicate end ignored", 50.1);
        check("third starts", "fork".equals(s.due(60)));
        check("not finished while the last runs", !s.finished());
        s.ended("fork", "INTERRUPTED", 2, "cleared", 70);
        check("finished after the last verdict", s.finished() && s.due(1000) == null);
        List<String> t = s.table();
        check("header counts passes: " + t.get(0), t.get(0).equals("SUITE: 1/3 passed"));
        check("one row per course in order", t.size() == 4 && t.get(1).startsWith("gap") && t.get(2).startsWith("step2")
                && t.get(3).startsWith("fork") && t.get(2).contains("FAIL"));
        check("M1 set covers the regression list and both forks", Suite.M1.containsAll(List.of("gap", "step2", "ladder",
                "downladder", "mantle", "mantle4", "fork", "fork-blocked")));
        check("switchback deferred to detection, not in M1", !Suite.M1.contains("switchback")
                && Suite.DEFERRED.contains("switchback"));
        Suite empty = new Suite(List.of());
        check("empty suite starts nothing", empty.first() == null && !empty.finished());
        System.exit(fails == 0 ? 0 : 1);
    }
}
