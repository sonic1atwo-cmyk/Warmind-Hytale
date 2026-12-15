package dev.warmind.hytale.nav;

import dev.warmind.hytale.bridge.Block;
import dev.warmind.hytale.bridge.BlockSource;

/** Plan against loaded blocks only. Distances refer to feet, not block centres. */
public final class JumpArc {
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
        for(int i=cell(x-radius);i<=cell(x+radius);i++)
            for(int j=cell(z-radius);j<=cell(z+radius);j++)
                for(int k=cell(y+.001);k<=cell(y+height-.001);k++) {
                    Block b=blocks.at(i,k,j);
                    if(!b.bodySafe() || (b.solid() && !b.climbable())) return false;
                }
        return true;
    }
    public boolean supported(double x,double y,double z) {
        for(int i=cell(x-radius);i<=cell(x+radius);i++)
            for(int j=cell(z-radius);j<=cell(z+radius);j++) {
                Block b=blocks.at(i,cell(y-.01),j);
                if(!b.support() || b.climbable() || b.fluid() || "(unknown)".equals(b.id())) return false;
            }
        return true;
    }
    /** Require a real gap or obstacle at the front edge. Never launch on flat ground.
     * speed is observed forward speed. A stationary actor cannot sprint-jump.
     */
    public Launch choose(Profile m,double x,double y,double z,double dx,double dz,
                         double speed,double remaining,PlayerTravel measurements,double nominalTime) {
        if (!(m.sprint<=20 && m.lift<=30 && m.gravity>0 && m.lift>0 && m.walk>0 && m.run>=m.walk && m.sprint>=m.run)
            || Math.abs(Math.hypot(dx,dz)-1)>.001 || !Double.isFinite(speed+remaining+dx+dz)
            || Math.abs(y-Math.rint(y))>.06 || !supported(x,y,z)) return null;
        y=Math.rint(y);
        double ahead=radius+.48;
        int fx=cell(x+dx*ahead),fz=cell(z+dz*ahead);
        Block front=blocks.at(fx,cell(y),fz), below=blocks.at(fx,cell(y)-1,fz);
        if(!front.loaded() || !below.loaded() || front.climbable() || below.climbable()
            || (front.bodySafe() && below.support())) return null;
        int gait=speed>=m.run*.9 ? 2 : speed>=m.walk*.9 ? 1 : 0;
        double cap=gait==2 ? m.sprint : gait==1 ? m.run : m.walk;
        double reach=measurements.limit(gait,cap*nominalTime);
        for(int rise=0;rise<=1;rise++) {
            double time=m.flight(rise);
            if(!(time>0 && time<=3)) continue;
            // Prefer a full-speed landing. Shorten the stride for a narrow platform.
            for(double distance=Math.min(remaining,reach*time/m.flight(0));distance>=ahead+.25;distance-=.125) {
                double endX=x+dx*distance,endZ=z+dz*distance;
                if(!supported(endX,y+rise,endZ) || !open(endX,y+rise,endZ)) continue;
                int samples=(int)Math.ceil(Math.max(distance,m.lift*time)*8);
                boolean ok=true;
                for(int i=0;i<samples;i++) {
                    double u=(double)i/samples,t=time*u;
                    if(!open(x+dx*distance*u,y+m.lift*t-.5*m.gravity*t*t,z+dz*distance*u)) {
                        ok=false;
                        break;
                    }
                }
                if(ok) {
                    double v=distance/time;
                    return new Launch(gait==2?"sprint":gait==1?"run":"walk",
                                      v,m.lift,distance,rise);
                }
            }
        }
        return null;
    }
}
