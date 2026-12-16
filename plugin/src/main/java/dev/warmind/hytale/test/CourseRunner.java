package dev.warmind.hytale.test;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.protocol.BlockMaterial;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockOperations;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.NPCPlugin;
import dev.warmind.hytale.log.DecisionLog;
import dev.warmind.hytale.telemetry.Telemetry;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runs test courses: /warmind test <course> builds it next to the player (saving every block it changes), spawns the
 * test mob, puts the player at the goal, and grades the run every tick from the mob's position. The result goes to
 * chat, the telemetry (test_start / test_end) and the decision log. /warmind test clear puts every block back and
 * removes the mob. One run per player at a time; building a new course clears the old one first.
 */
public final class CourseRunner extends EntityTickingSystem<EntityStore> {
    public static final String DEFAULT_ROLE = "Skeleton_Fighter";
    /** Ladder yaw for the course ladders; /warmind test ladderyaw <0|90|180|270> if they face the wrong way. */
    static volatile Rotation ladderYaw = Rotation.None;

    private record Saved(int x, int y, int z, int id, int rotation, int filler) { }

    private static final class Run {
        Course course; String role; World world; Ref<EntityStore> player, mob;
        int ox, oy, oz; double start; boolean done; String mobId;
        final List<Saved> saved = new ArrayList<>();
    }

    private static final Map<Ref<EntityStore>, Run> RUNS = new ConcurrentHashMap<>();

    // ---- commands (called from WarmindCommand; all world work goes through world.execute) ----

    public static void start(PlayerRef pr, Ref<EntityStore> playerRef, String name, String role, java.util.function.Consumer<String> say) {
        Course c = Courses.ALL.get(name);
        if (c == null) { say.accept("No course called " + name + ". Courses: " + String.join(", ", Courses.ALL.keySet())); return; }
        World world = playerRef.getStore().getExternalData().getWorld();
        world.execute(() -> {
            try {
                Store<EntityStore> store = playerRef.getStore();
                Run old = RUNS.remove(playerRef);
                if (old != null) restore(old, store);
                TransformComponent tf = store.getComponent(playerRef, TransformComponent.getComponentType());
                Vector3d p = tf.getPosition();
                Run r = new Run();
                r.course = c; r.role = role == null ? DEFAULT_ROLE : role; r.world = world; r.player = playerRef;
                r.ox = (int) Math.floor(p.x) + 2; r.oy = (int) Math.floor(p.y); r.oz = (int) Math.floor(p.z) - 4;
                int solid = pick(true), ladder = pick(false);
                if (solid < 0 || ladder < 0) { pr.sendMessage(Message.raw("Test: couldn't find a stone or ladder block type.")); return; }
                build(r, c, world.getChunkStore(), solid, ladder);
                double[] m = c.mob(), q = c.player();
                var spawned = NPCPlugin.get().spawnNPC(store, r.role, null,
                        new Vector3d(r.ox + m[0], r.oy + m[1], r.oz + m[2]), new Rotation3f(0, 0, 0));
                if (spawned == null) {
                    restore(r, store);
                    pr.sendMessage(Message.raw("Test: no NPC role called " + r.role + "."));
                    return;
                }
                r.mob = spawned.first();
                UUIDComponent u = store.getComponent(r.mob, UUIDComponent.getComponentType());
                r.mobId = u == null ? "#" + r.mob.getIndex() : u.getUuid().toString().substring(0, 8);
                store.putComponent(playerRef, Teleport.getComponentType(),
                        Teleport.createForPlayer(new Vector3d(r.ox + q[0], r.oy + q[1] + 0.05, r.oz + q[2]), new Rotation3f(0, 0, 0)));
                r.start = Telemetry.now();
                RUNS.put(playerRef, r);
                pr.sendMessage(Message.raw("TEST " + c.name() + ": " + c.title()));
                pr.sendMessage(Message.raw(c.watch()));
                pr.sendMessage(Message.raw("Time limit " + (int) c.limit() + " s. Stay where you were put. /warmind test clear to undo."));
                Telemetry.emit("test_start", "course", c.name(), "mob", r.mobId, "role", r.role,
                        "ox", r.ox, "oy", r.oy, "oz", r.oz, "blocks", r.saved.size());
                DecisionLog.write("test", "start", c.name() + " mob=" + r.mobId + " at " + r.ox + "," + r.oy + "," + r.oz);
            } catch (RuntimeException e) {
                pr.sendMessage(Message.raw("Test failed to start: " + e));
                Telemetry.emit("error", "where", "CourseRunner.start", "msg", e.toString());
            }
        });
    }

