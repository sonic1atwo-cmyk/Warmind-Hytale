package dev.warmind.hytale.nav;

/** Shared per-world admission control. A single engine call cannot be preempted. */
public final class ChoiceBudget {
    public static final long SLICE=500_000L, LIMIT=2_000_000L;
    // C29 graph setup peaked at 1.428 ms. Leave room before admitting a new graph.
    private static final long SETUP=1_500_000L;
    private long tick=Long.MIN_VALUE, spent;
    private int left;
    private boolean started;

    public boolean claim(long now,boolean initial) {
        if(tick!=now) { tick=now; left=4; spent=0; started=false; }
        if(left==0 || (initial && started) || LIMIT-spent<(initial?SETUP:SLICE)) return false;
        started|=initial;
        left--;
        return true;
    }

    public void charge(long elapsed) { spent+=elapsed; }
}
