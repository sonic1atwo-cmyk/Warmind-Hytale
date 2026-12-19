package dev.warmind.hytale.nav;

import dev.warmind.hytale.bridge.BlockSource;
import dev.warmind.hytale.nav.VerticalRoute.*;
import java.util.*;

/** Compare a straight gap followed by a grounded pull-up against a safe walking path.
 * Geometry only. No knowledge of test worlds, course names or checkpoint coordinates. */
public final class ChaseChoice {
    public enum Route { SEARCH, JUMP, RAMP, WAIT }
    public record Shortcut(JumpArc.Launch launch,Mantle.Plan grip,double seconds) {}
    public final Cell start,target,edge;
    public final int dx,dz;
    private final VerticalRoute walk;
    public Route route=Route.SEARCH;
    public String rejected="";
    public double seconds,age;
    public int step;
    public boolean announced;
    public static boolean faster(double next,double current) {
        return Double.isFinite(next) && (next<=.85*current || next+.5<=current);
    }
    private Shortcut shortcut;
    private java.util.function.Supplier<Shortcut> pending;

    private ChaseChoice(Cell start,Cell target,Cell edge,int dx,int dz,Terrain terrain,Set<Cell> occupied,java.util.function.Supplier<Shortcut> probe) {
        this.start=start; this.target=target; this.edge=edge; this.dx=dx; this.dz=dz;
        this.pending=probe;
        // The nearest side of a rooftop target may be over air. Prefer a free
        // adjacent stance with an approach from this side of the gap.
        Cell goal=null;
        for(int i=0;i<4;i++) {
            int a=i==0?-dx:i==1?dz:i==2?-dz:dx;
            int b=i==0?-dz:i==1?dx:i==2?-dx:dz;
            Cell candidate=new Cell(target.x()+a,target.y(),target.z()+b);
            if(occupied.contains(candidate) || !terrain.floor(candidate)) continue;
            if(goal==null) goal=candidate;
            if(i==0 || terrain.floor(new Cell(candidate.x()-dx,candidate.y(),candidate.z()-dz))) {
                goal=candidate;
                break;
            }
        }
        if(goal==null) goal=new Cell(target.x()-dx,target.y(),target.z()-dz);
        // The existing controller owns ladders and damaging drops. Only price walkable detours here.
        final Cell destination=goal;
        Terrain walking=new Terrain() {
            public boolean floor(Cell c){return !c.equals(target) && (!c.equals(destination) || !occupied.contains(c)) && terrain.floor(c);}
            public boolean ladder(Cell c){return false;}
            public boolean clear(Cell p,Cell q,Move m){return m==Move.WALK && terrain.clear(p,q,m);}
            public double damage(Cell p,Cell q){return Double.NaN;}
        };
        walk=new VerticalRoute(walking,start,goal,1,0,256);
    }

    /** Link the graph, deferred probe and comparator during plugin setup.
     * Entirely in memory, with no live world or player measurements. */
    public static void warmup() {
        var air=new dev.warmind.hytale.bridge.Block(true,false,true,false,false,0,"air");
        var stone=new dev.warmind.hytale.bridge.Block(true,true,false,false,false,0,"stone");
        BlockSource blocks=(x,y,z)->y<(x>=6?3:x==2?-2:0)?stone:air;
        var terrain=new WorldTerrain(blocks,new dev.warmind.hytale.bridge.Actor("Walk",.6,1.8,1,3,32,70,70,0,true));
        var profile=new JumpArc.Profile(1.65,5.5,7,11.28,32);
        var choice=begin(blocks,terrain,new Cell(0,0,0),new Cell(7,3,0),.6,1.8,profile,
            PlayerTravel.of(new Object()),.67,profile.lift(),Set.of(),false);
        if(choice!=null) choice.advance(3,profile.run());
    }

