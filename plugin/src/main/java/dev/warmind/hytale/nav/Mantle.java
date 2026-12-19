package dev.warmind.hytale.nav;

import dev.warmind.hytale.bridge.Block;
import dev.warmind.hytale.bridge.BlockSource;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import java.util.Set;

/** Short, face-on pursuit mantles. Dimensions in blocks, time in seconds. */
public final class Mantle {
    private Mantle() {}
    // Model and controller checks are separate. Exclude special roles sharing humanoid rigs.
    public static boolean eligibleRole(String name) {
        if(name==null || name.endsWith("_Head") || name.contains("Turret") || name.contains("Gobliterator")
            || name.contains("Boss") || name.contains("Mounted") || name.contains("Horse")) return false;
        return true;
    }
    private static boolean solid(Block b) {
        return b.loaded() && b.support() && !b.fluid() && !b.climbable() && !"(unknown)".equals(b.id());
    }
    private static boolean empty(Block b) {
        return b.bodySafe() && !b.solid() && !b.climbable();
    }
    public record Plan(Cell top,int base,int dx,int dz,double radius,double height) {
        public int rise(){return top.y()-base;}
        public double lipX(){return top.x()+.5-dx*(.5+radius+.045);}
        public double lipZ(){return top.z()+.5-dz*(.5+radius+.045);}
        public double reach(){return Math.min(2.15,height+.30);}
        public boolean clear(BlockSource blocks,Set<Cell> occupied) {
            int x=top.x(),z=top.z(),fx=x-dx,fz=z-dz;
            if(occupied.contains(top) || !solid(blocks.at(fx,base-1,fz))) return false;
            for(int h=base;h<top.y()+height+.16;h++) {
                if(!empty(blocks.at(fx,h,fz))) return false;
                Block b=blocks.at(x,h,z);
                if(h<top.y()?!solid(b):!empty(b)) return false;
            }
            return true;
        }
        public boolean inReach(double x,double y,double z) {
            return y>base+.4 && y<=top.y() && top.y()-y<=reach() &&
                   Math.hypot(x-lipX(),z-lipZ())<=.17;
        }
        public boolean landed(double x,double y,double z,boolean ground) {
            return ground && Math.abs(y-top.y())<.09 && Math.floor(x)==top.x() && Math.floor(z)==top.z();
        }
    }

    /** An actor entering the landing during a climb is transient. Keep the
     * interrupted top out of the next grounded search, then allow it again. */
    public static final class Retry {
        private Cell top;
        private double remaining;
        public void blocked(Cell cell) { top=cell; remaining=.85; }
        public void tick(double dt) { if(top!=null && (remaining-=dt)<=0) top=null; }
        public void clear() { top=null; }
        public boolean active() { return top!=null; }
        public Set<Cell> avoid(Set<Cell> busy) {
            if(top==null || busy.contains(top)) return busy;
            var copy=new java.util.HashSet<>(busy);
            copy.add(top);
            return copy;
        }
    }

    /** Give ordinary jumps and ladders priority. Approach from a walkable floor only. */
    public static Plan find(BlockSource blocks, JumpArc body,double width,double height,
                            double x,double y,double z,double tx,double ty,double tz,
                            double lift,double gravity,Set<Cell> occupied) {
        return find(blocks,body,width,height,x,y,z,tx,ty,tz,lift,gravity,occupied,0,0);
    }

