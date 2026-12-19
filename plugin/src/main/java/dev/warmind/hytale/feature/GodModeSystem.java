package dev.warmind.hytale.feature;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.warmind.hytale.telemetry.Telemetry;
import java.util.UUID;

/** Filter hits on the victim only. No invulnerable component, game-mode switch or target override. */
public final class GodModeSystem extends DamageEventSystem {
    @Override public Query<EntityStore> getQuery() { return PlayerRef.getComponentType(); }
    @Override public SystemGroup<EntityStore> getGroup() { return DamageModule.get().getFilterDamageGroup(); }

    static boolean filter(UUID victim, Damage event) {
        if (event.isCancelled() || !GodMode.enabled(victim)) return false;
        event.setCancelled(true);
        return true;
    }

    @Override public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                                 CommandBuffer<EntityStore> buffer, Damage event) {
        PlayerRef victim = chunk.getComponent(index, PlayerRef.getComponentType());
        if (victim != null && filter(victim.getUuid(), event))
            Telemetry.emit("god_block", "player", victim.getUsername(), "amount", (double) event.getAmount(),
                    "entity", event.getSource() instanceof Damage.EntitySource);
    }
}
