package dev.warmind.hytale.test;

import dev.warmind.hytale.test.Course.Sample;
import dev.warmind.hytale.test.Course.Verdict;

import java.util.Locale;

/**
 * Grades one run of a course, tick by tick (game-free; one Judge per run). In this order:
 * 1. the mob is gone, or its health is known and not above 0: FAIL;
 * 2. the time limit has passed: FAIL (a late arrival never passes);
 * 3. the course's instant-fail rule (e.g. fell into the gap): FAIL;
 * 4. the mob is on the ground inside the landing area: once it has stayed there {@link #HOLD} s, PASS.
 * (Astra's review of f09a510: no pass on a rung, mid-air, short of the ledge, or at 0 HP.)
 */
public final class Judge {
    public static final double HOLD = 1.0;

    private final Course course;
    private double since = Double.NaN;

    private final Switchback.Progress progress;
    private String checkpoint;
    public Judge(Course course) {
        this.course=course;
        progress=Switchback.NAME.equals(course.name()) ? new Switchback.Progress() : null;
    }
    public Switchback.Progress progress(){return progress;}
    public String checkpoint(){return checkpoint;}

    public Verdict judge(Sample s) {
        checkpoint=null;
        if (!s.alive()) return Verdict.fail("the mob died or despawned after " + secs(s.t()));
        if (!Double.isNaN(s.health()) && !(s.health() > 0)) return Verdict.fail("the mob died after " + secs(s.t()));
        if (s.t() >= course.limit()) return Verdict.fail("didn't make it within " + (int) course.limit() + " s" + where(s));
        String fail = course.failFast() == null ? null : course.failFast().apply(s);
        if (fail != null) return Verdict.fail(fail + " after " + secs(s.t()));
        if(progress!=null) {
            checkpoint=progress.sample(s);
            if(!progress.done()) return Verdict.PENDING;
        }
        boolean in = s.grounded() && course.landing().contains(s.x(), s.y(), s.z());
        if (!in) { since = Double.NaN; return Verdict.PENDING; }
        if (Double.isNaN(since)) since = s.t();
        if (s.t() - since < HOLD) return Verdict.PENDING;
        String hp = Double.isNaN(s.health()) || Double.isNaN(s.maxHealth()) ? ""
                : String.format(Locale.ROOT, ", health %.0f/%.0f", s.health(), s.maxHealth());
        return Verdict.pass("made it in " + secs(since) + hp);
    }

    static String secs(double t) { return String.format(Locale.ROOT, "%.1f s", t); }

    static String where(Sample s) {
        return Double.isNaN(s.y()) ? "" : String.format(Locale.ROOT, " (mob at x%.1f y%.1f z%.1f in the course, %s)",
                s.x(), s.y(), s.z(), s.grounded() ? "on the ground" : "off the ground");
    }
}
