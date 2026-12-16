package dev.warmind.hytale.nav;

import dev.warmind.hytale.telemetry.Telemetry;

import java.util.*;

/** Per-world measurements. Only flat, unassisted jumps with a stable takeoff gait. */
public final class PlayerTravel {
    private PlayerTravel() {}
    private static final Map<Object,PlayerTravel> worlds=new WeakHashMap<>();
    public static synchronized PlayerTravel of(Object world){
        return worlds.computeIfAbsent(world,k->new PlayerTravel());
    }
    private static final class Track {
        double x,y,z,time,high,climbStart,climbTime;
        boolean ready,air,climb;
        int gait;
    }
    private final Map<Object,Track> tracks=new WeakHashMap<>();
    private static final class History {
        private final double[] samples=new double[20];
        private int next,count;
        private double median;
        void add(double value) {
            samples[next]=value;
            next=(next+1)%samples.length;
            count=Math.min(count+1,samples.length);
            double[] sorted=Arrays.copyOf(samples,count);
            Arrays.sort(sorted);
            median=(sorted[(count-1)/2]+sorted[count/2])/2;
        }
        double capped(double bound) { return count==0?bound:Math.min(bound,median); }
    }
    private final History[] range={new History(),new History(),new History()};
    private final History peak=new History(), ladder=new History();
    public double lift(double gravity,double fallback) {
        return Math.min(fallback,Math.sqrt(2*gravity*peak.capped(Double.POSITIVE_INFINITY)));
    }
    /** Preserve the configured player arc for ledges. Short sampled jumps still
     * cap ordinary jumps but should not disable a full-force takeoff. */
    static double ledgeLift(double gravity,double configured) {
        if(!(gravity>0 && configured>0 && configured<=30)) return 0;
        double peak=configured*configured/(2*gravity);
        return peak<1.95 ? 0 : Math.min(configured*1.03,Math.sqrt(2*gravity*2.1));
    }
    public double ladderSpeed(double fallback){return ladder.capped(fallback);}
    // A short or interrupted first sprint is not a reliable estimate of full range.
    double launchRange(int gait,double fallback) {
        return range[gait].count<3 ? fallback : limit(gait,fallback);
    }
    public double limit(int gait,double fallback){return range[gait].capped(fallback);}
    public void observe(Object id,boolean eligible,boolean onGround,boolean jumping,boolean climbing,int gait,double x,double y,double z,double dt) {
        if(!eligible || !(dt>0 && dt<.25)) {
            tracks.remove(id);
            return;
        }
        Track a=tracks.computeIfAbsent(id,k->new Track());
        if(climbing) {
            if(!a.climb){ a.climbStart=y; a.climbTime=0; }
            else a.climbTime+=dt;
            a.climb=true; a.ready=a.air=false;
            if(a.climbTime>.4 && y-a.climbStart>1) {
                double v=(y-a.climbStart)/a.climbTime;
                if(v>0 && v<12) ladder.add(v);
            }
            return;
        }
        a.climb=false;
        if(!onGround) {
            if(!a.air && a.ready && (jumping || y>a.y+.03)) a.air=true;
            if(a.air){a.high=Math.max(a.high,y-a.y);a.time+=dt;}
            a.ready=false;
            return;
        }
        if(a.air) {
            double travel=Math.hypot(x-a.x,z-a.z);
            if(Math.abs(y-a.y)<.15 && a.high>.4 && a.high<3 && a.time>.2 && a.time<1.5
               && travel>.5 && travel<10 && a.gait>=0) {
                peak.add(a.high);
                range[a.gait].add(travel);
                Telemetry.emit("player_jump","gait",a.gait,"distance",travel,"height",a.high,"seconds",a.time);
            }
        }
        a.gait=gait;
        a.ready=true; a.air=false; a.high=a.time=0; a.x=x;a.y=y;a.z=z;
    }
}
