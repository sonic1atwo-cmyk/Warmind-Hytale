package dev.warmind.hytale.anim;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.warmind.hytale.telemetry.Telemetry;

/** Cancels melee hits from a mob that is mid-mantle (see {@link GripGuard}). Runs in the filter group, before inspect. */
public final class GripGuardSystem extends DamageEventSystem {
    @Override
    public Query<EntityStore> getQuery() { return Query.any(); }

    @Override
    public SystemGroup<EntityStore> getGroup() { return DamageModule.get().getFilterDamageGroup(); }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                       CommandBuffer<EntityStore> buffer, Damage event) {
        try {
            if (event.isCancelled()) return;
            Ref<EntityStore> attacker = null;
            boolean entity = event.getSource() instanceof Damage.EntitySource;
            boolean projectile = event.getSource() instanceof Damage.ProjectileSource;
            if (entity) attacker = ((Damage.EntitySource) event.getSource()).getRef();
            boolean gripping = attacker != null && attacker.isValid() && ClimbPoseSystem.MANTLING.test(attacker);
            if (GripGuard.cancel(entity, projectile, gripping)) {
                event.setCancelled(true);
                Telemetry.emit("grip_hit_blocked", "amount", (double) event.getAmount());
            }
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "GripGuardSystem", "msg", e.toString());
        }
    }
}
