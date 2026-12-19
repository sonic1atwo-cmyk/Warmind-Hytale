package dev.warmind.hytale.test;

import dev.warmind.hytale.test.Course.Sample;
import dev.warmind.hytale.test.Course.Verdict;

import java.util.Locale;

/**
 * Grades one run of a course, tick by tick (game-free; one Judge per run). In this order:
 * 1. the mob is gone, or its health is known and not above 0: FAIL;
 * 2. the time limit has passed: FAIL (a late arrival never passes);
 * 3. the course's instant-fail rule (e.g. fell into the gap): FAIL;
 * 4. the mob is on the ground inside the landing area: once it has stayed there {@link #HOLD} s, PASS;
 * 5. it stood in the landing area for {@link #REACHED} s, then went below the landing height
 *    (it followed the player off the far side): PASS, saying so. Owner run 2026-12-16 21:05: the gap was
 *    crossed, then graded "fell into the gap" after the mob chased the player off the far platform.
 * (Astra's review of f09a510: no pass on a rung, mid-air, short of the ledge, or at 0 HP.)
 */
public final class Judge {
    public static final double HOLD = 1.0;
    public static final double REACHED = 0.5;

    private final Course course;
    private double since = Double.NaN, firstIn = Double.NaN, best = 0;

    private final Switchback.Progress progress;
    private String checkpoint;
    private String forkRoute;
    public String forkRoute() { return forkRoute; }
    public Judge(Course course) {
        this.course=course;
        progress=Switchback.NAME.equals(course.name()) ? new Switchback.Progress() : null;
    }
    public Switchback.Progress progress(){return progress;}
    public String checkpoint(){return checkpoint;}

    private double roofSince=Double.NaN;

    public Verdict judge(Sample s) {
        return judge(s,Double.NaN,Double.NaN,Double.NaN);
    }

    /** Only the multi-pursuer fork supplies live player coordinates, relative to the course. */
    public Verdict judge(Sample s,double px,double py,double pz) {
        checkpoint=null;
        if (!s.alive()) return Verdict.fail("the mob died or despawned after " + secs(s.t()));
        if (!Double.isNaN(s.health()) && !(s.health() > 0)) return Verdict.fail("the mob died after " + secs(s.t()));
        if (s.t() >= course.limit()) return Verdict.fail("didn't make it within " + (int) course.limit() + " s" + where(s));
        // Once the fork checkpoint is earned, use the normal roof and follow-off rules.
        String fail = forkRoute != null || course.failFast() == null ? null : course.failFast().apply(s);
        if (fail != null) return Verdict.fail(fail + " after " + secs(s.t()));
        if(progress!=null) {
            checkpoint=progress.sample(s);
            if(!progress.done()) return Verdict.PENDING;
        }
        if(RooftopFork.matches(course.name())) {
            String point=RooftopFork.contact(s,"fork-blocked".equals(course.name()));
            if(point!=null && forkRoute==null) checkpoint=forkRoute=point;
            if(forkRoute==null) return Verdict.PENDING;
            // The pack may chase a player past the stationary finish. Require a real
            // foothold on the shared roof and proximity to the player on that roof.
            if(!s.grounded() || !onRoof(s.x(),s.y(),s.z())) roofSince=Double.NaN;
            else if(onRoof(px,py,pz)) {
                if(Double.isNaN(roofSince)) roofSince=s.t();
                if(s.t()-roofSince>=REACHED && Math.hypot(s.x()-px,s.z()-pz)<=2.25)
                    return Verdict.pass("caught the player on the roof in "+secs(s.t())+hp(s));
            } else roofSince=Double.NaN;
        }
        boolean in = s.grounded() && course.landing().contains(s.x(), s.y(), s.z());
        // Switchback fighters can enter melee and stop just before the finish rectangle.
        // All three checkpoints and the normal hold duration still apply.
        if(progress!=null && s.grounded() && Math.abs(s.y()-course.landing().y())<=.2)
            in |= Math.hypot(s.x()-course.player()[0],s.z()-course.player()[2])<=2.05;
        if (!in) {
            if (!Double.isNaN(since)) best = Math.max(best, s.t() - since);
            since = Double.NaN;
            if (best >= REACHED && !Double.isNaN(s.y()) && s.y() < course.landing().y() - 0.5)
                return Verdict.pass("made it in " + secs(firstIn) + hp(s) + ", then followed you off the landing");
            return Verdict.PENDING;
        }
        if (Double.isNaN(since)) since = s.t();
        if (Double.isNaN(firstIn)) firstIn = s.t();
        if (s.t() - since < HOLD) return Verdict.PENDING;
        return Verdict.pass("made it in " + secs(since) + hp(s));
    }

    private static boolean onRoof(double x,double y,double z) {
        return x>=12 && x<16 && z>=0 && z<9 && Math.abs(y-6)<=.2;
    }

    static String hp(Sample s) {
        return Double.isNaN(s.health()) || Double.isNaN(s.maxHealth()) ? ""
                : String.format(Locale.ROOT, ", health %.0f/%.0f", s.health(), s.maxHealth());
    }

    static String secs(double t) { return String.format(Locale.ROOT, "%.1f s", t); }

    static String where(Sample s) {
        return Double.isNaN(s.y()) ? "" : String.format(Locale.ROOT, " (mob at x%.1f y%.1f z%.1f in the course, %s)",
                s.x(), s.y(), s.z(), s.grounded() ? "on the ground" : "off the ground");
    }
}
