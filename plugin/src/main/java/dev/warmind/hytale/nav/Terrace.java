package dev.warmind.hytale.nav;

import dev.warmind.hytale.bridge.BlockSource;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import java.util.Set;
import dev.warmind.hytale.nav.VerticalRoute.*;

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

    /** Check one parallel approach lane per probe. The last leg may be stairs or
     * a roof walk around a corner, even when the useful face points away from the player. */
    public static final int LANES=28;
    public static Terrace side(BlockSource map,JumpArc body,Terrain live,double width,double height,
                               double x,double y,double z,Cell goal,double lift,double g,Set<Cell> busy,int lane) {
        int dir=lane%4,k=lane/4, offset=(k%2==0?-1:1)*((k+1)/2);
        int dx=dx(dir),dz=dz(dir),base=(int)Math.round(y);
        if(!(width>0 && width<=.94 && height>=1 && height<=2.65 && g>0 && lift>0)
            || Math.abs(y-base)>.06 || goal.y()-base<3 || goal.y()-base>8) return null;
        for(int distance=1;distance<=5;distance++) {
            int a=(int)Math.floor(x)+dx*distance+dz*offset;
            int b=(int)Math.floor(z)+dz*distance+dx*offset;
            var block=map.at(a,base,b);
            if(!block.loaded()) break;
            if(block.bodySafe() && !block.solid()) continue;
            for(int rise=3;rise<=4 && rise<=goal.y()-base;rise++) {
                Cell top=new Cell(a,base+rise,b);
                var plan=new Mantle.Plan(top,base,dx,dz,width/2,height);
                if(rise>plan.reach()+lift*lift/(2*g) || !valid(plan,map,body,busy,x,y,z)) continue;
                for(int i=0;i<4;i++) {
                    Cell exit=new Cell(goal.x()+dx(i),goal.y(),goal.z()+dz(i));
                    if(walk(live,top,exit,busy,true) || walk(live,top,exit,busy,false))
                        return new Terrace(plan,null,goal);
                }
            }
            break;
        }
        return null;
    }

    // Verify a short walk with up to one turn. Let normal pursuit steer after touchdown.
    private static boolean walk(Terrain live,Cell start,Cell end,Set<Cell> busy,boolean xFirst) {
        int length=Math.abs(start.x()-end.x())+Math.abs(start.z()-end.z());
        if(length>10 || end.y()-start.y()>length || busy.contains(end) || !live.floor(end)) return false;
        Cell p=start;
        for(int i=0;i<length;i++) {
            boolean moveX=xFirst ? p.x()!=end.x() : p.z()==end.z();
            int a=p.x()+(moveX?Integer.signum(end.x()-p.x()):0);
            int b=p.z()+(moveX?0:Integer.signum(end.z()-p.z()));
            Cell next=new Cell(a,p.y(),b);
            if(!live.floor(next)) next=new Cell(a,p.y()+1,b);
            if(next.y()>end.y() || !live.floor(next) || busy.contains(next) || !live.clear(p,next,Move.WALK)) return false;
            p=next;
        }
        return p.equals(end);
    }

    public static boolean valid(Mantle.Plan plan,BlockSource map,JumpArc body,Set<Cell> busy,double x,double y,double z) {
        return plan!=null && Math.abs(y-plan.base())<=.06 && plan.clear(map,busy)
            && !busy.contains(new Cell(plan.top().x()-plan.dx(),plan.base(),plan.top().z()-plan.dz()))
            && body.walkLine(x-plan.dx()*.001,y,z-plan.dz()*.001,plan.lipX(),plan.lipZ());
    }
}
