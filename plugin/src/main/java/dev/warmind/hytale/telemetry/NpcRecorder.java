package dev.warmind.hytale.telemetry;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport;
import com.hypixel.hytale.server.npc.role.support.StateSupport;
import org.joml.Vector3d;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Watches every NPC near a player and writes what it is doing:
 * - "npc" snapshot once a second while a player is within {@link #RANGE} blocks;
 * - events straight away: state change, target gained/lost, stuck/unstuck, removed.
 * Only reads; never changes an NPC. Not parallel within a world; one instance is shared by all worlds, hence the concurrent map.
 */
public final class NpcRecorder extends EntityTickingSystem<EntityStore> {
    static final double RANGE = 64, SNAPSHOT_EVERY = 1.0, STUCK_WINDOW = 4.0, STUCK_DISTANCE = 0.5;

    private static final class Track {
        String id, role, state, target;
        double lastSnap = -1e9, anchorT, ax, ay, az, x, y, z;
        boolean stuck, wanted;
    }

    private final Map<Ref<EntityStore>, Track> tracks = new ConcurrentHashMap<>(); // one instance serves every world thread
    private double lastSweep;

    @Override
    public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        try {
            double now = Telemetry.now();
            if (now - lastSweep > 5) { sweep(); lastSweep = now; }
            Ref<EntityStore> ref = chunk.getReferenceTo(index);
            NPCComponent npc = chunk.getComponent(index, NPCComponent.getComponentType());
            TransformComponent tf = chunk.getComponent(index, TransformComponent.getComponentType());
            if (npc == null || tf == null) return;
            Vector3d p = tf.getPosition();
            String world = store.getExternalData().getWorld().getName();
            PlayerRecorder.Seen near = nearest(world, p);
            double nearDist = near == null ? Double.NaN : dist(p, near.x(), near.y(), near.z());

            Track tr = tracks.get(ref);
            if (tr == null) {
                if (near == null || nearDist > RANGE) return; // only start following NPCs that are near a player
                tr = new Track();
                UUIDComponent uuid = chunk.getComponent(index, UUIDComponent.getComponentType());
                tr.id = uuid == null ? "#" + ref.getIndex() : uuid.getUuid().toString().substring(0, 8);
                tr.role = npc.getRoleName();
                tr.anchorT = now; tr.ax = p.x; tr.ay = p.y; tr.az = p.z;
                tracks.put(ref, tr);
                Telemetry.emit("seen", "id", tr.id, "role", tr.role, "world", world, "x", p.x, "y", p.y, "z", p.z);
            }
            tr.x = p.x; tr.y = p.y; tr.z = p.z;
            tr.wanted = near != null && nearDist <= RANGE * 1.5;

            StateSupport ss = chunk.getComponent(index, StateSupport.getComponentType());
            String state = ss == null ? null : ss.getStateName();
            if (state != null && !state.equals(tr.state)) {
                Telemetry.emit("state", "id", tr.id, "from", tr.state, "to", state, "x", p.x, "y", p.y, "z", p.z,
                        "player", near == null ? null : near.name(), "playerDist", nearDist,
                        "playerStance", near == null ? null : near.stance());
                tr.state = state;
            }

            MarkedEntitySupport mk = chunk.getComponent(index, MarkedEntitySupport.getComponentType());
            Ref<EntityStore> tgt = mk == null ? null : mk.getMarkedEntityRef(MarkedEntitySupport.DEFAULT_TARGET_SLOT);
            String tgtName = null; double tgtDist = Double.NaN;
            if (tgt != null && tgt.isValid()) {
                TransformComponent ttf = store.getComponent(tgt, TransformComponent.getComponentType());
                if (ttf != null) tgtDist = dist(p, ttf.getPosition().x, ttf.getPosition().y, ttf.getPosition().z);
                tgtName = targetName(store, tgt);
            }
            if (!same(tgtName, tr.target)) {
                if (tgtName != null) Telemetry.emit("target", "id", tr.id, "gained", tgtName, "dist", tgtDist,
                        "state", state, "playerStance", near == null ? null : near.stance());
                else Telemetry.emit("target", "id", tr.id, "lost", tr.target, "state", state);
                tr.target = tgtName;
            }

            // Stuck: barely moved for STUCK_WINDOW seconds while it should be going somewhere.
            boolean shouldMove = state != null && !state.startsWith("Idle") && !state.startsWith("Sleep");
            double moved = dist(p, tr.ax, tr.ay, tr.az);
            if (moved > STUCK_DISTANCE) {
                if (tr.stuck) Telemetry.emit("unstuck", "id", tr.id, "after", now - tr.anchorT, "state", state);
                tr.stuck = false; tr.anchorT = now; tr.ax = p.x; tr.ay = p.y; tr.az = p.z;
            } else if (shouldMove && !tr.stuck && now - tr.anchorT > STUCK_WINDOW) {
                tr.stuck = true;
                Telemetry.emit("stuck", "id", tr.id, "state", state, "x", p.x, "y", p.y, "z", p.z, "target", tr.target);
            } else if (!shouldMove) {
                tr.anchorT = now; tr.ax = p.x; tr.ay = p.y; tr.az = p.z;
            }

            if (tr.wanted && now - tr.lastSnap >= SNAPSHOT_EVERY) {
                tr.lastSnap = now;
                var leash = npc.getLeashPoint();
                Telemetry.emit("npc", "id", tr.id, "role", tr.role, "state", state, "x", p.x, "y", p.y, "z", p.z,
                        "target", tgtName, "targetDist", tgtDist, "playerDist", nearDist,
                        "leashDist", leash == null ? null : dist(p, leash.x, leash.y, leash.z), "stuck", tr.stuck);
            }
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "NpcRecorder", "msg", e.toString());
        }
    }

    /** Forget NPCs that no longer exist (killed, despawned, unloaded), and say so once. */
    private void sweep() {
        for (Iterator<Map.Entry<Ref<EntityStore>, Track>> it = tracks.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Ref<EntityStore>, Track> e = it.next();
            if (!e.getKey().isValid()) {
                Track t = e.getValue();
                Telemetry.emit("removed", "id", t.id, "role", t.role, "x", t.x, "y", t.y, "z", t.z, "state", t.state);
                it.remove();
            }
        }
        Telemetry.flush();
    }

    private static String targetName(Store<EntityStore> store, Ref<EntityStore> tgt) {
        var pr = store.getComponent(tgt, com.hypixel.hytale.server.core.universe.PlayerRef.getComponentType());
        if (pr != null) return "player:" + pr.getUsername();
        NPCComponent n = store.getComponent(tgt, NPCComponent.getComponentType());
        return n != null ? "npc:" + n.getRoleName() : "entity#" + tgt.getIndex();
    }

    private static PlayerRecorder.Seen nearest(String world, Vector3d p) {
        List<PlayerRecorder.Seen> list = PlayerRecorder.PLAYERS.get(world);
        if (list == null) return null;
        PlayerRecorder.Seen best = null; double bd = Double.MAX_VALUE;
        for (PlayerRecorder.Seen s : list) {
            double d = dist(p, s.x(), s.y(), s.z());
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    private static double dist(Vector3d p, double x, double y, double z) {
        double dx = p.x - x, dy = p.y - y, dz = p.z - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static boolean same(String a, String b) { return a == null ? b == null : a.equals(b); }
}
