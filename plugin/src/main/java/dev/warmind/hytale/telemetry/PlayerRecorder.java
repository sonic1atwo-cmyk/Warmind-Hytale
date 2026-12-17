package dev.warmind.hytale.telemetry;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps every player's latest position and stance (for NpcRecorder's "how far was the nearest player, and was he
 * crouching") and writes a player snapshot once a second.
 */
public final class PlayerRecorder extends EntityTickingSystem<EntityStore> {
    /** Latest known state per player, keyed by world name. Read by NpcRecorder on the same world thread. */
    static final Map<String, List<Seen>> PLAYERS = new ConcurrentHashMap<>();
    private final Map<Ref<EntityStore>, Double> lastSnap = new ConcurrentHashMap<>();
    private static final Map<Ref<EntityStore>, MantleWatch> MANTLES = new ConcurrentHashMap<>();
    private static final Map<String, MantleWatch.Stats> MANTLE_STATS = new ConcurrentHashMap<>();

    /** Player ledge-grab medians for a world (empty Stats until a player has mantled there). */
    public static MantleWatch.Stats mantleStats(String world) {
        return MANTLE_STATS.computeIfAbsent(world, w -> new MantleWatch.Stats());
    }

    public record Seen(Ref<EntityStore> ref, String name, double x, double y, double z, String stance) { }

    /** Drop players that left or changed world (their Ref is no longer valid). Called by NpcRecorder's sweep too. */
    static void prune() {
        for (List<Seen> list : PLAYERS.values()) list.removeIf(s -> !s.ref().isValid());
        MANTLES.keySet().removeIf(r -> !r.isValid());
    }

    /** Latest known players in a world (read-only snapshot list; same world thread). */
    public static List<Seen> players(String world) {
        List<Seen> list = PLAYERS.get(world);
        return list == null ? List.of() : List.copyOf(list);
    }

    /** Latest stance of a specific player entity, or null when we don't know it. */
    static String stanceOf(String world, Ref<EntityStore> ref) {
        List<Seen> list = PLAYERS.get(world);
        if (list == null) return null;
        for (Seen s : list) if (s.ref().equals(ref)) return s.stance();
        return null;
    }

    @Override
    public Query<EntityStore> getQuery() { return Player.getComponentType(); }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        try {
            Ref<EntityStore> ref = chunk.getReferenceTo(index);
            TransformComponent tf = chunk.getComponent(index, TransformComponent.getComponentType());
            if (tf == null) return;
            Vector3d p = tf.getPosition();
            PlayerRef pr = chunk.getComponent(index, PlayerRef.getComponentType());
            String name = pr == null ? "player" : pr.getUsername();
            MovementStatesComponent msc = chunk.getComponent(index, MovementStatesComponent.getComponentType());
            var motion=msc==null?null:msc.getMovementStates();
            if(motion!=null) dev.warmind.hytale.nav.PlayerTravel.of(store.getExternalData().getWorld()).observe(ref,
                !(motion.flying || motion.swimming || motion.inFluid || motion.gliding || motion.mantling || motion.mounting || motion.passenger || motion.sliding || motion.rolling || motion.crouching),
                motion.onGround,motion.jumping,motion.climbing,motion.sprinting?2:motion.running?1:motion.walking?0:-1,p.x,p.y,p.z,dt);
            if (motion != null) {
                MantleWatch w = MANTLES.computeIfAbsent(ref, k -> new MantleWatch());
                boolean was = w.mantling();
                int gait = motion.sprinting ? 2 : motion.running ? 1 : motion.walking ? 0 : -1;
                MantleWatch.Grab g = w.tick(motion.mantling, motion.onGround, gait, p.x, p.y, p.z, dt);
                if (!was && w.mantling()) Telemetry.emit("player_mantle_start", "name", name, "x", p.x, "y", p.y, "z", p.z);
                if (g != null) {
                    MantleWatch.Stats s = mantleStats(store.getExternalData().getWorld().getName());
                    s.add(g);
                    Telemetry.emit("player_mantle", "name", name, "height", g.height(), "reach", g.reach(),
                            "seconds", g.seconds(), "travel", g.travel(), "gait", g.gait(), "completed", g.completed(),
                            "medianHeight", s.medianHeight(), "medianSeconds", s.medianSeconds(), "samples", s.count());
                }
            }
            String stance = stance(msc == null ? null : msc.getMovementStates());
            String world = store.getExternalData().getWorld().getName();
            List<Seen> list = PLAYERS.computeIfAbsent(world, w -> new CopyOnWriteArrayList<>());
            list.removeIf(s -> s.ref().equals(ref) || !s.ref().isValid());
            list.add(new Seen(ref, name, p.x, p.y, p.z, stance));
            double now = Telemetry.now();
            Double last = lastSnap.get(ref);
            if (last == null || now - last >= 1.0) {
                lastSnap.put(ref, now);
                lastSnap.keySet().removeIf(r -> !r.isValid());
                Telemetry.emit("player", "world", world, "name", name, "x", p.x, "y", p.y, "z", p.z, "stance", stance);
            }
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "PlayerRecorder", "msg", e.toString());
        }
    }

    static String stance(MovementStates m) {
        if (m == null) return "unknown";
        if (m.crouching || m.forcedCrouching) return "crouch";
        if (m.sprinting) return "sprint";
        if (m.running) return "run";
        if (m.walking) return "walk";
        if (m.idle) return "still";
        return "other";
    }
}
