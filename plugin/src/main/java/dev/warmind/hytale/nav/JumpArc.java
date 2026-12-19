package dev.warmind.hytale.nav;

import dev.warmind.hytale.bridge.Block;
import dev.warmind.hytale.bridge.BlockSource;

/** Plan against loaded blocks only. Distances refer to feet, not block centres. */
public final class JumpArc {
    public static double launchLift(double force,double playerGravity,double airGravity) {
        return force*Math.sqrt(airGravity/playerGravity);
    }

    public record Profile(double walk, double run, double sprint, double lift, double gravity) {
        public double flight(double rise) {
            double discriminant=lift*lift-2*gravity*rise;
            return discriminant<=0 ? 0 : (lift+Math.sqrt(discriminant))/gravity;
        }
    }
    public record Launch(String gait,double speed,double lift,double distance,double rise) {}
    private final BlockSource blocks;
    private final double radius,height;
    public JumpArc(BlockSource blocks,double width,double height) {
        this.blocks=blocks;
        radius=width/2;
        this.height=height;
    }
    static int cell(double x){ return (int)Math.floor(x); }
    public boolean open(double x,double y,double z) {
        // A face exactly tangent to the hitbox is not inside it.
        double extent=Math.max(0,radius-1e-7);
        for(int i=cell(x-extent);i<=cell(x+extent);i++)
            for(int j=cell(z-extent);j<=cell(z+extent);j++)
                for(int k=cell(y+.001);k<=cell(y+height-.001);k++) {
                    Block b=blocks.at(i,k,j);
                    if(!b.bodySafe() || (b.solid() && !b.climbable())) return false;
                }
        return true;
    }
    /** Bound the horizontal correction by run speed and the distance to the
     * support centre under the controller's .82 ground retention per 1/60 s. */
    public static double footingScale(double distance,double dt) {
        if(!(distance>0 && dt>0 && dt<.25)) return 0;
        return Math.min(5.5/distance,(1-Math.pow(.82,60*dt))/dt);
    }

    /** A stopped chaser may still be centred on solid ground with toes over air.
     * Moving to the centre only shrinks the footprint outside this cell. */
    public VerticalRoute.Cell rimFooting(double x,double y,double z,VerticalRoute.Terrain terrain,
                                         java.util.Set<VerticalRoute.Cell> occupied) {
        int level=cell(y+.01);
        if(Math.abs(y-level)>.06 || !(radius>0 && radius<=.47) || supported(x,y,z)) return null;
        var here=new VerticalRoute.Cell(cell(x),level,cell(z));
        if(occupied.contains(here) || !terrain.floor(here) || terrain.ladder(here)
            || !supported(here.x()+.5,y,here.z()+.5) || !open(x,y,z)) return null;
        for(int i=cell(x-radius);i<=cell(x+radius);i++)
            for(int j=cell(z-radius);j<=cell(z+radius);j++) {
                Block b=blocks.at(i,level-1,j);
                if(!b.loaded() || b.fluid() || b.climbable() || b.damage()>0 ||
                   "(unknown)".equals(b.id()) || (!b.support() && !b.bodySafe())) return null;
            }
        return here;
    }

    /** Find the nearest safe floor actually overlapping the feet when the
     * centre cell is unsupported. The straight correction only increases that
     * overlap. Never treat an adjacent floor across a gap as our own. */
    public VerticalRoute.Cell footing(double x,double y,double z,VerticalRoute.Terrain terrain,
                                       java.util.Set<VerticalRoute.Cell> occupied) {
        int level=cell(y+.01);
        if(Math.abs(y-level)>.06 || !(radius>0 && radius<=.5)) return null;
        var here=new VerticalRoute.Cell(cell(x),level,cell(z));
        if(terrain.floor(here) || terrain.ladder(here)) return null;
        VerticalRoute.Cell best=null;
        double nearest=Double.POSITIVE_INFINITY;
        for(int i=cell(x-radius+.001);i<=cell(x+radius-.001);i++)
            for(int j=cell(z-radius+.001);j<=cell(z+radius-.001);j++) {
                var c=new VerticalRoute.Cell(i,level,j);
                if(c.equals(here) || occupied.contains(c) || !terrain.floor(c)) continue;
                double dx=i+.5-x,dz=j+.5-z,d=Math.hypot(dx,dz);
                if(d>=nearest) continue;
                boolean clear=true;
                for(int n=0;n<=12;n++)
                    if(!open(x+dx*n/12,y,z+dz*n/12)) { clear=false; break; }
                if(clear) { best=c; nearest=d; }
            }
        return best;
    }

