package dev.warmind.hytale.test;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.BlockMaterial;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockComponentSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import dev.warmind.hytale.log.DecisionLog;
import dev.warmind.hytale.telemetry.Telemetry;
import org.joml.Vector3d;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs test courses. /warmind test <course>:
 * 1. preflight: every section of the clearing box is loaded and holds no block entity (chests, benches...), so
 *    nothing we can't restore is touched; otherwise nothing is changed and the player is told why;
 * 2. the undo record (every block that will change: id, rotation, filler) is written to disk *before* any change;
 * 3. the course is built; any exception rolls the blocks back from that record;
 * 4. the test mob is spawned and the player teleported to the goal; a {@link Judge} grades every tick.
 * /warmind test clear restores from the undo record and removes the mob. Blocks that can't be restored yet
 * (section unloaded) stay in the record for the next clear, including after a restart. Runs are keyed by the
 * player's UUID, so a reconnect keeps them. Use a disposable test world: the undo covers block id/rotation/filler
 * only, which is why areas with block entities are refused.
 */
public final class CourseRunner extends EntityTickingSystem<EntityStore> {
    public static final String DEFAULT_ROLE = "Skeleton_Fighter";
    static volatile Rotation ladderYaw = Rotation.None;
    private static volatile Path dataDir;

    private static final class Run {
        int courseStone;
        Course course; Judge judge; String role, worldName; Ref<EntityStore> mob;
        int ox, oy, oz; double start; boolean done, warned; String mobId, forkSeen;
        final List<Ref<EntityStore>> extras = new ArrayList<>();
        boolean aggroDone, aggroFailed;
        String aggroLost;
        int reaggro;
    }

    /** Back-to-back runs per player (/warmind test suite). */
    private static final Map<UUID, Suite> SUITES = new ConcurrentHashMap<>();
    private static final Map<UUID, Ref<EntityStore>> SUITE_PLAYER = new ConcurrentHashMap<>();

    public static void suite(PlayerRef pr, Ref<EntityStore> playerRef, List<String> courses) {
        for (String c : courses)
            if (!Courses.ALL.containsKey(c)) { pr.sendMessage(Message.raw("Suite not started: no course " + c + " in this build.")); return; }
        Suite s = new Suite(courses);
        SUITES.put(pr.getUuid(), s);
        SUITE_PLAYER.put(pr.getUuid(), playerRef);
        pr.sendMessage(Message.raw("SUITE: " + courses.size() + " courses back to back: " + String.join(", ", courses)
                + ". Stay where each one puts you. /warmind test clear stops the suite."));
        Telemetry.emit("suite_start", "courses", String.join("|", courses));
        start(pr, playerRef, s.first(), null);
    }

    private static void suiteEnded(PlayerRef pr, String course, String result, double elapsed, String why) {
        Suite s = SUITES.get(pr.getUuid());
        if (s == null) return;
        s.ended(course, result, elapsed, why, Telemetry.now());
        if (s.finished()) {
            SUITES.remove(pr.getUuid()); SUITE_PLAYER.remove(pr.getUuid());
            for (String line : s.table()) pr.sendMessage(Message.raw(line));
            Telemetry.emit("suite_end", "table", String.join(" || ", s.table()));
        } else pr.sendMessage(Message.raw("Next course in " + (int) Suite.PAUSE + " s (" + s.remaining() + " left)."));
    }

    private static final Map<UUID, Run> RUNS = new ConcurrentHashMap<>();

    public static void open(Path pluginData) { dataDir = pluginData; }

    static Path undoFile(UUID player) {
        return (dataDir == null ? Path.of("warmind-data") : dataDir).resolve("tests").resolve("undo-" + player + ".txt");
    }

    // ---- commands (all world work goes through world.execute) ----

    public static void start(PlayerRef pr, Ref<EntityStore> playerRef, String name, String role) {
        start(pr, playerRef, name, role, 0);
    }

