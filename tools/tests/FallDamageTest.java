import dev.warmind.hytale.anim.FallDamage;

/** NPC fall damage, the vanilla formula on the measured drop. */
public class FallDamageTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    public static void main(String[] a) {
        double g = 32, roll = 15, hp = 70;
        double v4 = FallDamage.speed(3, g), v12 = FallDamage.speed(12, g);
        check("3 blocks lands at " + v4 + " (<= roll 15): no damage", FallDamage.damage(v4, roll, hp) == 0);
        double d12 = FallDamage.damage(v12, roll, hp);
        System.out.println("     12 blocks: speed " + v12 + ", damage " + d12 + " of " + hp);
        check("12 blocks hurts but isn't lethal at 70 HP", d12 > 0 && d12 < hp);
        check("higher hurts more", FallDamage.damage(FallDamage.speed(16, g), roll, hp) > d12);
        check("unknown roll speed: NaN, not a guess", Double.isNaN(FallDamage.damage(v12, Double.NaN, hp)));
        check("no drop, no speed", FallDamage.speed(0, g) == 0);
        // Applied damage (exact drop) never exceeds the planner's estimate (Actor.fallDamage uses drop + 0.5).
        for (double h = 2; h <= 30; h += 0.5)
            if (FallDamage.damage(FallDamage.speed(h, g), roll, hp) > FallDamage.damage(FallDamage.speed(h + 0.5, g), roll, hp)) { check("applied <= planned at " + h, false); break; }
        check("applied damage never above the planner's estimate (2..30 blocks)", true);
        System.exit(fails == 0 ? 0 : 1);
    }
}
