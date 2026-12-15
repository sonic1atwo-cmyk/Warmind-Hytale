package dev.warmind.hytale.group;

/**
 * Per-world search budget: how many route nodes each searching actor may expand this world tick (the
 * "allowance" argument of SquadOrders.decide). The world total is fixed, so ten chasing skeletons cost the same as
 * one; each actor gets at least {@link #MIN_EACH} so nobody starves, and never more than the policy's own cap.
 */
public final class TickBudget {
    public static final int WORLD_NODES_PER_TICK = 1500, MIN_EACH = 24;

    private TickBudget() { }

    public static int allowance(int searchers, int policyNodes) {
        int cap = Math.max(1, policyNodes);
        if (searchers <= 0) return Math.min(cap, WORLD_NODES_PER_TICK);
        return Math.min(cap, Math.max(MIN_EACH, WORLD_NODES_PER_TICK / searchers));
    }
}
