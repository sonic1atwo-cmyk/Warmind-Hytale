import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.*;
import java.util.*;

public class TerraceTest {
    static int checks;
    static void check(boolean ok,String label){ if(!ok) throw new AssertionError(label); checks++; }
    public static void main(String[] args) {
        var cells=RooftopForkTest.cells(RooftopForkTest.open);
        BlockSource map=(x,y,z)->cells.contains(new Cell(x-2,y-80,z+4))?RooftopForkTest.stone:RooftopForkTest.air;
        var body=new JumpArc(map,.6,1.8);
        Cell goal=new Cell(13,86,2);
        var path=Terrace.probe(map,body,.6,1.8,13.5,80,1.5,goal,11.28,32,Set.of(),3);
        check(path!=null,"C27 pit exit");
        check(path.lower().rise()==3 && path.upper().rise()==3,"two three-block faces");
        check(Terrace.valid(path.lower(),map,body,Set.of(),13.5,80,1.5),"first approach valid");
        check(!Terrace.valid(path.lower(),map,body,Set.of(path.lower().top()),13.5,80,1.5),"occupied pad");
        Cell mid=path.lower().top();
        check(Terrace.valid(path.upper(),map,body,Set.of(),mid.x()+.5,83,mid.z()+.5),"second approach");
        check(!Terrace.valid(path.upper(),map,body,Set.of(path.upper().top()),mid.x()+.5,83,mid.z()+.5),"occupied roof");
        BlockSource cut=(x,y,z)->x==mid.x() && z==mid.z() && y==82 ? Block.UNLOADED:map.at(x,y,z);
        check(!Terrace.valid(path.lower(),cut,new JumpArc(cut,.6,1.8),Set.of(),13.5,80,1.5),"lost support");
        var a=new Cell(12,86,3);
        var down=new Step(a,new Cell(11,85,3),Move.WALK,0);
        var target=new Cell(8,80,-6);
        var stride=body.runOff(12.02,86,3.5,down,32,5.5,target,c->true);
        check(stride!=null && stride.vy()==0 && stride.vx() < -5 && stride.vz()==0,"C27 step without hop");
        check(body.runOff(12.02,86,3.5,down,32,5.5,target,c->false)==null,"occupied step");
        check(body.runOff(12.02,86,3.5,new Step(a,new Cell(11,84,3),Move.WALK,0),32,5.5,target,c->true)==null,"reject deep walk");
        for(int[] d:new int[][]{{1,0},{0,1},{-1,0},{0,-1}}) {
            int dx=d[0],dz=d[1];
            BlockSource stairs=(x,y,z)->y<(x*dx+z*dz>0?0:1)?RooftopForkTest.stone:RooftopForkTest.air;
            var floor=new JumpArc(stairs,.6,1.8);
            var step=new Step(new Cell(0,1,0),new Cell(dx,0,dz),Move.WALK,0);
            var end=new Cell(5*dx,0,5*dz);
            var run=floor.runOff(.5+.25*dx,1,.5+.25*dz,step,32,5.5,end,c->true);
            check(run!=null && run.vy()==0 && run.vx()*dx+run.vz()*dz==5.5,"full chase speed");
            var shortRun=floor.runOff(.5+.25*dx,1,.5+.25*dz,step,32,5.5,end,c->c.equals(step.to()));
            check(shortRun!=null && shortRun.distance()<run.distance(),"brake before hazards");
        }
        System.out.println("PASS "+checks+" terrace and step checks");
    }
}
