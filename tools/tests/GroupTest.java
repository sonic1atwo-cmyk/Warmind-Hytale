import dev.warmind.hytale.group.Approach;
import dev.warmind.hytale.group.Approach.Kind;
import dev.warmind.hytale.group.Approach.Who;
import dev.warmind.hytale.group.Parties;
import dev.warmind.hytale.group.Parties.Member;
import dev.warmind.hytale.group.TickBudget;
import dev.warmind.hytale.nav.VerticalRoute.Cell;

import java.util.*;
import java.util.function.Predicate;

/** Parties (who fights together, stable leader/ranks), approach cells (press/hold/flank, stable legs), budget. */
public class GroupTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }
    static Member m(long id, String side, double x, Long tgt) { return new Member(id, side, x, 80, 0, tgt); }
    static Cell c(int x, int z) { return new Cell(x, 80, z); }

    public static void main(String[] a) {
        // --- parties
        Parties ps = new Parties();
        List<Parties.Party> p = ps.update(List.of(m(5, "Skeleton", 0, 100L), m(3, "Skeleton", 10, 100L),
                m(9, "Skeleton", 20, 100L), m(4, "Skeleton", 60, 100L), m(7, "Goblin", 5, 100L), m(8, "Skeleton", 2, null)));
        Parties.Party sk = ps.of(5).orElseThrow();
        check("chained skeletons on one target form one party: " + sk.ranks(), sk.ranks().size() == 3 && sk.ranks().containsAll(List.of(5L, 3L, 9L)));
        check("a skeleton 40 blocks from the chain is its own party", ps.of(4).orElseThrow().ranks().equals(List.of(4L)));
        check("a goblin on the same target is not in the skeleton party", ps.of(7).orElseThrow().side().equals("Goblin"));
        check("no target, no party", ps.of(8).isEmpty());
        check("first leader is the lowest id when nobody led before", sk.leader() == 3);
        long lead = sk.leader();
        List<Long> before = sk.ranks();
        ps.update(List.of(m(1, "Skeleton", 1, 100L), m(5, "Skeleton", 0, 100L), m(3, "Skeleton", 10, 100L), m(9, "Skeleton", 20, 100L)));
        Parties.Party again = ps.of(5).orElseThrow();
        check("leader stays leader when a lower id joins", again.leader() == lead);
        check("existing order kept, newcomer at the back: " + again.ranks(),
                again.ranks().subList(0, 3).equals(before) && again.ranks().get(3) == 1L);
        ps.update(List.of(m(1, "Skeleton", 1, 100L), m(5, "Skeleton", 0, 100L), m(9, "Skeleton", 20, 100L)));
        check("leader gone: next in rank leads: " + ps.of(5).orElseThrow().ranks(), ps.of(5).orElseThrow().leader() == before.get(1));

        // --- approach
        Predicate<Cell> flat = q -> q.y() == 80;
        Approach ap = new Approach();
        Cell tgt = c(0, 0);
        List<Who> two = List.of(new Who(1, c(-6, 0), Kind.MELEE), new Who(2, c(-6, 1), Kind.MELEE));
        Map<Long, Cell> g = ap.plan(tgt, two, Set.of(), flat);
        check("leader takes the near side: " + g.get(1L), g.get(1L).x() == -1);
        check("second flanks round the other side: " + g.get(2L), g.get(2L).x() == 1);
        check("melee goals are adjacent to the target", cheb(g.get(1L), tgt) == 1 && cheb(g.get(2L), tgt) == 1);
        Map<Long, Cell> g2 = ap.plan(c(0, 1), two, Set.of(), flat);
        check("target shuffles 1 block sideways: same leg, same goals", g2.equals(g) && ap.legs() == 1);
        Map<Long, Cell> g3 = ap.plan(c(6, 0), two, Set.of(), flat);
        check("target moves 6 blocks: new leg", ap.legs() == 2 && cheb(g3.get(1L), c(6, 0)) == 1);
        Approach ar = new Approach();
        Map<Long, Cell> gr = ar.plan(tgt, List.of(new Who(1, c(-20, 0), Kind.RANGED)), Set.of(), flat);
        int r = cheb(gr.get(1L), tgt);
        check("archer holds at " + Approach.HOLD_MIN + "-" + Approach.HOLD_MAX + " blocks: " + r, r >= Approach.HOLD_MIN && r <= Approach.HOLD_MAX);
        Approach occ = new Approach();
        Set<Cell> blocked = new HashSet<>();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx != 0 || dz != 0) blocked.add(c(dx, dz));
        Map<Long, Cell> go = occ.plan(tgt, List.of(new Who(1, c(-6, 0), Kind.MELEE)), blocked, flat);
        check("all adjacent cells taken by others: goes to the second ring", cheb(go.get(1L), tgt) == 2);
        Predicate<Cell> step = q -> (q.x() > 0 ? q.y() == 81 : q.y() == 80);
        Map<Long, Cell> gs = new Approach().plan(tgt, List.of(new Who(1, c(6, 0), Kind.MELEE)), Set.of(), step);
        check("ring follows a 1-block step: " + gs.get(1L), gs.get(1L).y() == 81);
        Map<Long, Cell> none = new Approach().plan(tgt, List.of(new Who(1, c(6, 0), Kind.MELEE)), Set.of(), q -> false);
        check("nowhere to stand: no goal (release to native)", none.isEmpty());

        // --- Astra's repro: melee at (4,0) on target (0,0); player steps to (1,0) onto the goal
        Approach ov = new Approach();
        List<Who> one = List.of(new Who(1, c(4, 0), Kind.MELEE));
        Cell first = ov.plan(c(0, 0), one, Set.of(), flat).get(1L);
        check("repro start: goal next to the player at " + first, first.equals(c(1, 0)));
        Cell after = ov.plan(c(1, 0), one, Set.of(), flat).get(1L);
        check("player steps onto the goal: re-planned off the player: " + after, !after.equals(c(1, 0)) && cheb(after, c(1, 0)) == 1);
        Approach band = new Approach();
        Cell bf = band.plan(c(0, 0), List.of(new Who(1, c(-9, 0), Kind.MELEE)), Set.of(), flat).get(1L); // (-1,0)
        Cell ba = band.plan(c(2, 0), List.of(new Who(1, c(-9, 0), Kind.MELEE)), Set.of(), flat).get(1L);
        check("target moves 2 blocks away from a melee goal: goal stays within 2 of it: " + bf + " -> " + ba, cheb(ba, c(2, 0)) <= 2);

        // --- run 5 step2: player on a 2-high ledge edge; melee goal must stay on the ledge, never on the ground below
        Predicate<Cell> ledge = q -> q.x() >= 8 ? q.y() == 82 : q.y() == 80;
        Approach la = new Approach();
        Map<Long, Cell> lg = la.plan(new Cell(8, 82, 0), List.of(new Who(1, new Cell(4, 80, 0), Kind.MELEE)), Set.of(), ledge);
        check("melee goal next to a player on a ledge edge is on the ledge: " + lg.get(1L), lg.get(1L).y() == 82);
        check("a kept melee goal 2 below the target is invalid", !Approach.validFor(new Cell(7, 80, 0), new Cell(8, 82, 0), Kind.MELEE));

        // --- budget: hard world cap with rotation
        check("1 searcher capped by policy", TickBudget.allowance(1, 400, 0, 0) == 400);
        check("10 searchers share the world budget", TickBudget.allowance(10, 400, 3, 0) == 150);
        for (int n : new int[]{2, 10, 62, 63, 100, 1000}) {
            boolean capOk = true; Set<Integer> served = new HashSet<>();
            for (long t = 0; t < 60; t++) {
                int sum = 0;
                for (int o = 0; o < n; o++) { int al = TickBudget.allowance(n, 256, o, t); sum += al; if (al > 0) served.add(o); }
                if (sum > TickBudget.WORLD_NODES_PER_TICK) capOk = false;
            }
            check(n + " searchers: total never above " + TickBudget.WORLD_NODES_PER_TICK + " per tick", capOk);
            if (n <= 1000) check(n + " searchers: everyone served within 60 ticks (" + served.size() + ")", served.size() == n || n > 60 * (TickBudget.WORLD_NODES_PER_TICK / TickBudget.MIN_EACH));
        }
        System.exit(fails == 0 ? 0 : 1);
    }
    static int cheb(Cell a, Cell b) { return Math.max(Math.abs(a.x() - b.x()), Math.max(Math.abs(a.y() - b.y()), Math.abs(a.z() - b.z()))); }
}
