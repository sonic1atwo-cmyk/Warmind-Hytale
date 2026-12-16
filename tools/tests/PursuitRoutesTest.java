import dev.warmind.hytale.nav.*;
import dev.warmind.hytale.nav.VerticalRoute.*;
import java.util.Set;

public final class PursuitRoutesTest {
    static int checks;
    static void check(boolean ok) { if(!ok) throw new AssertionError("route "+(checks+1)); checks++; }
    static class MapView implements Terrain {
        Set<Cell> floors,rungs;
        MapView(Set<Cell> f,Set<Cell> r) { floors=f; rungs=r; }
        public boolean floor(Cell c) { return floors.contains(c); }
        public boolean ladder(Cell c) { return rungs.contains(c); }
        public boolean clear(Cell a,Cell b,Move m) { return true; }
        public double damage(Cell a,Cell b) { return 10; }
    }
    public static void main(String[] args) {
        Cell a=new Cell(0,0,0), b=new Cell(1,0,0), c=new Cell(2,0,0), top=new Cell(3,3,0);
        Cell mid=new Cell(2,1,0), high=new Cell(2,2,0);
        var pit=new MapView(Set.of(a,b,c,top),Set.of(c,mid,high));
        var routes=new PursuitRoutes();
        check(routes.decide(0,1,a,top,true,50,pit,Set.of(),0).state()==SquadMovement.State.SEARCH);
        check(routes.decide(1,1,a,top,true,50,pit,Set.of(),24).step().to().equals(b));
        check(routes.decide(2,1,b,top,true,50,pit,Set.of(),24).step().to().equals(mid));
        check(routes.decide(3,1,c,top,true,50,pit,Set.of(),24).step().move()==Move.LADDER);
        check(routes.decide(4,1,c,null,false,50,pit,Set.of(),24).state()==SquadMovement.State.NATIVE);
        check(PursuitRoutes.descent(top,high,pit,Set.of()).equals(c));
        check(PursuitRoutes.descent(top,high,pit,Set.of(mid))==null);
        check(PursuitRoutes.fallback(new Cell(4,3,0),pit,Set.of()).equals(top));
        Cell pillar=new Cell(0,5,0);
        var assigned=new Cell(1,0,0);
        var upper=new Cell(1,2,0);
        var floors=new MapView(Set.of(assigned,upper),Set.of());
        check(PursuitRoutes.goal(assigned,new Cell(2,2,0),floors,Set.of()).equals(upper));
        check(PursuitRoutes.goal(assigned,new Cell(2,2,0),floors,Set.of(upper)).equals(assigned));
        var drop=new Step(pillar,b,Move.DROP,10);
        var over=new Cell(1,5,0);
        check(PursuitRoutes.supportCell(over,drop,1.05,5,.5,.3).equals(pillar));
        check(PursuitRoutes.supportCell(over,drop,1.35,5,.5,.3).equals(over));
        check(PursuitRoutes.supportCell(over,drop,1.05,4.8,.5,.3).equals(over));
        check(PursuitRoutes.supportCell(over,drop,1.05,5,.8,.3).equals(over));
        check(PursuitRoutes.supportCell(over,null,1.05,5,.5,.3).equals(over));
        var ledge=new MapView(Set.of(pillar,b),Set.of());
        check(routes.decide(5,2,pillar,b,false,50,ledge,Set.of(),24).step()==null);
        check(routes.decide(6,3,pillar,b,true,14,ledge,Set.of(),24).step()==null);
        check(routes.decide(7,4,pillar,b,true,50,ledge,Set.of(),24).step().move()==Move.DROP);
        check(routes.decide(8,4,pillar,b,true,12,ledge,Set.of(),24).step()==null);
        check(routes.decide(9,5,a,b,false,50,pit,Set.of(b),24).state()==SquadMovement.State.WAIT);
        System.out.println("PASS "+checks+" pursuit route checks");
    }
}
