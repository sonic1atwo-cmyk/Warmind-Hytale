package dev.warmind.hytale.nav;

import java.util.*;

/** Local fallback for a stalled pursuit. Search a loaded snapshot, never request chunks.
 * Prefer any reachable non-injuring route within the search area over a damaging drop.
 */
public final class VerticalRoute {
    /** Bound terrain probes, independent of how much damage an actor can afford. */
    public static final int SEARCH_DEPTH=32;
    public record Cell(int x, int y, int z) {}
    public enum Move { WALK, LADDER, DROP }
    public record Step(Cell from, Cell to, Move move, double damage) {}
    public enum Result { SEARCHING, FOUND, BLOCKED, LIMIT }

    public interface Terrain {
        // True only for a supported, clear, hazard-free landing.
        boolean floor(Cell p);
        // True for a loaded, climbable, body-clear rung.
        boolean ladder(Cell p);
        // The final rung may share a cell with the actor's feet.
        default boolean ladderFoot(Cell p) { return floor(p); }
        // Include swept body clearance and controller constraints. For ladders
        // verify facing, mount/dismount and contact along the entire transition.
        boolean clear(Cell from, Cell to, Move move);
        // Conservative upper bound for this actor, or NaN if unknown.
        double damage(Cell from, Cell to);
    }

    private record Node(Cell pos, double cost, int length, Node prev, Step step) {}
    private final PriorityQueue<Node> open;
    private int estimate(Node n) {
        int walk=Math.abs(n.pos.x-goal.x)+Math.abs(n.pos.z-goal.z);
        int rise=goal.y-n.pos.y;
        return n.length+Math.max(walk,rise>0?rise:(-rise+maxDrop-1)/maxDrop);
    }
    private final Map<Cell,Node> best = new HashMap<>();
    private final Terrain terrain;
    private final Cell goal;
    private final int maxDrop, maxNodes;
    private final double budget;
    private int polls;
    private Result result = Result.SEARCHING;
    private List<Step> route = List.of();

    /** Goal must be a reachable stance candidate, not the target's occupied cell.
     * Caller derives the damage budget from health minus reserve and the policy cap.
     */
    public VerticalRoute(Terrain terrain, Cell start, Cell goal, int maxDrop,
                         double budget, int maxNodes) {
        if (maxDrop < 1 || maxDrop > SEARCH_DEPTH || !Double.isFinite(budget) || budget < 0 || maxNodes < 1)
            throw new IllegalArgumentException("invalid route bounds");
        this.terrain = terrain;
        this.goal = goal;
        this.maxDrop = maxDrop;
        open=new PriorityQueue<>(Comparator.comparingDouble(Node::cost)
            .thenComparingInt(this::estimate).thenComparingInt(n -> -n.length));
        this.maxNodes = maxNodes;
        this.budget = budget;
        if (!terrain.floor(goal) || !(terrain.floor(start) || terrain.ladder(start))) {
            result = Result.BLOCKED;
            return;
        }
        Node first = new Node(start,0,0,null,null);
        open.add(first);
        best.put(start,first);
    }

    int polls() { return polls; }
    public List<Step> steps() { return route; }

    /** Charge even obsolete queue entries against the per-call allowance. */
    public Result advance(int allowance) {
        while (result == Result.SEARCHING && allowance-- > 0) {
            Node n = open.remove();
            polls++;
            if (best.get(n.pos) == n) {
                if (n.pos.equals(goal)) {
                    Deque<Step> trace = new ArrayDeque<>();
                    for (; n.step != null; n = n.prev) trace.addFirst(n.step);
                    route = List.copyOf(trace);
                    return result = Result.FOUND;
                }
                expand(n);
            }
            if (open.isEmpty()) result = Result.BLOCKED;
            else if (polls >= maxNodes) result = Result.LIMIT;
        }
        return result;
    }

    /** A false result requires replanning. The caller also checks pursuit and target identity. */
    public boolean canCommit(Terrain live, int index, Cell current, double health,
                             double reserve, double damageAlreadyTaken) {
        if (result != Result.FOUND || index < 0 || index >= route.size()) return false;
        Step s = route.get(index);
        if (!s.from.equals(current) || !live.clear(current,s.to,s.move)) return false;
        if (s.move == Move.LADDER)
            return (live.ladder(current) && (live.floor(s.to) || live.ladder(s.to)))
                || (live.floor(current) && live.ladder(s.to));
        if (!live.floor(current) || !live.floor(s.to)) return false;
        if (s.move == Move.WALK) return true;
        double harm = live.damage(current,s.to);
        return Double.isFinite(health) && reserve > 0 && damageAlreadyTaken >= 0
            && harm >= 0 && harm <= s.damage && harm + damageAlreadyTaken <= budget
            && health - harm >= reserve;
    }

    private void expand(Node n) {
        Cell p = n.pos;
        boolean standing = terrain.floor(p), climbing = terrain.ladder(p);
        for (int dy : new int[]{-1,1}) {
            Cell q = new Cell(p.x,p.y+dy,p.z);
            if ((climbing && terrain.floor(q)) || terrain.ladder(q))
                offer(n,q,Move.LADDER);
        }
        for (int dir=0; dir<4; dir++) {
            int x = p.x + (dir==0 ? 1 : dir==1 ? -1 : 0);
            int z = p.z + (dir==2 ? 1 : dir==3 ? -1 : 0);
            boolean hasFloor=false;
            for (int dy=1; dy>=-1; dy--) {
                Cell q = new Cell(x,p.y+dy,z);
                boolean floor = terrain.floor(q);
                hasFloor |= floor;
                if (standing && floor) offer(n,q,Move.WALK);
                if ((climbing && floor) || terrain.ladder(q)) offer(n,q,Move.LADDER);
            }
            if (!standing || hasFloor) continue;
            // Never drop straight off an unsupported rung. Sweep the full fall
            // including any intermediate unknown, solid or hazardous cells.
            for (int depth=2; depth<=maxDrop; depth++) {
                Cell q = new Cell(x,p.y-depth,z);
                if (!terrain.floor(q)) continue;
                offer(n,q,Move.DROP);
                break;
            }
        }
    }

    private void offer(Node n, Cell q, Move move) {
        if (!terrain.clear(n.pos,q,move)) return;
        double damage = move == Move.DROP ? terrain.damage(n.pos,q) : 0;
        double cost = n.cost + damage;
        if (!Double.isFinite(cost) || damage < 0 || cost > budget) return;
        Node old = best.get(q);
        if (old != null && (old.cost < cost || old.cost == cost && old.length <= n.length+1)) return;
        Node next = new Node(q,cost,n.length+1,n,new Step(n.pos,q,move,damage));
        best.put(q,next);
        open.add(next);
    }
}
