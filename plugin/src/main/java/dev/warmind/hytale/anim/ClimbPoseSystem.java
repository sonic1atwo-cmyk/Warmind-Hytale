package dev.warmind.hytale.anim;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.server.core.modules.entity.component.ActiveAnimationComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.systems.MovementStatesSystem;
import dev.warmind.hytale.bridge.Blocks;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.telemetry.Telemetry;
import org.joml.Vector3d;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ladder animation for NPCs (feature "ladderanim"). Runs right after the game's own NPC MovementStatesSystem has
 * written this tick's movement states, and before they are sent to clients. When {@link ClimbPose} says the NPC is
 * on a ladder, it sets climbing=true and clears jumping/falling (flyers are skipped), which is the state the client animates as
 * climbing (the same flag the walk controller uses for its "Climb" ascent animation). Ledge grabs use a configurable NPC
 * animation, falling back to climbing. Position, velocity and AI are unchanged.
 */
public final class ClimbPoseSystem extends EntityTickingSystem<EntityStore> {
    private record Last(double y, double t) { }
    private final Map<Ref<EntityStore>, Last> last = new ConcurrentHashMap<>();
    private final Set<Ref<EntityStore>> posed = ConcurrentHashMap.newKeySet();
    private final Set<Ref<EntityStore>> mantlePosed = ConcurrentHashMap.newKeySet();
    /**
     * Live-tunable while we find which slot the client actually animates for NPCs (owner run 2026-12-17 19:11:
     * MantleUp on Action didn't show). Set with /warmind test mantleanim <slot> [climb|noclimb].
     */
    public static volatile com.hypixel.hytale.protocol.AnimationSlot MANTLE_SLOT = com.hypixel.hytale.protocol.AnimationSlot.ServerAction;
    public static volatile boolean MANTLE_CLIMB_FLAG = false;
    public static volatile boolean MANTLE_REPLAY = false;
    private record Pull(AnimationSlot slot,String clip,boolean climb,boolean replay) {
        int index() { return ((Enum<?>)slot).ordinal(); }
    }
    private final Map<Ref<EntityStore>,Pull> mantleAnimated = new ConcurrentHashMap<>();
    private record Rig(boolean humanoid, String flag, String anim) { }
    private static final Map<String, Rig> RIGS = new ConcurrentHashMap<>();

    /**
     * Set by PursuitMovement (Astra): true from the moment a mob catches a ledge until it stands on top. Kept as a
     * hook so pose code never reaches into nav state.
     */
    public static volatile java.util.function.Predicate<Ref<EntityStore>> MANTLING = r -> false;

    /**
     * Set by PursuitMovement (Astra): true while a mob is mid step-down (a zero-lift stride off a 1-block edge). The
     * pose keeps it in the run cycle instead of the idle/fall pose. Owner run 2026-12-17 20:21: "there's no
     * animations when the mob is going down 1 block".
     */
    public static volatile java.util.function.Predicate<Ref<EntityStore>> STEPPING_DOWN = r -> false;
    private final Set<Ref<EntityStore>> stepPosed = ConcurrentHashMap.newKeySet();

    /** Whether this NPC's model is a humanoid that can grab ledges (see {@link Humanoid}). Logs each model once. */
    public static boolean humanoid(Ref<EntityStore> ref, Store<EntityStore> store) {
        return rig(store.getComponent(ref, com.hypixel.hytale.server.core.modules.entity.component.ModelComponent.getComponentType())).humanoid();
    }

