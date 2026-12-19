package dev.warmind.hytale.group;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pairs of NPC bodies standing inside each other (C34 live: a pair was under 0.4 m apart in 42% of free-play seconds).
 * Game-free: the system feeds sightings, this decides when an overlap started and ended.
 */
public final class Overlaps {
    /** Horizontal centre distance that counts as "inside each other" for 0.6-wide bodies. */
    public static final double TOUCH = .4;
    /** Ignore brushes shorter than this. */
    public static final double MIN = .5;
    /** A pair not seen for this long has separated. */
    static final double GAP = .25;

    public record Pair(long a, long b) {
        public static Pair of(long x, long y) { return x < y ? new Pair(x, y) : new Pair(y, x); }
    }
    public record Event(Pair pair, String kind, double seconds, String state) {}

    private static final class Open { double since, last; String state; boolean reported; }
    private final List<Event> ended = new ArrayList<>();
    private final Map<Pair, Open> open = new HashMap<>();

    /** Record that a and b are overlapping now. Returns a "start" event once the overlap has lasted MIN seconds. */
    public synchronized Event see(long a, long b, double now, String state) {
        Pair p = Pair.of(a, b);
        Open o = open.get(p);
        if (o == null || now - o.last > GAP) {
            if (o != null && o.reported) ended.add(new Event(p, "end", o.last - o.since, o.state));
            o = new Open(); o.since = now; open.put(p, o);
        }
        o.last = now;
        o.state = state;
        if (!o.reported && now - o.since >= MIN) { o.reported = true; return new Event(p, "start", now - o.since, state); }
        return null;
    }

    /** Close pairs that separated. Only overlaps that were reported as started produce an "end". */
    public synchronized List<Event> sweep(double now) {
        List<Event> out = new ArrayList<>(ended);
        ended.clear();
        var it = open.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Open o = e.getValue();
            if (now - o.last <= GAP) continue;
            it.remove();
            if (o.reported) out.add(new Event(e.getKey(), "end", o.last - o.since, o.state));
        }
        return out;
    }

    public synchronized int active() {
        int n = 0;
        for (Open o : open.values()) if (o.reported) n++;
        return n;
    }

    public synchronized void clear() { ended.clear(); open.clear(); }
}