    public static void start(PlayerRef pr, Ref<EntityStore> playerRef, String name, String role, int extraPursuers) {
        if (extraPursuers > 0 && !RooftopFork.matches(name)) {
            pr.sendMessage(Message.raw("Multiple pursuers need the fork or fork-blocked start deck."));
            return;
        }
        final int extra = Math.max(0, Math.min(4, extraPursuers));
        Course c = Courses.ALL.get(name);
        if (c == null) { pr.sendMessage(Message.raw("No course called " + name + ". Courses: " + String.join(", ", Courses.ALL.keySet()))); return; }
        World world = playerRef.getStore().getExternalData().getWorld();
        world.execute(() -> {
            if (!playerRef.isValid() || !playerRef.equals(pr.getReference())) {
                pr.sendMessage(Message.raw("Your world changed. Run the command again."));
                return;
            }
            UUID who = pr.getUuid();
            Store<EntityStore> store = playerRef.getStore();
            // Run 2 showed courses stacking 3 blocks higher each time: the player stands on the previous course's
            // goal platform when starting the next. Reuse the previous ground level when replacing a course.
            Run prev = RUNS.get(who);
            Integer groundY = prev == null ? null : prev.oy;
            // Put back any previous course first; if that isn't fully possible, don't build over it.
            if (!restoreAll(pr, who, store, world)) return;
            TransformComponent tf = store.getComponent(playerRef, TransformComponent.getComponentType());
            if (tf == null) { pr.sendMessage(Message.raw("Test: couldn't find your position.")); return; }
            Vector3d p = tf.getPosition();
            Run r = new Run();
            r.course = c; r.judge = new Judge(c); r.role = role == null ? DEFAULT_ROLE : role; r.worldName = world.getName();
            r.ox = (int) Math.floor(p.x) + 2; r.oz = (int) Math.floor(p.z) - 4;
            r.oy = groundY != null ? groundY : (int) Math.floor(p.y);
            int solid = pick(true), ladder = pick(false);
            if (solid < 0 || ladder < 0) { pr.sendMessage(Message.raw("Test: couldn't find a stone or ladder block type.")); return; }
            ChunkStore chunks = world.getChunkStore();
            List<int[]> plan = new ArrayList<>(); // x,y,z,want,wantRot
            List<UndoLog.Entry> undo = new ArrayList<>();
            r.courseStone=solid;
            String refusal = preflight(r, c, chunks, solid, ladder, plan, undo);
            if (refusal != null) { pr.sendMessage(Message.raw("Test not started, nothing changed: " + refusal)); return; }
            Path file = undoFile(who);
            try {
                UndoLog.write(file, undo);
            } catch (java.io.IOException e) {
                pr.sendMessage(Message.raw("Test not started, nothing changed: couldn't save the undo record (" + e.getMessage() + ")."));
                return;
            }
            try {
                apply(chunks, plan, solid, ladder);
            } catch (RuntimeException e) {
                boolean back = restoreBlocks(pr, who, world);
                pr.sendMessage(Message.raw("Test failed while building (" + e + "); "
                        + (back ? "the area was put back." : "some blocks are still to restore: /warmind test clear.")));
                Telemetry.emit("error", "where", "CourseRunner.build", "msg", e.toString());
                return;
            }
            try {
                double[] m = c.mob(), q = c.player();
                var spawned = NPCPlugin.get().spawnNPC(store, r.role, null,
                        new Vector3d(r.ox + m[0], r.oy + m[1], r.oz + m[2]), new Rotation3f(0, 0, 0));
                if (spawned == null) throw new IllegalStateException("no NPC role called " + r.role);
                r.mob = spawned.first();
                UUIDComponent u = store.getComponent(r.mob, UUIDComponent.getComponentType());
                r.mobId = u == null ? "#" + r.mob.getIndex() : u.getUuid().toString().substring(0, 8);
                // Extra pursuers for the multi-mob cost check (MOBILITY.md: 1 vs 3 pursuers). Spawned beside the first,
                // never judged, removed with the course.
                for (int k = 0; k < extra; k++) {
                    double[] lane = RooftopFork.spawn(k + 1);
                    var more = NPCPlugin.get().spawnNPC(store, r.role, null,
                            new Vector3d(r.ox + lane[0], r.oy + lane[1], r.oz + lane[2]), new Rotation3f(0, 0, 0));
                    if (more == null) throw new IllegalStateException("could not spawn pursuer " + (k + 2));
                    r.extras.add(more.first());
                }
                RUNS.put(who, r);
                store.putComponent(playerRef, Teleport.getComponentType(), Teleport.createForPlayer(
                        new Vector3d(r.ox + q[0], r.oy + q[1] + 0.05, r.oz + q[2]), new Rotation3f(0, 0, 0)));
            } catch (RuntimeException e) {
                RUNS.put(who, r); // keep the mob so restoreAll removes it
                boolean back = restoreAll(pr, who, store, world);
                pr.sendMessage(Message.raw("Test failed to start (" + e.getMessage() + "); "
                        + (back ? "the area was put back." : "some blocks are still to restore: /warmind test clear.")));
                Telemetry.emit("error", "where", "CourseRunner.start", "msg", e.toString());
                return;
            }
            r.start = Telemetry.now();
            title(pr, "TEST: " + c.title(), "Stand still and watch. " + (int) c.limit() + " s", true);
            pr.sendMessage(Message.raw("TEST " + c.name() + ": " + c.title()));
            pr.sendMessage(Message.raw(c.watch()));
            pr.sendMessage(Message.raw("Pass = on the ground in " + c.landing().describe() + " for " + (int) Judge.HOLD
                    + " s, alive, within " + (int) c.limit() + " s. Stay where you were put."));
            for (var e : r.extras) {
                UUIDComponent uid = store.getComponent(e, UUIDComponent.getComponentType());
                String id = uid == null ? "#" + e.getIndex() : uid.getUuid().toString().substring(0, 8);
                Telemetry.emit("test_pursuer", "course", c.name(), "primary", r.mobId, "id", id);
            }
            Telemetry.emit("test_start", "course", c.name(), "mob", r.mobId, "role", r.role,
                    "ox", r.ox, "oy", r.oy, "oz", r.oz, "blocks", undo.size(), "pursuers", 1 + r.extras.size());
            DecisionLog.write("test", "start", c.name() + " mob=" + r.mobId + " at " + r.ox + "," + r.oy + "," + r.oz);
        });
    }

