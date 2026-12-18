import dev.warmind.hytale.anim.GripGuard;

/** A gripping mob can't land melee hits. Everything else is untouched. */
public class GripGuardTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }

    public static void main(String[] a) {
        check("melee from a gripping mob is cancelled", GripGuard.cancel(true, false, true));
        check("melee from a mob on the ground lands", !GripGuard.cancel(true, false, false));
        check("an arrow loosed before the grip still lands", !GripGuard.cancel(true, true, true));
        check("fall or environment damage (no entity source) lands", !GripGuard.cancel(false, false, true));
        check("nothing to cancel without an entity or a grip", !GripGuard.cancel(false, false, false));
        System.exit(fails == 0 ? 0 : 1);
    }
}
