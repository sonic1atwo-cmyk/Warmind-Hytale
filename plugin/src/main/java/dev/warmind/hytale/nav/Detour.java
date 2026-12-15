package dev.warmind.hytale.nav;

import java.util.*;

/** One short walk to a known safe point beyond a blocked patrol segment.
 * A world adapter supplies a bounded snapshot of legal foot positions and transitions.
 * Never guess that an unseen tile is walkable. No world reads or writes here.
 */
public final class Detour {
    public record Foot(int x, int y, int z) {}
    public interface Terrain {
        // Loaded, supported, no hazards, enough room for the entire actor.
        boolean safe(Foot at);
        // Includes swept clearance, rise/drop limits and the active controller's abilities.
        boolean canWalk(Foot from, Foot to);
    }
    public enum Status { SEARCHING, READY, BLOCKED, LIMIT, INVALID }
    private final Terrain map;
    private final Foot goal;
    private final int limit;
    private final Queue<Foot> open = new ArrayDeque<>();
    private final Map<Foot, Foot> parent = new HashMap<>();
    private Status status = Status.SEARCHING;
    private List<Foot> route = List.of();
    private int expanded;

    public Detour(Terrain map, Foot start, Foot goal, int maxExpansions) {
        if (maxExpansions < 1) throw new IllegalArgumentException("maxExpansions");
        this.map = map;
        this.goal = goal;
        limit = maxExpansions;
        if (!map.safe(start) || !map.safe(goal)) status = Status.INVALID;
        else if (start.equals(goal)) status = Status.READY;
        else {
            open.add(start);
            parent.put(start, start);
        }
    }

    public Status advance(int allowance) {
        while (status == Status.SEARCHING && allowance-- > 0) {
            Foot p = open.remove();
            expanded++;
            for (int d = 0; d < 4; d++) {
                int x = p.x + (d == 0 ? 1 : d == 1 ? -1 : 0);
                int z = p.z + (d == 2 ? 1 : d == 3 ? -1 : 0);
                for (int dy = -1; dy <= 1; dy++) {
                    Foot q = new Foot(x, p.y + dy, z);
                    if (parent.containsKey(q) || !map.safe(q) || !map.canWalk(p, q)) continue;
                    parent.put(q, p);
                    if (q.equals(goal)) {
                        ArrayDeque<Foot> steps = new ArrayDeque<>();
                        while (!q.equals(parent.get(q))) {
                            steps.addFirst(q);
                            q = parent.get(q);
                        }
                        route = List.copyOf(steps);
                        return status = Status.READY;
                    }
                    open.add(q);
                }
            }
            if (open.isEmpty()) status = Status.BLOCKED;
            else if (expanded >= limit) status = Status.LIMIT;
        }
        return status;
    }

    /** Excludes the starting cell. Check status before consuming. */
    public List<Foot> steps() { return route; }
    public int expanded() { return expanded; }

    /** Recheck each step against fresh terrain before committing movement. */
    public static boolean stillSafe(Terrain live, Foot from, Foot to) {
        return Math.abs((long)from.x-to.x) + Math.abs((long)from.z-to.z) == 1
            && Math.abs((long)from.y-to.y) <= 1 && live.safe(from) && live.safe(to)
            && live.canWalk(from, to);
    }
}
