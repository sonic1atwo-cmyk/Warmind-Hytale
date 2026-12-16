package dev.warmind.hytale.nav;

import dev.warmind.hytale.group.TickBudget;
import dev.warmind.hytale.nav.VerticalRoute.*;
import java.util.Set;

/** World-thread state shared by the chasers in one world. */
public final class PursuitRoutes {
    private final SquadMovement movement=new SquadMovement(
        new SquadMovement.Policy(1,30,45,20,5,15,5,256));
    private long tick=Long.MIN_VALUE;
    private int remaining;
    public void cancel(long id) { movement.cancel(id); }

    public static Cell fallback(Cell target, Terrain live, Set<Cell> occupied) {
        for(int dy:new int[]{0,-1,1,-2}) {
            for(int i=0;i<4;i++) {
                Cell c=new Cell(target.x()+(i==0?1:i==1?-1:0),target.y()+dy,
                    target.z()+(i==2?1:i==3?-1:0));
                if(!occupied.contains(c) && live.floor(c)) return c;
            }
        }
        return null;
    }

    /** The entire shaft must be climbable down to a supported landing. */
    public static Cell descent(Cell top,Cell next,Terrain live,Set<Cell> occupied) {
        if(next.y()>top.y() || top.y()-next.y()>1 || !live.ladder(next)) return null;
        for(int y=top.y();y>=top.y()-32;y--) {
            Cell c=new Cell(next.x(),y,next.z());
            if(occupied.contains(c)) return null;
            if(y<top.y() && live.ladderFoot(c)) return c;
            if(!live.ladder(c) && (y!=top.y() || !live.ladder(next) || next.y()==y)) return null;
        }
        return null;
    }

    public SquadMovement.Order decide(long now,long id,Cell here,Cell goal,boolean blocked,
            double health,Terrain terrain,Set<Cell> occupied,int allowance) {
        if(now!=tick) {
            movement.sweep(now);
            tick=now;
            remaining=TickBudget.WORLD_NODES_PER_TICK;
        }
        if(goal==null || !(health>0) || !Double.isFinite(health)) {
            cancel(id);
            return new SquadMovement.Order(SquadMovement.State.NATIVE,null);
        }
        // Only a blocked chase can spend health on a drop. A refreshed check
        // before each commitment also protects a mob injured since planning.
        int grant=Math.min(remaining,Math.min(32,Math.max(0,allowance)));
        var order=movement.tick(id,now,here,goal,false,true,blocked?health:Math.min(5,health),
                                terrain,occupied,grant);
        remaining-=movement.lastPolls();
        return order;
    }
}
