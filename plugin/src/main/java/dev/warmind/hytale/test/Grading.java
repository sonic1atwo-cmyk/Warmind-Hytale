package dev.warmind.hytale.test;

/** Common grading around each course's own rule: time limit and "mob gone". Game-free. */
public final class Grading {
    private Grading() { }

    public static Course.Verdict judge(Course c, Course.Sample s) {
        Course.Verdict v = c.grade().apply(s);
        if (v.result() != Course.Result.PENDING) return v;
        if (s.t() >= c.limit()) {
            String where = Double.isNaN(s.y()) ? "" : String.format(java.util.Locale.ROOT,
                    " (mob at x%.1f y%.1f z%.1f in the course)", s.x(), s.y(), s.z());
            return Course.Verdict.fail("didn't make it within " + (int) c.limit() + " s" + where);
        }
        return v;
    }
}
