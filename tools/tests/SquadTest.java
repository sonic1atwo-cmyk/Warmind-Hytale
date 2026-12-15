import java.util.*;
import dev.warmind.hytale.nav.VerticalRoute.*;
import dev.warmind.hytale.nav.SquadMovement;
import static dev.warmind.hytale.nav.SquadMovement.State.*;

public class SquadTest implements Terrain {
    final Set<Cell> ground=new HashSet<>(), ladder=new HashSet<>();
    public boolean floor(Cell c){return ground.contains(c);}
    public boolean ladder(Cell c){return ladder.contains(c);}
    public boolean clear(Cell a,Cell b,Move m){return true;}
    public double damage(Cell a,Cell b){return 5;}
    static Cell c(int x,int z){return new Cell(x,0,z);}
    static int checks;
    static void check(boolean ok){checks++; if(!ok)throw new AssertionError("check "+checks);}
    SquadMovement m=new SquadMovement(new SquadMovement.Policy(1,3,5,2,6,5,2,100));
    SquadMovement.Order step(long id,int t,Cell a,Cell b){
        return m.tick(id,t,a,b,false,true,10,this,Set.of(),100);
    }
    void run(){
        Cell a=c(0,0), b=c(2,0), door=c(1,0);
        ground.addAll(List.of(a,b,door,c(1,1),c(1,-1)));
        var left=m.formation(1,b,1,0,0,this,Set.of(),0).orElseThrow();
        var right=m.formation(2,b,1,0,0,this,Set.of(),0).orElseThrow();
        check(!left.equals(right));
        check(m.formation(3,b,1,0,0,this,Set.of(),0).orElseThrow().equals(door));
        m.sweep(3);
        check(m.tick(1,4,a,b,true,true,10,this,Set.of(),1).state()==NATIVE);
        check(m.tick(1,9,a,b,true,true,10,this,Set.of(),1).state()==SEARCH);
        check(step(1,10,a,b).step().to().equals(door));
        check(step(2,10,b,a).state()==WAIT);
        check(step(1,11,door,b).state()==STEP);
        check(step(1,12,b,b).state()==ARRIVED);
        check(step(2,13,b,a).state()==STEP);
        m.cancel(2);
        check(step(3,14,a,b).state()==STEP);
        ground.remove(door);
        check(step(3,15,a,b).state()==RETRY);
        ground.addAll(List.of(door,c(0,1),c(2,1)));
        check(step(3,16,a,b).state()==RETRY);
        check(step(3,17,a,b).step().to().equals(door));
        check(step(3,22,a,b).state()==RETRY);
        check(step(3,24,a,b).step().to().equals(c(0,1)));
        m.cancel(3);
        Cell top=new Cell(-1,4,0);
        ground.add(top);
        for(int y=0;y<4;y++)ladder.add(new Cell(0,y,0));
        check(step(4,25,a,top).step().move()==Move.LADDER);
        check(step(5,25,top,a).state()==WAIT);
        m.sweep(28);
        check(step(5,28,top,a).step().move()==Move.LADDER);
        m.cancel(5);
        ladder.clear();
        check(m.tick(6,29,top,a,false,true,6,this,Set.of(),100).state()==RETRY);
        check(step(7,30,top,a).step().move()==Move.DROP);
        System.out.println("PASS "+checks+" squad checks");
    }
    public static void main(String[] args){new SquadTest().run();}
}
