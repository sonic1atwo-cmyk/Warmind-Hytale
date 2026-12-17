import dev.warmind.hytale.bridge.Actor;
import dev.warmind.hytale.bridge.Block;
import dev.warmind.hytale.bridge.BlockSource;
import dev.warmind.hytale.nav.VerticalRoute;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import dev.warmind.hytale.nav.VerticalRoute.Move;
import dev.warmind.hytale.nav.WorldTerrain;

import java.util.HashMap;
import java.util.Map;

/** WorldTerrain on a fake world: floors, steps, ceilings, unloaded cells, ladders, pillar drops, fall damage. */
public class TerrainTest {
    static int fails;
    static void check(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) fails++; }

    static final Block AIR = new Block(true, false, true, false, false, 0, "air");
    static final Block STONE = new Block(true, true, false, false, false, 0, "stone");
    static final Block LADDER = new Block(true, false, true, false, true, 0, "ladder");
    static final Block LAVA = new Block(true, false, true, true, false, 5, "lava");

    static final class Fake implements BlockSource {
        final Map<String, Block> m = new HashMap<>(); int minX = -20, maxX = 20;
        Fake ground(int y) { for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) set(x, y, z, STONE); return this; }
        Fake set(int x, int y, int z, Block b) { m.put(x + "," + y + "," + z, b); return this; }
        public Block at(int x, int y, int z) {
            if (x < minX || x > maxX) return Block.UNLOADED;
            return m.getOrDefault(x + "," + y + "," + z, AIR);
        }
    }
    // skeleton-ish: 0.6 wide, 1.9 tall, climb 1, drop 3, gravity 32, 100 hp, roll speed 15
    static Actor actor(double hp) { return new Actor("Walk", 0.6, 1.9, 1, 3, 32, hp, 100, 15, true); }

    public static void main(String[] a) {
        Fake w = new Fake().ground(79);
        WorldTerrain t = new WorldTerrain(w, actor(100));
        check("flat ground is a floor", t.floor(new Cell(0, 80, 0)));
        check("mid-air is not a floor", !t.floor(new Cell(0, 82, 0)));
        w.set(1, 80, 0, STONE);
        check("1-block step up walkable", t.clear(new Cell(0, 80, 0), new Cell(1, 81, 0), Move.WALK) && t.floor(new Cell(1, 81, 0)));
        w.set(0, 82, 0, STONE);
        check("step up blocked by low ceiling over start", !t.clear(new Cell(0, 80, 0), new Cell(1, 81, 0), Move.WALK));
        w.set(0, 82, 0, AIR); w.set(2, 80, 0, STONE); w.set(2, 81, 0, STONE);
        check("2-block step needs climb > 1", !t.clear(new Cell(1, 81, 0), new Cell(2, 83, 0), Move.WALK));
        check("unloaded cell is never a floor", !t.floor(new Cell(25, 80, 0)));
        w.set(3, 80, 0, LAVA);
        check("lava is not a floor cell", !t.floor(new Cell(3, 80, 0)));

        // pillar: top at y 83 (stand at 84), ground at 79 (stand at 80): 4-block drop
        Fake p = new Fake().ground(79);
        for (int y = 80; y <= 83; y++) p.set(0, y, 0, STONE);
        WorldTerrain pt = new WorldTerrain(p, actor(100));
        check("top of pillar is a floor", pt.floor(new Cell(0, 84, 0)));
        check("drop off the pillar side is clear", pt.clear(new Cell(0, 84, 0), new Cell(1, 80, 0), Move.DROP));
        double dmg = pt.damage(new Cell(0, 84, 0), new Cell(1, 80, 0));
        System.out.println("     4-block drop estimate: " + dmg + " of 100 hp");
        check("4-block drop has a finite, non-negative estimate", Double.isFinite(dmg) && dmg >= 0);
        check("unknown gravity gives NaN, not a guess",
                Double.isNaN(new Actor("Walk", .6, 1.9, 1, 3, Double.NaN, 100, 100, 15, true).fallDamage(4)));
        VerticalRoute r = new VerticalRoute(pt, new Cell(0, 84, 0), new Cell(3, 80, 0), 6, 60, 500);
        VerticalRoute.Result res = r.advance(500);
        check("route off the pillar found within 60 hp budget: " + res + " " + r.steps(), res == VerticalRoute.Result.FOUND
                && r.steps().stream().anyMatch(s -> s.move() == Move.DROP));
        VerticalRoute tight = new VerticalRoute(pt, new Cell(0, 84, 0), new Cell(3, 80, 0), 6, 0, 500);
        check("no damage budget, no ladder: blocked, not forced", tight.advance(500) != VerticalRoute.Result.FOUND);

        // same pillar with a ladder on its east face: prefer the ladder (no damage)
        for (int y = 80; y <= 83; y++) p.set(1, y, 0, LADDER);
        VerticalRoute lr = new VerticalRoute(pt, new Cell(0, 84, 0), new Cell(3, 80, 0), 6, 60, 2000);
        VerticalRoute.Result lres = lr.advance(2000);
        check("with a ladder the route uses it and takes no drop: " + lres + " " + lr.steps(),
                lres == VerticalRoute.Result.FOUND && lr.steps().stream().noneMatch(s -> s.move() == Move.DROP)
                        && lr.steps().stream().anyMatch(s -> s.move() == Move.LADDER));
        // A climbable with Solid material is traversable, not a floor under the next rung.
        Block solidRung=new Block(true,true,true,false,true,0,"solid_ladder");
        for(int y=80;y<84;y++) p.set(1,y,0,solidRung);
        Cell start=new Cell(0,84,0), first=new Cell(1,83,0), base=new Cell(1,80,0);
        check("ladder top cannot masquerade as a floor", !pt.floor(new Cell(1,84,0)));
        check("solid ladder ends on real ground", base.equals(
            dev.warmind.hytale.nav.PursuitRoutes.descent(start,first,pt,java.util.Set.of())));
        p.set(1,79,0,LAVA);
        check("no descent into lava", dev.warmind.hytale.nav.PursuitRoutes.descent(
                start,first,pt,java.util.Set.of())==null);
        Cell tall=new Cell(0,88,0), ground=new Cell(1,80,0);
        Fake field=new Fake().ground(79);
        WorldTerrain shaft=new WorldTerrain(field,actor(100));
        check("open nine-block shaft can be considered",shaft.clear(new Cell(0,89,0),ground,Move.DROP));
        check("search stops beyond 32 blocks",!shaft.clear(new Cell(0,113,0),ground,Move.DROP));
        field.set(1,85,0,LAVA);
        check("reject hazard in shaft", !shaft.clear(tall,ground,Move.DROP));
        Fake tower=new Fake().ground(79);
        for(int h=80;h<88;h++) tower.set(0,h,0,STONE);
        var routes=new dev.warmind.hytale.nav.PursuitRoutes();
        var skeleton=new WorldTerrain(tower,new Actor("Walk",.6,1.9,1,3,32,70,70,15,true));
        var healthy=routes.decide(1,1,tall,ground,true,70,70,skeleton,java.util.Set.of(),32);
        check("8-block drop with 27 predicted damage is affordable at 70/70",
            healthy.step()!=null && healthy.step().move()==Move.DROP && healthy.step().damage()==27);
        check("same drop refused at 40/70 after injury",
            routes.decide(2,1,tall,ground,true,40,70,skeleton,java.util.Set.of(),32).step()==null);
        check("no voluntary damaging drop on ordinary approach",
            routes.decide(3,2,tall,ground,false,70,70,skeleton,java.util.Set.of(),32).step()==null);
        // Candidate 17 ladder: the body spans the outer corner but the centre is over air.
        BlockSource platform=(x,y,z)->y<80 || (x>=134 && x<=136 && z>=19 && z<=27 && y<85)?STONE:AIR;
        var cornerTerrain=new WorldTerrain(platform,new Actor("Walk",.6,1.9,1,3,32,70,70,21,true));
        var overhang=new Cell(137,85,18);
        var actualFloor=new Cell(136,85,19);
        var chaseGoal=new Cell(140,80,15);
        var cornerRoutes=new dev.warmind.hytale.nav.PursuitRoutes();
        check("ladder corner centre is not a valid route start", !cornerTerrain.floor(overhang)
            && cornerTerrain.floor(actualFloor));
        var feet=new dev.warmind.hytale.nav.JumpArc(platform,.6,1.9);
        var recovered=feet.footing(137.24,85,18.79,cornerTerrain,java.util.Set.of());
        check("do not reach over air",feet.footing(137.31,85,18.79,cornerTerrain,java.util.Set.of())==null);
        check("do not cross occupied corner",feet.footing(137.24,85,18.79,cornerTerrain,java.util.Set.of(actualFloor))==null);
        check("do not correct ordinary supported movement",feet.footing(136.95,85,19.04,cornerTerrain,java.util.Set.of())==null);
        check("recover opposite corner",new Cell(134,85,27).equals(feet.footing(133.8,85,28.15,cornerTerrain,java.util.Set.of())));
        check("recover straight edge",actualFloor.equals(feet.footing(136.5,85,18.79,cornerTerrain,java.util.Set.of())));
        check("do not correct mid-fall",feet.footing(137.24,84.7,18.79,cornerTerrain,java.util.Set.of())==null);
        check("recover supported corner beneath grounded feet",actualFloor.equals(recovered));
        for(int fps:new int[]{20,30,60}) {
            double dt=1.0/fps,len=Math.hypot(.74,.71);
            double factor=dev.warmind.hytale.nav.JumpArc.footingScale(len,dt);
            double travel=0;
            for(int tick=0;tick<fps;tick++) {
                travel+=dt*factor;
                factor*=Math.pow(.82,60*dt);
            }
            check("corrected centre returns to the corner at "+fps+" Hz",
                travel<=1 && (int)Math.floor(137.24-.74*travel)==136 && (int)Math.floor(18.79+.71*travel)==19);
        }
        BlockSource headBlocked=(x,y,z)->x==136 && z==19 && y==86?STONE:platform.at(x,y,z);
        check("reject blocked headroom",new dev.warmind.hytale.nav.JumpArc(headBlocked,.6,1.9)
            .footing(137.24,85,18.79,cornerTerrain,java.util.Set.of())==null);
        var nextMove=cornerRoutes.decide(1,101,recovered,chaseGoal,true,70,70,cornerTerrain,java.util.Set.of(),32);
        check("route from recovered corner can descend five blocks", nextMove.step()!=null &&
            nextMove.step().move()==Move.DROP && nextMove.step().damage()==0);
        System.exit(fails == 0 ? 0 : 1);
    }
}
