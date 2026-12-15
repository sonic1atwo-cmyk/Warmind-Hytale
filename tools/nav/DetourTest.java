import dev.warmind.hytale.nav.Detour;
import dev.warmind.hytale.nav.Detour.*;
import static dev.warmind.hytale.nav.Detour.Status.*;
import java.util.*;

class DetourTest {
    static final Foot a = new Foot(0,0,0), b = new Foot(6,0,0);
    static class Grid implements Terrain {
        Set<Foot> tiles = new HashSet<>();
        public boolean safe(Foot p) { return tiles.contains(p); }
        public boolean canWalk(Foot p, Foot q) { return true; }
    }
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static Detour run(Grid g, Status expected, int budget) {
        Detour d = new Detour(g,a,b,budget);
        Status s = d.advance(0);
        check(d.expanded()==0);
        for(int i=0; s==SEARCHING && i<budget; i++) {
            s=d.advance(1);
            check(d.expanded()==i+1);
        }
        check(s==expected && d.advance(10)==expected);
        Foot prev=a;
        for(Foot q:d.steps()) {
            check(Detour.stillSafe(g,prev,q));
            prev=q;
        }
        check(expected==READY ? prev.equals(b) : d.steps().isEmpty());
        return d;
    }
    public static void main(String[] args) {
        for(int width=1;width<=2;width++) {
            Grid g=new Grid();
            for(int x=0;x<=6;x++) for(int z=-3;z<=3;z++)
                if(x<2 || x>=2+width || Math.abs(z)==3) g.tiles.add(new Foot(x,0,z));
            run(g,LIMIT,1);
            Detour d=run(g,READY,100);
            check(d.steps().size()==12);
            Foot first=d.steps().get(0);
            g.tiles.remove(first);
            check(!Detour.stillSafe(g,a,first));
            g.tiles.add(first);
            g.tiles.removeIf(p->p.x()==2);
            for(int z=-3;z<=3;z++) g.tiles.add(new Foot(2,-2,z));
            run(g,BLOCKED,100);
            g.tiles.remove(b);
            run(g,INVALID,100);
        }
        Grid stairs=new Grid();
        for(int x=0;x<=6;x++) stairs.tiles.add(new Foot(x,Math.min(x,6-x),0));
        run(stairs,READY,20);
        Grid ceiling=new Grid(){ public boolean canWalk(Foot p,Foot q){return q.x()!=3;} };
        ceiling.tiles.addAll(stairs.tiles);
        run(ceiling,BLOCKED,20);
        check(!Detour.stillSafe(stairs,a,b));
        System.out.println("PASS: detours, sealed drops, missing terrain, stairs, clearance, changed steps and budgets");
    }
}
