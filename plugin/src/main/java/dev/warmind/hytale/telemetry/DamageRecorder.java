package dev.warmind.hytale.telemetry;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;

/**
 * Records hits between players and NPCs: who hit whom, for how much. Read-only. Runs in the damage module's
 * *inspect* group, i.e. after gathering and filtering (armour, cancellations) are done, so the amount is what was
 * actually dealt; cancelled hits are logged as such and not counted as real hits by tools/analyze.py.
 */
public final class DamageRecorder extends DamageEventSystem {
    @Override
    public Query<EntityStore> getQuery() { return Query.any(); }

    @Override
    public SystemGroup<EntityStore> getGroup() { return DamageModule.get().getInspectDamageGroup(); }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                       CommandBuffer<EntityStore> buffer, Damage event) {
        try {
            if (event.getCause() == com.hypixel.hytale.server.core.modules.entity.damage.DamageCause.FALL
                    && chunk.getComponent(index, com.hypixel.hytale.server.npc.components.NPCComponent.getComponentType()) != null
                    && !event.isCancelled())
                dev.warmind.hytale.anim.FallDamageSystem.vanillaFall(chunk.getReferenceTo(index));
            String victim = name(store, chunk.getReferenceTo(index));
            String attacker = null;
            if (event.getSource() instanceof Damage.EntitySource src && src.getRef() != null && src.getRef().isValid()) {
                attacker = name(store, src.getRef());
            }
            if (victim == null && attacker == null) return; // neither side is a player or NPC
            Telemetry.emit("damage", "phase", "inspect", "cancelled", event.isCancelled(), "victim", victim, "attacker", attacker,
                    "amount", (double) event.getAmount());
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "DamageRecorder", "msg", e.toString());
        }
    }

    private static String name(Store<EntityStore> store, Ref<EntityStore> ref) {
        PlayerRef pr = store.getComponent(ref, PlayerRef.getComponentType());
        if (pr != null) return "player:" + pr.getUsername();
        NPCComponent n = store.getComponent(ref, NPCComponent.getComponentType());
        return n == null ? null : "npc:" + n.getRoleName();
    }
}