    public static ChaseChoice begin(BlockSource map,Terrain terrain,Cell start,Cell target,
                                    double width,double height,JumpArc.Profile profile,PlayerTravel travel,
                                    double nominal,double lift,Set<Cell> occupied,boolean avoidJump) {
        int vx=target.x()-start.x(),vz=target.z()-start.z(),rise=target.y()-start.y();
        int span=Math.max(Math.abs(vx),Math.abs(vz));
        if(rise<3 || rise>4 || span<5 || span>14 || Math.min(Math.abs(vx),Math.abs(vz))>1
            || !terrain.floor(start)) return null;
        int dx=Math.abs(vx)==span?Integer.signum(vx):0,dz=dx==0?Integer.signum(vz):0;
        for(int i=1;i<=Math.min(5,span-2);i++) {
            Cell c=new Cell(start.x()+dx*i,start.y(),start.z()+dz*i);
            if(terrain.floor(c)) continue;
            var below=map.at(c.x(),c.y()-1,c.z());
            if(!below.loaded() || !below.bodySafe() || below.support() || below.climbable() || !map.at(c.x(),c.y(),c.z()).bodySafe()) return null;
            Cell edge=new Cell(c.x()-dx,c.y(),c.z()-dz);
            java.util.function.Supplier<Shortcut> s=avoidJump || i<2?null:()->probe(map,edge.x()+.5,edge.y(),edge.z()+.5,dx,dz,target,
                width,height,profile,travel,nominal,lift,profile.run(),occupied);
            return new ChaseChoice(start,target,edge,dx,dz,terrain,Set.copyOf(occupied),s);
        }
        return null;
    }

    /** Re-run at the actual takeoff, with current speed, current terrain and current occupants. */
    public static Shortcut probe(BlockSource map,double x,double y,double z,int dx,int dz,Cell goal,
                                 double w,double h,JumpArc.Profile profile,PlayerTravel travel,double nominal,
                                 double lift,double speed,Set<Cell> occupied) {
        var body=new JumpArc(map,w,h);
        double remaining=(goal.x()+.5-x)*dx+(goal.z()+.5-z)*dz;
        var jump=body.choose(profile,x,y,z,dx,dz,speed,remaining,travel,nominal,0,lift);
        if(jump==null || jump.rise()!=0 || speed<profile.walk()*.9) return null;
        double ax=x+dx*jump.distance(),az=z+dz*jump.distance();
        if(occupied.contains(new Cell((int)Math.floor(ax),(int)Math.round(y),(int)Math.floor(az)))) return null;
        var ledge=Mantle.find(map,body,w,h,ax,y,az,goal.x()+.5,goal.y(),goal.z()+.5,lift,profile.gravity(),occupied);
        if(ledge==null || ledge.dx()!=dx || ledge.dz()!=dz || ledge.top().y()!=goal.y()) return null;
        double walk=Math.hypot(ledge.lipX()-ax,ledge.lipZ()-az)
            +Math.hypot(ledge.top().x()-goal.x(),ledge.top().z()-goal.z());
        return new Shortcut(jump,ledge,profile.flight(0)+walk/profile.run()+(ledge.rise()==3?.83:1));
    }

    /** Called only at a grounded decision point, never to steer an active jump. */
    public boolean needsReplan(Cell goal) { return !target.equals(goal) || age>8; }

    /** Restart a paused walk only on a fully supported level segment. */
    public static double rampScale(JumpArc body,double x,double y,double z,Cell end,
                                   double stationary,double run,double dt) {
        if(stationary<.4 || Math.abs(y-end.y())>.06 || !(run>0)) return 0;
        double d=Math.hypot(end.x()+.5-x,end.z()+.5-z);
        if(d<=.3 || d>1.6 || !body.walkLine(x,y,z,end.x()+.5,end.z()+.5)) return 0;
        return Math.min(run/d,JumpArc.footingScale(d,dt));
    }

    public int polls(){return walk.polls();}
    public List<Step> steps(){return walk.steps();}
    public Route advance(int count,double run) {
        if(route!=Route.SEARCH) return route;
        if(count<=0) return route;
        if(pending!=null) {
            shortcut=pending.get();
            pending=null;
            if(--count==0) return route;
        }
        var result=walk.advance(count);
        if(result==Result.SEARCHING) return route;
        double ramp=result==Result.FOUND?(walk.steps().size()+1)/run:Double.POSITIVE_INFINITY;
        double direct=shortcut==null?Double.POSITIVE_INFINITY:shortcut.seconds()+
            Math.hypot(edge.x()-start.x(),edge.z()-start.z())/run;
        if(faster(direct,ramp)) {
            seconds=direct; rejected=Double.isFinite(ramp)?"RAMP:slower":"RAMP:"+result;
            return route=Route.JUMP;
        }
        if(Double.isFinite(ramp)) {
            seconds=ramp; rejected=shortcut==null?"JUMP:unavailable":"JUMP:small_gain";
            return route=Route.RAMP;
        }
        rejected="JUMP:unavailable|RAMP:"+result;
        return route=Route.WAIT;
    }
}
