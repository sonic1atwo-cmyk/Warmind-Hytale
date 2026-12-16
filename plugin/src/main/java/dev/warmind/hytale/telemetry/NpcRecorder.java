package dev.warmind.hytale.telemetry;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.path.IPath;
import com.hypixel.hytale.server.core.universe.world.path.IPathWaypoint;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.entities.PathManager;
import com.hypixel.hytale.server.npc.movement.controllers.MotionController;
import com.hypixel.hytale.server.npc.role.Role;
import com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport;
import com.hypixel.hytale.server.npc.role.support.StateSupport;
import com.hypixel.hytale.server.npc.systems.RoleSystems;
import org.joml.Vector3d;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Watches every NPC near a player and writes what it is doing. Only reads; never changes an NPC.
 * - "npc" snapshot once a second while a player is within {@link #RANGE} * 1.5 blocks;
 * - events straight away: state change, target gained/lost, route on/off, move/pause, stuck/unstuck,
 *   blocked/unblocked (see {@link Episodes}), removed.
 *
 * "Intent" = length of the role's body-steering translation this tick: > {@link #INTENT_MOVING} means the AI is
 * asking to move, ~0 means it is standing on purpose (e.g. a patrol pause). Stuck = asking to move for
 * {@link Episodes#WINDOW} s but moved less than {@link Episodes#DISTANCE}: this doesn't look at the state name,
 * because stock patrols walk their route while in the Idle state (Astra's review of 9af2a7e). Intent is on/off only.
 * The next waypoint is *inferred* (the waypoint the steering points at best); the game keeps the real index inside
 * the running Path motion, which we can't read. Lines say "wpInferred": true.
 */
public final class NpcRecorder extends EntityTickingSystem<EntityStore> {
    static final double RANGE = 64, SNAPSHOT_EVERY = 1.0;
    static final double INTENT_MOVING = 0.05, INTENT_DEBOUNCE = 0.5;

    private static final class Track {
        String id, role, state, target, pathId;
        double lastSnap = -1e9, x, y, z;
        final Episodes ep = new Episodes();
        boolean wanted, following, moving;
        double intentFlipT; boolean intentCandidate;
    }

    /** Read-only blocked-chase signal for movement code; see {@link BlockedBoard}. */
    public static final BlockedBoard<Ref<EntityStore>> BLOCKED = new BlockedBoard<>();

    private final Map<Ref<EntityStore>, Track> tracks = new ConcurrentHashMap<>(); // one instance serves every world
    private volatile double lastSweep;

    @Override
    public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }

    /** Run after the NPC behaviour tick, so the steering we read is this tick's decision, not a cleared one. */
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.AFTER, RoleSystems.BehaviourTickSystem.class));
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        try {
            double now = Telemetry.now();
            if (now - lastSweep > 5) { lastSweep = now; sweep(); }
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
                tracks.put(ref, tr);
                Telemetry.emit("seen", "id", tr.id, "role", tr.role, "world", world, "x", p.x, "y", p.y, "z", p.z);
            }
            tr.x = p.x; tr.y = p.y; tr.z = p.z;
            tr.wanted = near != null && nearDist <= RANGE * 1.5;

            // --- state
            StateSupport ss = chunk.getComponent(index, StateSupport.getComponentType());
            String state = ss == null ? null : ss.getStateName();
            if (state != null && !state.equals(tr.state)) {
                Telemetry.emit("state", "id", tr.id, "from", tr.state, "to", state, "x", p.x, "y", p.y, "z", p.z,
                        "nearestPlayer", near == null ? null : near.name(), "nearestDist", nearDist);
                tr.state = state;
            }

            // --- movement intent and grounding, from the role's own steering and active motion controller
            Role role = npc.getRole();
            Vector3d steer = role == null || role.getBodySteering() == null ? null : role.getBodySteering().getTranslation();
            double intent = steer == null ? 0 : Math.sqrt(steer.x * steer.x + steer.z * steer.z);
            MotionController mc = role == null ? null : role.getActiveMotionController();
            Boolean grounded = mc == null ? null : mc.onGround();
            String controller = npc.getActiveMotionControllerName();

            boolean wantsMove = intent > INTENT_MOVING;
            if (wantsMove != tr.moving) {
                if (wantsMove != tr.intentCandidate) { tr.intentCandidate = wantsMove; tr.intentFlipT = now; }
                else if (now - tr.intentFlipT >= INTENT_DEBOUNCE) {
                    tr.moving = wantsMove;
                    Telemetry.emit(wantsMove ? "move" : "pause", "id", tr.id, "state", state, "following", tr.following,
                            "x", p.x, "y", p.y, "z", p.z);
                }
            } else tr.intentCandidate = wantsMove;

            // --- route
            PathManager pm = npc.getPathManager();
            boolean following = pm != null && pm.isFollowingPath();
            IPath<?> path = null;
            if (pm != null) {
                try { path = pm.getPath(ref, store); } catch (RuntimeException ignored) { }
            }
            String pathId = path == null ? null : String.valueOf(path.getId());
            if (following != tr.following || !same(pathId, tr.pathId)) {
                Telemetry.emit("route", "id", tr.id, "following", following, "pathId", pathId,
                        "pathName", path == null ? null : path.getName(), "state", state, "x", p.x, "y", p.y, "z", p.z);
                tr.following = following; tr.pathId = pathId;
            }

            // --- target (default slot), with the *target's* stance when the target is a player
            MarkedEntitySupport mk = chunk.getComponent(index, MarkedEntitySupport.getComponentType());
            Ref<EntityStore> tgt = mk == null ? null : mk.getMarkedEntityRef(MarkedEntitySupport.DEFAULT_TARGET_SLOT);
            String tgtName = null, tgtStance = null; double tgtDist = Double.NaN, tgtDy = Double.NaN;
            if (tgt != null && tgt.isValid()) {
                TransformComponent ttf = store.getComponent(tgt, TransformComponent.getComponentType());
                if (ttf != null) {
                    tgtDist = dist(p, ttf.getPosition().x, ttf.getPosition().y, ttf.getPosition().z);
                    tgtDy = ttf.getPosition().y - p.y; // + target above, - target below
                }
                tgtName = targetName(store, tgt);
                if (tgtName.startsWith("player:")) tgtStance = PlayerRecorder.stanceOf(world, tgt);
            }
            if (!same(tgtName, tr.target)) {
                if (tgtName != null) Telemetry.emit("target", "id", tr.id, "gained", tgtName, "dist", tgtDist,
                        "targetDy", tgtDy, "targetStance", tgtStance, "state", state);
                else Telemetry.emit("target", "id", tr.id, "lost", tr.target, "state", state);
                tr.target = tgtName;
            }

            // --- health and the active controller's vertical limits (runtime values, not builder defaults)
            double hp = Double.NaN, maxHp = Double.NaN;
            EntityStatMap stats = chunk.getComponent(index, EntityStatMap.getComponentType());
            EntityStatValue hv = stats == null ? null : stats.get(DefaultEntityStatTypes.getHealth());
            if (hv != null) { hp = hv.get(); maxHp = hv.getMax(); }
            double maxDrop = mc == null ? Double.NaN : mc.getMaxDropHeight();
            double maxClimb = mc == null ? Double.NaN : mc.getMaxClimbHeight();

            // --- stuck (asking to move, going nowhere) and blocked (has a target out of reach, not even asking)
            BLOCKED.retarget(ref, tgtName);
            for (Episodes.Event e : tr.ep.update(now, p.x, p.y, p.z, wantsMove, tr.moving, tgtName, tgtDist, tgtDy)) {
                BLOCKED.apply(ref, e, tgtName, now, p.x, p.y, p.z, tgtDy);
                if (e.reason() != null) {
                    Telemetry.emit(e.kind(), "id", tr.id, "reason", e.reason(), "after", e.after(), "state", state,
                            "x", p.x, "y", p.y, "z", p.z);
                } else {
                    Telemetry.emit(e.kind(), "id", tr.id, "state", state, "following", following, "grounded", grounded,
                            "controller", controller, "x", p.x, "y", p.y, "z", p.z, "target", tgtName,
                            "targetDist", tgtDist, "targetDy", tgtDy, "intent", intent, "health", hp, "maxHealth", maxHp,
                            "maxDrop", maxDrop, "maxClimb", maxClimb);
                }
            }

            // --- snapshot
            if (tr.wanted && now - tr.lastSnap >= SNAPSHOT_EVERY) {
                tr.lastSnap = now;
                Vector3d leash = npc.getLeashPoint();
                int wp = path == null ? -1 : inferNextWaypoint(path, p, steer, store);
                Vector3d wpPos = wp < 0 ? null : path.get(wp).getWaypointPosition(store);
                Telemetry.emit("npc", "id", tr.id, "role", tr.role, "state", state, "x", p.x, "y", p.y, "z", p.z,
                        "intent", intent, "grounded", grounded, "controller", controller,
                        "following", following, "pathId", pathId, "wp", wp < 0 ? null : wp, "wpInferred", wp >= 0,
                        "wpX", wpPos == null ? null : wpPos.x, "wpY", wpPos == null ? null : wpPos.y,
                        "wpZ", wpPos == null ? null : wpPos.z,
                        "target", tgtName, "targetDist", tgtDist, "targetDy", tgtDy, "nearestDist", nearDist,
                        "leashDist", leash == null ? null : dist(p, leash.x, leash.y, leash.z),
                        "stuck", tr.ep.stuck(), "blocked", tr.ep.blocked(), "health", hp, "maxHealth", maxHp,
                        "maxDrop", maxDrop, "maxClimb", maxClimb);
            }
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "NpcRecorder", "msg", e.toString());
        }
    }

    /** The waypoint the NPC's steering points at most directly; if it isn't steering, the nearest waypoint. */
    private static int inferNextWaypoint(IPath<?> path, Vector3d p, Vector3d steer, Store<EntityStore> store) {
        int n = path.length(), best = -1; double bestScore = -Double.MAX_VALUE;
        double sl = steer == null ? 0 : Math.sqrt(steer.x * steer.x + steer.z * steer.z);
        for (int i = 0; i < n; i++) {
            IPathWaypoint w = path.get(i);
            Vector3d q = w == null ? null : w.getWaypointPosition(store);
            if (q == null) continue;
            double dx = q.x - p.x, dz = q.z - p.z, d = Math.sqrt(dx * dx + dz * dz);
            double score = sl > INTENT_MOVING && d > 0.5 ? (dx * steer.x + dz * steer.z) / (d * sl) - d * 1e-3 : -d;
            if (score > bestScore) { bestScore = score; best = i; }
        }
        return best;
    }

    /** Forget NPCs that no longer exist (killed, despawned, unloaded), and say so once. */
    private void sweep() {
        for (Iterator<Map.Entry<Ref<EntityStore>, Track>> it = tracks.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Ref<EntityStore>, Track> e = it.next();
            if (!e.getKey().isValid()) {
                Track t = e.getValue();
                Telemetry.emit("removed", "id", t.id, "role", t.role, "x", t.x, "y", t.y, "z", t.z, "state", t.state);
                BLOCKED.clear(e.getKey());
                it.remove();
            }
        }
        BLOCKED.prune(Ref::isValid);
        PlayerRecorder.prune();
        Telemetry.flush();
    }

    private static String targetName(Store<EntityStore> store, Ref<EntityStore> tgt) {
        PlayerRef pr = store.getComponent(tgt, PlayerRef.getComponentType());
        if (pr != null) return "player:" + pr.getUsername();
        NPCComponent n = store.getComponent(tgt, NPCComponent.getComponentType());
        return n != null ? "npc:" + n.getRoleName() : "entity#" + tgt.getIndex();
    }

    private static PlayerRecorder.Seen nearest(String world, Vector3d p) {
        List<PlayerRecorder.Seen> list = PlayerRecorder.PLAYERS.get(world);
        if (list == null) return null;
        PlayerRecorder.Seen best = null; double bd = Double.MAX_VALUE;
        for (PlayerRecorder.Seen s : list) {
            if (!s.ref().isValid()) continue;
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
