package dev.warmind.hytale.anim;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementConfig;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageSystems;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.telemetry.Telemetry;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * NPC fall damage (feature "falldamage"; airborne is read from the active motion controller, which the recorder showed
 * going off the ground during the 12-block drop, not from MovementStates, which never registered a fall in run 6; owner, runs 4-5: "make the pillar higher so it actually takes damage", and a
 * 12-block drop still cost nothing). Tracks each NPC's highest point while airborne; on landing it applies
 * {@link FallDamage} for the measured drop as a FALL damage event, unless vanilla already dealt FALL damage to it in
 * the last {@link #VANILLA_WINDOW} s (so it never doubles up if vanilla starts working). Ladders, water and flight
 * reset the fall. Logs {@code fall} with drop, speed, damage and who applied it.
 */
public final class FallDamageSystem extends EntityTickingSystem<EntityStore> {
    static final double VANILLA_WINDOW = 0.5;
    private static final class Fall { boolean air; double peak; double landedAt = -1; double pending = Double.NaN, drop, speed; }

    private final Map<Ref<EntityStore>, Fall> falls = new ConcurrentHashMap<>();
    /** Last time vanilla (or anyone) dealt FALL damage to an NPC; fed by {@link #vanillaFall}. */
    private static final Map<Ref<EntityStore>, Double> VANILLA = new ConcurrentHashMap<>();
    private volatile double lastSweep;

    public static void vanillaFall(Ref<EntityStore> npc) { VANILLA.put(npc, Telemetry.now()); }

    @Override public Query<EntityStore> getQuery() {
        return Query.and(NPCComponent.getComponentType(), MovementStatesComponent.getComponentType());
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        double now = Telemetry.now();
        if (now - lastSweep > 5) {
            lastSweep = now;
            falls.keySet().removeIf(r -> !r.isValid());
            VANILLA.entrySet().removeIf(e -> !e.getKey().isValid() || now - e.getValue() > 5);
        }
        if (!Features.enabled(Features.FALL_DAMAGE)) { falls.remove(ref); return; }
        try {
            TransformComponent tf = chunk.getComponent(index, TransformComponent.getComponentType());
            MovementStatesComponent msc = chunk.getComponent(index, MovementStatesComponent.getComponentType());
            MovementStates ms = msc == null ? null : msc.getMovementStates();
            if (tf == null || ms == null) return;
            double y = tf.getPosition().y;
            Fall f = falls.computeIfAbsent(ref, k -> new Fall());
            if (ms.climbing || ms.inFluid || ms.flying || ms.swimming) { f.air = false; f.pending = Double.NaN; return; }
            NPCComponent npc = chunk.getComponent(index, NPCComponent.getComponentType());
            var role = npc == null ? null : npc.getRole();
            var mc = role == null ? null : role.getActiveMotionController();
            boolean onGround = mc != null ? mc.onGround() : ms.onGround;
            if (!onGround) {
                if (!f.air) { f.air = true; f.peak = y; }
                f.peak = Math.max(f.peak, y);
                return;
            }
            if (f.air) {
                f.air = false;
                double drop = f.peak - y;
                var world = store.getExternalData().getWorld();
                boolean enabled = world.getWorldConfig().isFallDamageEnabled();
                if (drop >= 2 && !enabled) Telemetry.emit("fall", "id", id(chunk, index, ref), "drop", drop, "damage", 0, "by", "off_in_world");
                if (drop > 0.5 && enabled) {
                    MovementConfig cfg = MovementConfig.getAssetMap().getAsset(world.getGameplayConfig().getPlayerConfig().getMovementConfigIndex());
                    EntityStatMap stats = chunk.getComponent(index, EntityStatMap.getComponentType());
                    EntityStatValue hv = stats == null ? null : stats.get(DefaultEntityStatTypes.getHealth());
                    double g = Math.abs(com.hypixel.hytale.server.core.modules.physics.util.PhysicsMath.getAcceleration(0, -1));
                    double v = FallDamage.speed(drop, g);
                    double dmg = cfg == null || hv == null ? Double.NaN : FallDamage.damage(v, cfg.getMinFallSpeedToEngageRoll(), hv.getMax());
                    if (dmg > 0) { f.pending = dmg; f.drop = drop; f.speed = v; f.landedAt = now; }
                    else if (drop >= 2) Telemetry.emit("fall", "id", id(chunk, index, ref), "drop", drop, "speed", v,
                            "damage", dmg, "minRoll", cfg == null ? null : cfg.getMinFallSpeedToEngageRoll(), "by", "none");
                }
            }
            // Wait a moment so vanilla's own fall damage (gather group, same or next tick) can show up first.
            if (!Double.isNaN(f.pending) && now - f.landedAt >= 0.15) {
                Double vanilla = VANILLA.get(ref);
                boolean byVanilla = vanilla != null && vanilla >= f.landedAt - VANILLA_WINDOW;
                if (!byVanilla) DamageSystems.executeDamage(index, chunk, buffer,
                        new Damage(Damage.NULL_SOURCE, DamageCause.FALL, (float) f.pending));
                Telemetry.emit("fall", "id", id(chunk, index, ref), "drop", f.drop, "speed", f.speed,
                        "damage", f.pending, "by", byVanilla ? "vanilla" : "warmind");
                f.pending = Double.NaN;
            }
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "FallDamageSystem", "msg", e.toString());
        }
    }

    private static String id(ArchetypeChunk<EntityStore> chunk, int i, Ref<EntityStore> ref) {
        UUIDComponent u = chunk.getComponent(i, UUIDComponent.getComponentType());
        return u == null ? "#" + ref.getIndex() : u.getUuid().toString().substring(0, 8);
    }
}
