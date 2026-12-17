import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.bridge.*;

public class JumpTest {
    static final Block stone=new Block(true,true,false,false,false,0,"stone");
    static final Block air=new Block(true,false,true,false,false,0,"air");
    static final Block ladder=new Block(true,false,true,false,true,0,"ladder");
    static final JumpArc.Profile player=new JumpArc.Profile(1.65,5.5,7,11.8,35);
    static int checks;
    static void check(boolean x){if(!x)throw new AssertionError("check "+(checks+1));checks++;}
    static JumpArc.Launch jump(int gap,double v,boolean ceiling,boolean unloaded){
        BlockSource b=(x,y,z)->unloaded && x>0?Block.UNLOADED:
            (ceiling && y==2 || y<0 && (x<=0 || x>gap))?stone:air;
        return new JumpArc(b,.6,1.8).choose(player,.6,0,.5,1,0,v,10,
            PlayerTravel.of(new Object()),player.flight(0),0);
    }
    static JumpArc.Launch ledge(double peak,int count,int height,boolean ceiling,double speed,double goal) {
        var travel=PlayerTravel.of(new Object());
        Object id=new Object();
        for(int j=0;j<count;j++) {
            travel.observe(id,true,true,false,false,2,0,0,0,.1);
            for(int k=1;k<=5;k++) travel.observe(id,true,false,true,false,2,k*.8,peak,0,.1);
            travel.observe(id,true,true,false,false,2,4.8,0,0,.1);
        }
        BlockSource b=(x,y,z)->(y<0 || (x>=2 && y<height) || (ceiling && y==3))?stone:air;
        return new JumpArc(b,.6,1.8).choose(new JumpArc.Profile(1.65,5.5,7,travel.lift(35,11.8),35),.5,0,.5,1,0,speed,6,travel,player.flight(0),goal,player.lift());
    }
    public static void main(String[] args){
        check(LadderExit.permits("Combat.Chase",false));
        check(LadderExit.permits("Combat.Default",true));
        check(!LadderExit.permits("Combat.Default",false));
        check(!LadderExit.permits("Combat.Attack",true));
        check(!LadderExit.permits(null,true));
        // Candidate 6 recorded lift 6.48, which only reaches 0.66 at g=32.
        double g=32, full=JumpArc.launchLift(11.8,35,g);
        var walk=new JumpArc.Profile(1.65,5.5,7,full,g);
        check(new JumpArc.Profile(1.65,5.5,7,6.48,g).flight(2)==0);
        check(Math.abs(full*full/(2*g)-11.8*11.8/70)<1e-6);
        BlockSource ledgeMap=(x,y,z)->(y<0 || (x>=8 && y<2))?stone:air;
        var rising=new JumpArc(ledgeMap,.6,1.8).choose(walk,6.5,0,4.5,1,0,6,4,
            PlayerTravel.of(new Object()),2*11.8/35,2,full);
        check(rising!=null && rising.rise()==2 && rising.lift()*rising.lift()/(2*g)>2);
        BlockSource gapMap=(x,y,z)->y<0 && (x<6 || x>=8)?stone:air;
        var early=new JumpArc(gapMap,.6,1.8).choose(walk,4.9,0,4.5,1,0,6,6.6,
            PlayerTravel.of(new Object()),2*11.8/35,0);
        check(early!=null && early.distance()+4.9>=8.3 && early.speed()<=7);
        // Candidate 8. Two short sprint samples previously suppressed the second launch.
        var history=PlayerTravel.of(new Object());
        for(double range:new double[]{3.36,2.55}) {
            Object runner=new Object();
            history.observe(runner,true,true,false,false,2,0,0,0,.1);
            for(int i=1;i<=5;i++) history.observe(runner,true,false,true,false,2,range*i/6,1.95,0,.1);
            history.observe(runner,true,true,false,false,2,range,0,0,.1);
        }
        check(new JumpArc(ledgeMap,.6,1.8).choose(walk,6.5,0,4.5,1,0,6,4,
            history,2*11.8/35,2,full)!=null);
        var crossing=new JumpArc(gapMap,.6,1.8);
        check(crossing.gapAhead(walk,3.5,0,4.5,1,0,8,history,2*11.8/35));
        check(!crossing.gapAhead(walk,3.5,0,4.5,1,0,3,history,2*11.8/35));
        check(!new JumpArc((x,y,z)->x>=6?Block.UNLOADED:gapMap.at(x,y,z),.6,1.8)
            .gapAhead(walk,3.5,0,4.5,1,0,8,history,2*11.8/35));
        check(!new JumpArc((x,y,z)->x==4 && y==1?stone:gapMap.at(x,y,z),.6,1.8)
            .gapAhead(walk,3.5,0,4.5,1,0,8,history,2*11.8/35));
        BlockSource pillar=(x,y,z)->y<0 || (x==4 && y<4)?stone:air;
        var lip=new JumpArc(pillar,.6,1.8);
        var step=new VerticalRoute.Step(new VerticalRoute.Cell(4,4,4),new VerticalRoute.Cell(5,0,4),
            VerticalRoute.Move.DROP,0);
        var launchHop=lip.offLip(4.98,4,4.5,step,g,11,h->0);
        check(launchHop!=null && launchHop.vy()==11 && launchHop.vx()>0);
        var reduced=lip.offLip(4.98,4,4.5,step,g,11,h->h>5.5?7:0);
        check(reduced!=null && reduced.vy()<11 && reduced.vy()>7 && reduced.vy()*reduced.vy()<=3*g);
        check(lip.offLip(4.98,4,4.5,step,g,11,h->h>4.75?7:0).vy()==Math.sqrt(48));
        check(new JumpArc((x,y,z)->y==6?stone:pillar.at(x,y,z),.6,1.8)
            .offLip(4.98,4,4.5,step,g,11,h->0)==null);
        var hop=lip.offLip(5.17,4,4.5,step,g);
        check(hop!=null && Math.abs(hop.vy()-Math.sqrt(48))<1e-6 && hop.vx()>0 && hop.vz()==0);
        check(lip.offLip(4.5,4,4.5,step,g)==null);
        check(lip.offLip(5.4,4,4.5,step,g)==null);
        check(new JumpArc((x,y,z)->y==6?stone:pillar.at(x,y,z),.6,1.8).offLip(5.17,4,4.5,step,g)==null);
        check(new JumpArc((x,y,z)->x==5 && y<0?Block.UNLOADED:pillar.at(x,y,z),.6,1.8)
            .offLip(5.17,4,4.5,step,g)==null);
        check(lip.offLip(4.93,4,4.5,step,g)!=null);
        var tall=new VerticalRoute.Step(new VerticalRoute.Cell(4,8,4),new VerticalRoute.Cell(5,0,4),
            VerticalRoute.Move.DROP,12);
        var higher=new JumpArc((x,y,z)->y<0 || (x==4 && y<8)?stone:air,.6,1.8);
        var drop12=new VerticalRoute.Step(new VerticalRoute.Cell(4,12,4),new VerticalRoute.Cell(5,0,4),
            VerticalRoute.Move.DROP,22);
        var tower=new JumpArc((x,y,z)->y<0 || (x==4 && y<12)?stone:air,.6,1.8);
        var far=new VerticalRoute.Cell(10,0,4);
        check(JumpArc.buildMomentum(0,0,5.5,0,.033));
        check(JumpArc.buildMomentum(.15,1.7,5.5,.16,.033));
        check(!JumpArc.buildMomentum(.35,1,5.5,.1,.033));
        check(!JumpArc.buildMomentum(0,0,5.5,.29,.033));
        check(!JumpArc.buildMomentum(.30,5,5.5,.05,.05));
        check(!JumpArc.buildMomentum(0,5.5,5.5,0,.033));
        int[] odds={20,40,60,75,90,90};
        for(int depth=2;depth<=7;depth++) {
            int jumps=0;
            for(int roll=0;roll<100;roll++) if(JumpArc.preferJump(depth,roll)) jumps++;
            check(jumps==odds[depth-2]);
        }
        var low=new VerticalRoute.Step(new VerticalRoute.Cell(4,2,4),new VerticalRoute.Cell(5,0,4),
            VerticalRoute.Move.DROP,0);
        BlockSource lowMap=(x,y,z)->y<0 || (x==4 && y<2)?stone:air;
        var shortEdge=new JumpArc(lowMap,.6,1.8);
        var stride=shortEdge.runOff(4.5,2,4.5,low,g,6,far,c->true);
        check(stride!=null && stride.vy()==0 && stride.vx()>0 && stride.vx()<=6 && stride.vz()==0);
        check(stride.vx()==6 && stride.target().x()==7 && stride.distance()<3.2);
        // Candidate 14 stalled here waiting for a centring push to decay.
        for(double offset:new double[]{-.49,-.36,-.22,.29,.49,.68}) {
            var moving=shortEdge.runOff(4.5+offset,2,4.6,low,g,6,far,c->true);
            check(moving!=null && moving.vx()==6 && moving.vy()==0 && moving.vz()==0);
        }
        var shortRun=shortEdge.runOff(4.98,2,4.5,low,g,6,far,c->c.x()!=6);
        check(shortRun!=null && shortRun.target().equals(low.to()) && shortRun.vy()==0 && shortRun.vx()>0);
        check(shortEdge.runOff(4.98,2,4.5,low,g,6,low.to(),c->true).target().equals(low.to()));
        check(shortEdge.runOff(4.5,2,4.5,low,g,6,far,c->false)==null);
        check(shortEdge.runOff(4.5,2,4.8,low,g,6,far,c->true)==null);
        check(new JumpArc((x,y,z)->x==6 && y==3?stone:lowMap.at(x,y,z),.6,1.8)
            .runOff(4.98,2,4.5,low,g,6,far,c->true).target().equals(low.to()));
        check(new JumpArc((x,y,z)->x==5?Block.UNLOADED:lowMap.at(x,y,z),.6,1.8)
            .runOff(4.5,2,4.5,low,g,6,far,c->true)==null);
        var north=new VerticalRoute.Step(low.from(),new VerticalRoute.Cell(4,0,3),VerticalRoute.Move.DROP,0);
        var northRun=new JumpArc((x,y,z)->y<0 || (z==4 && y<2)?stone:air,.6,1.8)
            .runOff(4.5,2,4.85,north,g,6,new VerticalRoute.Cell(4,0,-1),c->true);
        check(northRun!=null && northRun.vz()==-6 && northRun.vx()==0 && northRun.vy()==0);
        var leap=tower.dropJump(4.5,12,4.5,drop12,g,11,h->h<=12.75?22:25,far,c->true);
        check(leap!=null && leap.target().equals(new VerticalRoute.Cell(7,0,4)) && leap.distance()==3);
        check(leap!=null && leap.vy()==Math.sqrt(48) && leap.vx()>2.5 && leap.vz()==0);
        check(tower.dropJump(4.5,12,4.5,drop12,g,11,h->22,far,c->false)==null);
        var two=lip.dropJump(4.5,4,4.5,step,g,11,h->0,far,c->c.x()<7);
        check(two!=null && two.vy()==11 && Math.abs(two.vx()*(11+Math.sqrt(121+8*g))/g-2)<.001);
        var near=lip.dropJump(4.5,4,4.5,step,g,11,h->0,step.to(),c->true);
        check(near!=null && near.vx()*(near.vy()+Math.sqrt(near.vy()*near.vy()+8*g))/g<1.5);
        check(lip.resumeChase(6.5,0,4.5,1,0,4,0,.25,false));
        check(!lip.resumeChase(6.5,0,4.5,-1,0,4,0,.25,false));
        check(!lip.resumeChase(6.5,0,4.5,1,0,4,0,0,false));
        check(!lip.resumeChase(6.5,0,4.5,1,0,4,0,.25,true));
        check(!lip.resumeChase(6.5,0,4.5,1,0,2,0,.25,false));
        check(higher.offLip(5.1,8,4.5,tall,g)!=null);
        check(new JumpArc(ledgeMap,.6,1.8).ledgeAhead(walk,3.5,0,4.5,1,0,7,history,2*11.8/35,2,full));
        check(!new JumpArc((x,y,z)->x==5 && y==1?stone:ledgeMap.at(x,y,z),.6,1.8)
            .ledgeAhead(walk,3.5,0,4.5,1,0,7,history,2*11.8/35,2,full));
        BlockSource pit=(x,y,z)->y<0 || x<4 || z<3 || z>5?stone:x==4 && z==4?ladder:air;
        var side=new JumpArc(pit,.6,1.8).sideEntry(5.3,0,4.5,4.5,4.5,1);
        check(side!=null && side.sideX()==4.5 && side.sideZ()==5.5);
        var other=new JumpArc((x,y,z)->z==5?Block.UNLOADED:pit.at(x,y,z),.6,1.8)
            .sideEntry(5.3,0,4.5,4.5,4.5,1);
        check(other!=null && other.sideZ()==3.5);
        check(new JumpArc((x,y,z)->z!=4?Block.UNLOADED:pit.at(x,y,z),.6,1.8)
            .sideEntry(5.3,0,4.5,4.5,4.5,1)==null);
        check(PursuitRoutes.ranged("Skeleton_Archer_Patrol") && PursuitRoutes.ranged("Zombie_Mage"));
        check(!PursuitRoutes.ranged("Skeleton_Fighter"));
        var runway=new JumpArc(ledgeMap,.6,1.8);
        // New World 45. Several short player hops preceded a stuck return to step2.
        var replay=PlayerTravel.of(new Object());
        Object runner=new Object();
        for(double range:new double[]{4.25,3.62,4.58,2.37,1.66,2.26,.75,3.48}) {
            replay.observe(runner,true,true,false,false,2,0,0,0,.1);
            for(int i=1;i<=5;i++) replay.observe(runner,true,false,true,false,2,range*i/6,1.9,0,.1);
            replay.observe(runner,true,true,false,false,2,range,0,0,.1);
        }
        check(Math.abs(replay.limit(2,7)-2.925)<.001);
        double dist=Math.hypot(3.17,-.27);
        check(runway.backUp(walk,7.5,0,4.5,3.17/dist,-.27/dist,dist,replay,2*11.8/35,2,full)!=null);
        // Candidate 16 stalled at the east corner after stepping off to chase a moving player.
        var corner=new JumpArc((x,y,z)->y<0 || (x>=56 && x<62 && z>=6 && z<13 && y<2)?stone:air,.6,1.8);
        double cornerDist=Math.hypot(-2.87,4.64);
        var turn=corner.backUp(walk,62.30,0,6.66,-2.87/cornerDist,4.64/cornerDist,cornerDist,
            history,2*11.8/35,2,full);
        check(turn!=null && turn.aligned(-2.87/cornerDist,4.64/cornerDist,2));
        check(corner.walkLine(62.30,0,6.66,turn.x(),turn.z()));
        double toPlayer=Math.hypot(59.43-turn.x(),11.30-turn.z());
        check(turn.aligned((59.43-turn.x())/toPlayer,(11.30-turn.z())/toPlayer,2));
        check(corner.ledgeAhead(walk,turn.x(),0,turn.z(),(59.43-turn.x())/toPlayer,
            (11.30-turn.z())/toPlayer,toPlayer,history,2*11.8/35,2,full));
        var noFloor=new JumpArc((x,y,z)->x>=63?Block.UNLOADED:
            y<0 || (x>=56 && x<62 && z>=6 && z<13 && y<2)?stone:air,.6,1.8);
        check(noFloor.backUp(walk,62.30,0,6.66,-2.87/cornerDist,4.64/cornerDist,cornerDist,
            history,2*11.8/35,2,full)==null);
        check(corner.resumeChase(58.5,2,8.5,1,0,3,0,.30,false));
        check(!corner.resumeChase(61.5,2,8.5,1,0,3,0,.30,false));
        var backup=runway.backUp(walk,7.5,0,4.5,1,0,3,history,2*11.8/35,2,full);
        check(backup!=null && backup.x()<6 && backup.aligned(1,0,2));
        check(!backup.aligned(0,1,2) && !backup.aligned(1,0,0));
        BlockSource backFace=(x,y,z)->(y<0 || (x<=13 && x>=8 && y<2))?stone:air;
        check(new JumpArc(backFace,.6,1.8).backUp(walk,14.5,0,4.5,-1,0,4,history,2*11.8/35,2,full)!=null);
        check(new JumpArc((x,y,z)->x==6?Block.UNLOADED:ledgeMap.at(x,y,z),.6,1.8)
            .backUp(walk,7.5,0,4.5,1,0,3,history,2*11.8/35,2,full)==null);
        check(new JumpArc((x,y,z)->x==6?air:ledgeMap.at(x,y,z),.6,1.8)
            .backUp(walk,7.5,0,4.5,1,0,3,history,2*11.8/35,2,full)==null);
        var high=ledge(2.1,3,2,false,7,2);
        check(high!=null && high.rise()==2 && high.speed()<=7 && high.lift()<=Math.sqrt(147));
        check(ledge(0,0,2,false,7,2)!=null);
        check(ledge(1.92,5,2,false,7,2)!=null);
        check(ledge(2.1,3,2,true,7,2)==null);
        check(ledge(2.1,3,3,false,7,3)==null);
        check(ledge(2.1,3,2,false,0,2)==null);
        check(ledge(2.1,3,2,false,7,0)==null);
        check(jump(0,7,false,false)==null);
        check(jump(1,0,false,false)==null);
        check(jump(2,4,false,false).gait().equals("run"));
        check(jump(4,4,false,false)==null);
        check(jump(4,7,false,false).gait().equals("sprint"));
        check(jump(5,7,false,false)==null);
        check(jump(2,7,true,false)==null);
        check(jump(2,7,false,true)==null);
        for(int missing:new int[]{-1,1,2}){
            BlockSource b=(x,y,z)->x==0 && y>=0 && y<4 && y!=missing?ladder:x==1 && y==3?stone:air;
            var exit=LadderExit.find(b,new JumpArc(b,.6,1.8),0,0,0,3,0,10);
            check(missing==-1 ? exit!=null && exit.top()==4 && exit.dx()==1 : exit==null);
        }
        var measured=PlayerTravel.of(new Object());
        Object id=new Object();
        measured.observe(id,true,true,false,false,2,0,0,0,.1);
        for(int i=1;i<=5;i++)measured.observe(id,true,false,true,false,2,i*.7,1.6,0,.1);
        measured.observe(id,true,true,false,false,2,4.2,0,0,.1);
        check(measured.limit(2,9)==4.2 && measured.limit(1,3)==3);
        check(Math.abs(measured.lift(10,10)-Math.sqrt(32))<.001);
        measured.observe(id,false,true,false,false,2,8,0,0,.1);
        check(measured.limit(2,9)==4.2);
        check(measured.limit(2,3)==3 && measured.lift(10,4)==4);
        for(int n=0;n<22;n++) {
            measured.observe(id,true,true,false,false,2,0,0,0,.1);
            for(int i=1;i<=5;i++) measured.observe(id,true,false,true,false,2,i*.7,n==1?2.8:1.5,0,.1);
            measured.observe(id,true,true,false,false,2,n==1?9:4,0,0,.1);
            if(n==1) check(measured.limit(2,10)==4.2);
        }
        check(measured.limit(2,10)==4 && measured.lift(10,10)==Math.sqrt(30));
        System.out.println("PASS "+checks+" jump and ladder checks");
    }
}
