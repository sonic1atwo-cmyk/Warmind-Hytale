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
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.splitvelocity.VelocityConfig;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.movement.controllers.MotionControllerWalk;
import com.hypixel.hytale.server.npc.role.support.CombatSupport;
import com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport;
import com.hypixel.hytale.server.npc.role.support.StateSupport;
import dev.warmind.hytale.bridge.Actor;
import dev.warmind.hytale.bridge.Blocks;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.nav.ChaseSpacing;
import dev.warmind.hytale.nav.JumpArc;
import dev.warmind.hytale.nav.PursuitMovement;
import dev.warmind.hytale.nav.WorldTerrain;
import dev.warmind.hytale.telemetry.Telemetry;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.joml.Vector3d;

/**
 * C34 live, owner marks "weird slow shimmy" and "stuck in eachother": in Combat.Default round the player, two fighters
 * stood 0.1 m apart for 14 s+. PursuitMovement spaces Combat.Chase; this spaces Combat.Default (melee range) the same
 * way (ChaseSpacing: the higher id yields one supported sidestep, the lower id never moves) and records body overlaps
 * for every chasing NPC so a run can measure them.
 */
public final class MeleeSpacingSystem extends EntityTickingSystem<EntityStore> {
    private record Snap(long id, double x, double y, double z, long tick, Ref<EntityStore> target, String state, String world) {}

    private static final Map<Ref<EntityStore>, Snap> snaps = new ConcurrentHashMap<>();
    private static final Map<Ref<EntityStore>, Double> cooldown = new ConcurrentHashMap<>();
    private static final Map<String, Overlaps> overlaps = new ConcurrentHashMap<>();
    private static final Map<String, Long> swept = new ConcurrentHashMap<>();
    /** When each mob first became crowded (continuously), and when it last reported a skip. */
    private static final Map<Ref<EntityStore>, Double> crowdedSince = new ConcurrentHashMap<>();
    private static final Map<Ref<EntityStore>, Double> skipReported = new ConcurrentHashMap<>();
    /** C35 live: fighters attacking a standing player almost never leave isExecutingAttack, so a stack of three
     * on the roof waited 15-36 s. After this long crowded, sidestep between swings regardless. */
    static final double ATTACK_PATIENCE = 1.5;

    private static void skip(Ref<EntityStore> ref, long id, double now, String reason) {
        Double last = skipReported.get(ref);
        if (last != null && now - last < 1) return;
        skipReported.put(ref, now);
        Telemetry.emit("melee_space_skip", "id", Long.toHexString(id), "reason", reason,
                "crowded", Math.max(0, now - crowdedSince.getOrDefault(ref, now)));
    }

    private static VelocityConfig nudge() {
        // Same ground retention as PursuitMovement's sidestep so the move is short and stops on the cell.
        var c = new VelocityConfig();
        c.setAirResistance(.995f); c.setAirResistanceMax(.96f); c.setThreshold(10f);
        c.setGroundResistance(.82f); c.setGroundResistanceMax(.82f);
        return c;
    }

