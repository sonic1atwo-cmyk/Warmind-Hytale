package dev.warmind.hytale.nav;

import dev.warmind.hytale.nav.VerticalRoute.*;
import java.util.*;

/** One per world, called on its simulation thread. Tick numbers exclude pauses.
 * The caller supplies stable actor IDs, current occupancy and a rechecked terrain view.
 */
public final class SquadMovement {
    public record Policy(int spacing, int leaseTicks, int stallTicks, int retryTicks,
                         int maxDrop, double damageCap, double reserve, int nodes) {
        public Policy {
            if (spacing < 1 || leaseTicks < 1 || stallTicks < 1 || retryTicks < 1 ||
                maxDrop < 1 || maxDrop > VerticalRoute.SEARCH_DEPTH || !(damageCap >= 0) || !(reserve > 0) ||
                !Double.isFinite(damageCap + reserve) || nodes < 1) throw new IllegalArgumentException();
        }
    }
    public enum State { NATIVE, SEARCH, WAIT, STEP, ARRIVED, RETRY }
    public record Order(State state, Step step) {}
    private record Claim(long owner, long until) {}
    private int lastPolls;
    int lastPolls() { return lastPolls; }
    private final Policy policy;
    private final Map<Cell,Claim> slots = new HashMap<>(), lanes = new HashMap<>();
    private final Map<Long,Trip> trips = new HashMap<>();
    private static final class Trip {
        Cell goal, anchor;
        long progress, retry, seen;
        VerticalRoute plan;
        int index;
        boolean pending;
        Cell avoid;
        long waitingSince = -1;
        double spent;
        Trip(Cell goal, Cell here, long tick) {
            this.goal = goal; anchor = here; progress = seen = tick;
        }
    }
    public SquadMovement(Policy policy) { this.policy = policy; }

    /** Run once per world tick. Expire vanished actors even when an exit event was missed. */
    public void sweep(long tick) {
        slots.values().removeIf(c -> c.until <= tick);
        lanes.values().removeIf(c -> c.until <= tick);
        trips.values().removeIf(t -> tick - t.seen >= policy.leaseTicks);
    }
    public void cancel(long id) {
        trips.remove(id);
        slots.values().removeIf(c -> c.owner == id);
        lanes.values().removeIf(c -> c.owner == id);
    }
    private static boolean free(Map<Cell,Claim> claims, Cell cell, long id, long now) {
        Claim c = claims.get(cell);
        return c == null || c.owner == id || c.until <= now;
    }

