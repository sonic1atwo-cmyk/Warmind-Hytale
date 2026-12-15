package dev.warmind.hytale.group;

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
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.components.messaging.BeaconBroadcast;
import com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport;
import com.hypixel.hytale.server.npc.role.support.StateSupport;
import com.hypixel.hytale.server.npc.role.support.WorldSupport;
import com.hypixel.hytale.server.npc.systems.RoleSystems;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.log.DecisionLog;
import dev.warmind.hytale.telemetry.Telemetry;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Call for help (see {@link HelpCall} for who is told). When a mob enters combat with a player, nearby idle allies get
 * the vanilla "Under_Attack" beacon with that player as its target. Their own vanilla Idle instructions do the rest:
 * Investigate.Maybe, then investigate with their template's ChanceToBeAlertedWhenReceivingCallForHelp (70% for
 * Template_Intelligent), then their normal detection. Vanilla already listens for this message but never sends it
 * (CombatMessageTargetGroups is empty), so this changes no template, no movement and no stats.
 */
public final class CallForHelpSystem extends EntityTickingSystem<EntityStore> {
    static final String MESSAGE = "Under_Attack";
    static final double MESSAGE_LIFETIME = 2.0; // seconds the beacon waits to be read; Idle reads it within a tick or two

    private static final class Seen { String state; double lastCall = -1e9; Ref<EntityStore> lastTarget; }

    private final Map<Ref<EntityStore>, Seen> seen = new ConcurrentHashMap<>();
    private volatile double lastSweep;

    @Override
    public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }

    /** After the behaviour tick, so the state we read is this tick's. */
    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.AFTER, RoleSystems.BehaviourTickSystem.class));
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        try {
            double now = Telemetry.now();
            if (now - lastSweep > 10) { lastSweep = now; sweep(); }
            Ref<EntityStore> caller = chunk.getReferenceTo(index);
            StateSupport ss = chunk.getComponent(index, StateSupport.getComponentType());
            String state = ss == null ? null : ss.getStateName();
            Seen s = seen.computeIfAbsent(caller, k -> new Seen());
            String before = s.state;
            s.state = state;
            if (before == null || !HelpCall.enteredCombat(before, state)) return;
            if (!Features.enabled(Features.CALL_FOR_HELP) || now - s.lastCall < HelpCall.COOLDOWN) return;

            MarkedEntitySupport mk = chunk.getComponent(index, MarkedEntitySupport.getComponentType());
            Ref<EntityStore> target = mk == null ? null : mk.getMarkedEntityRef(MarkedEntitySupport.DEFAULT_TARGET_SLOT);
            if (target == null || !target.isValid()) return;
            PlayerRef player = store.getComponent(target, PlayerRef.getComponentType());
            if (player == null) return; // players only for now
            // Vanilla drops an unreachable target about every 10 s and re-acquires it at once (trial 3); that is the
            // same fight, so don't call again for the same player within RECALL seconds.
            if (target.equals(s.lastTarget) && now - s.lastCall < HelpCall.RECALL) return;
            TransformComponent tf = chunk.getComponent(index, TransformComponent.getComponentType());
            if (tf == null) return;
            Vector3d p = tf.getPosition();

            List<Ref<EntityStore>> near = new ArrayList<>();
            store.getResource(NPCPlugin.get().getNpcSpatialResource()).getSpatialStructure().collect(p, HelpCall.RANGE, near);
            List<HelpCall.Candidate<Ref<EntityStore>>> cands = new ArrayList<>();
            for (Ref<EntityStore> r : near) {
                if (r == null || !r.isValid() || r.equals(caller)) continue;
                TransformComponent rt = store.getComponent(r, TransformComponent.getComponentType());
                StateSupport rs = store.getComponent(r, StateSupport.getComponentType());
                if (rt == null || rs == null) continue;
                Vector3d q = rt.getPosition();
                cands.add(new HelpCall.Candidate<>(r, rs.getStateName(), q.distance(p),
                        friendly(attitude(r, caller, store)), attitude(r, target, store) == Attitude.HOSTILE));
            }
            List<Ref<EntityStore>> told = HelpCall.receivers(caller, cands);
            s.lastCall = now;
            s.lastTarget = target;
            List<String> ids = new ArrayList<>();
            for (Ref<EntityStore> r : told) {
                BeaconBroadcast.post(r, MESSAGE, target, MESSAGE_LIFETIME, store);
                ids.add(id(r, store));
            }
            String callerId = id(caller, store);
            Telemetry.emit("call", "id", callerId, "role", roleOf(caller, store), "target", "player:" + player.getUsername(),
                    "state", state, "x", p.x, "y", p.y, "z", p.z, "candidates", cands.size(), "told", ids.size(),
                    "receivers", String.join(",", ids));
            DecisionLog.write("group", "call_for_help", callerId + " -> " + ids + " target=" + player.getUsername());
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "CallForHelpSystem", "msg", e.toString());
        }
    }

    private static Attitude attitude(Ref<EntityStore> self, Ref<EntityStore> other, Store<EntityStore> store) {
        try {
            WorldSupport ws = store.getComponent(self, WorldSupport.getComponentType());
            if (ws == null) return null;
            ws.requireAttitudeCache();
            return ws.getAttitude(self, other, store);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static boolean friendly(Attitude a) { return a == Attitude.FRIENDLY || a == Attitude.REVERED; }

    private static String id(Ref<EntityStore> r, Store<EntityStore> store) {
        UUIDComponent u = store.getComponent(r, UUIDComponent.getComponentType());
        return u == null ? "#" + r.getIndex() : u.getUuid().toString().substring(0, 8);
    }

    private static String roleOf(Ref<EntityStore> r, Store<EntityStore> store) {
        NPCComponent n = store.getComponent(r, NPCComponent.getComponentType());
        return n == null ? null : n.getRoleName();
    }

    private void sweep() {
        for (Iterator<Ref<EntityStore>> it = seen.keySet().iterator(); it.hasNext(); ) if (!it.next().isValid()) it.remove();
    }
}
