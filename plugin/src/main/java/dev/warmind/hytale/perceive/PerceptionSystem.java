package dev.warmind.hytale.perceive;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.asset.type.attitude.Attitude;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.components.messaging.BeaconBroadcast;
import com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport;
import com.hypixel.hytale.server.npc.role.support.StateSupport;
import com.hypixel.hytale.server.npc.role.support.WorldSupport;
import com.hypixel.hytale.server.npc.systems.RoleSystems;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.log.DecisionLog;
import dev.warmind.hytale.telemetry.PlayerRecorder;
import dev.warmind.hytale.telemetry.Telemetry;
import org.joml.Vector3d;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hearing and target memory (features "hearing" and "memory"; rules in {@link Perception}). Either one sends the mob
 * itself vanilla's Under_Attack beacon with the player as target, which vanilla Idle turns into Investigate (70%).
 * Only idle mobs that are hostile to the player are nudged. No template, stat or movement change.
 */
public final class PerceptionSystem extends EntityTickingSystem<EntityStore> {
    static final double EVERY = 0.5;
    private final Map<Ref<EntityStore>, Perception.Mind<Ref<EntityStore>>> minds = new ConcurrentHashMap<>();
    private final Map<Ref<EntityStore>, Double> lastCheck = new ConcurrentHashMap<>();
    private volatile double lastSweep;

    @Override public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.AFTER, RoleSystems.BehaviourTickSystem.class));
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        double now = Telemetry.now();
        if (now - lastSweep > 5) {
            lastSweep = now;
            minds.keySet().removeIf(r -> !r.isValid());
            lastCheck.keySet().removeIf(r -> !r.isValid());
        }
        boolean hearing = Features.enabled(Features.HEARING), memory = Features.enabled(Features.MEMORY);
        if (!hearing && !memory) return;
        Ref<EntityStore> me = chunk.getReferenceTo(index);
        try {
            StateSupport ss = chunk.getComponent(index, StateSupport.getComponentType());
            String state = ss == null ? null : ss.getStateName();
            MarkedEntitySupport mk = chunk.getComponent(index, MarkedEntitySupport.getComponentType());
            Ref<EntityStore> tgt = mk == null ? null : mk.getMarkedEntityRef(MarkedEntitySupport.DEFAULT_TARGET_SLOT);
            Ref<EntityStore> playerTgt = tgt != null && tgt.isValid()
                    && store.getComponent(tgt, PlayerRef.getComponentType()) != null ? tgt : null;
            Perception.Mind<Ref<EntityStore>> mind = minds.computeIfAbsent(me, k -> new Perception.Mind<>());
            mind.observe(now, state, playerTgt);

            Double lc = lastCheck.get(me);
            if (lc != null && now - lc < EVERY) return;
            lastCheck.put(me, now);
            if (!Perception.isIdle(state)) return;
            TransformComponent tf = chunk.getComponent(index, TransformComponent.getComponentType());
            if (tf == null) return;
            Vector3d p = tf.getPosition();
            String world = store.getExternalData().getWorld().getName();

            for (PlayerRecorder.Seen pl : PlayerRecorder.players(world)) {
                Ref<EntityStore> who = pl.ref();
                if (who == null || !who.isValid()) continue;
                double dx = pl.x() - p.x, dy = pl.y() - p.y, dz = pl.z() - p.z;
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                boolean recall = memory && who.equals(mind.recall(now, dist));
                boolean heard = hearing && Perception.hears(pl.stance(), dist, Math.abs(dy));
                if (!recall && !heard) continue;
                if (!mind.mayNudge(who, now) || !hostile(me, who, store)) continue;
                BeaconBroadcast.post(me, "Under_Attack", who, 2.0, store);
                mind.nudged(who, now, recall);
                String why = recall ? "memory" : "heard";
                String id = id(me, store);
                Telemetry.emit(why, "id", id, "player", "player:" + pl.name(), "stance", pl.stance(), "dist", dist,
                        "dy", dy, "state", state);
                DecisionLog.write("perceive", why, id + " -> " + pl.name() + " (" + pl.stance() + ", "
                        + String.format(java.util.Locale.ROOT, "%.1f", dist) + " blocks)");
                break; // one nudge per check
            }
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "PerceptionSystem", "msg", e.toString());
        }
    }

    private static boolean hostile(Ref<EntityStore> self, Ref<EntityStore> other, Store<EntityStore> store) {
        try {
            WorldSupport ws = store.getComponent(self, WorldSupport.getComponentType());
            if (ws == null) return false;
            ws.requireAttitudeCache();
            return ws.getAttitude(self, other, store) == Attitude.HOSTILE;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static String id(Ref<EntityStore> r, Store<EntityStore> store) {
        UUIDComponent u = store.getComponent(r, UUIDComponent.getComponentType());
        return u == null ? "#" + r.getIndex() : u.getUuid().toString().substring(0, 8);
    }
}
