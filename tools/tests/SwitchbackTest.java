import dev.warmind.hytale.test.*;
import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.*;
import dev.warmind.hytale.bridge.*;
import java.util.*;

public class SwitchbackTest {
    static Course c=Courses.ALL.get("switchback");
    static int checks;
    static void check(boolean ok) { if(!ok)throw new AssertionError("switchback "+(checks+1));checks++; }
    static Course.Sample at(double t,double x,double y,double z) {
        return new Course.Sample(t,true,true,x,y,z,70,70);
    }
    static VerticalRoute path(boolean gate, Cell start) {
        var tiles=new HashMap<Cell,Block>();
        var air=new Block(true,false,true,false,false,0,"air");
        var stone=new Block(true,true,false,false,false,0,"stone");
        var ladder=new Block(true,true,true,false,true,0,"ladder");
        for(var a:c.solids()) tiles.put(new Cell(a[0],a[1],a[2]),stone);
        for(var a:c.ladders()) tiles.put(new Cell(a[0],a[1],a[2]),ladder);
        if(gate) for(int y=4;y<=6;y++) tiles.remove(new Cell(9,y,1));
        var terrain=new WorldTerrain((x,y,z)->tiles.getOrDefault(new Cell(x,y,z),air),
            new Actor("Walk",.6,1.9,1,3,32,70,70,15,true));
        var plan=new VerticalRoute(terrain,start,new Cell(13,4,4),32,0,256);
        check(plan.advance(256)==Result.FOUND);
        return plan;
    }
    public static void main(String[] args) {
        var j=new Judge(c);
        j.judge(at(0,13.5,4,4.5));
        check(j.judge(at(2,13.5,4,4.5)).result()==Course.Result.PENDING);
        j=new Judge(c);
        j.judge(at(0,3.5,0,4.5)); j.judge(at(4.2,3.5,0,4.5));
        check(j.progress().stalls()==1);
        j.judge(at(5,1.5,0,4.5)); check("retreat".equals(j.checkpoint()));
        j.judge(at(10,5.5,4,1.5)); check("summit".equals(j.checkpoint()));
        j.judge(at(14,9.5,0,4.5)); check(j.progress().fell());
        j.judge(at(20,11.5,4,5.5)); check("crossed".equals(j.checkpoint()));
        j.judge(at(22,13.5,4,4.5));
        check(j.judge(at(23.1,13.5,4,4.5)).result()==Course.Result.PASS);
        j=new Judge(c);
        j.judge(at(1,1.5,0,4.5));
        j.judge(at(2,5.5,4,1.5));
        check(j.judge(at(3,12.1,4,5.03)).result()==Course.Result.PENDING);
        check(j.judge(at(5,12.67,4,5.03)).result()==Course.Result.PENDING);
        check(j.judge(at(6.1,12.67,4,5.03)).result()==Course.Result.PASS);
        var initial=path(false,new Cell(3,0,4));
        check(initial.steps().get(0).to().x()==2);
        check(initial.steps().stream().anyMatch(s->s.move()==Move.LADDER));
        check(initial.steps().stream().anyMatch(s->s.to().x()==9 && s.to().z()==8));
        check(path(true,new Cell(5,4,1)).steps().stream().anyMatch(s->s.to().x()==9 && s.to().z()==1));
        check(path(true,new Cell(9,0,4)).steps().stream().anyMatch(s->s.move()==Move.LADDER));
        System.out.println("PASS "+checks+" Switchback checks");
    }
}