    public static void clear(PlayerRef pr, Ref<EntityStore> playerRef) {
        Suite stopped = SUITES.remove(pr.getUuid());
        SUITE_PLAYER.remove(pr.getUuid());
        if (stopped != null) {
            pr.sendMessage(Message.raw("Suite stopped (" + stopped.remaining() + " courses not run)."));
            for (String line : stopped.table()) pr.sendMessage(Message.raw(line));
        }
        World world = playerRef.getStore().getExternalData().getWorld();
        world.execute(() -> {
            if (!playerRef.isValid() || !playerRef.equals(pr.getReference())) {
                pr.sendMessage(Message.raw("Your world changed. Run the command again."));
                return;
            }
            boolean had = RUNS.containsKey(pr.getUuid()) || java.nio.file.Files.exists(undoFile(pr.getUuid()));
            if (!had) { pr.sendMessage(Message.raw("No test course to clear.")); return; }
            if (restoreAll(pr, pr.getUuid(), playerRef.getStore(), world))
                pr.sendMessage(Message.raw("Test area restored and test mob removed."));
        });
    }

    /**
     * Ladders lie flat against the wall they're on (owner, run 2: they stood perpendicular to it). Yaw by wall side,
     * from the default ladder model facing a wall on +Z (None); /warmind test ladderyaw adds a correction if the
     * live model turns out to face differently. Game-free core in {@link LadderFacing}.
     */
    private static int ladderRotation(Set<Long> solids, int dx, int dy, int dz) {
        int deg = LadderFacing.yaw(solids.contains(key(dx + 1, dy, dz)), solids.contains(key(dx - 1, dy, dz)),
                solids.contains(key(dx, dy, dz + 1)), solids.contains(key(dx, dy, dz - 1)));
        deg = ((deg + ladderYaw.getDegrees()) % 360 + 360) % 360;
        Rotation yaw = switch (deg) { case 90 -> Rotation.Ninety; case 180 -> Rotation.OneEighty;
            case 270 -> Rotation.TwoSeventy; default -> Rotation.None; };
        return RotationTuple.index(yaw, Rotation.None, Rotation.None);
    }

    public static void setLadderYaw(int degrees) {
        ladderYaw = switch (((degrees % 360) + 360) % 360) {
            case 90 -> Rotation.Ninety; case 180 -> Rotation.OneEighty; case 270 -> Rotation.TwoSeventy; default -> Rotation.None;
        };
    }