    public boolean supported(double x,double y,double z) {
        for(int i=cell(x-radius);i<=cell(x+radius);i++)
            for(int j=cell(z-radius);j<=cell(z+radius);j++) {
                Block b=blocks.at(i,cell(y-.01),j);
                if(!b.support() || b.climbable() || b.fluid() || "(unknown)".equals(b.id())) return false;
            }
        return true;
    }
    /** Find a level crossing before native steering takes a downhill detour.
     * This only selects a heading. Actual takeoff still uses measured speed. */
    public boolean gapAhead(Profile m,double x,double y,double z,double dx,double dz,
                            double distance,PlayerTravel travel,double nominalTime) {
        if(distance<2 || Math.abs(y-Math.rint(y))>.06 || !supported(x,y,z)) return false;
        int floor=cell(y+.01)-1;
        for(double d=.25;d<=Math.min(3,distance);d+=.25) {
            Block under=blocks.at(cell(x+dx*d),floor,cell(z+dz*d));
            if(!under.loaded() || under.climbable() || under.fluid() || under.damage()>0) return false;
            if(under.support()) continue;
            if(!under.bodySafe()) return false;
            double run=Math.max(0,d-radius-.4);
            for(double t=0;t<run;t+=.2)
                if(!open(x+dx*t,y,z+dz*t) || !supported(x+dx*t,y,z+dz*t)) return false;
            Launch projected=choose(m,x+dx*run,y,z+dz*run,dx,dz,m.run,distance-run,travel,nominalTime,0);
            return projected!=null && projected.rise()==0 && projected.distance()+run>d;
        }
        return false;
    }

    /** Look for a clear takeoff toward an elevated target before accepting
     * a sideways detour. Only project over supported, unobstructed ground. */
    public boolean ledgeAhead(Profile m,double x,double y,double z,double dx,double dz,
                              double distance,PlayerTravel travel,double nominal,double rise,double lift) {
        if(rise<1.95 || rise>2.25 || distance<1 || Math.abs(y-Math.rint(y))>.06) return false;
        for(double d=0;d<=Math.min(3.5,distance-1);d+=.20) {
            double ax=x+d*dx,az=z+d*dz;
            if(!open(ax,y,az) || !supported(ax,y,az)) return false;
            int px=cell(ax+dx*1.75),pz=cell(az+dz*1.75);
            if(!blocks.at(px,cell(y),pz).support() || !blocks.at(px,cell(y)+1,pz).support()) continue;
            Launch a=choose(m,ax,y,az,dx,dz,m.run,distance-d,travel,nominal,rise,lift);
            if(a!=null && a.rise()==2) return true;
        }
        return false;
    }

    public record RunUp(double x,double z,double dx,double dz) {
        public boolean aligned(double ux,double uz,double rise) {
            return dx*ux+dz*uz>.95 && rise>=1.95 && rise<=2.25;
        }
    }

