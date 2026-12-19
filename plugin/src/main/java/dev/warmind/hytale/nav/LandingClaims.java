package dev.warmind.hytale.nav;
import java.util.*;
import dev.warmind.hytale.nav.VerticalRoute.Cell;

/** World-local, using standalone tokens so no entity or world is retained. */
public final class LandingClaims {
    public record Owner(String id) {}
    public synchronized String holder(Object requester,Cell cell,long now) {
        Hold h=cells.get(cell);
        if(h==null || h.owner==requester || now-h.until>=0) return null;
        return h.owner instanceof Owner who ? who.id() : "unknown";
    }
    private record Hold(Object owner,long until) {}
    private final Map<Cell,Hold> cells=new HashMap<>();
    /** Hold the approach briefly while lining up. Promote it to a full
     * flight reservation only at takeoff. Do not shorten a landing hold. */
    public synchronized boolean approach(Object owner,Cell cell,long now) {
        cells.values().removeIf(h->now-h.until>=0);
        Hold old=cells.get(cell);
        if(old!=null && old.owner!=owner) return false;
        if(old==null || old.until-now<650_000_000L)
            cells.put(cell,new Hold(owner,now+650_000_000L));
        return true;
    }
    public synchronized boolean claim(Object owner,Cell cell,long now) {
        cells.values().removeIf(h->now-h.until>=0);
        Hold old=cells.get(cell);
        if(old!=null && old.owner!=owner) return false;
        // Bound stale reservations if the entity disappears without touchdown.
        cells.put(cell,new Hold(owner,now+2_000_000_000L));
        return true;
    }
    public synchronized void finish(Object owner,Cell cell,long now,boolean landed) {
        Hold h=cells.get(cell);
        if(h==null || h.owner!=owner) return;
        if(landed) cells.put(cell,new Hold(owner,now+500_000_000L));
        else cells.remove(cell);
    }
    public synchronized Set<Cell> busy(Object owner,Set<Cell> bodies,long now) {
        cells.values().removeIf(h->now-h.until>=0);
        if(cells.isEmpty()) return bodies;
        Set<Cell> result=new HashSet<>(bodies);
        cells.forEach((cell,h)->{ if(h.owner!=owner) result.add(cell); });
        return result;
    }
}
