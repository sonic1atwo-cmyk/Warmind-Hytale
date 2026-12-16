package dev.warmind.hytale.group;

import dev.warmind.hytale.nav.VerticalRoute.Cell;

import java.util.*;
import java.util.function.Predicate;

/**
 * Fight roles: where each party member should stand around the target. Game-free.
 *
 * MELEE presses in: a ring at distance 1, falling back to distance 2 only when no cell at 1 is free. RANGED holds: a ring at
 * {@link #HOLD_MIN}..{@link #HOLD_MAX}. Ranked order (leader first) picks greedily: the leader takes the ring cell
 * nearest to itself; each next member takes the free cell farthest, by bearing around the target, from the cells
 * already taken (the second goes round the other side: a flank), tie-broken by its own walking distance. Cells must
 * be floor and not occupied by anyone else; one cell per member. A member with no usable cell gets no goal
 * (SquadOrders then releases it to native steering).
 *
 * Goals are stable per leg (Astra's SquadMovement needs a fixed goal for a leg): every member keeps its cell while
 * the target stays within {@link #LEG_SLACK} blocks (Chebyshev) of where the leg started and every cell is still
 * valid for the target's <i>current</i> cell: not on the target, still standable, not taken by someone else, and
 * still inside the member's band (melee 1..2, ranged HOLD_MIN-1..HOLD_MAX+1). Otherwise the whole party re-plans.
 * (Astra's review of 11de4bc: a melee goal could end up under the player after the player stepped onto it.)
 *
 * Ring candidates are cached per (target cell, kind) for one plan call, so a party of ten scans the ring once.
 */
public final class Approach {
    public static final int HOLD_MIN = 7, HOLD_MAX = 11, LEG_SLACK = 2;

    public enum Kind { MELEE, RANGED }
    public record Who(long id, Cell at, Kind kind) { }

    private Cell legAnchor;
    private final Map<Long, Cell> goals = new HashMap<>();
    private int legs;

    public Map<Long, Cell> goals() { return Collections.unmodifiableMap(new HashMap<>(goals)); }
    /** How many legs have been planned (for telemetry: re-plans per minute). */
    public int legs() { return legs; }

    /**
     * @param target   target's current cell (or last known)
     * @param ranked   members, leader first
     * @param occupied cells held by anyone (a member standing on its own goal doesn't block itself)
     * @param floor    standable test (WorldTerrain.floor in game)
     */
    public Map<Long, Cell> plan(Cell target, List<Who> ranked, Set<Cell> occupied, Predicate<Cell> floor) {
        boolean newLeg = legAnchor == null || cheb(target, legAnchor) > LEG_SLACK;
        if (!newLeg) {
            Set<Cell> taken = new HashSet<>();
            boolean ok = true;
            for (Who w : ranked) {
                Cell g = goals.get(w.id());
                if (g == null || !validFor(g, target, w.kind()) || !floor.test(g) || !taken.add(g)
                        || (occupied.contains(g) && !g.equals(w.at()))) { ok = false; break; }
            }
            if (ok) { goals.keySet().retainAll(ids(ranked)); return goals(); }
        }
        legAnchor = target;
        legs++;
        goals.clear();
        List<Cell> taken = new ArrayList<>();
        Map<Kind, List<Cell>> rings = new EnumMap<>(Kind.class);
        for (Who w : ranked) {
            Cell best = null;
            double bestScore = -Double.MAX_VALUE;
            for (Cell c : rings.computeIfAbsent(w.kind(), k -> ring(target, k, floor))) {
                if (taken.contains(c) || (occupied.contains(c) && !c.equals(w.at()))) continue;
                double spread = taken.isEmpty() ? 0 : minBearingGap(target, c, taken);
                double score = spread * 100 - dist(c, w.at()) - (w.kind() == Kind.MELEE && cheb(c, target) > 1 ? 10_000 : 0);
                if (score > bestScore) { bestScore = score; best = c; }
            }
            if (best != null) { goals.put(w.id(), best); taken.add(best); }
        }
        return goals();
    }

    /** A kept goal must never be the target's own cell (or the one above it) and must stay in the member's band. */
    public static boolean validFor(Cell g, Cell target, Kind kind) {
        if (g.x() == target.x() && g.z() == target.z() && Math.abs(g.y() - target.y()) <= 1) return false;
        int r = Math.max(Math.abs(g.x() - target.x()), Math.abs(g.z() - target.z()));
        // Run 5 step2: a melee cell 2 below a player on a ledge sent the mob back down after it had jumped up.
        return kind == Kind.MELEE ? r >= 1 && r <= 2 && Math.abs(g.y() - target.y()) <= 1
                : r >= HOLD_MIN - 1 && r <= HOLD_MAX + 1;
    }

    /** Forget the leg (target lost or party broke up). */
    public void reset() { legAnchor = null; goals.clear(); }

    /** Melee stands on the target's floor (within 1 block of height); ranged may hold up to 2 above or below. */
    static final int[] MELEE_DY = {0, 1, -1}, RANGED_DY = {0, 1, -1, 2, -2};

    static List<Cell> ring(Cell t, Kind kind, Predicate<Cell> floor) {
        if (kind == Kind.RANGED) return band(t, HOLD_MIN, HOLD_MAX, floor, RANGED_DY);
        List<Cell> near = band(t, 1, 1, floor, MELEE_DY);
        near.addAll(band(t, 2, 2, floor, MELEE_DY)); // used only when no distance-1 cell is free (see score)
        return near;
    }

    private static List<Cell> band(Cell t, int lo, int hi, Predicate<Cell> floor, int[] dys) {
        List<Cell> out = new ArrayList<>();
        for (int dx = -hi; dx <= hi; dx++)
            for (int dz = -hi; dz <= hi; dz++) {
                int r = Math.max(Math.abs(dx), Math.abs(dz));
                if (r < lo || r > hi) continue;
                for (int dy : dys) {
                    Cell c = new Cell(t.x() + dx, t.y() + dy, t.z() + dz);
                    if (floor.test(c)) { out.add(c); break; }
                }
            }
        return out;
    }

    private static Set<Long> ids(List<Who> ws) {
        Set<Long> s = new HashSet<>();
        for (Who w : ws) s.add(w.id());
        return s;
    }

    private static double minBearingGap(Cell t, Cell c, List<Cell> taken) {
        double a = Math.atan2(c.z() - t.z(), c.x() - t.x()), best = Math.PI;
        for (Cell o : taken) {
            double b = Math.atan2(o.z() - t.z(), o.x() - t.x());
            double g = Math.abs(a - b) % (2 * Math.PI);
            best = Math.min(best, Math.min(g, 2 * Math.PI - g));
        }
        return best;
    }

    private static int cheb(Cell a, Cell b) {
        return Math.max(Math.abs(a.x() - b.x()), Math.max(Math.abs(a.y() - b.y()), Math.abs(a.z() - b.z())));
    }

    private static double dist(Cell a, Cell b) {
        double dx = a.x() - b.x(), dy = a.y() - b.y(), dz = a.z() - b.z();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
