import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import java.util.Set;
import static dev.warmind.hytale.nav.ChaseChoice.Route.*;

public class ForkDecisionTest {
    static void check(boolean ok,String message) { if(!ok) throw new AssertionError(message); }
    public static void main(String[] args) {
        var profile=new JumpArc.Profile(1.65,5.5,7,JumpArc.launchLift(11.8,35,32),32);
        var actor=new Actor("Walk",.6,1.8,1.3,3,32,70,70,0,true);
        var travel=PlayerTravel.of(new Object());
        for(boolean blocked:new boolean[]{false,true}) {
            var cells=RooftopForkTest.cells(blocked?RooftopForkTest.blocked:RooftopForkTest.open);
            BlockSource map=(x,y,z)->cells.contains(new Cell(x,y,z))?RooftopForkTest.stone:RooftopForkTest.air;
            var body=new JumpArc(map,.6,1.8);
            var positions=new java.util.HashSet<Cell>();
            for(int i=0;i<5;i++) {
                var p=dev.warmind.hytale.test.RooftopFork.spawn(i);
                check(positions.add(new Cell((int)p[0],(int)p[1],(int)p[2])),"distinct starts");
                check(body.open(p[0],p[1],p[2]) && body.supported(p[0],p[1],p[2]),"safe spawn");
                if(i<3) check(p[0]==2.5 && p[1]==3 && Math.abs(p[2]-1.5)<=1,"equal run-up");
            }
            for(int z=0;z<3;z++) {
                check(body.open(2.5,3,z+.5) && body.supported(2.5,3,z+.5),"spawn "+z);
                var goal=new Cell(13,6,1);
                var plan=ChaseChoice.begin(map,new WorldTerrain(map,actor),new Cell(2,3,z),goal,
                    .6,1.8,profile,travel,2*11.8/35,profile.lift(),Set.of(),false);
                check(plan!=null && plan.needsReplan(new Cell(13,6,7)),"changed target during search");
                check(plan.advance(300,profile.run())==(blocked?RAMP:JUMP),"solo lane "+z+" "+plan.rejected);
                check(plan.needsReplan(new Cell(13,6,7)) && !plan.needsReplan(goal),"grounded decision");
            }
        }
        // Bring the stairs three cells closer to put the jump and ramp inside the tie margin.
        var cells=RooftopForkTest.cells(RooftopForkTest.open);
        for(int x=6;x<12;x++) for(int y=0;y<=3+(x-6)/2;y++) cells.add(new Cell(x,y,4));
        BlockSource map=(x,y,z)->cells.contains(new Cell(x,y,z))?RooftopForkTest.stone:RooftopForkTest.air;
        var goal=new Cell(13,6,2);
        for(int slice:new int[]{1,4,16,64}) {
            var plan=ChaseChoice.begin(map,new WorldTerrain(map,actor),new Cell(2,3,2),goal,
                .6,1.8,profile,travel,2*11.8/35,profile.lift(),Set.of(),false);
            for(int i=0;i<300 && plan.route==SEARCH;i++) plan.advance(slice,profile.run());
            check("JUMP:small_gain".equals(plan.rejected),"expected close choice "+plan.rejected);
            for(int tick=0;tick<180;tick++) {
                plan.age=tick/30.0;
                check(!plan.needsReplan(goal) && plan.advance(slice,profile.run())==RAMP,"tie switched");
            }
        }
        System.out.println("PASS fork spawn lanes, target changes and near ties");
    }
}
