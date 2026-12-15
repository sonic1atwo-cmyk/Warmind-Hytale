package dev.warmind.hytale.group;

/**
 * Per-world search budget: how many route nodes each searching actor may expand this world tick (the
 * "allowance" argument of SquadOrders.decide). The world total is a hard cap: the sum of all allowances in one
 * tick never exceeds {@link #WORLD_NODES_PER_TICK}, however many actors search.
 *
 * Few searchers: an even share, capped by the policy. Many searchers (share below {@link #MIN_EACH}): only
 * WORLD/MIN_EACH of them get MIN_EACH this tick and the rest get 0; who gets it rotates with the tick, so every
 * searcher is served within ceil(searchers / served) ticks. (Astra's review of 11de4bc: 100 x 24 = 2400 > 1500.)
 */
public final class TickBudget {
    public static final int WORLD_NODES_PER_TICK = 1500, MIN_EACH = 24;

    private TickBudget() { }

    /**
     * @param searchers  how many actors search this tick
     * @param policyNodes per-actor cap from the movement policy
     * @param order      this actor's stable position among this tick's searchers, 0..searchers-1
     * @param tick       world tick number (drives the rotation)
     */
    public static int allowance(int searchers, int policyNodes, int order, long tick) {
        int cap = Math.max(1, Math.min(policyNodes, WORLD_NODES_PER_TICK));
        if (searchers <= 1) return cap;
        int share = WORLD_NODES_PER_TICK / searchers;
        if (share >= MIN_EACH) return Math.min(cap, share);
        int each = Math.min(cap, MIN_EACH);
        int served = WORLD_NODES_PER_TICK / each;
        long start = Math.floorMod(tick * served, (long) searchers);
        long pos = Math.floorMod(order - start, (long) searchers);
        return pos < served ? each : 0;
    }
}
