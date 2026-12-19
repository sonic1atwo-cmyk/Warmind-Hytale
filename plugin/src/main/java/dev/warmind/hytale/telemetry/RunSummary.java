package dev.warmind.hytale.telemetry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Game-free summary of one gauntlet run (MOBILITY.md M1). It's fed every telemetry event between test_start and
 * test_end and prints what a player and both reviewers need on one screen:
 * <ul>
 *   <li>result and time, which route moves were chosen, and what was rejected and why (route_choice);</li>
 *   <li>replans (the chosen move changing), misses (mantle_end not landed, drop_abort), and fall damage;</li>
 *   <li>longest stall (stuck/blocked episode), and move_resume / landing_resume delays (median and max);</li>
 *   <li>route search cost (route_cost us): peak and p95.</li>
 * </ul>
 * Events Astra adds later are picked up by name. Unknown fields are ignored.
 */
public final class RunSummary {
    private final String course;
    private final Consumer<String> sink;
    private final Map<String, Integer> chosen = new TreeMap<>(), rejected = new TreeMap<>();
    private final List<Double> resume = new ArrayList<>(), cost = new ArrayList<>();
    private int replans, misses, mantles, jumps, drops;
    private double fall, longestStall;
    private String lastChoice;
    private boolean done, started, gripping;
    private int transOk, transTried, airJumps, rimSlides, gripSwings;
    private final Map<String, Integer> transFail = new TreeMap<>();
    private boolean airborne;
    private String touched;

    public RunSummary(String course, Consumer<String> sink) { this.course = course; this.sink = sink; }

    public boolean done() { return done; }

    /** Feed one event. Returns the summary lines on test_end, otherwise null. */
    public List<String> on(String ev, Map<String, Object> kv) {
        if (done) return null;
        // Bind to our own test_start first, so a previous course's test_end during replacement can't close us
        // (Astra, 2026-12-17).
        if (!started) {
            if ("test_start".equals(ev) && course.equals(str(kv.get("course")))) started = true;
            return null;
        }
        switch (ev) {
            case "test_checkpoint" -> { if (course.equals(str(kv.get("course")))) touched = str(kv.get("point")); }
            case "route_choice" -> {
                String c = str(kv.get("chosen"));
                if (c != null) {
                    chosen.merge(c, 1, Integer::sum);
                    if (lastChoice != null && !lastChoice.equals(c)) replans++;
                    lastChoice = c;
                }
                Object alts = kv.get("rejected");
                if (alts instanceof String s && !s.isBlank())
                    for (String r : s.split("\\|")) if (!r.isBlank()) rejected.merge(r.trim(), 1, Integer::sum);
            }
            case "route_cost" -> { double us = num(kv.get("us")); if (!Double.isNaN(us)) cost.add(us); }
            case "move_resume", "landing_resume" -> { double dt = num(kv.get("dt")); if (!Double.isNaN(dt)) resume.add(dt); }
            case "mantle_start" -> { mantles++; gripping = true; }
            case "jump" -> { jumps++; if (airborne) airJumps++; airborne = true; }
            case "jump_end", "drop_end", "step_down_end" -> airborne = false;
            case "transition" -> {
                transTried++;
                if (Boolean.TRUE.equals(kv.get("ok")) || "true".equals(str(kv.get("ok")))) transOk++;
                else transFail.merge(str(kv.get("kind")) + ":" + str(kv.get("reason")), 1, Integer::sum);
            }
            case "rim_slide" -> rimSlides++;
            case "grip_hit_blocked", "mantle_attack" -> { if (gripping) gripSwings++; }
            case "drop_start" -> drops++;
            case "mantle_end" -> { gripping = false; airborne = false; if (!"landed".equals(str(kv.get("reason")))) misses++; }
            case "drop_abort" -> misses++;
            case "fall" -> { double d = num(kv.get("damage")); if (!Double.isNaN(d)) fall += d; }
            case "unstuck", "unblocked" -> { double a = num(kv.get("after")); if (!Double.isNaN(a)) longestStall = Math.max(longestStall, a); }
            case "test_end" -> {
                if (!course.equals(str(kv.get("course")))) return null;
                done = true;
                List<String> out = lines(str(kv.get("result")), num(kv.get("elapsed")), str(kv.get("why")));
                if (sink != null) out.forEach(sink);
                return out;
            }
            default -> { }
        }
        return null;
    }

    List<String> lines(String result, double elapsed, String why) {
        List<String> l = new ArrayList<>();
        l.add(String.format(Locale.ROOT, "GAUNTLET %s: %s in %.1f s%s", course, result, elapsed, why == null ? "" : " (" + why + ")"));
        if (touched != null) l.add("Took: " + ("landing".equals(touched) ? "the jump (landing pad)" : "the ramp (" + touched + ")"));
        l.add("Route: " + (chosen.isEmpty() ? "no route_choice events" : chosen.toString())
                + (rejected.isEmpty() ? "" : "  rejected " + rejected) + "  replans " + replans);
        if (transTried > 0)
            l.add(String.format(Locale.ROOT, "Transitions: %d/%d ok%s", transOk, transTried, transFail.isEmpty() ? "" : "  failed " + transFail));
        if (airJumps + rimSlides + gripSwings > 0)
            l.add(String.format(Locale.ROOT, "HARD GATE FAIL: %d mid-air jumps, %d rim slides, %d swings while gripping", airJumps, rimSlides, gripSwings));
        l.add(String.format(Locale.ROOT, "Moves: %d jumps, %d mantles, %d drops, %d misses, fall damage %.0f",
                jumps, mantles, drops, misses, fall));
        l.add(String.format(Locale.ROOT, "Resume after landing: median %s, max %s. Longest stall %.1f s",
                secs(pct(resume, 50)), secs(pct(resume, 100)), longestStall));
        l.add(cost.isEmpty() ? "Search cost: no route_cost events"
                : String.format(Locale.ROOT, "Search cost: p95 %.0f us, peak %.0f us over %d searches", pct(cost, 95), pct(cost, 100), cost.size()));
        return l;
    }

    /** The fields gauntlet_summary carries, for analyze.py. */
    public Map<String, Object> fields() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("course", course); m.put("touched", touched); m.put("chosen", chosen.toString()); m.put("rejected", rejected.toString());
        m.put("replans", replans); m.put("jumps", jumps); m.put("mantles", mantles); m.put("drops", drops);
        m.put("misses", misses); m.put("fall", fall); m.put("resumeMedian", pct(resume, 50)); m.put("resumeMax", pct(resume, 100));
        m.put("longestStall", longestStall); m.put("transOk", transOk); m.put("transTried", transTried);
        m.put("airJumps", airJumps); m.put("rimSlides", rimSlides); m.put("gripSwings", gripSwings); m.put("costP95", pct(cost, 95)); m.put("costPeak", pct(cost, 100)); m.put("searches", cost.size());
        return m;
    }

    static double pct(List<Double> v, double p) {
        if (v.isEmpty()) return Double.NaN;
        double[] s = v.stream().mapToDouble(Double::doubleValue).toArray();
        Arrays.sort(s);
        int i = (int) Math.ceil(p / 100.0 * s.length) - 1;
        return s[Math.max(0, Math.min(s.length - 1, i))];
    }

    static String secs(double v) { return Double.isNaN(v) ? "n/a" : String.format(Locale.ROOT, "%.2f s", v); }
    static String str(Object o) { return o == null ? null : o.toString(); }
    static double num(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        try { return o == null ? Double.NaN : Double.parseDouble(o.toString()); } catch (NumberFormatException e) { return Double.NaN; }
    }
}