    private static Rig rig(com.hypixel.hytale.server.core.modules.entity.component.ModelComponent mc) {
        var model = mc == null ? null : mc.getModel();
        if (model == null) return new Rig(false, "climbing", null);
        String key = model.getModelAssetId() + "@" + model.getScale();
        return RIGS.computeIfAbsent(key, k -> {
            var anims = model.getAnimationSetMap() == null ? Set.<String>of() : model.getAnimationSetMap().keySet();
            var box = model.getBoundingBox();
            double h = box == null ? 0 : box.height(), w = box == null ? 0 : box.width(), d = box == null ? 0 : box.depth();
            boolean hum = Humanoid.of(anims, h, w, d);
            Rig r = new Rig(hum, Humanoid.mantleFlag(anims), hum ? Humanoid.mantleAnimation(anims) : null);
            Telemetry.emit("model_info", "model", model.getModelAssetId(), "scale", model.getScale(), "height", h,
                    "width", w, "depth", d, "humanoid", hum, "mantleFlag", r.flag(), "mantleAnim", r.anim(), "anims", String.join("|", new java.util.TreeSet<>(anims)));
            return r;
        });
    }
    private volatile double lastSweep;
    static final double SWEEP_EVERY = 5;

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(NPCComponent.getComponentType(), MovementStatesComponent.getComponentType());
    }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.AFTER, MovementStatesSystem.class));
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        Ref<EntityStore> ref = chunk.getReferenceTo(index);
        double now0 = Telemetry.now();
        if (now0 - lastSweep > SWEEP_EVERY) { lastSweep = now0; sweep(); } // despawned NPCs never tick again
        try {
            TransformComponent tf = chunk.getComponent(index, TransformComponent.getComponentType());
            MovementStatesComponent msc = chunk.getComponent(index, MovementStatesComponent.getComponentType());
            MovementStates ms = msc == null ? null : msc.getMovementStates();
            boolean enabled = Features.enabled(Features.LADDER_ANIM) && tf != null && ms != null;
            if (enabled && !ms.flying && STEPPING_DOWN.test(ref)) {
                StepPose.apply(ms);
                if (stepPosed.add(ref)) Telemetry.emit("step_pose", "id", id(chunk, index, ref), "on", true, "y", tf.getPosition().y);
                return;
            }
            if (stepPosed.remove(ref)) Telemetry.emit("step_pose", "id", id(chunk, index, ref), "on", false, "y", tf == null ? null : tf.getPosition().y);
            boolean grip = enabled && !ms.flying && MANTLING.test(ref);
            Rig rig = grip ? rig(chunk.getComponent(index, com.hypixel.hytale.server.core.modules.entity.component.ModelComponent.getComponentType())) : null;
            boolean pulling = grip && rig.humanoid();
            if (pulling || mantlePosed.contains(ref)) {
                NPCComponent npc = chunk.getComponent(index, NPCComponent.getComponentType());
                var active = chunk.getComponent(index, ActiveAnimationComponent.getComponentType());
                boolean ready = npc != null && active != null && chunk.getComponent(index, NetworkId.getComponentType()) != null;
                Pull started = mantleAnimated.get(ref);
                if (started != null) {
                    String current = active == null ? null : active.getActiveAnimations()[started.index()];
                    if (!Humanoid.ownsPull(started.clip(),current)) {
                        mantleAnimated.remove(ref);
                        Telemetry.emit("mantle_interrupted","id",id(chunk,index,ref),"replacement",current);
                        started = null;
                    }
                }
                if (pulling) {
                    boolean first = mantlePosed.add(ref);
                    if (first && ready && rig.anim() != null) {
                        // Snapshot options for the entire grip, including its stop packet.
                        Pull next = new Pull(MANTLE_SLOT,rig.anim(),MANTLE_CLIMB_FLAG,MANTLE_REPLAY);
                        npc.playAnimation(ref,next.slot(),next.clip(),true,buffer);
                        if (Humanoid.ownsPull(next.clip(),active.getActiveAnimations()[next.index()])) {
                            mantleAnimated.put(ref,next);
                            started = next;
                            Telemetry.emit("mantle_anim","id",id(chunk,index,ref),"anim",next.clip(),
                                "slot",String.valueOf(next.slot()),"climbFlag",next.climb(),"replay",next.replay());
                        }
                    } else if (ready && started != null && started.replay()) {
                        // Without force the NPC cache suppresses repeated non-Action clips.
                        npc.playAnimation(ref,started.slot(),started.clip(),true,buffer);
                    }
                    ms.climbing = started == null || started.climb();
                    ms.jumping = false; ms.falling = false; ms.fallingFar = false; ms.idle = false;
                    if (first) Telemetry.emit("mantle_pose","id",id(chunk,index,ref),"on",true,
                        "flag",ms.climbing ? "climbing" : "none","anim",started == null ? null : started.clip(),"y",tf.getPosition().y);
                    last.put(ref,new Last(tf.getPosition().y,Telemetry.now()));
                    return;
                }
                if (started != null && mantleAnimated.remove(ref) != null && ready)
                    npc.playAnimation(ref,started.slot(),null,true,buffer);
                mantlePosed.remove(ref);
                Telemetry.emit("mantle_pose","id",id(chunk,index,ref),"on",false,"y",tf == null ? null : tf.getPosition().y);
            }
            if (!enabled) { last.remove(ref); posed.remove(ref); return; }
            if (ms.flying) { if (posed.remove(ref)) Telemetry.emit("climb_pose", "id", id(chunk, index, ref), "on", false, "y", tf.getPosition().y); return; }
            Vector3d p = tf.getPosition();
            double now = Telemetry.now();
            Last prev = last.put(ref, new Last(p.y, now));
            double vy = prev == null || now - prev.t() <= 0 ? 0 : (p.y - prev.y()) / (now - prev.t());
            int x = (int) Math.floor(p.x), y = (int) Math.floor(p.y + 0.05), z = (int) Math.floor(p.z);
            Blocks blocks = new Blocks(store.getExternalData().getWorld());
            boolean on = ClimbPose.climbing(blocks.at(x, y, z).climbable(), blocks.at(x, y + 1, z).climbable(),
                    ms.onGround, ms.inFluid, vy);
            if (on) {
                // Face the wall while climbing, whatever the mob was looking at.
                int ly = blocks.at(x, y, z).climbable() ? y : y + 1;
                int[] w = ClimbPose.wallDirection(blocks.at(x + 1, ly, z).support(), blocks.at(x - 1, ly, z).support(),
                        blocks.at(x, ly, z + 1).support(), blocks.at(x, ly, z - 1).support());
                if (w != null) {
                    float yaw = com.hypixel.hytale.math.vector.Rotation3f.lookAt(w[0], 0, w[1]).yaw();
                    tf.getRotation().setYaw(yaw);
                    var head = chunk.getComponent(index, com.hypixel.hytale.server.core.modules.entity.component.HeadRotation.getComponentType());
                    if (head != null) head.getRotation().setYaw(yaw);
                }
                ms.climbing = true;
                ms.jumping = false;
                ms.falling = false;
                ms.fallingFar = false;
                ms.idle = false;
                if (posed.add(ref)) Telemetry.emit("climb_pose", "id", id(chunk, index, ref), "on", true, "y", p.y);
            } else {
                if (posed.remove(ref)) Telemetry.emit("climb_pose", "id", id(chunk, index, ref), "on", false, "y", p.y);
                // Jumps and hops are velocity launches, so the controller shows a fall; show a jump while rising.
                if (Features.enabled(Features.JUMP_ANIM) && ClimbPose.jumping(ms.onGround, false, ms.inFluid, ms.flying, vy)) {
                    ms.jumping = true;
                    ms.falling = false;
                    ms.fallingFar = false;
                    ms.idle = false;
                }
            }
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "ClimbPoseSystem", "msg", e.toString());
        }
    }

    /** Drop entries for refs that no longer exist (despawned, killed, unloaded). Runs even while the feature is off. */
    void sweep() { ClimbPose.prune(last, posed, Ref::isValid); mantlePosed.removeIf(r -> !r.isValid()); mantleAnimated.keySet().removeIf(r -> !r.isValid()); stepPosed.removeIf(r -> !r.isValid()); }

    int tracked() { return last.size() + posed.size(); }

    private static String id(ArchetypeChunk<EntityStore> chunk, int i, Ref<EntityStore> ref) {
        var u = chunk.getComponent(i, com.hypixel.hytale.server.core.entity.UUIDComponent.getComponentType());
        return u == null ? "#" + ref.getIndex() : u.getUuid().toString().substring(0, 8);
    }
}