    /** Recover only at the face of a two-block obstacle. Check the entire retreat
     * and a feasible forward arc before giving up any ground. */
    public RunUp backUp(Profile m,double x,double y,double z,double dx,double dz,double distance,
                        PlayerTravel travel,double nominal,double rise,double lift) {
        if(rise<1.95 || rise>2.25 || distance<1 || Math.abs(y-Math.rint(y))>.06) return null;
        int fx=cell(x+dx*(radius+.55)),fz=cell(z+dz*(radius+.55));
        if(!blocks.at(fx,cell(y+.01),fz).support() || !blocks.at(fx,cell(y+.01)+1,fz).support()) return null;
        for(double back:new double[]{2.6,2.2,1.8}) {
            double ax=x-dx*back,az=z-dz*back;
            if(walkLine(x,y,z,ax,az) && ledgeAhead(m,ax,y,az,dx,dz,distance+back,travel,nominal,rise,lift))
                return new RunUp(ax,az,dx,dz);
        }
        // At a corner the direct retreat can leave the launch line nearly
        // parallel to the wall. Move out and along the face toward the target.
        if(Math.min(Math.abs(dx),Math.abs(dz))>.15) {
            for(int axis=0;axis<2;axis++) {
                double nx=axis==0?Math.signum(dx):0,nz=axis==1?Math.signum(dz):0;
                int wx=cell(x+nx*(radius+.4)),wz=cell(z+nz*(radius+.4));
                if(!blocks.at(wx,cell(y+.01),wz).support() ||
                   !blocks.at(wx,cell(y+.01)+1,wz).support()) continue;
                for(double side:new double[]{2,1,0}) {
                    double ax=x-2*nx+side*Math.abs(nz)*Math.signum(dx);
                    double az=z-2*nz+side*Math.abs(nx)*Math.signum(dz);
                    double ux=x+dx*distance-ax,uz=z+dz*distance-az,len=Math.hypot(ux,uz);
                    if(len<1 || !walkLine(x,y,z,ax,az)) continue;
                    ux/=len; uz/=len;
                    double mx=dx+ux,mz=dz+uz,mid=Math.hypot(mx,mz);
                    if(mid<1.91) continue;
                    var plan=new RunUp(ax,az,mx/mid,mz/mid);
                    if(plan.aligned(dx,dz,rise) && plan.aligned(ux,uz,rise) &&
                       ledgeAhead(m,ax,y,az,ux,uz,len,travel,nominal,rise,lift)) return plan;
                }
            }
        }
        return null;
    }

    /** Round the near corner of a ladder when its panel blocks a head-on mount. */
    public record Entry(double cornerX,double cornerZ,double sideX,double sideZ) {}
    public boolean walkLine(double x,double y,double z,double ex,double ez) {
        int samples=Math.max(1,(int)Math.ceil(Math.hypot(ex-x,ez-z)*10));
        for(int i=0;i<=samples;i++) {
            double ax=x+(ex-x)*i/samples,az=z+(ez-z)*i/samples;
            if(!open(ax,y,az) || !supported(ax,y,az)) return false;
        }
        return true;
    }
    public Entry sideEntry(double x,double y,double z,double cx,double cz,int preferred) {
        double rx=x-cx,rz=z-cz;
        int dx=Math.abs(rx)>=Math.abs(rz)?(int)Math.signum(rx):0;
        int dz=dx==0?(int)Math.signum(rz):0;
        if(dx==0 && dz==0) return null;
        for(int side:new int[]{preferred,-preferred}) {
            double sx=cx-dz*side,sz=cz+dx*side;
            if(walkLine(x,y,z,sx+dx,sz+dz) && walkLine(sx+dx,y,sz+dz,sx,sz)
               && walkLine(sx,y,sz,cx,cz)) return new Entry(sx+dx,sz+dz,sx,sz);
        }
        return null;
    }

