import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import dev.warmind.hytale.test.*;
import java.util.*;
import static dev.warmind.hytale.test.Course.*;

public final class RooftopForkTest {
    static final Block stone=new Block(true,true,false,false,false,0,"stone");
    static final Block air=new Block(true,false,true,false,false,0,"air");
    static final Course open=Courses.ALL.get("fork"),blocked=Courses.ALL.get("fork-blocked");
    static int checks;
    static void check(boolean ok,String why) { if(!ok) throw new AssertionError(why); checks++; }
    static Set<Cell> cells(Course c) {
        Set<Cell> keys=new HashSet<>();
        for(int[] q:c.solids()) keys.add(new Cell(q[0],q[1],q[2]));
        return keys;
    }
    static Sample at(double t,double x,double y,double z,boolean ground) {
        return new Sample(t,true,ground,x,y,z,70,70);
    }
    static Verdict finish(Judge j) {
        j.judge(at(4,13.5,6,1.5,true));
        return j.judge(at(5.2,13.5,6,1.5,true));
    }
    public static void main(String[] args) {
        var full=cells(open); var cut=cells(blocked);
        check(full.containsAll(cut) && full.size()-cut.size()==48,"only remove 4x4x3 pad");
        check(Arrays.equals(open.mob(),blocked.mob()) && Arrays.equals(open.player(),blocked.player()),"paired controls");
        var profile=new JumpArc.Profile(1.65,5.5,7,JumpArc.launchLift(11.8,35,32),32);
        check(!ChaseChoice.faster(2.9,3),"near tie keeps safe path");
        check(ChaseChoice.faster(2.5,3) && ChaseChoice.faster(4.5,5),"clear time gain");
        check(!ChaseChoice.faster(Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY),"no valid path");
        for(Course course:List.of(open,blocked)) {
            boolean closed=course==blocked;
            var keys=cells(course);
            BlockSource map=(x,y,z)->keys.contains(new Cell(x,y,z))?stone:air;
            var body=new JumpArc(map,.6,1.8);
            var actor=new Actor("Walk",.6,1.8,1.3,3,32,70,70,0,true);
            var target=new Cell(13,6,1);
            var travel=PlayerTravel.of(new Object());
            var choice=ChaseChoice.begin(map,new WorldTerrain(map,actor),new Cell(2,3,1),target,
                .6,1.8,profile,travel,2*11.8/35,profile.lift(),Set.of(),false);
            check(choice!=null,"detect gap");
            while(choice.route==ChaseChoice.Route.SEARCH) {
                int before=choice.polls();
                choice.advance(8,profile.run());
                check(choice.polls()-before<=8,"bounded search");
            }
            check(choice.route==(closed?ChaseChoice.Route.RAMP:ChaseChoice.Route.JUMP),"choice "+choice.route+" "+choice.rejected);
            check(choice.steps().stream().anyMatch(step->step.to().z()>=7),"detour crosses steps");
            check(ChaseChoice.probe(map,5.5,3,1.5,1,0,target,.6,1.8,profile,travel,2*11.8/35,
                profile.lift(),0,Set.of())==null,"no jump at rest");
            if(closed) {
                BlockSource neither=(x,y,z)->z>=7 && x>=6 && x<12 ? air:map.at(x,y,z);
                var none=ChaseChoice.begin(neither,new WorldTerrain(neither,actor),new Cell(2,3,1),target,
                    .6,1.8,profile,travel,2*11.8/35,profile.lift(),Set.of(),false);
                check(none.advance(256,profile.run())==ChaseChoice.Route.WAIT,"both routes blocked");
            } else {
                BlockSource changed=(x,y,z)->cut.contains(new Cell(x,y,z))?stone:air;
                check(ChaseChoice.probe(changed,5.5,3,1.5,1,0,target,.6,1.8,profile,travel,2*11.8/35,
                    profile.lift(),6,Set.of())==null,"pad removed after route selection");
                check(ChaseChoice.probe(map,5.5,3,1.5,1,0,target,.6,1.8,profile,travel,2*11.8/35,
                    profile.lift(),6,Set.of(new Cell(12,6,0),new Cell(12,6,1),new Cell(12,6,2)))==null,
                    "occupied roof rejects shortcut");
                var retry=ChaseChoice.begin(map,new WorldTerrain(map,actor),new Cell(5,3,1),target,
                    .6,1.8,profile,travel,2*11.8/35,profile.lift(),Set.of(),true);
                check(retry.advance(256,profile.run())==ChaseChoice.Route.RAMP,"no run-up uses stairs");
            }
            int previous=3;
            for(int x=2;x<=13;x++) {
                int y=x<6?3:Math.min(6,4+(x-6)/2);
                check(y-previous<=1,"no high steps");
                for(int z=7;z<=8;z++)
                    check(body.open(x+.5,y,z+.5) && body.supported(x+.5,y,z+.5),"stairs blocked");
                previous=y;
            }
            check(body.walkLine(2.5,3,1.5,2.5,7.5) && body.walkLine(13.5,6,7.5,13.5,1.5),"stairs connect");
            for(double x:new double[]{5.35,5.45,5.55,5.65}) for(double z:new double[]{.5,1.5,2.5}) {
                var launch=body.choose(profile,x,3,z,1,0,6,13.5-x,PlayerTravel.of(new Object()),2*11.8/35,0);
                check((launch==null)==closed,"gap at "+x+","+z+" closed="+closed);
                if(closed) continue;
                double land=x+launch.distance();
                check(land>=8.3 && land<11.7 && launch.rise()==0,"full support");
                var plan=Mantle.find(map,body,.6,1.8,land,3,z,13.5,6,1.5,profile.lift(),32,Set.of());
                check(plan!=null && plan.rise()==3 && plan.top().x()==12,"reachable grip after landing");
            }
            Judge j=new Judge(course);
            check(finish(j).result()==Result.PENDING,"roof alone cannot pass");
            j=new Judge(course);
            j.judge(at(1,9.5,3,1.5,false));
            check(j.forkRoute()==null,"airborne is not contact");
            j.judge(at(2,9.5,3,1.5,true));
            check(finish(j).result()==(closed?Result.PENDING:Result.PASS),"only open accepts landing");
            j=new Judge(course);
            j.judge(at(1,7.5,4,7.5,true));
            check("stairs".equals(j.checkpoint()) && finish(j).result()==Result.PASS,"stairs always viable");
            j=new Judge(course);
            if(!closed) j.judge(at(.8,9.5,3,1.5,true));
            j.judge(at(1,7.5,4,7.5,true));
            check((closed?"stairs":"landing").equals(j.forkRoute()),"retain first route");
            check(j.judge(at(2,7,1,1,false)).result()==Result.PENDING,"checkpoint alone is insufficient");
            j.judge(at(4,13.5,6,1.5,true));
            j.judge(at(4.6,13.5,6,1.5,true));
            check(j.judge(at(4.7,7,1,1,false)).result()==Result.PASS,"follow off roof");
            check(new Judge(course).judge(at(2,7,2,1,false)).result()==Result.FAIL,"pit fall");
        }
        System.out.println("PASS "+checks+" rooftop fork checks");
    }
}
