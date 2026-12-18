import dev.warmind.hytale.anim.Humanoid;
import dev.warmind.hytale.telemetry.MantleWatch;

import java.util.Set;

/** Ledge grab: who counts as a humanoid, which pose flag to show, and how a player's grab is measured. */
public class MantleTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }

    /** Player on the ground at y0, jumps, catches at y=reach, mantles for secs, stands at y=top. 30 Hz. */
    static MantleWatch.Grab grab(double reach, double secs, double top, boolean endGrounded) {
        MantleWatch w = new MantleWatch();
        double dt = 1 / 30.0;
        for (int i = 0; i < 10; i++) w.tick(false, true, 1, 0, 0, 0, dt);
        for (int i = 1; i <= 6; i++) w.tick(false, false, 1, 0.1 * i, reach * i / 6.0 - 0.01, 0, dt);
        MantleWatch.Grab g = null;
        int n = (int) Math.round(secs / dt);
        for (int i = 0; i <= n; i++) g = w.tick(true, false, -1, 0.6 + 0.4 * i / n, reach + (top - reach) * i / n, 0, dt);
        if (g == null) g = w.tick(false, endGrounded, 0, 1.0, endGrounded ? top : top - 0.5, 0, dt);
        return g;
    }

    /** Live shape: body already at the top on the first mantling tick, 1.0 s of flag, end y as given. */
    static MantleWatch.Grab grabAt(double top, double endY, boolean endGrounded) {
        MantleWatch w = new MantleWatch();
        double dt = 1 / 30.0;
        for (int i = 0; i < 10; i++) w.tick(false, true, 2, 0, 0, 0, dt);
        w.tick(false, false, 2, 0.2, 1.2, 0, dt);
        for (int i = 0; i < 30; i++) w.tick(true, false, -1, 0.5, top, 0, dt);
        return w.tick(false, endGrounded, 0, 0.5, endY, 0, dt);
    }

    public static void main(String[] a) {
        Set<String> skeleton = Set.of("Idle", "Walk", "Run", "Jump", "Fall", "Climb");
        Set<String> player = Set.of("Idle", "Run", "Jump", "Climb", "MantleUp", "MantleHang");
        check("skeleton-sized humanoid with a climb set qualifies", Humanoid.of(skeleton, 1.9, 0.6, 0.6));
        check("player rig qualifies", Humanoid.of(player, 1.8, 0.6, 0.6));
        check("wolf (low, long) does not", !Humanoid.of(Set.of("Idle", "Run", "Climb"), 0.9, 0.6, 1.3));
        check("golem (3 high) does not", !Humanoid.of(skeleton, 3.0, 1.4, 1.4));
        check("person-sized but no climb animation does not", !Humanoid.of(Set.of("Idle", "Walk", "Run"), 1.8, 0.6, 0.6));
        check("missing animation map does not", !Humanoid.of(null, 1.8, 0.6, 0.6));
        check("climb key match ignores case", Humanoid.of(Set.of("CLIMBING_UP"), 1.8, 0.6, 0.6));
        check("even a rig with Mantle* sets shows climbing (client does not animate NPC mantling, run 2026-12-17)", Humanoid.mantleFlag(player).equals("climbing"));
        check("skeleton rig falls back to climbing", Humanoid.mantleFlag(skeleton).equals("climbing"));

        check("player-style rig plays MantleUp on the selected slot", "MantleUp".equals(Humanoid.mantleAnimation(Set.of("Idle", "MantleIdle", "MantleUp", "ClimbUp"))));
        check("rig without a mantle set plays nothing extra", Humanoid.mantleAnimation(skeleton) == null);
        check("odd-cased MantleUp variant is still found", "mantleup_fast".equals(Humanoid.mantleAnimation(Set.of("mantleup_fast", "Climb"))));
        check("no animation map, no animation", Humanoid.mantleAnimation(null) == null);
        MantleWatch.Grab g = grab(1.6, 0.5, 3.0, true);
        check("3-block ledge: height 3.0 (" + g.height() + ")", Math.abs(g.height() - 3.0) < 0.02);
        check("caught at reach 1.6 (" + g.reach() + ")", Math.abs(g.reach() - 1.6) < 0.05);
        check("mantle time ~0.5 s (" + g.seconds() + ")", Math.abs(g.seconds() - 0.5) < 0.05);
        check("completed and gait from takeoff (run)", g.completed() && g.gait() == 1);
        check("let go mid-grab (lands below start, airborne) is not completed", !grab(1.6, 0.3, 2.0, false).completed());
        check("flag clears a tick before ground contact at the top: still completed", grabAt(3.0, 3.02, false).completed());
        MantleWatch.Grab slip = grab(1.6, 0.3, 1.2, true);
        check("ending below the catch point is not completed", !slip.completed());

        check("clear only the pull we started", Humanoid.ownsPull("MantleUp","MantleUp"));
        check("preserve a new NPC status", !Humanoid.ownsPull("MantleUp","Hurt"));
        check("no cleanup without ownership", !Humanoid.ownsPull(null,null));
        check("cleared slot is no longer ours", !Humanoid.ownsPull("MantleUp",null));
        MantleWatch.Stats s = new MantleWatch.Stats();
        check("no grabs yet: median unknown", Double.isNaN(s.medianHeight()) && s.count() == 0);
        s.add(grab(1.6, 0.5, 3.0, true)); s.add(grab(1.8, 0.6, 4.0, true)); s.add(grab(1.5, 0.4, 2.0, true));
        s.add(slip);
        check("stats skip failed grabs", s.count() == 3);
        check("median height 3.0 (" + s.medianHeight() + ")", Math.abs(s.medianHeight() - 3.0) < 0.05);
        check("median time 0.5 s (" + s.medianSeconds() + ")", Math.abs(s.medianSeconds() - 0.5) < 0.05);
        for (int i = 0; i < 30; i++) s.add(grab(1.6, 0.5, 2.0, true));
        check("stats keep only the last 20", s.count() == 20 && Math.abs(s.medianHeight() - 2.0) < 0.05);
        System.exit(fails == 0 ? 0 : 1);
    }
}
