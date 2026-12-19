import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.*;
import java.util.*;

public class TerraceTest {
    static int checks;
    static void check(boolean ok,String label){ if(!ok) throw new AssertionError(label); checks++; }
    static void replay(boolean blocked,int ox,int oz,double x,double y,double z,Cell goal,int rise) {
        var keys=RooftopForkTest.cells(blocked?RooftopForkTest.blocked:RooftopForkTest.open);
        BlockSource map=(a,b,c)->keys.contains(new Cell(a-ox,b-80,c-oz))?RooftopForkTest.stone:RooftopForkTest.air;
        var live=new WorldTerrain(map,new Actor("Walk",.6,1.8,1.3,3,32,70,70,0,true));
        var body=new JumpArc(map,.6,1.8);
        Terrace route=null;
        for(int i=0;i<Terrace.LANES && route==null;i++)
            route=Terrace.side(map,body,live,.6,1.8,x,y,z,goal,11.28,32,Set.of(),i);
        check(route!=null && route.upper()==null && route.lower().rise()==rise,"lost C28 route "+goal);
        var plan=route.lower();
        check(!Terrace.valid(plan,map,body,Set.of(plan.top()),x,y,z),"landing occupied");
        for(int fps:new int[]{20,30,60}) {
            double a=x,b=z,dt=1.0/fps;
            for(int tick=0;tick<14;tick++) {
                check(Terrace.valid(plan,map,body,Set.of(),a,y,b),"approach obstructed "+a+","+b);
                double vx=plan.lipX()-a,vz=plan.lipZ()-b,d=Math.hypot(vx,vz);
                if(d<=.13) break;
                double scale=d>.65?Math.min(5.5/d,JumpArc.footingScale(d,dt)):Mantle.alignScale(d,dt);
                // Simulate grounded impulse decay between steering opportunities.
                for(int frame=0;frame<fps*.4;frame++) {
                    a+=vx*scale*dt; b+=vz*scale*dt;
                    scale*=Math.pow(.82,60*dt);
                }
            }
            check(Math.hypot(a-plan.lipX(),b-plan.lipZ())<=.13,"did not reach lip");
        }
    }
    static void corner() {
        var keys=RooftopForkTest.cells(RooftopForkTest.open);
        BlockSource map=(a,b,c)->keys.contains(new Cell(a-53,b-80,c-27))?RooftopForkTest.stone:RooftopForkTest.air;
        var live=new WorldTerrain(map,new Actor("Walk",.6,1.8,1.3,3,32,70,70,0,true));
        var body=new JumpArc(map,.6,1.8);
        var here=new Cell(63,83,30);
        var goal=new Cell(65,86,33);
        double x=63.45,z=30.77;
        check(live.floor(here) && !body.supported(x,83,z),"centre supported but feet overhang");
        check(Mantle.find(map,body,.6,1.8,x,83,z,65,86,33,11.28,32,Set.of())==null,"C29 direct rejection");
        for(int lane=0;lane<Terrace.LANES;lane++)
            check(Terrace.side(map,body,live,.6,1.8,x,83,z,goal,11.28,32,Set.of(),lane)==null,"C29 lane "+lane);
        check(here.equals(body.rimFooting(x,83,z,live,Set.of())),"C29 needs inward correction");
        check(body.rimFooting(x,83,z,live,Set.of(here))==null,"busy floor");
        check(body.rimFooting(x,83,31.1,live,Set.of())==null,"centre over void");
        check(body.rimFooting(x,83,30.5,live,Set.of())==null,"stable floor");
        check(new JumpArc((a,b,c)->c==31?Block.UNLOADED:map.at(a,b,c),.6,1.8)
            .rimFooting(x,83,z,live,Set.of())==null,"unknown rim");
        for(int fps:new int[]{20,30,60}) {
            double a=x,b=z,dt=1.0/fps;
            double scale=JumpArc.footingScale(Math.hypot(63.5-x,30.5-z),dt);
            for(int frame=0;frame<fps*.4;frame++) {
                a+=(63.5-x)*scale*dt; b+=(30.5-z)*scale*dt;
                scale*=Math.pow(.82,60*dt);
            }
            check(body.supported(a,83,b),"regain full footing");
            var plan=Mantle.find(map,body,.6,1.8,a,83,b,65,86,33,11.28,32,Set.of(goal));
            var rim=Mantle.find(map,body,.6,1.8,a,83,b,64.98,86,34.07,11.28,32,Set.of(),.3,.3);
            check(rim!=null && Terrace.valid(rim,map,body,Set.of(),a,83,b),"41.09s target at rim");
            check(plan!=null && plan.rise()==3 && plan.top().x()==65,"reach roof beside player");
        }
    }
    public static void main(String[] args) {
        corner();
        replay(false,28,23,39.62,83,26.5,new Cell(38,86,30),3);
        replay(true,40,26,50.37,80,31.83,new Cell(51,86,31),4);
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
