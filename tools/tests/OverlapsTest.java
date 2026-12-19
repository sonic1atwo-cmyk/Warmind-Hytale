import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.group.Overlaps;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.ChaseSpacing.Peer;
import java.util.*;

public class OverlapsTest {
    static void check(boolean ok,String why) { if(!ok) throw new AssertionError(why); }
    public static void main(String[] args) {
        var o=new Overlaps();
        check(o.see(2,1,0,"Combat.Default")==null,"no start before MIN");
        check(o.see(1,2,.2,"Combat.Default")==null,"pair is unordered");
        check(o.see(1,2,.4,"Combat.Default")==null,"still under MIN");
        var s=o.see(1,2,.55,"Combat.Default");
        check(s!=null && "start".equals(s.kind()) && s.pair().a()==1,"start after MIN");
        check(o.see(1,2,.6,"Combat.Default")==null,"start reported once");
        check(o.active()==1 && o.sweep(.7).isEmpty(),"still touching");
        var end=o.sweep(1.0);
        check(end.size()==1 && Math.abs(end.get(0).seconds()-.6)<1e-9 && o.active()==0,"end with duration");
        o.see(3,4,0,"x"); o.see(3,4,.2,"x");
        check(o.sweep(1).isEmpty(),"brush shorter than MIN is silent");
        o.see(5,6,0,"x");
        check(o.see(5,6,.6,"x")==null,"a gap longer than GAP restarts the clock");
        o.clear();
        for(int i=0;i<=3;i++) o.see(1,2,i*.2,"chase");
        o.see(1,2,.91,"chase");
        check(o.sweep(.92).size()==1 && o.sweep(.93).isEmpty(),"return before sweep preserves the previous end");
        // C34 shimmy: two fighters 0.1 m apart at melee range on flat ground. Higher id sidesteps, lower stays.
        BlockSource flat=(x,y,z)->y<80?new Block(true,true,false,false,false,0,"stone"):new Block(true,false,true,false,false,0,"air");
        var body=new JumpArc(flat,.6,1.8);
        var terrain=new WorldTerrain(flat,new Actor("Walk",.6,1.8,1,3,32,70,70,0,true));
        var a=new Peer(1,12.3,4.1); var b=new Peer(2,12.4,4.2);
        check(ChaseSpacing.choose(a,80,0,1,List.of(b),body,terrain,Set.of())==null,"leader holds");
        var off=ChaseSpacing.choose(b,80,0,1,List.of(a),body,terrain,Set.of());
        check(off!=null && Math.hypot(off.x(),off.z())>.7,"follower clears 0.7 m");
        var third=new Peer(3,b.x()+.8,b.z());
        var avoid=ChaseSpacing.choose(b,80,0,1,List.of(a,third),body,terrain,Set.of());
        check(avoid==null || Math.hypot(b.x()+avoid.x()-third.x(),b.z()+avoid.z()-third.z())>=.7,
            "do not sidestep into third fighter");
        System.out.println("PASS overlap tracking and melee sidestep");
    }
}
