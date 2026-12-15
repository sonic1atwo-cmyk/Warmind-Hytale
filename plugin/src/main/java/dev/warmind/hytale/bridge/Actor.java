package dev.warmind.hytale.bridge;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.shape.Box;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementConfig;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;
import com.hypixel.hytale.server.core.modules.entitystats.asset.DefaultEntityStatTypes;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.movement.controllers.MotionController;
import com.hypixel.hytale.server.npc.role.Role;

/**
 * The movement facts about one NPC that a route search needs, read once from its active motion controller and stats.
 * Any value we can't read is NaN, never a guess.
 */
public record Actor(String controller, double width, double height, double maxClimb, double maxDrop,
                    double gravity, double health, double maxHealth, double minRollSpeed, boolean grounded) {

    public static Actor of(Ref<EntityStore> ref, Store<EntityStore> store) {
        NPCComponent npc = store.getComponent(ref, NPCComponent.getComponentType());
        Role role = npc == null ? null : npc.getRole();
        MotionController mc = role == null ? null : role.getActiveMotionController();
        double w = Double.NaN, h = Double.NaN, climb = Double.NaN, drop = Double.NaN, g = Double.NaN;
        boolean grounded = false;
        if (mc != null) {
            Box box = mc.getCollisionBoundingBox();
            if (box != null) {
                w = Math.max(box.max.x - box.min.x, box.max.z - box.min.z);
                h = box.max.y - box.min.y;
            }
            climb = mc.getMaxClimbHeight();
            drop = mc.getMaxDropHeight();
            g = Math.abs(mc.getGravity());
            grounded = mc.onGround();
        }
        double hp = Double.NaN, max = Double.NaN;
        EntityStatMap stats = store.getComponent(ref, EntityStatMap.getComponentType());
        EntityStatValue v = stats == null ? null : stats.get(DefaultEntityStatTypes.getHealth());
        if (v != null) { hp = v.get(); max = v.getMax(); }
        return new Actor(npc == null ? null : npc.getActiveMotionControllerName(), w, h, climb, drop, g, hp, max,
                minRollSpeed(store.getExternalData().getWorld()), grounded);
    }

    /**
     * Conservative upper bound on fall damage for a drop of {@code blocks}, from the 0.8.2 NPC fall-damage system
     * (DamageSystems$FallDamageNPCs): on landing faster than the world's minimum roll speed,
     * damage = floor(maxHealth / 100 * ((0.58 * (speed - minRollSpeed))^2 + 10)).
     * Impact speed is taken as free fall without drag, sqrt(2 g (blocks + 0.5)), which is never slower than reality,
     * so the estimate is never lower than the real hit. NaN when gravity, health or the roll speed is unknown.
     */
    public double fallDamage(double blocks) {
        if (blocks <= 0) return 0;
        if (!(gravity > 0) || !(maxHealth > 0) || Double.isNaN(minRollSpeed)) return Double.NaN;
        double speed = Math.sqrt(2 * gravity * (blocks + 0.5));
        if (speed <= minRollSpeed) return 0;
        double k = 0.58 * (speed - minRollSpeed);
        return Math.floor(maxHealth / 100.0 * (k * k + 10.0));
    }

    private static double minRollSpeed(World world) {
        try {
            int index = world.getGameplayConfig().getPlayerConfig().getMovementConfigIndex();
            MovementConfig cfg = MovementConfig.getAssetMap().getAsset(index);
            return cfg == null ? Double.NaN : cfg.getMinFallSpeedToEngageRoll();
        } catch (RuntimeException e) {
            return Double.NaN;
        }
    }
}