    public static void clear(PlayerRef pr, Ref<EntityStore> playerRef) {
        World world = playerRef.getStore().getExternalData().getWorld();
        world.execute(() -> {
            Run r = RUNS.remove(playerRef);
            if (r == null) { pr.sendMessage(Message.raw("No test course to clear.")); return; }
            restore(r, playerRef.getStore());
            pr.sendMessage(Message.raw("Test area restored (" + r.saved.size() + " blocks) and test mob removed."));
        });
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
        Ref<EntityStore> me = chunk.getReferenceTo(index);
        Run r = RUNS.get(me);
        if (r == null || r.done) return;
        try {
            double t = Telemetry.now() - r.start;
            boolean alive = r.mob != null && r.mob.isValid();
            double x = Double.NaN, y = Double.NaN, z = Double.NaN, hp = Double.NaN, max = Double.NaN;
            if (alive) {
                TransformComponent tf = store.getComponent(r.mob, TransformComponent.getComponentType());
                if (tf != null) { Vector3d p = tf.getPosition(); x = p.x - r.ox; y = p.y - r.oy; z = p.z - r.oz; }
                EntityStatMap stats = store.getComponent(r.mob, EntityStatMap.getComponentType());
                EntityStatValue h = stats == null ? null : stats.get(DefaultEntityStatTypes.getHealth());
                if (h != null) { hp = h.get(); max = h.getMax(); }
            }
            Course.Verdict v = Grading.judge(r.course, new Course.Sample(t, alive, x, y, z, hp, max));
            if (v.result() == Course.Result.PENDING) return;
            r.done = true;
            String line = (v.result() == Course.Result.PASS ? "PASS " : "FAIL ") + r.course.name() + ": " + v.why();
            PlayerRef pr = chunk.getComponent(index, PlayerRef.getComponentType());
            if (pr != null) {
                pr.sendMessage(Message.raw(line));
                pr.sendMessage(Message.raw("Course left in place to look at. /warmind test clear restores it; /warmind test " + r.course.name() + " runs it again."));
            }
            Telemetry.emit("test_end", "course", r.course.name(), "mob", r.mobId, "result", v.result().name(),
                    "why", v.why(), "t", t, "x", x, "y", y, "z", z, "health", hp);
            DecisionLog.write("test", v.result().name().toLowerCase(Locale.ROOT), r.course.name() + ": " + v.why());
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "CourseRunner.tick", "msg", e.toString());
        }
    }

    // ---- building and restoring ----

    private static void build(Run r, Course c, ChunkStore chunks, int solid, int ladder) {
        BlockType solidType = BlockType.getAssetMap().getAsset(solid), ladderType = BlockType.getAssetMap().getAsset(ladder);
        BlockType air = BlockType.getAssetMap().getAsset(0);
        int[] b = Course.CLEAR;
        java.util.Set<Long> solids = new java.util.HashSet<>(), ladders = new java.util.HashSet<>();
        for (int[] s : c.solids()) solids.add(key(s[0], s[1], s[2]));
        for (int[] s : c.ladders()) ladders.add(key(s[0], s[1], s[2]));
        int rot = RotationTuple.index(ladderYaw, Rotation.None, Rotation.None);
        for (int dx = b[0]; dx <= b[3]; dx++)
            for (int dy = b[1]; dy <= b[4]; dy++)
                for (int dz = b[2]; dz <= b[5]; dz++) {
                    int x = r.ox + dx, y = r.oy + dy, z = r.oz + dz;
                    Ref<ChunkStore> sec = chunks.getChunkSectionReferenceAtBlock(x, y, z);
                    if (sec == null || !sec.isValid()) continue;
                    BlockSection bs = chunks.getStore().getComponent(sec, BlockSection.getComponentType());
                    if (bs == null) continue;
                    int was = bs.get(x, y, z), wasRot = bs.getRotationIndex(x, y, z), wasFill = bs.getFiller(x, y, z);
                    long k = key(dx, dy, dz);
                    int want = ladders.contains(k) ? ladder : solids.contains(k) ? solid : 0;
                    int wantRot = ladders.contains(k) ? rot : 0;
                    if (was == want && wasRot == wantRot) continue;
                    r.saved.add(new Saved(x, y, z, was, wasRot, wasFill));
                    BlockType type = want == solid ? solidType : want == ladder ? ladderType : air;
                    BlockOperations.setBlock(chunks, sec, x, y, z, want, type, wantRot, 0, 0);
                }
    }

    private static void restore(Run r, Store<EntityStore> store) {
        try {
            if (r.mob != null && r.mob.isValid()) store.removeEntity(r.mob, RemoveReason.REMOVE);
        } catch (RuntimeException ignored) { }
        ChunkStore chunks = r.world.getChunkStore();
        for (int i = r.saved.size() - 1; i >= 0; i--) {
            Saved s = r.saved.get(i);
            Ref<ChunkStore> sec = chunks.getChunkSectionReferenceAtBlock(s.x(), s.y(), s.z());
            if (sec == null || !sec.isValid()) continue;
            BlockType type = s.id() == 0 ? BlockType.getAssetMap().getAsset(0) : BlockType.getAssetMap().getAsset(s.id());
            BlockOperations.setBlock(chunks, sec, s.x(), s.y(), s.z(), s.id(), type, s.rotation(), s.filler(), 0);
        }
        Telemetry.emit("test_clear", "course", r.course.name(), "blocks", r.saved.size());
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