    /** Followers alternate behind and either side of the leader. Fall into single
     * file on narrow ground. An empty result means hold, never pile onto the leader.
     */
    public Optional<Cell> formation(long id, Cell lead, int dx, int dz, int rank,
                                    Terrain live, Set<Cell> occupied, long tick) {
        if (Math.abs((long)dx)+Math.abs((long)dz)!=1 || rank<0) throw new IllegalArgumentException();
        int row = rank/2+1, side = rank%2==0 ? 1 : -1;
        for (int lateral : new int[]{side,-side,0}) {
            int behind = (lateral==0 ? rank+1 : row)*policy.spacing;
            int offset = lateral*policy.spacing;
            for (int rise : new int[]{0,1,-1}) {
                Cell p = new Cell(lead.x()-dx*behind-dz*offset,lead.y()+rise,
                                  lead.z()-dz*behind+dx*offset);
                if (occupied.contains(p) || !free(slots,p,id,tick) || !free(lanes,p,id,tick)
                        || !live.floor(p)) continue;
                slots.values().removeIf(c -> c.owner==id);
                slots.put(p,new Claim(id,tick+policy.leaseTicks));
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    /** Occupied excludes the caller. A chase leaves native steering in charge until
     * stalled. A follower with an assigned slot may request an immediate route.
     * Keep the goal fixed for a leg. Cancel on target loss, role change or unload.
     */
    public Order tick(long id, long now, Cell here, Cell goal, boolean chase,
                      boolean grounded, double hp, Terrain live, Set<Cell> occupied, int allowance) {
        return tick(id,now,here,goal,chase,grounded,hp,live,occupied,allowance,policy.damageCap,policy.reserve);
    }

    Order tick(long id,long now,Cell here,Cell goal,boolean chase,boolean grounded,double hp,
               Terrain live,Set<Cell> occupied,int allowance,double cap,double reserve) {
        lastPolls=0;
        Trip t = trips.get(id);
        if (t==null || !t.goal.equals(goal)) {
            lanes.values().removeIf(c -> c.owner==id);
            trips.put(id,t=new Trip(goal,here,now));
        }
        t.seen=now;
        if (here.equals(goal) && grounded) {
            trips.remove(id);
            lanes.values().removeIf(c -> c.owner==id);
            return order(State.ARRIVED);
        }
        if (!grounded && !live.ladder(here)) return order(State.NATIVE);
        if (!here.equals(t.anchor)) {
            if (t.pending && t.plan.steps().get(t.index).to().equals(here)) {
                t.spent+=t.plan.steps().get(t.index++).damage();
                t.pending=false;
            } else {
                t.plan=null;
                t.pending=false;
            }
            t.anchor=here;
            t.progress=now;
            t.retry=0;
            t.waitingSince=-1;
        }
        if (now<t.retry) return order(State.RETRY);
        if (t.plan==null) {
            if (chase && now-t.progress<policy.stallTicks) return order(State.NATIVE);
            if (!Double.isFinite(hp) || hp<=0) return order(State.WAIT);
            double budget=Math.max(0,Math.min(cap-t.spent,hp-reserve));
            Cell avoid=t.avoid;
            t.avoid=null;
            Terrain search=avoid==null ? live : new Terrain() {
                public boolean floor(Cell p) { return live.floor(p); }
                public boolean ladder(Cell p) { return live.ladder(p); }
                public boolean clear(Cell a,Cell b,Move m) {
                    return !avoid.equals(b) && live.clear(a,b,m);
                }
                public double damage(Cell a,Cell b) { return live.damage(a,b); }
            };
            t.index=0;
            t.plan=new VerticalRoute(search,here,goal,policy.maxDrop,budget,policy.nodes);
        }
        int before=t.plan.polls();
        Result r=t.plan.advance(allowance);
        lastPolls=t.plan.polls()-before;
        if (r==Result.SEARCHING) return order(State.SEARCH);
        if (r!=Result.FOUND || t.index>=t.plan.steps().size()) return retry(t,id,now);
        Step next=t.plan.steps().get(t.index);
        if (t.pending && now-t.progress>=policy.stallTicks) {
            t.avoid=next.to();
            return retry(t,id,now);
        }
        // Health, max health and pursuit state can change after the route is found.
        if (next.move()==Move.DROP && next.damage()>0 && next.damage()+t.spent>cap)
            return retry(t,id,now);
        if (!t.plan.canCommit(live,t.index,here,hp,reserve,0)) return retry(t,id,now);
        // Reserve all contiguous ladder rungs and the dismount together. Two
        // actors entering from opposite ends must not meet halfway up.
        List<Step> steps=t.plan.steps();
        int end=t.index+1;
        if (next.move()==Move.LADDER)
            while(end<steps.size() && steps.get(end).move()==Move.LADDER) end++;
        for(int i=t.index;i<end;i++) {
            Cell p=steps.get(i).to();
            if (occupied.contains(p) || !free(lanes,p,id,now)) {
                if (t.waitingSince<0) t.waitingSince=now;
                if (now-t.waitingSince>=policy.stallTicks && !p.equals(goal)) {
                    t.avoid=p;
                    return retry(t,id,now);
                }
                return order(State.WAIT);
            }
        }
        t.waitingSince=-1;
        Claim claim=new Claim(id,now+policy.leaseTicks);
        lanes.put(here,claim);
        for(int i=t.index;i<end;i++) lanes.put(steps.get(i).to(),claim);
        if (!t.pending) t.progress=now;
        t.pending=true;
        return new Order(State.STEP,next);
    }
    private Order retry(Trip t,long id,long now) {
        t.plan=null;
        t.pending=false;
        t.waitingSince=-1;
        t.retry=now+policy.retryTicks;
        lanes.values().removeIf(c -> c.owner==id);
        return order(State.RETRY);
    }
    private static Order order(State s) { return new Order(s,null); }
}
