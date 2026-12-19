import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import java.util.*;

public class PackForkTest {
    static void check(boolean ok,String msg) { if(!ok) throw new AssertionError(msg); }
    public static void main(String[] args) {
        ChaseChoice.warmup();
        var cells=RooftopForkTest.cells(RooftopForkTest.open);
        BlockSource map=(x,y,z)->cells.contains(new Cell(x,y,z))?RooftopForkTest.stone:RooftopForkTest.air;
        var body=new JumpArc(map,.6,1.8);
        var terrain=new WorldTerrain(map,new Actor("Walk",.6,1.8,1.3,3,32,70,70,0,true));
        var profile=new JumpArc.Profile(1.65,5.5,7,JumpArc.launchLift(11.8,35,32),32);
        // Deck traffic alone does not block the open shortcut. The live C32
        // player moved to z5, beyond the straight jump lanes, before selection.
        for(int z=0;z<3;z++) {
            var traffic=Set.of(new Cell(4,3,z),new Cell(2,3,(z+1)%3),new Cell(2,3,(z+2)%3));
            var route=ChaseChoice.begin(map,terrain,new Cell(2,3,z),new Cell(13,6,1),.6,1.8,profile,
                PlayerTravel.of(new Object()),2*11.8/35,profile.lift(),traffic,false);
            check(route.advance(300,5.5)==ChaseChoice.Route.JUMP,"deck traffic "+z);
        }
        for(Set<Cell> traffic:List.of(Set.<Cell>of(),Set.of(new Cell(5,3,4),new Cell(5,3,6)))) {
            var moved=ChaseChoice.begin(map,terrain,new Cell(5,3,5),new Cell(12,6,5),.6,1.8,profile,
                PlayerTravel.of(new Object()),2*11.8/35,profile.lift(),traffic,false);
            check(moved.advance(300,5.5)==ChaseChoice.Route.RAMP,"C32 rim route");
        }
        for(int z:new int[]{4,5,6}) {
            var goal=new Cell(12,6,z);
            var route=ChaseChoice.begin(map,terrain,new Cell(5,3,z),goal,.6,1.8,profile,
                PlayerTravel.of(new Object()),2*11.8/35,profile.lift(),Set.of(new Cell(5,3,7)),false);
            check(route.advance(300,5.5)==ChaseChoice.Route.RAMP,"no ramp "+z+" "+route.rejected);
            var end=route.steps().get(route.steps().size()-1).to();
            check(terrain.floor(end) && !end.equals(goal),"supported stance");
        }
        var next=new Cell(5,3,7);
        check(ChaseChoice.rampScale(body,5.5,3,6.46,next,.7,5.5,.033)>0,"restart walk");
        check(ChaseChoice.rampScale(body,5.5,3,6.46,next,.1,5.5,.033)==0,"moving");
        check(ChaseChoice.rampScale(body,5.5,3,6.46,new Cell(6,3,6),1,5.5,.033)==0,"pit");
        var holds=new LandingClaims();
        var a=new LandingClaims.Owner("leader"); var b=new LandingClaims.Owner("next");
        var grip=Mantle.find(map,body,.6,1.8,11.5,3,1.5,13.5,6,1.5,11.28,32,Set.of());
        Cell top=grip.top();
        var retry=new Mantle.Retry();
        retry.blocked(top);
        for(int fps:new int[]{20,30,60}) {
            retry.blocked(top);
            for(int tick=0;tick<fps/2;tick++) retry.tick(1.0/fps);
            var busy=Set.of(new Cell(12,6,0));
            var alt=Mantle.find(map,body,.6,1.8,11.5,3,1.5,13.5,6,1.5,11.28,32,retry.avoid(busy));
            check(alt!=null && alt.top().equals(new Cell(12,6,2)),"retry on free side");
            check(!busy.contains(top),"no change to squad snapshot");
            retry.tick(.36);
            check(!retry.active() && retry.avoid(busy)==busy,"release temporary exclusion");
        }
        check(holds.claim(a,top,0) && !holds.claim(b,top,1),"exclusive");
        check(!holds.busy(a,Set.of(),2).contains(top),"self");
        var other=Mantle.find(map,body,.6,1.8,11.5,3,1.5,13.5,6,1.5,11.28,32,holds.busy(b,Set.of(),2));
        check(other!=null && !other.top().equals(top),"adjacent lane");
        check("leader".equals(holds.holder(b,top,3)) && holds.holder(a,top,3)==null,"wait identity");
        var unavailable=new HashSet<>(holds.busy(b,Set.of(),3));
        unavailable.add(new Cell(12,6,0)); unavailable.add(new Cell(12,6,2));
        check(Mantle.find(map,body,.6,1.8,11.5,3,1.5,13.5,6,1.5,11.28,32,unavailable)==null,"wait if lanes full");
        holds.finish(a,top,100,true);
        check(holds.holder(b,top,500000100)==null,"retry after grace");
        check(!holds.claim(b,top,500000099) && holds.claim(b,top,500000100),"release after landing");
        holds.finish(b,top,500000101,false);
        check(holds.claim(a,top,500000102),"abort");
        check(holds.claim(b,top,2500000102L),"stale");
        System.out.println("PASS pack fork recovery, ramp and grip claims");
    }
}
