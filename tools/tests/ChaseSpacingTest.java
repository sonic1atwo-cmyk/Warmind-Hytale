import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.ChaseSpacing.Peer;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import java.util.*;

public class ChaseSpacingTest {
    static void check(boolean ok,String why) { if(!ok) throw new AssertionError(why); }
    public static void main(String[] args) {
        var cells=RooftopForkTest.cells(RooftopForkTest.open);
        BlockSource map=(x,y,z)->cells.contains(new Cell(x+1,y-80,z+1))?RooftopForkTest.stone:RooftopForkTest.air;
        var body=new JumpArc(map,.6,1.8);
        var actor=new Actor("Walk",.6,1.8,1.3,3,32,70,70,0,true);
        var terrain=new WorldTerrain(map,actor);
        var profile=new JumpArc.Profile(1.65,5.5,7,11.28,32);
        var start=new Cell(9,83,-1);
        var route=ChaseChoice.begin(map,terrain,start,new Cell(10,86,5),.6,1.8,profile,
            PlayerTravel.of(new Object()),2*11.8/35,profile.lift(),Set.of(),false);
        check(route.advance(300,5.5)==ChaseChoice.Route.WAIT,"reproduce C34 even solo");
        var grip=Mantle.find(map,body,.6,1.8,9.5,83,-.61,10.98,86,5.74,11.28,32,Set.of(start),.3,.3);
        check(grip!=null && grip.top().equals(new Cell(11,86,-1)),"C34 free face");
        var table=new LandingClaims();
        Object first=new Object(),second=new Object();
        check(table.approach(first,grip.top(),0),"early hold");
        check(!table.approach(second,grip.top(),1),"no shared alignment");
        var side=Mantle.find(map,body,.6,1.8,9.51,83,-.56,10.98,86,5.74,11.28,32,
            table.busy(second,Set.of(start),1),.3,.3);
        check(side!=null && !side.top().equals(grip.top()),"alternate lane");
        check(table.claim(first,grip.top(),2) && !table.approach(second,grip.top(),700000000),"flight hold");
        check(table.approach(second,side.top(),0) && table.approach(first,side.top(),650000001),"release unused");
        var a=new Peer(1,9.5,-.61); var b=new Peer(2,9.51,-.56);
        check(ChaseSpacing.choose(a,83,0,1,List.of(b),body,terrain,Set.of(start))==null,"leader stays");
        var offset=ChaseSpacing.choose(b,83,0,1,List.of(a),body,terrain,Set.of(start));
        check(offset!=null && body.walkLine(b.x(),83,b.z(),b.x()+offset.x(),b.z()+offset.z()),"supported sidestep");
        var same=new Peer(3,a.x(),a.z());
        check(ChaseSpacing.choose(same,83,0,1,List.of(a),body,terrain,Set.of(start))!=null,"exact tie");
        BlockSource pillar=(x,y,z)->x==9 && z==-1 && y==82?RooftopForkTest.stone:RooftopForkTest.air;
        check(ChaseSpacing.choose(same,83,0,1,List.of(a),new JumpArc(pillar,.6,1.8),
            new WorldTerrain(pillar,actor),Set.of())==null,"no push off edge");
        System.out.println("PASS C34 WAIT, grip spacing and supported separation");
    }
}
