import dev.warmind.hytale.nav.VerticalRoute;
import dev.warmind.hytale.nav.VerticalRoute.*;
import java.util.*;

class VerticalTest implements Terrain {
    final Set<Cell> floors = new HashSet<>(), rungs = new HashSet<>();
    double estimate = 3;
    boolean clear = true;
    public boolean floor(Cell c) { return floors.contains(c); }
    public boolean ladder(Cell c) { return rungs.contains(c); }
    public boolean clear(Cell a,Cell b,Move m) { return clear; }
    public double damage(Cell a,Cell b) { return estimate; }
    static Cell c(int x,int y) { return new Cell(x,y,0); }
    static void check(boolean b) { if (!b) throw new AssertionError(); }
    int tests;
    void run(Cell a, Cell b, double budget, Result expected, Move... required) {
        var plan = new VerticalRoute(this,a,b,6,budget,100);
        Result result = plan.advance(0);
        for(int i=0;i<100 && result==Result.SEARCHING;i++) result=plan.advance(1);
        check(result==expected);
        check(plan.advance(1)==expected);
        if(expected!=Result.FOUND) check(plan.steps().isEmpty());
        for(Move m:required) check(plan.steps().stream().anyMatch(s->s.move()==m));
        if(required.length>0 && required[0]!=Move.DROP)
            check(plan.steps().stream().noneMatch(s->s.move()==Move.DROP));
        tests++;
    }
    void test() {
        Cell top=c(0,4), base=c(1,0);
        floors.addAll(List.of(top,base));
        var drop = new VerticalRoute(this,top,base,6,3,10);
        check(drop.advance(10)==Result.FOUND);
        check(drop.canCommit(this,0,top,5,1,0));
        check(!drop.canCommit(this,0,top,3,1,0));
        check(!drop.canCommit(this,0,top,5,1,1));
        floors.remove(base);
        check(!drop.canCommit(this,0,top,5,1,0));
        floors.add(base);
        run(top,base,3,Result.FOUND,Move.DROP);
        run(top,base,2,Result.BLOCKED);
        run(base,top,3,Result.BLOCKED);
        estimate=Double.NaN;
        run(top,base,10,Result.BLOCKED);
        estimate=3;
        clear=false;
        run(top,base,10,Result.BLOCKED);
        clear=true;
        for(int y=0;y<4;y++) rungs.add(c(1,y));
        run(top,base,3,Result.FOUND,Move.LADDER);
        run(base,top,0,Result.FOUND,Move.LADDER);
        rungs.remove(c(1,2));
        run(base,top,0,Result.BLOCKED);
        rungs.clear();
        floors.add(c(2,-4));
        run(top,c(2,-4),5,Result.BLOCKED);
        run(top,c(2,-4),6,Result.FOUND,Move.DROP);
        floors.add(c(0,11));
        run(c(0,11),base,10,Result.BLOCKED);
        floors.addAll(List.of(new Cell(0,3,1),new Cell(0,2,2),new Cell(1,1,2),new Cell(1,0,1)));
        run(top,base,3,Result.FOUND,Move.WALK);
        check(new VerticalRoute(this,top,base,6,3,1).advance(1)==Result.LIMIT);
        System.out.println("PASS "+tests+" routes and search limit");
    }
    public static void main(String[] args){new VerticalTest().test();}
}