    /** A short hop clears the last fraction of the lip. The route has already
     * checked health, occupancy and depth. Check the full body through the arc. */
    public static final double HOP_HEIGHT=.75;
    public record Hop(double vx,double vy,double vz,VerticalRoute.Cell target,double distance) {}
    public Hop offLip(double x,double y,double z,VerticalRoute.Step step,double gravity) {
        return offLip(x,y,z,step,gravity,0,h->0);
    }
    /** Prefer player lift, then smaller arcs within the damage already budgeted for this edge. */
    public Hop offLip(double x,double y,double z,VerticalRoute.Step step,double gravity,
                      double playerLift,java.util.function.DoubleUnaryOperator damage) {
        var a=step.from(); var b=step.to();
        int dx=b.x()-a.x(),dz=b.z()-a.z(),depth=a.y()-b.y();
        if(step.move()!=VerticalRoute.Move.DROP || Math.abs(dx)+Math.abs(dz)!=1 ||
           !(gravity>0) || depth<2 || depth>VerticalRoute.SEARCH_DEPTH || Math.abs(y-a.y())>.06) return null;
        double along=(x-a.x()-.5)*dx+(z-a.z()-.5)*dz;
        if(along<0 || along>.5+radius+.001) return null;
        double small=Math.sqrt(2*gravity*HOP_HEIGHT);
        for(double lift=Math.min(playerLift,Math.sqrt(4*gravity));lift>small;lift-=.5) {
            if(damage.applyAsDouble(depth+lift*lift/(2*gravity))<=step.damage()) {
                Hop h=arcTo(x,y,z,b,dx,dz,depth,gravity,lift);
                if(h!=null) return h;
            }
        }
        return along<.32?null:arcTo(x,y,z,b,dx,dz,depth,gravity,small);
    }
    /** Draw once per descent. A narrow landing limits the available stride. */
    public static boolean preferJump(int depth,int roll) {
        int chance=depth<=2?20:depth==3?40:depth==4?60:depth==5?75:90;
        return roll<chance;
    }

    /** The controller keeps its native running speed during an external jump.
     * Use a short supported approach when starting a drop from rest. */
    public static boolean buildMomentum(double along,double speed,double run,double elapsed,double dt) {
        if(!(along>=-.1 && along<.32 && speed>=0 && speed<run && elapsed<.28 && dt>0 && dt<=.06)) return false;
        return along+(speed+1)*dt<.48;
    }

    /** Preserve the approach speed where there is room. The trailing foot can
     * stay supported to half a cell plus radius, so reserve that distance
     * before allocating horizontal travel during the fall. */
    public Hop runOff(double x,double y,double z,VerticalRoute.Step step,double gravity,double run,
                      VerticalRoute.Cell goal,java.util.function.Predicate<VerticalRoute.Cell> freeFloor) {
        var a=step.from(); var b=step.to();
        int dx=b.x()-a.x(),dz=b.z()-a.z(),depth=a.y()-b.y();
        boolean stepDown=step.move()==VerticalRoute.Move.WALK && depth==1;
        if(!(stepDown || (step.move()==VerticalRoute.Move.DROP && depth>=2)) || Math.abs(dx)+Math.abs(dz)!=1 ||
           depth>VerticalRoute.SEARCH_DEPTH || !(gravity>0 && run>0) ||
           Math.abs(y-a.y())>.06) return null;
        double along=(x-a.x()-.5)*dx+(z-a.z()-.5)*dz;
        double side=(z-a.z()-.5)*dx-(x-a.x()-.5)*dz;
        if(along<-.501 || along>.5+radius+.001 || Math.abs(side)+radius>=.49) return null;
        double time=Math.sqrt(2*(y-b.y())/gravity);
        int reach=Math.max(1,Math.min(6,(goal.x()-a.x())*dx+(goal.z()-a.z())*dz));
        int clear=0;
        for(int k=1;k<=reach;k++) {
            var c=new VerticalRoute.Cell(a.x()+k*dx,b.y(),a.z()+k*dz);
            if(!freeFloor.test(c) || !supported(c.x()+.5,b.y(),c.z()+.5)) break;
            boolean safe=true;
            for(int h=b.y();h<=a.y();h++) {
                if(!open(c.x()+.5,h,c.z()+.5)) { safe=false; break; }
            }
            if(!safe) break;
            clear=k;
            if(k-.10-radius*2>=run*time) break;
        }
        if(clear==0) return null;
        double speed=Math.min(run,(clear-.10-radius*2)/time);
        if(!(speed>0 && Double.isFinite(speed))) return null;
        double projected=.5+radius+speed*time;
        int cells=Math.max(1,(int)Math.floor(projected+.5));
        var end=new VerticalRoute.Cell(a.x()+cells*dx,b.y(),a.z()+cells*dz);
        return new Hop(dx*speed,0,dz*speed,end,projected-along);
    }

