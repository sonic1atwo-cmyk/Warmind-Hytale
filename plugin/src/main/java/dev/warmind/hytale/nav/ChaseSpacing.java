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
        int ahead=0;
        double dist=.7;
        for(Peer other:peers) {
            double d=Math.hypot(self.x-other.x,self.z-other.z);
            if(other.id<self.id && d<.7) ahead++;
            if(other.id<self.id && d<dist) { nearest=other; dist=d; }
        }
        if(nearest==null || Math.hypot(dx,dz)<.99) return null;
        double sign=(self.x-nearest.x)*dz-(self.z-nearest.z)*dx<0?-1:1;
        // When three centres coincide, the two yielding actors must not
        // choose the same exit. Try diagonals for narrow stair landings.
        boolean second=dist<.2 && (ahead&1)==0;
        if(dist<.2) sign=1;
        Offset first=null,secondExit=null;
        double spread=.7;
        var options=dist<.2 && peers.size()>1 ? new java.util.ArrayList<Offset>() : null;
        for(int i=0;i<8;i++) {
            double side=(i%2==0?sign:-sign)*(i<2?1:i<6?Math.sqrt(.5):0);
            double along=i<2?0:i<4?-Math.sqrt(.5):i<6?Math.sqrt(.5):i==6?-1:1;
            double a=dz*side+dx*along,b=-dx*side+dz*along;
            double x=self.x+a*.78,z=self.z+b*.78;
            Cell end=new Cell((int)Math.floor(x),(int)Math.round(y),(int)Math.floor(z));
            if(occupied.contains(end) || !terrain.floor(end) || !body.walkLine(self.x,y,self.z,x,z)) continue;
            boolean safe=true;
            for(Peer other:peers) {
                double vx=other.x-self.x,vz=other.z-self.z;
                double t=Math.max(0,Math.min(.78,vx*a+vz*b));
                if(Math.hypot(other.x-x,other.z-z)<.7 ||
                   (Math.hypot(vx,vz)>=.2 && Math.hypot(vx-t*a,vz-t*b)<Math.min(.6,Math.hypot(vx,vz))-.01)) {
                    safe=false; break;
                }
            }
            if(!safe) continue;
            var candidate=new Offset(x-self.x,z-self.z);
            if(options==null) return candidate;
            if(first==null) first=candidate;
            for(var previous:options) {
                double gap=Math.hypot(previous.x-candidate.x,previous.z-candidate.z);
                if(gap>spread) { spread=gap; first=previous; secondExit=candidate; }
            }
            options.add(candidate);
            if(spread>=1.55) break;
        }
        return second?secondExit:first;
    }
}