    @Override public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }

    @Override public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.AFTER, PursuitMovement.class),
                new SystemDependency<>(Order.BEFORE, com.hypixel.hytale.server.npc.systems.SteeringSystem.class));
    }

    @Override public void tick(float dt, int i, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                               CommandBuffer<EntityStore> buffer) {
        var ref = chunk.getReferenceTo(i);
        try {
            var mark = chunk.getComponent(i, MarkedEntitySupport.getComponentType());
            var target = mark == null ? null : mark.getMarkedEntityRef(MarkedEntitySupport.DEFAULT_TARGET_SLOT);
            var transform = chunk.getComponent(i, TransformComponent.getComponentType());
            if (target == null || !target.isValid() || transform == null) {
                snaps.remove(ref); cooldown.remove(ref); crowdedSince.remove(ref); skipReported.remove(ref); return;
            }
            var world = store.getExternalData().getWorld();
            long tick = world.getTick();
            String worldName = world.getName();
            var state = chunk.getComponent(i, StateSupport.getComponentType());
            String stateName = state == null ? null : state.getStateName();
            var p = transform.getPosition();
            long id = SquadInputs.stableId(ref, store);
            Snap self = new Snap(id, p.x, p.y, p.z, tick, target, stateName, worldName);
            snaps.put(ref, self);

            // Overlap telemetry: the lower id of each pair reports it, every NPC with a target counts.
            double now = Telemetry.now();
            Overlaps table = overlaps.computeIfAbsent(worldName, k -> new Overlaps());
            boolean crowded = false;
            var near = new ArrayList<ChaseSpacing.Peer>();
            for (var e : snaps.entrySet()) {
                Snap o = e.getValue();
                if (e.getKey().equals(ref) || !worldName.equals(o.world) || Math.abs(tick - o.tick) > 1
                        || Math.abs(o.y - p.y) > .35) continue;
                double d = Math.hypot(o.x - p.x, o.z - p.z);
                if (d < Overlaps.TOUCH && id < o.id) {
                    var ev = table.see(id, o.id, now, String.valueOf(stateName));
                    if (ev != null) Telemetry.emit("overlap_start", "a", Long.toHexString(id), "b", Long.toHexString(o.id),
                            "state", ev.state(), "x", p.x, "y", p.y, "z", p.z);
                }
                // Trigger only for melee partners. Check the whole sidestep against
                // other bodies too, including a third fighter just beyond .7 m.
                boolean partner = target.equals(o.target) && "Combat.Default".equals(o.state);
                if (partner && d < .7 && o.id < id) crowded = true;
                if (d < 1.55) near.add(new ChaseSpacing.Peer(partner ? o.id : Long.MAX_VALUE, o.x, o.z));
            }
            Long last = swept.get(worldName);
            if (last == null || tick - last >= 5) {
                swept.put(worldName, tick);
                for (var ev : table.sweep(now))
                    Telemetry.emit("overlap_end", "a", Long.toHexString(ev.pair().a()), "b", Long.toHexString(ev.pair().b()),
                            "seconds", ev.seconds(), "state", ev.state());
                snaps.values().removeIf(s -> s.world.equals(worldName) && tick - s.tick > 40);
                cooldown.values().removeIf(until -> until <= now);
                crowdedSince.keySet().removeIf(k -> !snaps.containsKey(k));
                skipReported.keySet().removeIf(k -> !snaps.containsKey(k));
            }

            // Separation, Combat.Default only (Combat.Chase belongs to PursuitMovement).
            if (!Features.enabled(Features.ROUTE_PLAN) || !"Combat.Default".equals(stateName) || !crowded) {
                crowdedSince.remove(ref);
                return;
            }
            crowdedSince.putIfAbsent(ref, now);
            double waited = now - crowdedSince.get(ref);
            var npc = chunk.getComponent(i, NPCComponent.getComponentType());
            if (npc == null || !"Skeleton_Fighter".equals(npc.getRoleName())) { skip(ref, id, now, "role"); return; }
            if (PursuitMovement.mantling(ref) || PursuitMovement.steppingDown(ref)) { skip(ref, id, now, "climbing"); return; }
            Double until = cooldown.get(ref);
            if (until != null && now < until) return;
            var role = npc.getRole();
            if (role == null || !(role.getActiveMotionController() instanceof MotionControllerWalk mc)) return;
            if (!mc.onGround() || mc.isForcePushed() || mc.inWater() || mc.getCombinedExternalVelocityLength() >= .1 || !(dt > 0 && dt < .25)) {
                skip(ref, id, now, !mc.onGround() ? "airborne" : mc.inWater() ? "water" : "pushed");
                return;
            }
            var combat = chunk.getComponent(i, CombatSupport.getComponentType());
            boolean attacking = combat != null && combat.isExecutingAttack();
            if (attacking && waited < ATTACK_PATIENCE) { skip(ref, id, now, "attacking"); return; }
            var other = store.getComponent(target, TransformComponent.getComponentType());
            if (other == null) return;
            var q = other.getPosition();
            double dist = Math.hypot(q.x - p.x, q.z - p.z);
            if (dist < .05 || dist > 3.5) { skip(ref, id, now, "range"); return; }
            cooldown.put(ref, now + .25);
            var actor = Actor.of(ref, store);
            var blocks = new Blocks(world);
            var body = new JumpArc(blocks, actor.width(), actor.height());
            var shift = ChaseSpacing.choose(new ChaseSpacing.Peer(id, p.x, p.z), p.y, (q.x - p.x) / dist, (q.z - p.z) / dist,
                    near, body, new WorldTerrain(blocks, actor), Set.of(new dev.warmind.hytale.nav.VerticalRoute.Cell(
                        (int)Math.floor(q.x), (int)Math.floor(q.y+.01), (int)Math.floor(q.z))));
            if (shift == null) { skip(ref, id, now, "no_safe_step"); return; }
            double scale = JumpArc.footingScale(Math.hypot(shift.x(), shift.z()), dt);
            mc.setVelocity(new Vector3d(shift.x() * scale, 0, shift.z() * scale), nudge(), false);
            cooldown.put(ref, now + .6);
            Telemetry.emit("melee_space", "id", Long.toHexString(id), "dx", shift.x(), "dz", shift.z(), "peers", near.size(),
                    "waited", waited, "midAttack", attacking);
            crowdedSince.remove(ref);
        } catch (RuntimeException e) {
            snaps.remove(ref);
        }
    }
}