    /** Extend a routed drop only over a clear, unoccupied continuation toward the goal. */
    public Hop dropJump(double x,double y,double z,VerticalRoute.Step step,double gravity,double playerLift,
                        java.util.function.DoubleUnaryOperator damage,VerticalRoute.Cell goal,
                        java.util.function.Predicate<VerticalRoute.Cell> freeFloor) {
        var a=step.from(); var b=step.to();
        int dx=b.x()-a.x(),dz=b.z()-a.z(),depth=a.y()-b.y();
        double along=(x-a.x()-.5)*dx+(z-a.z()-.5)*dz;
        if(step.move()!=VerticalRoute.Move.DROP || Math.abs(dx)+Math.abs(dz)!=1 ||
           !(gravity>0) || depth<2 || depth>VerticalRoute.SEARCH_DEPTH || Math.abs(y-a.y())>.06 ||
           along<-.1 || along>.5+radius+.001) return null;
        int reach=Math.min(3,(goal.x()-a.x())*dx+(goal.z()-a.z())*dz);
        int clear=1;
        for(int k=2;k<=reach;k++) {
            var end=new VerticalRoute.Cell(a.x()+k*dx,b.y(),a.z()+k*dz);
            if(!freeFloor.test(end) || !walkLine(b.x()+.5,b.y(),b.z()+.5,end.x()+.5,end.z()+.5)) break;
            clear=k;
        }
        double small=Math.sqrt(2*gravity*HOP_HEIGHT);
        for(int k=clear;k>=2;k--) {
            var end=new VerticalRoute.Cell(a.x()+k*dx,b.y(),a.z()+k*dz);
            for(double lift=Math.max(small,Math.min(playerLift,Math.sqrt(4*gravity)));;lift=Math.max(small,lift-.5)) {
                if(damage.applyAsDouble(depth+lift*lift/(2*gravity))<=step.damage()) {
                    Hop hop=arcTo(x,y,z,end,0,0,depth,gravity,lift);
                    if(hop!=null) return hop;
                }
                if(!(lift>small)) break;
            }
        }
        return offLip(x,y,z,step,gravity,playerLift,damage);
    }

    public boolean resumeChase(double x,double y,double z,double dx,double dz,double distance,
                               double rise,double remaining,boolean ranged) {
        return remaining>0 && !ranged && distance>2.5 && Math.abs(rise)<.6 &&
               walkLine(x,y,z,x+dx*1.5,z+dz*1.5);
    }

    private Hop arcTo(double x,double y,double z,VerticalRoute.Cell b,int dx,int dz,int depth,
                      double gravity,double lift) {
        double time=(lift+Math.sqrt(lift*lift+2*gravity*(y-b.y())))/gravity;
        double bias=Math.max(0,.48-radius);
        double ex=b.x()+.5+dx*bias,ez=b.z()+.5+dz*bias;
        if(!supported(ex,b.y(),ez)) return null;
        double vx=(ex-x)/time,vz=(ez-z)/time;
        int samples=(int)Math.ceil((depth+1)*16);
        for(int i=0;i<=samples;i++){
            double t=time*i/samples;
            if(!open(x+vx*t,y+lift*t-.5*gravity*t*t,z+vz*t)) return null;
        }
        return new Hop(vx,lift,vz,b,Math.hypot(ex-x,ez-z));
    }

