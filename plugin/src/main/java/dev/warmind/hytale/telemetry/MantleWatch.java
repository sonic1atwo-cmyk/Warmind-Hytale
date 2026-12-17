package dev.warmind.hytale.telemetry;

import java.util.Arrays;

/**
 * Game-free measurement of one player's ledge grabs (owner objective 2026-12-16: "analyze how players grab ledges").
 * The client runs mantling (ClientFeature.Mantling) and the server only sees MovementStates.mantling, so we time the
 * flag and compare heights:
 * <ul>
 *   <li>ground: feet height the last time the player was on the ground before the grab;</li>
 *   <li>grab: feet height on the first mantling tick (how high the jump got before the hands caught);</li>
 *   <li>top: feet height when mantling ends and the player stands again (the ledge top);</li>
 *   <li>height = top - ground, the ledge size the player cleared. Reach = grab - ground.</li>
 * </ul>
 * Live finding (owner run 2026-12-16 21:58): the server sees the player already standing at the ledge top on the
 * first mantling tick. The client moves the body first, then plays about 1.0 s of mantle with no travel. So reach
 * reads equal to height, and {@code seconds} is the animation length, not climb time.
 * A grab that ends below its start, or less than half a block up (let go, fell, tiny step) is reported
 * with {@code completed=false} and isn't counted in {@link Stats}.
 */
public final class MantleWatch {
    public record Grab(double height, double reach, double seconds, double travel, int gait, boolean completed) { }

    /** Medians over the last 20 completed grabs (per world), for PursuitMovement to cap NPC mantles at what players do. */
    public static final class Stats {
        private final double[] heights = new double[20], seconds = new double[20];
        private int next, count;
        public synchronized void add(Grab g) {
            if (g == null || !g.completed()) return;
            heights[next] = g.height(); seconds[next] = g.seconds(); next = (next + 1) % 20; count = Math.min(count + 1, 20);
        }
        public synchronized int count() { return count; }
        public synchronized double medianHeight() { return median(heights); }
        public synchronized double medianSeconds() { return median(seconds); }
        private double median(double[] a) {
            if (count == 0) return Double.NaN;
            double[] s = Arrays.copyOf(a, count);
            Arrays.sort(s);
            return (s[(count - 1) / 2] + s[count / 2]) / 2;
        }
    }

    private double groundY = Double.NaN, startX, startY, startZ, time;
    private int gait = -1, lastGait = -1;
    private boolean on;

    /** One tick. Returns a finished grab on the tick mantling ends, else null. gait: -1 none, 0 walk, 1 run, 2 sprint. */
    public Grab tick(boolean mantling, boolean onGround, int gait, double x, double y, double z, double dt) {
        Grab done = null;
        if (mantling) {
            if (!on) { on = true; startX = x; startY = y; startZ = z; time = 0; this.gait = lastGait; }
            else time += dt;
        } else if (on) {
            on = false;
            boolean known = !Double.isNaN(groundY);
            // Not onGround: the client clears the flag a tick before the server sees ground contact (run 2026-12-16
            // 21:58: a clean 3-block grab ended airborne at +0.02). Falling off still fails, ending below the catch.
            boolean ok = known && y > startY - 0.05 && y - groundY > 0.5;
            done = new Grab(known ? y - groundY : Double.NaN, known ? startY - groundY : Double.NaN, time,
                    Math.hypot(x - startX, z - startZ), this.gait, ok);
        }
        if (onGround && !mantling) { groundY = y; lastGait = gait; }
        return done;
    }

    public boolean mantling() { return on; }
}
