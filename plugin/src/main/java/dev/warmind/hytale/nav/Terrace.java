package dev.warmind.hytale.nav;

import dev.warmind.hytale.bridge.BlockSource;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import java.util.Set;

/** A blocked chaser can turn away from the target to climb two reachable faces.
 * Both grips and a walkable exit near the target must exist before committing. */
public record Terrace(Mantle.Plan lower,Mantle.Plan upper,Cell target) {
    static int dx(int i){return i==0?1:i==1?-1:0;}
    static int dz(int i){return i==2?1:i==3?-1:0;}
    public static Terrace probe(BlockSource map,JumpArc body,double width,double height,
                                double x,double y,double z,Cell goal,double lift,double g,Set<Cell> busy,int direction) {
        if(goal.y()-y<5.9 || goal.y()-y>8.1) return null;
        var first=Mantle.find(map,body,width,height,x,y,z,x+5*dx(direction),y+4,z+5*dz(direction),lift,g,busy);
        if(first==null) return null;
        Cell mid=first.top();
        if(goal.y()-mid.y()<3 || goal.y()-mid.y()>4) return null;
        for(int d=0;d<4;d++) {
            var second=Mantle.find(map,body,width,height,mid.x()+.5,mid.y(),mid.z()+.5,
                mid.x()+.5+5*dx(d),goal.y(),mid.z()+.5+5*dz(d),lift,g,busy);
            if(second==null || second.top().y()!=goal.y()) continue;
            Cell roof=second.top();
            for(int side=0;side<4;side++) {
                Cell end=new Cell(goal.x()+dx(side),goal.y(),goal.z()+dz(side));
                if(busy.contains(end) || Math.hypot(end.x()-roof.x(),end.z()-roof.z())>5) continue;
                if(body.walkLine(roof.x()+.5,roof.y(),roof.z()+.5,end.x()+.5,end.z()+.5))
                    return new Terrace(first,second,goal);
            }
        }
        return null;
    }

    public static boolean valid(Mantle.Plan plan,BlockSource map,JumpArc body,Set<Cell> busy,double x,double y,double z) {
        return Math.abs(y-plan.base())<=.06 && plan.clear(map,busy)
            && !busy.contains(new Cell(plan.top().x()-plan.dx(),plan.base(),plan.top().z()-plan.dz()))
            && body.walkLine(x-plan.dx()*.001,y,z-plan.dz()*.001,plan.lipX(),plan.lipZ());
    }
}
