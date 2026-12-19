import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import dev.warmind.hytale.nav.ChaseSpacing.Peer;
import java.util.*;

public class RecoveryTest {
    static void check(boolean ok,String label) { if(!ok) throw new AssertionError(label); }
    public static void main(String[] args) {
        var keys=RooftopForkTest.cells(RooftopForkTest.open);
        BlockSource map=(x,y,z)->keys.contains(new Cell(x-25,y-80,z-23))?RooftopForkTest.stone:RooftopForkTest.air;
        var body=new JumpArc(map,.6,1.8);
        var live=new WorldTerrain(map,new Actor("Walk",.6,1.8,1.3,3,32,70,70,0,true));
        var goal=new Cell(37,86,25);
        for(double x:new double[]{36.69,36.70}) {
            Terrace found=null;
            for(int d=0;d<4 && found==null;d++)
                found=Terrace.probe(map,body,.6,1.8,x,80,28.4,goal,11.28,32,Set.of(),d);
            check(found!=null,"C35 wall approach "+x);
        }
        check(!body.open(36.701,80,28.4),"actual penetration still rejected");
        for(double x:new double[]{33.5,35.5}) {
            var next=Mantle.find(map,body,.6,1.8,x,83,26.5,37.34,86,25.37,11.28,32,Set.of(),.3,.3);
            check(next!=null && next.top().x()==37 && Terrace.valid(next,map,body,Set.of(),x,83,26.5),
                "C35 approach to second face from "+x);
            check(!body.walkLine(x,83,26.5,x,27.5),"no walk back into pit");
        }
        for(int fps:new int[]{20,30,60}) {
            double x=33.29,z=23.47,dt=1.0/fps;
            double scale=JumpArc.footingScale(Math.hypot(.21,.03),dt);
            for(int i=0;i<fps*.3;i++) {
                x+=.21*scale*dt; z+=.03*scale*dt;
                scale*=Math.pow(.82,60*dt);
            }
            check(body.supported(x,83,z),"centre after lower climb");
            for(int step=0;step<9;step++) {
                var next=Mantle.find(map,body,.6,1.8,x,83,z,37.56,86,28.13,11.28,32,Set.of(),.3,.3);
                check(next!=null && Terrace.valid(next,map,body,Set.of(),x,83,z),"verified follow-up");
                double vx=next.lipX()-x,vz=next.lipZ()-z,d=Math.hypot(vx,vz);
                if(d<=.13) break;
                scale=JumpArc.footingScale(d,dt);
                for(int frame=0;frame<fps*.4;frame++) {
                    x+=vx*scale*dt; z+=vz*scale*dt;
                    scale*=Math.pow(.82,60*dt);
                }
            }
            check(x>36.5 && x<36.7 && body.supported(x,83,z),"reached upper lip without falling");
        }
        for(double[] sample:new double[][]{{38.07,86,26.90,38.86,25.07},{33.96,85,30.45,35.89,30.03}}) {
            double x=sample[0],y=sample[1],z=sample[2],dx=sample[3]-x,dz=sample[4]-z,d=Math.hypot(dx,dz);
            var a=new Peer(1,x,z); var b=new Peer(2,x,z); var c=new Peer(3,x,z);
            var busy=Set.of(new Cell((int)sample[3],86,(int)sample[4]));
            var left=ChaseSpacing.choose(b,y,dx/d,dz/d,List.of(a,c),body,live,busy);
            var right=ChaseSpacing.choose(c,y,dx/d,dz/d,List.of(a,b),body,live,busy);
            check(left!=null && right!=null && Math.hypot(left.x()-right.x(),left.z()-right.z())>.7,"separate three "+x);
        }
        System.out.println("PASS C35 recovery");
    }
}