    // ---- grading, every tick for players with a run ----

    @Override public Query<EntityStore> getQuery() { return Player.getComponentType(); }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        PlayerRef pr = chunk.getComponent(index, PlayerRef.getComponentType());
        if (pr == null) return;
        Run r = RUNS.get(pr.getUuid());
        Suite suite = SUITES.get(pr.getUuid());
        if (suite != null) {
            String next = suite.due(Telemetry.now());
            Ref<EntityStore> me = SUITE_PLAYER.get(pr.getUuid());
            if (next != null && me != null && me.isValid()) { start(pr, me, next, null); return; }
        }
        if (r == null || r.done || !store.getExternalData().getWorld().getName().equals(r.worldName)) return;
        try {
            double t = Telemetry.now() - r.start;
            boolean activationFailed = false;
            // Switchback starts the mob out of sight, and C31's suite run sat in Idle.Default for 99 s before noticing the
            // player. Test scope only: hand it the player as its target so the course measures pathing, not perception.
            // C33 live: the forced chase lasted 1.4 s, then the mob lost sight of the player (Search.Confused, then
            // Idle.Default) and wandered for the rest of the 120 s. Hold the aggro for the whole course run.
            if (!r.aggroFailed && "switchback".equals(r.course.name()) && r.mob != null && r.mob.isValid()) {
                var mk = store.getComponent(r.mob, com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport.getComponentType());
                Ref<EntityStore> me = chunk.getReferenceTo(index);
                if (mk != null && me != null) {
                    String slot = com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport.DEFAULT_TARGET_SLOT;
                    if (!me.equals(mk.getMarkedEntityRef(slot))) mk.setMarkedEntity(slot, me);
                    var ss = store.getComponent(r.mob, com.hypixel.hytale.server.npc.role.support.StateSupport.getComponentType());
                    String state = ss == null ? null : ss.getStateName();
                    if (state != null && state.startsWith("Combat")) {
                        if (!r.aggroDone) {
                            r.aggroDone = true;
                            Telemetry.emit("test_aggro", "mob", r.mobId, "course", r.course.name(), "elapsed", t, "state", state);
                        } else if (r.aggroLost != null) {
                            Telemetry.emit("test_reaggro", "mob", r.mobId, "from", r.aggroLost, "count", r.reaggro, "elapsed", t);
                        }
                        r.aggroLost = null;
                    } else if (ss != null) {
                        if (r.aggroDone && r.aggroLost == null) { r.aggroLost = String.valueOf(state); r.reaggro++; }
                        ss.setState(r.mob, "Combat", "Chase", buffer);
                    }
                }
                if (t > 3 && !r.aggroDone) {
                    activationFailed = true;
                    r.aggroFailed = true;
                    Telemetry.emit("test_aggro", "mob", r.mobId, "course", r.course.name(), "elapsed", t, "failed", true);
                }
            }
            boolean alive = r.mob != null && r.mob.isValid();
            boolean grounded = false;
            double x = Double.NaN, y = Double.NaN, z = Double.NaN, hp = Double.NaN, max = Double.NaN;
            if (alive) {
                TransformComponent tf = store.getComponent(r.mob, TransformComponent.getComponentType());
                if (tf != null) { Vector3d p = tf.getPosition(); x = p.x - r.ox; y = p.y - r.oy; z = p.z - r.oz; }
                MovementStatesComponent ms = store.getComponent(r.mob, MovementStatesComponent.getComponentType());
                grounded = ms != null && ms.getMovementStates() != null && ms.getMovementStates().onGround
                        && !ms.getMovementStates().climbing;
                EntityStatMap stats = store.getComponent(r.mob, EntityStatMap.getComponentType());
                EntityStatValue h = stats == null ? null : stats.get(DefaultEntityStatTypes.getHealth());
                if (h != null) { hp = h.get(); max = h.getMax(); }
            }
            Course.Sample sample = new Course.Sample(t, alive, grounded, x, y, z, hp, max);
            TransformComponent owner = r.extras.isEmpty() ? null : chunk.getComponent(index, TransformComponent.getComponentType());
            Vector3d target = owner == null ? null : owner.getPosition();
            Course.Verdict v = target == null ? r.judge.judge(sample)
                    : r.judge.judge(sample, target.x - r.ox, target.y - r.oy, target.z - r.oz);
            if (activationFailed && v.result() == Course.Result.PENDING)
                v = Course.Verdict.fail("test setup failed to enter combat within 3 s");
            // Rooftop fork (MOBILITY.md M1): report the route the mob actually touched, once per change.
            String forkPoint=r.judge.forkRoute();
            if(forkPoint!=null && !forkPoint.equals(r.forkSeen)) {
                r.forkSeen=forkPoint;
                Telemetry.emit("test_checkpoint","mob",r.mobId,"course",r.course.name(),"point",forkPoint,"elapsed",t);
                pr.sendMessage(Message.raw("Fork / "+("landing".equals(forkPoint)?"took the jump":"took the ramp")+" ("+Judge.secs(t)+")"));
            }
            var progress=r.judge.progress();
            if(progress!=null) {
                String point=r.judge.checkpoint();
                if(point!=null) {
                    Telemetry.emit("test_checkpoint","mob",r.mobId,"course",r.course.name(),"point",point,"elapsed",t);
                    pr.sendMessage(Message.raw("Switchback / "+point+" ("+Judge.secs(t)+")"));
                    if("summit".equals(point)) {
                        World w=store.getExternalData().getWorld();
                        w.execute(()->{
                            if(RUNS.get(pr.getUuid())!=r || r.done) return;
                            try {
                                openGate(r,w.getChunkStore());
                                Telemetry.emit("test_gate","mob",r.mobId,"open",true);
                                pr.sendMessage(Message.raw("North bridge open."));
                            } catch(RuntimeException ex) {
                                Telemetry.emit("error","where","Switchback.gate","msg",ex.toString());
                                pr.sendMessage(Message.raw("Gate did not fully open. The other bridge remains available."));
                            }
                        });
                    }
                }
                if(v.result()!=Course.Result.PENDING) {
                    Telemetry.emit("test_path","mob",r.mobId,"stage",progress.stage(),"distance",progress.distance(),
                        "stalls",progress.stalls(),"trench",progress.fell(),"hpLost",progress.lost(hp));
                    pr.sendMessage(Message.raw(String.format(Locale.ROOT,
                        "Switchback %d/3 checkpoints, %.1f blocks travelled, %d stalls",progress.stage(),progress.distance(),progress.stalls())));
                }
            }
            if (v.result() == Course.Result.PENDING) {
                if (!r.warned && r.course.limit() - t <= 10) {
                    r.warned = true;
                    title(pr, "10 seconds left", r.course.title(), false);
                    pr.sendMessage(Message.raw("10 seconds left on " + r.course.name() + "."));
                }
                return;
            }
            r.done = true;
            String line = (v.result() == Course.Result.PASS ? "PASS " : "FAIL ") + r.course.name() + ": " + v.why();
            title(pr, (v.result() == Course.Result.PASS ? "PASS: " : "FAIL: ") + r.course.title(), v.why(), true);
            pr.sendMessage(Message.raw(line));
            pr.sendMessage(Message.raw("Course left in place to look at. /warmind test clear restores it; /warmind test "
                    + r.course.name() + " runs it again."));
            Telemetry.emit("test_end", "course", r.course.name(), "mob", r.mobId, "result", v.result().name(),
                    "why", v.why(), "elapsed", t, "x", x, "y", y, "z", z, "health", hp, "grounded", grounded);
            DecisionLog.write("test", v.result().name().toLowerCase(Locale.ROOT), r.course.name() + ": " + v.why());
            suiteEnded(pr, r.course.name(), v.result().name(), t, v.why());
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "CourseRunner.tick", "msg", e.toString());
        }
    }

    // ---- building and restoring ----

    /** Plan every change and check it is safe. Returns null if OK, else why not. Changes nothing. */
    private static String preflight(Run r, Course c, ChunkStore chunks, int solid, int ladder,
                                    List<int[]> plan, List<UndoLog.Entry> undo) {
        Set<Long> solids = new HashSet<>(), ladders = new HashSet<>();
        for (int[] s : c.solids()) solids.add(key(s[0], s[1], s[2]));
        for (int[] s : c.ladders()) ladders.add(key(s[0], s[1], s[2]));

        int[] b = Course.CLEAR;
        for (int dx = b[0]; dx <= b[3]; dx++)
            for (int dy = b[1]; dy <= b[4]; dy++)
                for (int dz = b[2]; dz <= b[5]; dz++) {
                    int x = r.ox + dx, y = r.oy + dy, z = r.oz + dz;
                    Ref<ChunkStore> sec = chunks.getChunkSectionReferenceAtBlock(x, y, z);
                    if (sec == null || !sec.isValid()) return "part of the area isn't loaded; move closer to the middle of loaded terrain.";
                    BlockSection bs = chunks.getStore().getComponent(sec, BlockSection.getComponentType());
                    if (bs == null) return "part of the area isn't loaded.";
                    BlockComponentSection be = chunks.getStore().getComponent(sec, BlockComponentSection.getComponentType());
                    int idx = ChunkUtil.indexBlock(x, y, z);
                    if (be != null && (be.getBlockReference(idx) != null || be.getBlockHolder(idx) != null))
                        return "there's a block with contents (chest, bench...) at " + x + " " + y + " " + z
                                + "; pick an open spot (a disposable test world is best).";
                    int was = bs.get(x, y, z), wasRot = bs.getRotationIndex(x, y, z), wasFill = bs.getFiller(x, y, z);
                    long k = key(dx, dy, dz);
                    int want = ladders.contains(k) ? ladder : solids.contains(k) ? solid : 0;
                    int wantRot = ladders.contains(k) ? ladderRotation(solids, dx, dy, dz) : 0;
                    // Gate cells can change during the run. Include them in the pre-build undo even if identical.
                    boolean gate=Switchback.NAME.equals(c.name()) && dx==Switchback.GATE_X && dz==Switchback.GATE_Z
                            && dy>=Switchback.GATE_BOTTOM && dy<=Switchback.GATE_TOP;
                    if (!gate && was == want && wasRot == wantRot && wasFill == 0) continue;
                    plan.add(new int[]{x, y, z, want, wantRot});
                    undo.add(new UndoLog.Entry(r.worldName, x, y, z, was, wasRot, wasFill));
                }
        return null;
    }

    private static void openGate(Run r,ChunkStore chunks) {
        int x=r.ox+Switchback.GATE_X,z=r.oz+Switchback.GATE_Z;
        List<int[]> edits=new ArrayList<>();
        for(int dy=Switchback.GATE_TOP;dy>=Switchback.GATE_BOTTOM;dy--) {
            int y=r.oy+dy;
            var sec=chunks.getChunkSectionReferenceAtBlock(x,y,z);
            if(sec==null || !sec.isValid()) throw new IllegalStateException("gate unloaded");
            var bs=chunks.getStore().getComponent(sec,BlockSection.getComponentType());
            var be=chunks.getStore().getComponent(sec,BlockComponentSection.getComponentType());
            int idx=ChunkUtil.indexBlock(x,y,z);
            if(bs==null || bs.get(x,y,z)!=r.courseStone || bs.getFiller(x,y,z)!=0 ||
               (be!=null && (be.getBlockReference(idx)!=null || be.getBlockHolder(idx)!=null)))
                throw new IllegalStateException("gate changed");
            edits.add(new int[]{x,y,z,0,0});
        }
        apply(chunks,edits,r.courseStone,0);
    }

    private static void apply(ChunkStore chunks, List<int[]> plan, int solid, int ladder) {
        var map = BlockType.getAssetMap();
        for (int[] p : plan) {
            Ref<ChunkStore> sec = chunks.getChunkSectionReferenceAtBlock(p[0], p[1], p[2]);
            if (sec == null || !sec.isValid()) throw new IllegalStateException("section unloaded during build");
            BlockOperations.setBlock(chunks, sec, p[0], p[1], p[2], p[3], map.getAsset(p[3]), p[4], 0, 0);
        }
    }

    /** Remove the test mob and restore every recorded block. True when nothing is left to restore. */
    private static boolean restoreAll(PlayerRef pr, UUID who, Store<EntityStore> store, World world) {
        Run r = RUNS.get(who);
        if (r != null && !r.done && r.start > 0) {
            r.done = true;
            double t = Telemetry.now() - r.start;
            Telemetry.emit("test_end", "course", r.course.name(), "mob", r.mobId, "result", "INTERRUPTED",
                    "why", "cleared before a verdict", "elapsed", t);
            DecisionLog.write("test", "interrupted", r.course.name() + " after " + String.format(Locale.ROOT, "%.1f s", t));
            pr.sendMessage(Message.raw("No verdict for " + r.course.name() + ": it was cleared after "
                    + String.format(Locale.ROOT, "%.0f", t) + " s (the limit is " + (int) r.course.limit() + " s)."));
        }
        if (r != null && r.mob != null && r.mob.isValid()) {
            try { store.removeEntity(r.mob, RemoveReason.REMOVE); } catch (RuntimeException ignored) { }
        }
        if (r != null) for (Ref<EntityStore> e : r.extras)
            if (e.isValid()) try { store.removeEntity(e, RemoveReason.REMOVE); } catch (RuntimeException ignored) { }
        boolean ok = restoreBlocks(pr, who, world);
        if (ok) RUNS.remove(who);
        return ok;
    }

    private static boolean restoreBlocks(PlayerRef pr, UUID who, World world) {
        Path file = undoFile(who);
        List<UndoLog.Entry> all;
        try { all = UndoLog.read(file); } catch (java.io.IOException e) {
            pr.sendMessage(Message.raw("Couldn't read the undo record " + file + ": " + e.getMessage()));
            return false;
        }
        if (all.isEmpty()) return true;
        ChunkStore chunks = world.getChunkStore();
        var map = BlockType.getAssetMap();
        List<UndoLog.Entry> left = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0; i--) {
            UndoLog.Entry e = all.get(i);
            if (!e.world().equals(world.getName())) { left.add(0, e); continue; }
            try {
                Ref<ChunkStore> sec = chunks.getChunkSectionReferenceAtBlock(e.x(), e.y(), e.z());
                if (sec == null || !sec.isValid()) { left.add(0, e); continue; }
                BlockOperations.setBlock(chunks, sec, e.x(), e.y(), e.z(), e.id(), map.getAsset(e.id()), e.rotation(), e.filler(), 0);
            } catch (RuntimeException ex) {
                left.add(0, e);
            }
        }
        try { UndoLog.keep(file, left); } catch (java.io.IOException ex) {
            pr.sendMessage(Message.raw("Couldn't update the undo record: " + ex.getMessage()));
            return false;
        }
        Telemetry.emit("test_clear", "restored", all.size() - left.size(), "left", left.size());
        if (!left.isEmpty()) {
            pr.sendMessage(Message.raw(left.size() + " blocks couldn't be restored yet (not loaded here, or another world). "
                    + "Stand near the test area and run /warmind test clear again."));
            return false;
        }
        return true;
    }

    /** Big on-screen text (falls back silently to chat-only if the client can't show it). */
    private static void title(PlayerRef pr, String title, String sub, boolean major) {
        try {
            com.hypixel.hytale.server.core.util.EventTitleUtil.showEventTitleToPlayer(pr, Message.raw(title),
                    Message.raw(sub == null ? "" : sub),
                    major ? com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle.Major
                          : com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle.Default);
        } catch (RuntimeException ignored) { }
    }

    /** A plain stone (solid=true) or a climbable ladder (solid=false) block id, or -1. */
    private static int pick(boolean solid) {
        var map = BlockType.getAssetMap();
        if (solid) {
            int stone = map.getIndex("Rock_Stone");
            if (stone > 0) return stone;
        }
        for (String key : map.getAssetMap().keySet()) {
            BlockType t = map.getAsset(map.getIndex(key));
            if (t == null || t.isUnknown()) continue;
            boolean climb = t.getMovementSettings() != null && t.getMovementSettings().isClimbable();
            if (!solid && climb && key.contains("Ladder")) return map.getIndex(key);
            if (solid && t.getMaterial() == BlockMaterial.Solid && !climb && key.startsWith("Rock_")
                    && !key.matches(".*(Slab|Stair|Half|Wall|Fence|Pillar|Brick|Ore|Crystal).*")) return map.getIndex(key);
        }
        return -1;
    }

    private static long key(int x, int y, int z) { return ((long) (x + 1024) << 40) | ((long) (y + 1024) << 20) | (z + 1024); }
}
