package dev.warmind.hytale.nav;

import dev.warmind.hytale.group.TickBudget;
import dev.warmind.hytale.nav.VerticalRoute.*;
import java.util.Set;

/** World-thread state shared by the chasers in one world. */
public final class PursuitRoutes {
    private final SquadMovement movement=new SquadMovement(
        new SquadMovement.Policy(1,30,45,20,VerticalRoute.SEARCH_DEPTH,0,5,256));
    private long tick=Long.MIN_VALUE;
    private int remaining;
    /** Match SquadInputs' ranged roles. A firing pause is not a request for recovery. */
    public static boolean ranged(String role) {
        String s=role.toLowerCase(java.util.Locale.ROOT);
        return s.contains("archer") || s.contains("ranger") || s.contains("mage") || s.contains("shaman");
    }

    public void cancel(long id) { movement.cancel(id); }

    /** Keep the assigned slot when it reaches the right level. A cached ring cell
     * below a ledge must not keep a melee chaser on the wrong floor. */
    public static Cell goal(Cell assigned,Cell target,Terrain live,Set<Cell> occupied) {
        if(assigned==null) return fallback(target,live,occupied);
        if(Math.abs(assigned.y()-target.y())<=1) return assigned;
        Cell sameLevel=new Cell(assigned.x(),target.y(),assigned.z());
        if(!occupied.contains(sameLevel) && live.floor(sameLevel)) return sameLevel;
        int radius=Math.max(Math.abs(assigned.x()-target.x()),Math.abs(assigned.z()-target.z()));
        if(radius>2) return assigned; // preserve ranged spacing
        Cell better=fallback(target,live,occupied);
        return better!=null && Math.abs(better.y()-target.y())<Math.abs(assigned.y()-target.y())
            ? better : assigned;
    }

    /** The centre can enter the air cell while part of the feet still rests on
     * the lip. Keep checking the original edge until ground contact is lost. */
    public static Cell supportCell(Cell here,Step drop,double x,double y,double z,double radius) {
        if(drop==null || drop.move()!=Move.DROP) return here;
        Cell a=drop.from(), b=drop.to();
        int dx=b.x()-a.x(), dz=b.z()-a.z();
        double vx=x-a.x()-.5,vz=z-a.z()-.5;
        if(Math.abs(y-a.y())>.06 || Math.abs(dx)+Math.abs(dz)!=1 ||
           Math.abs(vx*dz-vz*dx)>.13 || here.x()!=b.x() || here.z()!=b.z()) return here;
        double along=vx*dx+vz*dz;
        return along>=.5 && along<=.5+radius+.001 ? a : here;
    }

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

    /** Reserve a quarter of maximum health (minimum five). Only blocked
     * pursuit may use damaging edges, with a shared cap for the whole trip. */
    public record Risk(double reserve,double cap) {
        public static Risk of(double maxHealth,boolean blocked) {
            if(!(maxHealth>0) || !Double.isFinite(maxHealth)) return new Risk(5,0);
            return new Risk(Math.max(5,.25*maxHealth),blocked?.40*maxHealth:0);
        }
    }

    public SquadMovement.Order decide(long now,long id,Cell here,Cell goal,boolean blocked,
            double health,double maxHealth,Terrain terrain,Set<Cell> occupied,int allowance) {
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
        Risk risk=Risk.of(maxHealth,blocked);
        var order=movement.tick(id,now,here,goal,false,true,health,terrain,occupied,grant,
                                risk.cap(),risk.reserve());
        remaining-=movement.lastPolls();
        return order;
    }
}