    /** Require a real gap or obstacle at the front edge. Never launch on flat ground.
     * speed is observed forward speed. A stationary actor cannot sprint-jump.
     */
    public Launch choose(Profile m,double x,double y,double z,double dx,double dz,
                         double speed,double remaining,PlayerTravel measurements,double nominalTime,double targetRise) {
        return choose(m,x,y,z,dx,dz,speed,remaining,measurements,nominalTime,targetRise,m.lift);
    }
    public Launch choose(Profile m,double x,double y,double z,double dx,double dz,
                         double speed,double remaining,PlayerTravel measurements,double nominalTime,
                         double targetRise,double configuredLift) {
        if (!(m.sprint<=20 && m.lift<=30 && m.gravity>0 && m.lift>0 && m.walk>0 && m.run>=m.walk && m.sprint>=m.run)
            || Math.abs(Math.hypot(dx,dz)-1)>.001 || !Double.isFinite(speed+remaining+dx+dz)
            || Math.abs(y-Math.rint(y))>.06 || !supported(x,y,z)) return null;
        y=Math.rint(y);
        double ahead=radius+.48;
        int fx=cell(x+dx*ahead),fz=cell(z+dz*ahead);
        Block front=blocks.at(fx,cell(y),fz), below=blocks.at(fx,cell(y)-1,fz);
        if(!front.loaded() || !below.loaded() || front.climbable() || below.climbable()) return null;
        boolean flat=front.bodySafe() && below.support();
        // A runner can turn away from a gap before the last half block.
        // Start the scan earlier, but never accept a landing before that gap.
        double minLanding=ahead+.25;
        if(flat && speed>=m.walk*.9 && Math.abs(targetRise)<.6) {
            double probe=ahead+.55;
            Block gap=blocks.at(cell(x+dx*probe),cell(y)-1,cell(z+dz*probe));
            if(gap.bodySafe() && !gap.climbable() && !gap.support()) {
                flat=false;
                minLanding=probe+radius;
            }
        }
        double highLift=targetRise>=1.95 ? PlayerTravel.ledgeLift(m.gravity,configuredLift) : 0;
        if(flat && highLift==0) return null;
        int gait=speed>=m.run*.9 ? 2 : speed>=m.walk*.9 ? 1 : 0;
        double cap=gait==2 ? m.sprint : gait==1 ? m.run : m.walk;
        double reach=measurements.launchRange(gait,cap*nominalTime);
        // Start looking before the front edge for a high ledge. At the edge the body
        // would already hit the wall on ascent. Require full landing support above.
        for(int rise=flat?2:0;rise<=(highLift>0?2:1);rise++) {
            Profile arc=rise==2 ? new Profile(m.walk,m.run,m.sprint,highLift,m.gravity) : m;
            double time=arc.flight(rise);
            if(!(time>0 && time<=3)) continue;
            // Prefer a full-speed landing. Shorten the stride for a narrow platform.
            // Short flat hops measure typical travel, not the limit of a full two-block ascent.
            double range=rise==2 ? cap*Math.min(time,nominalTime*time/arc.flight(0)) : Math.min(cap*time,reach*time/arc.flight(0));
            for(double distance=Math.min(remaining,range);distance>=minLanding;distance-=.125) {
                double endX=x+dx*distance,endZ=z+dz*distance;
                if(!supported(endX,y+rise,endZ) || !open(endX,y+rise,endZ)) continue;
                int samples=(int)Math.ceil(Math.max(distance,arc.lift*time)*8);
                boolean ok=true;
                for(int i=0;i<samples;i++) {
                    double u=(double)i/samples,t=time*u;
                    if(!open(x+dx*distance*u,y+arc.lift*t-.5*m.gravity*t*t,z+dz*distance*u)) {
                        ok=false;
                        break;
                    }
                }
                if(ok) {
                    double v=distance/time;
                    return new Launch(gait==2?"sprint":gait==1?"run":"walk",
                                      v,arc.lift,distance,rise);
                }
            }
        }
        return null;
    }
}
