import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import dev.warmind.hytale.bridge.*;
import java.util.Set;

public final class MantleMotionTest {
    static int count;
    static void check(boolean ok,String what) {
        if(!ok) throw new AssertionError(what);
        count++;
    }
    static final Block floor=new Block(true,true,false,false,false,0,"Stone");
    static final Block air=new Block(true,false,true,false,false,0,"air");
    static BlockSource wall(int dx,int dz,int rise) {
        return (x,y,z)->y<0 || (x*dx+z*dz>=3 && y<rise)?floor:air;
    }
    static Mantle.Plan find(BlockSource b,int dx,int dz,int rise) {
        return Mantle.find(b,new JumpArc(b,.6,1.8),.6,1.8,.5,0,.5,.5+5*dx,rise,.5+5*dz,11.28,32,Set.of());
    }
    static void replay(Mantle.Plan p,int fps,boolean gravity) {
        double dt=1.0/fps,x=p.lipX(),z=p.lipZ(),y=0,v=11.28;
        Mantle.Phase phase=Mantle.Phase.JUMP;
        boolean caught=false,ground=false;
        for(int tick=1;tick<=fps*2;tick++) {
            if(phase==Mantle.Phase.JUMP) {y+=v*dt-16*dt*dt; v-=32*dt;}
            var m=Mantle.advance(p,phase,x,y,z,ground,tick*dt);
            phase=m.phase();
            if(phase==Mantle.Phase.LANDED) {check(caught,"land without grip");return;}
            if(phase==Mantle.Phase.ABORT) throw new AssertionError("aborted at "+y);
            if(phase==Mantle.Phase.JUMP) continue;
            if(phase==Mantle.Phase.PULL) {
                if(!caught) check(p.inReach(x,y,z),"caught too early");
                caught=true;
                check(m.vx()==0 && m.vz()==0,"entered wall before clearing it");
            }
            x+=m.vx()*dt; z+=m.vz()*dt;
            y+=m.vy()*dt-(gravity?16*dt*dt:0);
            if(phase==Mantle.Phase.OVER && y<=p.top().y() &&
                Math.hypot(x-p.top().x()-.5,z-p.top().z()-.5)<.5) { y=p.top().y();ground=true; }
        }
        throw new AssertionError("never landed "+fps);
    }
    static void approach(int edge,int sign,int rise,double x,double z,double tx,double tz,int fps) {
        BlockSource b=(a,y,c)->y<0 || (a*sign>=edge*sign && y<rise)?floor:air;
        var body=new JumpArc(b,.6,1.8);
        for(int i=0;i<fps;i++) {
            var plan=Mantle.find(b,body,.6,1.8,x,0,z,tx,rise,tz,11.28,32,Set.of(),.30,.30);
            check(plan!=null,"lost off-axis target");
            double vx=plan.lipX()-x,vz=plan.lipZ()-z,d=Math.hypot(vx,vz);
            if(d<=.13) {check(plan.inReach(x,rise-1,z),"aligned");return;}
            double scale=Mantle.alignScale(d,1.0/fps);
            check(scale>0 && scale*d<=1.801,"bounded correction");
            x+=vx*scale/fps; z+=vz*scale/fps;
        }
        throw new AssertionError("stalled on approach");
    }
    public static void main(String[] args) {
        for(String s:new String[]{"Skeleton_Fighter","Zombie","Outlander_Berserker","Trork_Hunter","Goblin_Miner"})
            check(Mantle.eligibleRole(s),s);
        for(String s:new String[]{"Zombie_Mounted","Skeleton_Incandescent_Head","Coffer_Goblin_Turret","Horse_Skeleton","Goblin_Gobliterator_Intro"})
            check(!Mantle.eligibleRole(s),s);
        for(int[] d:new int[][]{{1,0},{0,1},{-1,0},{0,-1}}) for(int h:new int[]{3,4}) {
            var plan=find(wall(d[0],d[1],h),d[0],d[1],h);
            check(plan!=null && plan.rise()==h,"reachable wall");
            for(int fps:new int[]{20,30,60}) { replay(plan,fps,true); replay(plan,fps,false); }
        }
        for(int h:new int[]{1,2,5,6}) check(find(wall(1,0,h),1,0,h)==null,"wrong rise "+h);
        for(int fps:new int[]{20,30,60}) {
            approach(15,-1,4,16.30,1.19,16.25,2.98,fps);
            approach(63,1,3,62.52,-6.69,63.45,-9.14,fps);
            approach(15,-1,4,16.47,1.72,15.85,3.22,fps);
        }
        var gate=new Mantle.AttackGate();
        Object fighter=new Object();
        for(int i=0;i<6;i++) {
            gate.tick();
            check(!gate.allow(fighter,true,.05),"busy attacker must stay grounded");
        }
        gate.tick();
        check(gate.allow(fighter,false,.05),"launch on first free tick");
        check(Math.abs(gate.takeHeld()-.30)<.001 && gate.takeHeld()==0,"report hold once");
        for(int i=0;i<40;i++) {
            gate.tick();
            check(gate.allow(fighter,true,.05),"own pause should permit alignment and ascent");
        }
        gate.tick(); gate.tick();
        check(!gate.allow(fighter,true,.05),"skipped guard cannot claim another attack");
        gate.tick();
        check(gate.allow(fighter,false,.05),"rearm after break");
        gate.tick();
        check(!gate.allow(new Object(),true,.05),"replacement component is not ours");
        check(!gate.allow(null,false,.05),"no unguarded launch");
        check(Mantle.AttackGate.PAUSE>.25,"guard spans longest accepted tick");
        var b=wall(1,0,4);
        var body=new JumpArc(b,.6,1.8);
        for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
            int dx=d[0],dz=d[1];
            var rim=wall(dx,dz,4);
            double x=.5+2.2*dx,z=.5+2.2*dz,tx=.5+2.25*dx+2*dz,tz=.5+2.25*dz+2*dx;
            check(Mantle.find(rim,new JumpArc(rim,.6,1.8),.6,1.8,x,0,z,tx,4,tz,11.28,32,Set.of(),.3,.3)!=null,"supported overhang");
            check(Mantle.find(rim,new JumpArc(rim,.6,1.8),.6,1.8,x,0,z,tx,4,tz,11.28,32,Set.of(),.2,.2)==null,"beyond footprint");
            BlockSource gap=(a,y,c)->y==3 && a*dz+c*dx==2?air:rim.at(a,y,c);
            check(Mantle.find(gap,new JumpArc(gap,.6,1.8),.6,1.8,x,0,z,tx,4,tz,11.28,32,Set.of(),.3,.3)==null,"unsupported overhang");
        }
        var center=new Cell(3,4,0);
        var beside=Mantle.find(b,body,.6,1.8,2.5,0,.5,3.02,4,3.4,11.28,32,Set.of(center));
        check(beside!=null && beside.top().equals(new Cell(3,4,1)),"occupied lip sidestep");
        check(Mantle.find(b,body,.6,1.8,2.5,0,.5,3.02,4,3.4,11.28,32,
            Set.of(center,new Cell(3,4,-1),new Cell(2,0,1)))==null,"blocked alternatives");
        check(Mantle.find(b,body,.6,1.8,2.5,0,.5,2.9,4,3.4,11.28,32,Set.of())==null,"target before wall");
        var p=find(b,1,0,4);
        check(Mantle.find(b,new JumpArc(b,.6,1.8),.6,1.8,2.70,0,.5,4.5,4,.5,11.28,32,Set.of())!=null,"flush contact");
        check(Mantle.find(b,new JumpArc(b,.6,1.8),.6,1.8,.5,0,.5,4.5,4,.5,8,32,Set.of())==null,"insufficient lift");
        check(!p.clear(b,Set.of(new Cell(3,4,0))),"occupied");
        check(!p.clear((x,y,z)->x==3&&y==3?air:b.at(x,y,z),Set.of()),"rim removed");
        check(!p.clear((x,y,z)->x==2&&y==5?floor:b.at(x,y,z),Set.of()),"low ceiling");
        check(find((x,y,z)->x==1&&y==-1?air:b.at(x,y,z),1,0,4)==null,"hole");
        check(find((x,y,z)->x==2&&y==1?new Block(true,false,true,false,true,0,"ladder"):b.at(x,y,z),1,0,4)==null,"ladder");
        check(find((x,y,z)->x==3&&y==4?Block.UNLOADED:b.at(x,y,z),1,0,4)==null,"unloaded");
        check(find((x,y,z)->x==3&&y==3?new Block(true,true,false,false,false,5,"hot"):b.at(x,y,z),1,0,4)==null,"hazard");
        // Live C19: repeated zero vertical velocity held the actor 0.08 above support.
        var hover=Mantle.advance(p,Mantle.Phase.OVER,3.5,4.08,.5,false,.95);
        check(hover.phase()==Mantle.Phase.OVER && hover.vy()<0,"settle under velocity override");
        check(Mantle.advance(p,Mantle.Phase.OVER,3.5,4,.5,true,1.05).phase()==Mantle.Phase.LANDED,"confirmed ground");
        check(Mantle.advance(p,Mantle.Phase.JUMP,.5,2,.5,false,.7).phase()==Mantle.Phase.ABORT,"miss");
        check(Mantle.advance(p,Mantle.Phase.PULL,p.lipX(),2,.5,false,2.2).phase()==Mantle.Phase.ABORT,"timeout");
        System.out.println("PASS mantle simulation and geometry ("+count+" checks)");
    }
}