    public static Plan find(BlockSource blocks,JumpArc body,double width,double height,
                            double x,double y,double z,double tx,double ty,double tz,
                            double lift,double gravity,Set<Cell> occupied,double halfX,double halfZ) {
        int base=(int)Math.round(y);
        if(!(width>0 && width<=.94 && height>=1 && height<=2.65 && gravity>0 && lift>0)
            || Math.abs(y-base)>.06 || ty-base<2.8) return null;
        double vx=tx-x,vz=tz-z;
        for(int pass=0;pass<4;pass++) {
            boolean alongX=(Math.abs(vx)>=Math.abs(vz))==(pass%2==0);
            int sign=(alongX?vx:vz)<0?-1:1;
            // A narrow chaser can even be closer to the wall than the target's centre.
            if(pass>=2) sign=-sign;
            int dx=alongX?sign:0,dz=alongX?0:sign;
            double toward=dx*vx+dz*vz;
            double radius=Math.min(.5,alongX?halfX:halfZ);
            if(!(toward+radius>0)) continue;
            for(int i=1;i<=5;i++) {
                int a=(int)Math.floor(x)+i*dx,b=(int)Math.floor(z)+i*dz;
                // A target anywhere above the wall may be almost parallel to its face.
                double outside=(a+.5-tx)*dx+(b+.5-tz)*dz-.5;
                if(outside>0) {
                    // Only extend the plane when the footprint overlaps actual rim support.
                    if(outside>=radius || Math.abs(ty-Math.round(ty))>.06) break;
                    int sx=alongX?a:(int)Math.floor(tx),sz=alongX?(int)Math.floor(tz):b;
                    if(!solid(blocks.at(sx,(int)Math.round(ty)-1,sz))) break;
                }
                Block face=blocks.at(a,base,b);
                if(empty(face)) continue;
                if(!solid(face)) break;
                int side=(dx!=0?vz:vx)>=0?1:-1;
                for(int lane=0;lane<3;lane++) {
                    int offset=lane==0?0:lane==1?side:-side;
                    int cx=a+offset*Math.abs(dz),cz=b+offset*Math.abs(dx);
                    int top=base;
                    while(top<=base+4 && solid(blocks.at(cx,top,cz))) top++;
                    if(top-base<3 || top-base>4 || top>ty+.25) continue;
                    Plan p=new Plan(new Cell(cx,top,cz),base,dx,dz,width/2,height);
                    if(p.rise()>p.reach()+lift*lift/(2*gravity) || !p.clear(blocks,occupied)) continue;
                    // Never approach through another actor in the adjacent takeoff lane.
                    if(offset!=0 && occupied.contains(new Cell(cx-dx,base,cz-dz))) continue;
                    if(body.walkLine(x-dx*.001,y,z-dz*.001,p.lipX(),p.lipZ())) return p;
                }
                break;
            }
        }
        return null;
    }

    /** Bound the final correction even if no further input arrives. */
    public static double alignScale(double distance,double dt) {
        if(distance<=.13 || distance>.65) return 0;
        return Math.min(1.8/distance,JumpArc.footingScale(distance,dt));
    }

    /** ActionAttack tests isExecutingAttack before starting a swing. Our own short
     * timer also makes that true, so distinguish it from an existing attack.
     * Renew only on consecutive ticks for the same combat component. */
    public static final class AttackGate {
        public static final double PAUSE=.35; // longer than the maximum accepted tick (.25)
        private Object owner;
        private boolean armed;
        private double held;
        public void tick() {
            if(!armed) owner=null;
            armed=false;
        }
        public boolean allow(Object component,boolean busy,double dt) {
            if(component==null || (busy && component!=owner)) {
                owner=null;
                held+=dt;
                return false;
            }
            owner=component;
            armed=true;
            return true;
        }
        public double takeHeld() { double result=held; held=0; return result; }
    }

    public enum Phase { JUMP, PULL, OVER, LANDED, ABORT }
    public record Motion(Phase phase,double vx,double vy,double vz) {
        static Motion stop(Phase phase){return new Motion(phase,0,0,0);}
    }
    /** The jump is ballistic. Pulling starts only once the hands reach the rim.
     * Cross the wall plane only after the feet clear it. */
    public static Motion advance(Plan p,Phase phase,double x,double y,double z,boolean grounded,double age) {
        if(age>2.1 || y<p.base()-.12 || y>p.top().y()+.45) return Motion.stop(Phase.ABORT);
        if(phase==Phase.JUMP) {
            if(!grounded && p.inReach(x,y,z)) phase=Phase.PULL;
            else return Motion.stop(age>.65 || (grounded && age>.12)?Phase.ABORT:Phase.JUMP);
        }
        if(phase==Phase.PULL) {
            if(Math.hypot(x-p.lipX(),z-p.lipZ())>.23) return Motion.stop(Phase.ABORT);
            if(y<p.top().y()+.025) return new Motion(phase,(p.lipX()-x)*6,
                Math.min(4.2,1.4+6*(p.top().y()+.03-y)),(p.lipZ()-z)*6);
            phase=Phase.OVER;
        }
        if(phase!=Phase.OVER) return Motion.stop(Phase.ABORT);
        if(p.landed(x,y,z,grounded)) return Motion.stop(Phase.LANDED);
        double vx=p.top().x()+.5-x,vz=p.top().z()+.5-z;
        if(Math.hypot(vx,vz)>1.2 || y<p.top().y()-.08) return Motion.stop(Phase.ABORT);
        double scale=Math.min(9,4/Math.max(.01,Math.hypot(vx,vz)));
        // Reapplying velocity can cancel gravity. Settle only once the feet are over
        // the support cell and keep requiring real controller contact for LANDED.
        double up=Math.hypot(vx,vz)>.32?Math.min(1.2,(p.top().y()+.09-y)*10):-1.2;
        return new Motion(phase,vx*scale,up,vz*scale);
    }
}
