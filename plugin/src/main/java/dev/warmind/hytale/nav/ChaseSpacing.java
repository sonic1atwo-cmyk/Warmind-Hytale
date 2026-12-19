package dev.warmind.hytale.nav;

import java.util.List;
import dev.warmind.hytale.nav.VerticalRoute.Cell;

/** Only the yielding chaser moves. Never move an actor off supported terrain. */
public final class ChaseSpacing {
    private ChaseSpacing() {}
    public record Peer(long id,double x,double z) {}
    public record Offset(double x,double z) {}

    public static Offset choose(Peer self,double y,double dx,double dz,List<Peer> peers,JumpArc body,
                                VerticalRoute.Terrain terrain,java.util.Set<Cell> occupied) {
        Peer nearest=null;
        double dist=.7;
        for(Peer other:peers) {
            double d=Math.hypot(self.x-other.x,self.z-other.z);
            if(other.id<self.id && d<dist) { nearest=other; dist=d; }
        }
        if(nearest==null || Math.hypot(dx,dz)<.99) return null;
        double sign=(self.x-nearest.x)*dz-(self.z-nearest.z)*dx<0?-1:1;
        for(int i=0;i<4;i++) {
            double a=i==0?dz*sign:i==1?-dz*sign:i==2?-dx:dx;
            double b=i==0?-dx*sign:i==1?dx*sign:i==2?-dz:dz;
            double x=self.x+a*.78,z=self.z+b*.78;
            Cell end=new Cell((int)Math.floor(x),(int)Math.round(y),(int)Math.floor(z));
            if(occupied.contains(end) || !terrain.floor(end) || !body.walkLine(self.x,y,self.z,x,z)) continue;
            boolean safe=true;
            for(Peer other:peers) {
                double vx=other.x-self.x,vz=other.z-self.z;
                double t=Math.max(0,Math.min(.78,vx*a+vz*b));
                if(Math.hypot(other.x-x,other.z-z)<.7 ||
                   Math.hypot(vx-t*a,vz-t*b)<Math.min(.6,Math.hypot(vx,vz))-.01) {
                    safe=false; break;
                }
            }
            if(safe) return new Offset(x-self.x,z-self.z);
        }
        return null;
    }
}
