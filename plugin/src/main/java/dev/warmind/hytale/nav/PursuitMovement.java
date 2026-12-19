package dev.warmind.hytale.nav;

import com.hypixel.hytale.component.*;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.splitvelocity.VelocityConfig;
import dev.warmind.hytale.feature.Features;
import com.hypixel.hytale.component.dependency.*;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.entity.entities.player.movement.MovementConfig;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.movement.controllers.MotionControllerWalk;
import com.hypixel.hytale.server.npc.role.support.*;
import com.hypixel.hytale.server.npc.systems.RoleSystems;
import dev.warmind.hytale.bridge.*;
import dev.warmind.hytale.telemetry.Telemetry;
import java.util.*;
import dev.warmind.hytale.group.SquadBoard;
import dev.warmind.hytale.group.SquadInputs;
import dev.warmind.hytale.telemetry.NpcRecorder;
import dev.warmind.hytale.nav.VerticalRoute.*;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.joml.Vector3d;

/** Walk-controller assist, for undead pursuit and humanoid ledge grabs. */
public final class PursuitMovement extends EntityTickingSystem<EntityStore> {
    // Match the controller's playerDefaultMovementResistance in flight. Keep the
    // config private to this jump so other impulses (e.g. knockback) are untouched.
    private static VelocityConfig launchImpulse(boolean walkingOff) {
        var config=new VelocityConfig();
        config.setAirResistance(.995f);
        config.setAirResistanceMax(.96f);
        config.setThreshold(10f);
        float retention=walkingOff?.995f:.82f;
        config.setGroundResistance(retention);
        config.setGroundResistanceMax(retention);
        return config;
    }

    private static final Set<Ref<EntityStore>> gripping=Collections.synchronizedSet(
        Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Set<Ref<EntityStore>> descendingSteps=Collections.synchronizedSet(
        Collections.newSetFromMap(new WeakHashMap<>()));
    public static boolean steppingDown(Ref<EntityStore> ref) { return descendingSteps.contains(ref); }
    public static boolean mantling(Ref<EntityStore> ref) { return gripping.contains(ref); }

    private static final class Track {
        LandingClaims.Owner token;
        Cell waitingFor;
        String waitingOn;
        boolean waitFor(LandingClaims table,Cell cell) {
            String holder=table.holder(token,cell,System.nanoTime());
            if(holder==null) return false;
            if(!cell.equals(waitingFor) || !holder.equals(waitingOn))
                Telemetry.emit("claim_wait","id",token.id(),"cell",cell.toString(),"holder",holder);
            waitingFor=cell;
            waitingOn=holder;
            return true;
        }
        Cell reserved;
        LandingClaims claims;
        boolean reserve(LandingClaims table,Cell cell) {
            if(!table.claim(token,cell,System.nanoTime())) return false;
            claims=table; reserved=cell;
            return true;
        }
        void finishClaim(boolean landed) {
            if(reserved!=null) claims.finish(token,reserved,System.nanoTime(),landed);
            reserved=null; claims=null;
        }
        Mantle.Plan mantle;
        Mantle.Phase phase;
        ChaseChoice choice;
        Terrace terrace;
        int face;
        double terraceTime,probeWait;
        boolean chain;
        double scanWait,avoidGap;
        double mantleCooldown,upperTime;
        final Mantle.Retry retry=new Mantle.Retry();
        final Mantle.AttackGate gate=new Mantle.AttackGate();
        double x,z,wait,age,launchX,launchZ,carry,ladderCooldown;
        boolean resumePending;
        double stationary,footingCooldown,spaceWait;
        long spaceId,spaceTick;
        double spaceY;
        boolean spacing;
        void landed() {
            carry=.30;
            resumePending=true;
        }
        VelocityConfig ladderImpulse() {
            if(impulse==null) impulse=launchImpulse(false);
            return impulse;
        }
        boolean sample,flight,boosted,dropFlight;
        VelocityConfig impulse;
        void releaseImpulse(boolean airborne) {
            if(impulse==null) return;
            impulse.setGroundResistance(airborne?0f:.82f);
            impulse.setGroundResistanceMax(airborne?0f:.82f);
            impulse=null;
        }
        LadderExit climb;
        JumpArc.Entry entry;
        int mountStage,preferred=1;
        double mountSince;
        boolean descending;
        PursuitRoutes routes;
        long member;
        double recovery,backupTime,backupCooldown;
        JumpArc.RunUp backup;
        Step lastStep,drop;
        boolean preferJump,leavingLip,walkingDown;
        double dropTime,launchY,peakY;
        void release() {
            releaseImpulse(false);
            if(routes!=null) routes.cancel(member);
            routes=null; lastStep=null; drop=null;
        }
        Ref<EntityStore> target;
    }
    private final Map<Object,PursuitRoutes> worlds=Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Ref<EntityStore>,Track> tracks=Collections.synchronizedMap(new WeakHashMap<>());
    private static String id(ArchetypeChunk<EntityStore> chunk,int i,Ref<EntityStore> ref) {
        var uuid=chunk.getComponent(i,UUIDComponent.getComponentType());
        return uuid==null?"#"+ref.getIndex():uuid.getUuid().toString().substring(0,8);
    }
    private static void finish(Track t,ArchetypeChunk<EntityStore> chunk,int i,Ref<EntityStore> ref,String reason) {
        if(t==null || t.climb==null) return;
        t.climb=null;
        t.entry=null; t.mountStage=0; t.mountSince=0;
        t.descending=false;
        boolean landed="landed".equals(reason);
        t.releaseImpulse(landed);
        // A successful exit only needs a remount cooldown. Keep the full retry
        // delay for aborted climbs so a blocked ladder cannot loop every tick.
        t.ladderCooldown=1;
        t.wait=landed?0:1;
        if(landed) t.landed();
        Telemetry.emit("ladder_end","id",id(chunk,i,ref),"landed","landed".equals(reason),
                       "reason",reason,"seconds",t.age);
    }
    private static boolean guardAttack(ArchetypeChunk<EntityStore> chunk,int i,Ref<EntityStore> ref,Track t,double dt) {
        var combat=chunk.getComponent(i,com.hypixel.hytale.server.npc.role.support.CombatSupport.getComponentType());
        if(!t.gate.allow(combat,combat!=null && combat.isExecutingAttack(),dt)) return false;
        double held=t.gate.takeHeld();
        if(held>0) Telemetry.emit("mantle_attack_hold","id",id(chunk,i,ref),"seconds",held);
        boolean starting=!combat.isExecutingAttack();
        combat.setExecutingAttack(null,combat.isDealingFriendlyDamage(),Mantle.AttackGate.PAUSE);
        if(starting) Telemetry.emit("mantle_attack_pause","id",id(chunk,i,ref),"seconds",Mantle.AttackGate.PAUSE);
        return true;
    }
    private static long elapsed(ChoiceBudget budget,long begin) {
        long nanos=System.nanoTime()-begin;
        budget.charge(nanos);
        return nanos;
    }
    private final Map<Object,LandingClaims> landings=Collections.synchronizedMap(new WeakHashMap<>());
    private final Map<Object,ChoiceBudget> choiceBudgets=Collections.synchronizedMap(new WeakHashMap<>());

    private static void launchJump(Track t,MotionControllerWalk mc,
            com.hypixel.hytale.server.npc.movement.Steering steering,Vector3d p,double dx,double dz,
            JumpArc.Launch jump,double speed,double g,String mob) {
        t.boosted=false;
        t.backup=null;
        t.backupCooldown=0;
        t.carry=0;t.launchY=t.peakY=p.y;t.launchX=p.x;t.launchZ=p.z;t.flight=true;t.age=0;t.wait=0;
        steering.clearTranslation();
        // Upward launches leave the same residual push as gap jumps.
        // Release only this launch on contact, even when the target is higher.
        t.impulse=launchImpulse(false);
        mc.setVelocity(new Vector3d(dx*jump.speed(),jump.lift(),dz*jump.speed()),t.impulse,false);
        Telemetry.emit("jump","id",mob,"gait",jump.gait(),"planned",jump.distance(),
                       "rise",jump.rise(),"gravity",g,"speed",jump.speed(),"lift",jump.lift(),"runUp",speed);
    }

    /** An ordinary downward stair keeps horizontal speed, never an upward launch.
     * Line up off-centre feet before leaving the lip. Reuse the swept walk-off test. */
    private static boolean stepDown(Ref<EntityStore> ref,Track t,MotionControllerWalk mc,
            com.hypixel.hytale.server.npc.movement.Steering steering,Vector3d p,Step step,Cell goal,
            JumpArc body,Terrain live,Set<Cell> busy,double width,double gravity,double run,double dt,String mob) {
        Cell a=step.from(),b=step.to();
        if(step.move()!=Move.WALK || a.y()-b.y()!=1 || !live.floor(a) || !live.floor(b)
            || !live.clear(a,b,Move.WALK) || busy.contains(b) || mc.isForcePushed()) return false;
        int dx=b.x()-a.x(),dz=b.z()-a.z();
        double along=(p.x-a.x()-.5)*dx+(p.z-a.z()-.5)*dz;
        double lateral=(p.z-a.z()-.5)*dx-(p.x-a.x()-.5)*dz;
        if(Math.abs(lateral)+width/2>=.49) {
            double cx=a.x()+.5-p.x,cz=a.z()+.5-p.z,len=Math.hypot(cx,cz);
            if(len<.01 || !body.open(p.x+cx*.5,p.y,p.z+cz*.5)) return false;
            steering.setTranslation(cx/len,0,cz/len);
            if(t.stationary>.18 && len<=.75) {
                double scale=Math.min(1.8/len,JumpArc.footingScale(len,dt));
                steering.clearTranslation();
                mc.setVelocity(new Vector3d(cx*scale,0,cz*scale),launchImpulse(false),false);
                t.boosted=true;
            }
            return true;
        }
        if(along<.12) {
            steering.setTranslation(dx,0,dz);
            return true;
        }
        var stride=body.runOff(p.x,p.y,p.z,step,gravity,run,goal,c->!busy.contains(c) && live.floor(c));
        if(stride==null) return false;
        steering.clearTranslation();
        t.launchY=t.peakY=p.y; t.launchX=p.x; t.launchZ=p.z;
        t.age=t.wait=t.carry=0; t.flight=t.walkingDown=t.leavingLip=true;
        descendingSteps.add(ref);
        t.impulse=launchImpulse(true);
        mc.setVelocity(new Vector3d(stride.vx(),0,stride.vz()),t.impulse,false);
        Telemetry.emit("step_down","id",mob,"speed",Math.hypot(stride.vx(),stride.vz()),"lift",0,"target",stride.target().toString());
        return true;
    }
    private void stop(ArchetypeChunk<EntityStore> chunk,int i,Ref<EntityStore> ref,String reason) {
        descendingSteps.remove(ref);
        gripping.remove(ref);
        Track old=tracks.remove(ref);
        if(old!=null && old.mantle!=null)
            Telemetry.emit("mantle_end","id",id(chunk,i,ref),"reason",reason,"seconds",old.age);
        if(old!=null) old.release();
        finish(old,chunk,i,ref,reason);
    }
    @Override public Query<EntityStore> getQuery(){return NPCComponent.getComponentType();}
    @Override public Set<Dependency<EntityStore>> getDependencies(){
        // Publish translation before Hytale consumes it this tick.
        return Set.of(new SystemDependency<>(Order.AFTER,RoleSystems.BehaviourTickSystem.class),
            new SystemDependency<>(Order.BEFORE,com.hypixel.hytale.server.npc.systems.SteeringSystem.class));
    }
    @Override public void tick(float dt,int i,ArchetypeChunk<EntityStore> chunk,
                               Store<EntityStore> store,CommandBuffer<EntityStore> buffer) {
        var ref=chunk.getReferenceTo(i);
        if (!Features.enabled(Features.PURSUIT)) { stop(chunk,i,ref,"disabled"); return; }
        try {
            var npc=chunk.getComponent(i,NPCComponent.getComponentType());
            String name=npc.getRoleName();
            boolean undead=name!=null && (name.startsWith("Skeleton_") || name.equals("Zombie") || name.startsWith("Zombie_"));
            var state=chunk.getComponent(i,StateSupport.getComponentType());
            var mark=chunk.getComponent(i,MarkedEntitySupport.getComponentType());
            var role=npc.getRole();
            var target=mark==null?null:mark.getMarkedEntityRef(MarkedEntitySupport.DEFAULT_TARGET_SLOT);
            Track prior=tracks.get(ref);
            if(target==null || !target.isValid()) { stop(chunk,i,ref,"target_lost"); return; }
            if(prior!=null && !target.equals(prior.target)) {
                stop(chunk,i,ref,"target_changed");
                prior=null;
            }
            String stateName=state==null?null:state.getStateName();
            boolean observeOnly=prior!=null && prior.flight && "Combat.Default".equals(stateName);
            if(!observeOnly && !LadderExit.permits(stateName,prior!=null && (prior.climb!=null || prior.mantle!=null))) {
                stop(chunk,i,ref,"state"); return;
            }
            if(role==null || !(role.getActiveMotionController() instanceof MotionControllerWalk mc)) {
                stop(chunk,i,ref,"controller"); return;
            }
            boolean humanoid=Mantle.eligibleRole(name) && dev.warmind.hytale.anim.ClimbPoseSystem.humanoid(ref,store);
            if(!humanoid && (!undead || (prior!=null && prior.mantle!=null))) {
                stop(chunk,i,ref,"role"); return;
            }
            boolean ranged=PursuitRoutes.ranged(name);
            if(mc.inWater() || !(dt>0 && dt<.25)) { stop(chunk,i,ref,mc.inWater()?"water":"dt"); return; }
            var transform=chunk.getComponent(i,TransformComponent.getComponentType());
            var other=store.getComponent(target,TransformComponent.getComponentType());
            if(transform==null || other==null) { stop(chunk,i,ref,"transform"); return; }
            var p=transform.getPosition();
            var q=other.getPosition();
            Track t=tracks.computeIfAbsent(ref,k->new Track());
            if(t.token==null) t.token=new LandingClaims.Owner(id(chunk,i,ref));
            t.target=target;
            double distance=Math.hypot(q.x-p.x,q.z-p.z);
            double dx=(q.x-p.x)/Math.max(distance,.001),dz=(q.z-p.z)/Math.max(distance,.001);
            double speed=t.sample?((p.x-t.x)*dx+(p.z-t.z)*dz)/dt:0;
            t.spaceWait-=dt;
            t.probeWait-=dt;
            t.scanWait-=dt; t.avoidGap-=dt;
            t.gate.tick();
            t.mantleCooldown-=dt;
            t.upperTime=Math.max(0,t.upperTime-dt);
            if(q.y-p.y<2.8 || distance>=10) t.upperTime=0;
            if(mc.onGround()) t.retry.tick(dt);
            if((t.terraceTime-=dt)<=0) t.terrace=null;
            t.footingCooldown-=dt;
            t.stationary=t.sample && Math.hypot(p.x-t.x,p.z-t.z)<.12*dt ? t.stationary+dt : 0;
            t.sample=true; t.x=p.x; t.z=p.z; t.wait-=dt; t.ladderCooldown-=dt; t.age+=dt;
            if(t.drop!=null && (!mc.onGround() || (t.dropTime-=dt)<=0)) t.drop=null;
            t.backupCooldown-=dt;
            if(t.carry>0) {
                t.carry-=dt;
                Telemetry.emit("landing_stride","id",id(chunk,i,ref),"dt",.30-t.carry,"speed",speed,
                    "distance",distance,"ground",mc.onGround(),"steer",mc.canSteer(ref,store));
            }
            if(t.flight) {
                // The controller refuses steering until its applied velocity decays.
                // Arm only after takeoff, so a grounded launch tick keeps its velocity.
                if(!mc.onGround()) t.releaseImpulse(true);
                // Running off may take several grounded ticks before the feet leave the lip.
                if(t.leavingLip) {
                    if(mc.onGround() && t.age<.85 && Math.abs(p.y-t.launchY)<.1) return;
                    t.leavingLip=false;
                    if(mc.onGround() && Math.abs(p.y-t.launchY)<.1) {
                        t.releaseImpulse(false);
                        descendingSteps.remove(ref);
                        t.walkingDown=t.flight=t.dropFlight=false;
                        Telemetry.emit("drop_abort","id",id(chunk,i,ref),"reason","still_grounded");
                        return;
                    }
                }
                t.peakY=Math.max(t.peakY,p.y);
                if(!mc.onGround() || t.age<.12) return;
                Telemetry.emit(t.walkingDown?"step_down_end":t.dropFlight?"drop_end":"jump_end","id",id(chunk,i,ref),"travel",Math.hypot(p.x-t.launchX,p.z-t.launchZ),"seconds",t.age,
                               "peak",t.peakY-t.launchY,"rise",p.y-t.launchY,"steer",mc.canSteer(ref,store),
                               "external",mc.getCombinedExternalVelocityLength());
                t.releaseImpulse(false);
                t.finishClaim(true);
                t.landed();
                descendingSteps.remove(ref);
                t.walkingDown=t.flight=t.dropFlight=false;
                if(observeOnly) { stop(chunk,i,ref,"state"); return; }
            }
            if(t.mantle!=null) {
                var plan=t.mantle;
                var input=SquadBoard.inputFor(ref,store).orElse(null);
                var live=new Blocks(store.getExternalData().getWorld());
                var motion=Mantle.advance(plan,t.phase,p.x,p.y,p.z,mc.onGround(),t.age);
                Set<Cell> bodies=input==null?Set.of():input.occupied();
                boolean occupied=bodies.contains(plan.top());
                boolean safe=plan.clear(live,bodies);
                if(!safe || motion.phase()==Mantle.Phase.ABORT || motion.phase()==Mantle.Phase.LANDED) {
                    boolean landed=safe && motion.phase()==Mantle.Phase.LANDED;
                    gripping.remove(ref);
                    t.releaseImpulse(landed);
                    t.finishClaim(landed);
                    t.mantle=null;
                    boolean retry=occupied && "Skeleton_Fighter".equals(name) &&
                        Features.enabled(Features.ROUTE_PLAN) && plan.clear(live,Set.of());
                    if(retry) {
                        t.retry.blocked(plan.top());
                        t.probeWait=0;
                        t.face=0;
                    } else t.retry.clear();
                    t.mantleCooldown=landed?.4:retry?.15:1.2;
                    if(landed) t.landed();
                    if(landed && q.y-p.y>=2.8 && distance<10 && "Skeleton_Fighter".equals(name)
                            && Features.enabled(Features.ROUTE_PLAN)) {
                        // Finish crossing the lip before stale steering can walk us
                        // back off it. Correct only inside the verified landing cell.
                        double ax=plan.top().x()+.5-p.x,az=plan.top().z()+.5-p.z;
                        double scale=JumpArc.footingScale(Math.hypot(ax,az),dt);
                        if(role.getBodySteering()!=null) role.getBodySteering().clearTranslation();
                        if(scale>0 && !mc.isForcePushed()) {
                            mc.setVelocity(new Vector3d(ax*scale,0,az*scale),launchImpulse(false),false);
                            t.boosted=true;
                        }
                        t.mantleCooldown=0;
                        t.choice=null;
                        t.upperTime=2.5;
                        t.probeWait=0;
                        t.face=0;
                        Telemetry.emit("mantle_continue","id",id(chunk,i,ref),"rise",q.y-p.y);
                    }
                    if(t.terrace!=null) {
                        if(landed && t.terrace.upper()!=null && plan.equals(t.terrace.lower())) t.mantleCooldown=0;
                        else t.terrace=null;
                    }
                    Telemetry.emit("mantle_end","id",id(chunk,i,ref),"reason",landed?"landed":safe?"miss":"blocked",
                        "seconds",t.age,"rise",p.y-plan.base(),"top",plan.top().toString(),
                        "occupied",occupied,"retry",retry);
                    return;
                }
                if(role.getBodySteering()!=null) role.getBodySteering().clearTranslation();
                guardAttack(chunk,i,ref,t,dt);
                if(motion.phase()==Mantle.Phase.JUMP) return;
                if(t.phase==Mantle.Phase.JUMP) {
                    gripping.add(ref);
                    Telemetry.emit("mantle_grab","id",id(chunk,i,ref),"reach",plan.top().y()-p.y,"seconds",t.age);
                }
                t.phase=motion.phase();
                float yaw=com.hypixel.hytale.math.vector.Rotation3f.lookAt(plan.dx(),0,plan.dz()).yaw();
                transform.getRotation().setYaw(yaw);
                mc.setVelocity(new Vector3d(motion.vx(),motion.vy(),motion.vz()),t.impulse,false);
                return;
            }
            if(!undead && q.y-p.y<2.8) { stop(chunk,i,ref,"level"); return; }
            // Do not inherit the old approach heading during impulse decay.
            // Live steering below can still select a verified climb or ladder.
            if(t.upperTime>0 && mc.onGround() && t.climb==null && role.getBodySteering()!=null)
                role.getBodySteering().clearTranslation();
            if(t.wait>0 || (t.climb==null && (!mc.onGround()
                || mc.getCombinedExternalVelocityLength()>(t.boosted?2.0:.1)))) return;
            boolean canSteer=t.climb!=null || mc.canSteer(ref,store);
            // Hytale can report grounded but deny steering when the centre is
            // over air. Only recover a stationary chaser with no other push.
            boolean checkFooting=undead && t.climb==null && !ranged && t.stationary>=.20 &&
                t.footingCooldown<=0 && Math.abs(q.y-p.y)>1 && !mc.isForcePushed() &&
                "Combat.Chase".equals(stateName);
            if(!canSteer) {
                if(!checkFooting) return;
                String reason=mc.canSteerFailReason(ref,store);
                if(!"NO_BLOCK_BELOW".equals(reason) && !"NO_SOLID_BLOCK_BELOW".equals(reason)) return;
            }
            var world=store.getExternalData().getWorld();
            var cfg=MovementConfig.getAssetMap().getAsset(world.getGameplayConfig().getPlayerConfig().getMovementConfigIndex());
            if(cfg==null) { stop(chunk,i,ref,"config"); return; }
            var box=mc.getCollisionBoundingBox();
            if(box==null) { stop(chunk,i,ref,"body"); return; }
            double width=Math.max(box.max.x-box.min.x,box.max.z-box.min.z),height=box.max.y-box.min.y;
            if(!(width>0 && width<=1 && height>0 && height<=3)) { stop(chunk,i,ref,"body"); return; }
            var blocks=new Blocks(world);
            var body=new JumpArc(blocks,width,height);
            int x=(int)Math.floor(p.x),y=(int)Math.floor(p.y+.01),z=(int)Math.floor(p.z);
            var steering=role.getBodySteering();
            if(checkFooting) {
                t.footingCooldown=.25;
                var input=SquadBoard.inputFor(ref,store).orElse(null);
                var terrain=new WorldTerrain(blocks,Actor.of(ref,store));
                Set<Cell> occupied=input==null?Set.of():input.occupied();
                var floor=body.footing(p.x,p.y,p.z,terrain,occupied);
                if(floor==null && canSteer && t.stationary>=.4 && t.drop==null && t.backup==null &&
                   q.y-p.y>=2.8 && distance<10 && humanoid && Features.enabled(Features.ROUTE_PLAN) &&
                   "Skeleton_Fighter".equals(name) && mc.getCombinedExternalVelocityLength()<.1)
                    floor=body.rimFooting(p.x,p.y,p.z,terrain,occupied);
                if(floor!=null) {
                    double vx=floor.x()+.5-p.x,vz=floor.z()+.5-p.z,len=Math.hypot(vx,vz);
                    // A short horizontal correction, never a teleport or a forced descent.
                    // Default ground retention is .82 per 1/60 s. Bound total travel.
                    double scale=JumpArc.footingScale(len,dt);
                    if(steering!=null) steering.clearTranslation();
                    t.release();
                    t.backup=null; t.stationary=0; t.footingCooldown=.6;
                    mc.addVelocity(new Vector3d(vx*scale,0,vz*scale),launchImpulse(false));
                    Telemetry.emit("footing_recovery","id",id(chunk,i,ref),"x",p.x,"z",p.z,
                        "support",floor.toString(),"steer",canSteer);
                    return;
                }
            }
            if(!canSteer) return;
            if(ranged && t.climb==null && (steering==null || !steering.hasTranslation()
                    || steering.getTranslation().lengthSquared()<.0025)) {
                t.release(); t.recovery=0; t.backup=null; return;
            }
            if(undead && t.climb==null && t.ladderCooldown<=0 && q.y>p.y+1) {
                for(int d=0;d<5;d++) {
                    int a=x+(d==0?1:d==1?-1:0),b=z+(d==2?1:d==3?-1:0);
                    if(Math.hypot(a+.5-p.x,b+.5-p.z)>1.25 || !LadderExit.rung(blocks.at(a,y,b))) continue;
                    var exit=LadderExit.find(blocks,body,a,y,b,q.x,q.z,32);
                    if(exit==null || Math.abs(exit.top()-q.y)>=q.y-p.y) continue;
                    t.climb=exit; t.age=t.carry=0;
                    Telemetry.emit("ladder_start","id",id(chunk,i,ref),"top",exit.top());
                    break;
                }
            }
            if(t.climb!=null) {
                var l=t.climb;
                double cx=l.x()+.5,cz=l.z()+.5;
                if(t.descending) {
                    boolean landed=mc.onGround() && x==l.x() && z==l.z() && Math.abs(p.y-l.bottom())<.12;
                    double vx=cx-p.x,vz=cz-p.z,r=Math.hypot(vx,vz);
                    var live=new WorldTerrain(blocks,Actor.of(ref,store));
                    String end=landed?"landed":t.age>3+l.top()-l.bottom()?"timeout"
                        : r>1.6 || p.y<l.bottom()-.15?"contact"
                        : !live.ladderFoot(new Cell(l.x(),l.bottom(),l.z()))?"exit"
                        : !body.open(cx,p.y,cz)?"body":null;
                    for(int h=l.bottom()+1;end==null && h<=Math.min(y,l.top()-1);h++)
                        if(!live.ladder(new Cell(l.x(),h,l.z()))) end="rung";
                    if(end!=null) { finish(t,chunk,i,ref,end); return; }
                    if(steering!=null) steering.clearTranslation();
                    double down=Math.min(3,PlayerTravel.of(world).ladderSpeed(cfg.getBaseSpeed()));
                    mc.setVelocity(new Vector3d(4*vx,r<.32?-down:0,4*vz),t.ladderImpulse(),false);
                    return;
                }
                boolean exit=p.y>=l.top()-.01;
                boolean landed=exit && mc.onGround() && x==l.x()+l.dx() && z==l.z()+l.dz();
                String end=landed ? "landed"
                    : t.age>2+l.top()-l.bottom() ? "timeout"
                    : Math.hypot(p.x-cx,p.z-cz)>1.6 || p.y<l.bottom()-.1 ? "contact"
                    : !LadderExit.rung(blocks.at(l.x(),Math.min(y,l.top()-1),l.z())) ? "rung"
                    : !body.open(cx,Math.max(p.y,l.bottom())+.1,cz) ? "body"
                    : !body.supported(cx+l.dx(),l.top(),cz+l.dz()) ||
                      !body.open(cx+l.dx(),l.top(),cz+l.dz()) ? "exit" : null;
                if(end!=null) { finish(t,chunk,i,ref,end); return; }
                double vx=cx-p.x,vz=cz-p.z;
                boolean contact=Math.hypot(vx,vz)<.32;
                if(!contact && !exit && Math.abs(p.y-l.bottom())<.08) {
                    if(t.mountStage==0 && t.age>.42 && Math.hypot(vx,vz)>.55) {
                        t.entry=body.sideEntry(p.x,l.bottom(),p.z,cx,cz,t.preferred);
                        t.mountStage=t.entry==null?3:1; t.mountSince=t.age;
                        t.preferred=-t.preferred;
                        Telemetry.emit("ladder_side","id",id(chunk,i,ref),"available",t.entry!=null);
                    }
                    if(t.entry!=null && t.mountStage<3) {
                        var entry=t.entry;
                        double ax=t.mountStage==1?entry.cornerX():entry.sideX();
                        double az=t.mountStage==1?entry.cornerZ():entry.sideZ();
                        if(t.age-t.mountSince>1.6 || !body.walkLine(p.x,l.bottom(),p.z,ax,az)) {
                            finish(t,chunk,i,ref,"side_blocked"); return;
                        }
                        if(Math.hypot(ax-p.x,az-p.z)<.12) {
                            t.mountStage++; t.mountSince=t.age;
                        }
                        if(steering!=null) steering.clearTranslation();
                        mc.setVelocity(new Vector3d((ax-p.x)*5,0,(az-p.z)*5),t.ladderImpulse(),false);
                        return;
                    }
                }
                if(!contact && !exit && !mc.onGround() && t.age-t.mountSince>.6 && (x!=l.x() || z!=l.z())) {
                    finish(t,chunk,i,ref,"contact"); return;
                }
                if(steering!=null) steering.clearTranslation();
                if(exit && Math.hypot(p.x-(cx+l.dx()),p.z-(cz+l.dz()))<.25) return;
                double up=PlayerTravel.of(world).ladderSpeed(Math.min(cfg.getBaseSpeed(),cfg.getClimbSpeed()*100));
                if(!(up>0 && up<15)) { finish(t,chunk,i,ref,"speed"); return; }
                mc.setVelocity(new Vector3d((vx+(exit?l.dx():0))*4,exit?0:contact?up:0,
                                            (vz+(exit?l.dz():0))*4),t.ladderImpulse(),false);
                return;
            }
            if(mc.getCombinedExternalVelocityLength()<.1) t.boosted=false;
            if(steering==null) return;
            var dir=steering.getTranslation();
            double len=Math.hypot(dir.x,dir.z);
            boolean forward=distance>=1 && speed>=0 && !(len>.05 && (dir.x*dx+dir.z*dz)<len*.85);
            double base=cfg.getBaseSpeed(),run=base*cfg.getForwardRunSpeedMultiplier();
            // MotionControllerWalk.computeNewFallSpeed uses PhysicsMath, not
            // the controller's nominal gravity. At rest drag contributes zero.
            double g=Math.abs(com.hypixel.hytale.server.core.modules.physics.util.PhysicsMath.getAcceleration(0,-1));
            double modelG=cfg.getVariableJumpFallForce();
            if(!(g>0 && modelG>0)) return;
            double lift=JumpArc.launchLift(cfg.getJumpForce(),modelG,g);
            var profile=new JumpArc.Profile(base*cfg.getForwardWalkSpeedMultiplier(),run,
                base*cfg.getForwardSprintSpeedMultiplier(),PlayerTravel.of(world).lift(g,lift),g);
            double nominalTime=2*cfg.getJumpForce()/modelG;
            var travel=PlayerTravel.of(world);
            boolean planning=Features.enabled(Features.ROUTE_PLAN) && "Skeleton_Fighter".equals(name)
                && humanoid && !ranged && !mc.isForcePushed() && t.drop==null && t.backup==null;
            if(!planning) { t.choice=null; t.chain=false; }
            if(t.chain && (q.y-p.y<2.8 || distance>=10)) t.chain=false;
            if(!planning || (t.terrace!=null && (Math.hypot(q.x-t.terrace.target().x()-.5,q.z-t.terrace.target().z()-.5)>1.5 ||
               Math.abs(q.y-t.terrace.target().y())>.5))) t.terrace=null;
            t.spacing=planning && "Combat.Chase".equals(stateName);
            if(t.spacing) {
                t.spaceTick=world.getTick();
                t.spaceY=p.y;
                t.spaceId=SquadInputs.stableId(ref,store);
                if(t.stationary>=.25 && t.spaceWait<=0 && distance>2.25 && t.terrace==null &&
                   (t.choice==null || t.choice.route==ChaseChoice.Route.WAIT) &&
                   mc.getCombinedExternalVelocityLength()<.1 && Math.abs(p.y-y)<.06) {
                    t.spaceWait=.25;
                    var combat=chunk.getComponent(i,com.hypixel.hytale.server.npc.role.support.CombatSupport.getComponentType());
                    if(combat!=null && !combat.isExecutingAttack()) {
                        var peers=new ArrayList<ChaseSpacing.Peer>();
                        synchronized(tracks) {
                            for(var peer:tracks.values()) {
                                if(peer==t || !peer.spacing || !target.equals(peer.target) ||
                                   Math.abs(t.spaceTick-peer.spaceTick)>1 || Math.abs(peer.spaceY-p.y)>.35 ||
                                   Math.hypot(peer.x-p.x,peer.z-p.z)>1.55) continue;
                                peers.add(new ChaseSpacing.Peer(peer.spaceId,peer.x,peer.z));
                            }
                        }
                        if(!peers.isEmpty()) {
                            var group=SquadBoard.inputFor(ref,store).orElse(null);
                            var busy=landings.computeIfAbsent(world,key->new LandingClaims()).busy(t.token,
                                group==null?Set.of():group.occupied(),System.nanoTime());
                            var shift=ChaseSpacing.choose(new ChaseSpacing.Peer(t.spaceId,p.x,p.z),p.y,dx,dz,peers,
                                body,new WorldTerrain(blocks,Actor.of(ref,store)),busy);
                            if(shift!=null) {
                                double scale=JumpArc.footingScale(Math.hypot(shift.x(),shift.z()),dt);
                                steering.clearTranslation();
                                mc.setVelocity(new Vector3d(shift.x()*scale,0,shift.z()*scale),launchImpulse(false),false);
                                t.boosted=true;
                                t.spaceWait=.6;
                                t.choice=null; t.scanWait=.15;
                                Telemetry.emit("chase_space","id",t.token.id(),"dx",shift.x(),"dz",shift.z());
                                return;
                            }
                        }
                    }
                }
            }
            boolean waitingAtGap=false;
            if(planning && t.upperTime<=0 && t.terrace==null && (t.choice!=null || (t.scanWait<=0 && q.y-p.y>=2.8 && q.y-p.y<=4.2 && distance>=4 && distance<=15))) {
                Cell here=new Cell(x,y,z), goal=new Cell((int)Math.floor(q.x),(int)Math.floor(q.y+.01),(int)Math.floor(q.z));
                if(t.choice!=null && t.choice.needsReplan(goal)) {
                    Telemetry.emit("route_invalidated","id",id(chunk,i,ref),"tick",world.getTick(),
                        "reason",goal.equals(t.choice.target)?"expired":"target_moved",
                        "from",t.choice.target.toString(),"to",goal.toString());
                    t.choice=null;
                }
                var live=new WorldTerrain(blocks,Actor.of(ref,store));
                var input=SquadBoard.inputFor(ref,store).orElse(null);
                var reservations=landings.computeIfAbsent(world,key->new LandingClaims());
                Set<Cell> busy=reservations.busy(t.token,input==null?Set.of():input.occupied(),System.nanoTime());
                if(t.choice==null || t.choice.route==ChaseChoice.Route.SEARCH) {
                    var budget=choiceBudgets.computeIfAbsent(world,key->new ChoiceBudget());
                    if(budget.claim(world.getTick(),t.choice==null)) {
                        long begin=System.nanoTime();
                        int nodes=0;
                        boolean initial=t.choice==null;
                        if(initial) {
                            t.choice=ChaseChoice.begin(blocks,live,here,goal,width,height,profile,travel,
                                nominalTime,lift,busy,t.avoidGap>0);
                            t.scanWait=.25;
                        }
                        if(t.choice!=null) {
                            int before=t.choice.polls();
                            // Give graph construction and the ballistic probe separate slices.
                            long limit=ChoiceBudget.SLICE;
                            for(int count=0;!initial && count<16 && System.nanoTime()-begin<limit;count++)
                                if(t.choice.advance(1,run)!=ChaseChoice.Route.SEARCH) break;
                            nodes=t.choice.polls()-before;
                        }
                        long cost=elapsed(budget,begin);
                        Telemetry.emit("route_cost","id",id(chunk,i,ref),"us",cost/1000.0,
                            "nodes",nodes,"tick",world.getTick(),"phase",!initial?"search":t.choice==null?"skip":"setup");
                    } else if(t.choice==null) {
                        t.scanWait=.10;
                    }
                }
                var c=t.choice;
                if(c!=null) {
                    c.age+=dt;
                    if(c.route==ChaseChoice.Route.SEARCH) {
                        steering.clearTranslation();
                        return;
                    }
                    if(!c.announced) {
                        c.announced=true;
                        Telemetry.emit("route_choice","id",id(chunk,i,ref),"chosen",c.route.name(),
                            "rejected",c.rejected,"seconds",c.seconds,"tick",world.getTick());
                    }
                    if(c.route==ChaseChoice.Route.WAIT) {
                        // WAIT rules out the gap and walking detour only. Let a
                        // verified mantle take over before holding at the edge.
                        waitingAtGap=true;
                        if(c.age>.85) { t.choice=null; t.scanWait=0; }
                    } else if(c.route==ChaseChoice.Route.RAMP) {
                        // Walk the selected path a step at a time. Keep aiming at the centre
                        // until a corner is reached so we cannot cut across a hole.
                        while(c.step<c.steps().size()) {
                            Cell end=c.steps().get(c.step).to();
                            if(!here.equals(end) || Math.hypot(end.x()+.5-p.x,end.z()+.5-p.z)>.30) break;
                            c.step++;
                        }
                        if(c.step<c.steps().size()) {
                            Step next=c.steps().get(c.step);
                            Cell end=next.to();
                            if(here.equals(next.from()) && end.y()==y-1 &&
                               stepDown(ref,t,mc,steering,p,next,goal,body,live,busy,width,g,run,dt,id(chunk,i,ref))) return;
                            if((here.equals(next.from()) || here.equals(end)) && live.floor(end)
                                && live.clear(next.from(),end,Move.WALK) && !busy.contains(end)) {
                                double sx=end.x()+.5-p.x,sz=end.z()+.5-p.z,length=Math.hypot(sx,sz);
                                double scale=ChaseChoice.rampScale(body,p.x,p.y,p.z,end,t.stationary,run,dt);
                                if(scale>0 && mc.getCombinedExternalVelocityLength()<.1) {
                                    steering.clearTranslation();
                                    mc.setVelocity(new Vector3d(sx*scale,0,sz*scale),launchImpulse(false),false);
                                    t.boosted=true;
                                    Telemetry.emit("ramp_resume","id",id(chunk,i,ref),"to",end.toString());
                                    return;
                                }
                                if(length>.01 && t.stationary<1.5) {
                                    steering.setTranslation(sx/length,0,sz/length);
                                    steering.setMaxDistance(length);
                                    return;
                                }
                            }
                            steering.clearTranslation();
                            t.choice=null;
                            t.scanWait=.35;
                            Telemetry.emit("route_reject","id",id(chunk,i,ref),"reason",
                                busy.contains(end)?"ramp_occupied":t.stationary>=1.5?"ramp_stalled":"ramp_changed");
                            return;
                        }
                        t.choice=null;
                    } else {
                        double rx=c.edge.x()+.5-p.x,rz=c.edge.z()+.5-p.z;
                        double ahead=rx*c.dx+rz*c.dz,side=rx*c.dz-rz*c.dx;
                        if(ahead>.22 && Math.abs(side)<.65 && t.stationary<1.5 &&
                           body.walkLine(p.x,p.y,p.z,c.edge.x()+.5,c.edge.z()+.5)) {
                            double length=Math.hypot(rx,rz);
                            steering.setTranslation(rx/length,0,rz/length);
                            steering.setMaxDistance(length);
                            return;
                        }
                        var shortcut=here.equals(c.edge) && Math.abs(side)<=.3 ?
                            ChaseChoice.probe(blocks,p.x,p.y,p.z,c.dx,c.dz,goal,width,height,profile,travel,
                                nominalTime,lift,speed,busy) : null;
                        t.choice=null;
                        if(shortcut==null || !t.reserve(reservations,new Cell(
                            (int)Math.floor(p.x+c.dx*shortcut.launch().distance()),y,
                            (int)Math.floor(p.z+c.dz*shortcut.launch().distance())))) {
                            // Do not let a stale plan fall through into a vanilla jump.
                            t.avoidGap=2; t.scanWait=0;
                            steering.clearTranslation();
                            Telemetry.emit("route_reject","id",id(chunk,i,ref),"reason","takeoff_changed");
                            return;
                        }
                        t.release();
                        launchJump(t,mc,steering,p,c.dx,c.dz,shortcut.launch(),speed,g,id(chunk,i,ref));
                        t.chain=true;
                        return;
                    }
                }
            }
            if(humanoid && t.mantleCooldown<=0 && t.drop==null && t.backup==null &&
               q.y-p.y>=2.8 && distance<10 && !mc.isForcePushed()) {
                var input=SquadBoard.inputFor(ref,store).orElse(null);
                var bounds=store.getComponent(target,com.hypixel.hytale.server.core.modules.entity.component.BoundingBox.getComponentType());
                var footprint=bounds==null?null:bounds.getBoundingBox();
                double halfX=footprint==null?0:footprint.width()*.5;
                double halfZ=footprint==null?0:footprint.depth()*.5;
                var reservations=landings.computeIfAbsent(world,key->new LandingClaims());
                Set<Cell> bodies=input==null?Set.of():input.occupied();
                Set<Cell> held=reservations.busy(t.token,bodies,System.nanoTime());
                Set<Cell> taken=planning?t.retry.avoid(held):held;
                var plan=Mantle.find(blocks,body,width,height,p.x,p.y,p.z,q.x,q.y,q.z,lift,g,
                    taken,halfX,halfZ);
                // Mantle.find tries both adjacent lanes first. Only wait if a real
                // reservation prevents the approach. Never launch the diagnostic plan.
                if(plan==null && t.terrace==null && held!=bodies && planning) {
                    var preferred=Mantle.find(blocks,body,width,height,p.x,p.y,p.z,q.x,q.y,q.z,lift,g,
                        Set.of(),halfX,halfZ);
                    if(preferred!=null && t.waitFor(reservations,preferred.top())) {
                        steering.clearTranslation();
                        return;
                    }
                }
                t.waitingFor=null;
                t.waitingOn=null;
                var pursued=planning && plan==null && t.terrace==null && t.probeWait<=0 && q.y-p.y>=2.9 && q.y-p.y<=8.1
                    ? store.getComponent(target,PlayerRef.getComponentType()) : null;
                if(pursued!=null && (t.upperTime>0 || t.retry.active() || NpcRecorder.BLOCKED.blockedOn(ref,"player:"+pursued.getUsername()))) {
                    var budget=choiceBudgets.computeIfAbsent(world,key->new ChoiceBudget());
                    if(budget.claim(world.getTick(),false)) {
                        long started=System.nanoTime();
                        Cell finish=new Cell((int)Math.floor(q.x),(int)Math.floor(q.y+.01),(int)Math.floor(q.z));
                        int paired=finish.y()-y>=6?4:0;
                        int lane=t.face++ % (paired+Terrace.LANES);
                        if(lane<paired)
                            t.terrace=Terrace.probe(blocks,body,width,height,p.x,p.y,p.z,finish,lift,g,taken,lane);
                        else
                            t.terrace=Terrace.side(blocks,body,new WorldTerrain(blocks,Actor.of(ref,store)),
                                width,height,p.x,p.y,p.z,finish,lift,g,taken,lane-paired);
                        if(lane==paired+Terrace.LANES-1 && t.terrace==null) {
                            t.probeWait=1;
                            Telemetry.emit("terrace_reject","id",id(chunk,i,ref),"reason","no_clear_approach_or_exit",
                                "rise",finish.y()-y,"target",finish.toString(),"lanes",paired+Terrace.LANES);
                        }
                        long cost=elapsed(budget,started);
                        Telemetry.emit("route_cost","id",id(chunk,i,ref),"us",cost/1000.0,"nodes",1,
                            "tick",world.getTick(),"phase","terrace");
                        if(t.terrace!=null) {
                            t.terraceTime=6;
                            Telemetry.emit("route_choice","id",id(chunk,i,ref),"chosen","TERRACE","rejected","MANTLE:no_direct_path",
                                "lower",t.terrace.lower().top().toString(),"upper",t.terrace.upper()==null?"walk":t.terrace.upper().top().toString());
                        }
                    }
                }
                if(t.terrace!=null) {
                    var stage=y==t.terrace.lower().base()?t.terrace.lower():t.terrace.upper();
                    if(Terrace.valid(stage,blocks,body,taken,p.x,p.y,p.z)) plan=stage;
                    else {
                        Telemetry.emit("terrace_reject","id",id(chunk,i,ref),"reason","approach_changed",
                            "target",t.terrace.target().toString());
                        t.terrace=null;
                        t.probeWait=1;
                    }
                }
                if(plan!=null) {
                    if(t.chain && t.resumePending && t.carry>0) {
                        t.resumePending=false;
                        Telemetry.emit("landing_resume","id",id(chunk,i,ref),"distance",distance,"dt",.30-t.carry);
                    }
                    double vx=plan.lipX()-p.x,vz=plan.lipZ()-p.z,d=Math.hypot(vx,vz);
                    // Reserve the grip before two fighters converge on the same lip.
                    if(planning && d<=1.9 && !reservations.approach(t.token,plan.top(),System.nanoTime())) {
                        steering.clearTranslation();
                        t.waitFor(reservations,plan.top());
                        return;
                    }
                    if(waitingAtGap) {
                        t.choice=null;
                        t.scanWait=.65;
                        Telemetry.emit("route_transition","id",id(chunk,i,ref),"from","WAIT","to","MANTLE");
                    }
                    // Finish an existing swing on the ground. Aligning may continue.
                    if(d<=.65 && !guardAttack(chunk,i,ref,t,dt) && d<=.13) {
                        steering.clearTranslation();
                        return;
                    }
                    if(d>.13) {
                        double scale=Mantle.alignScale(d,dt);
                        // A paused native chase ignores steering toward an indirect face.
                        // The complete straight approach was checked again this tick.
                        boolean stalled=planning && d>.65 && d<=1.9 && (waitingAtGap || t.stationary>=.4) &&
                            mc.getCombinedExternalVelocityLength()<.1 &&
                            Terrace.valid(plan,blocks,body,taken,p.x,p.y,p.z);
                        boolean upper=planning && t.upperTime>0 && d>.65 &&
                            Terrace.valid(plan,blocks,body,taken,p.x,p.y,p.z);
                        if((t.terrace!=null || stalled || upper) && d>.65)
                            scale=Math.min(run/d,JumpArc.footingScale(d,dt));
                        if(scale>0) {
                            // Face-on correction independent of vanilla target-facing steering.
                            steering.clearTranslation();
                            mc.setVelocity(new Vector3d(vx*scale,0,vz*scale),launchImpulse(false),false);
                            if(!t.boosted) Telemetry.emit("mantle_align","id",id(chunk,i,ref),
                                "distance",d,"target",plan.top().toString());
                            t.boosted=true;
                        } else {
                            steering.setTranslation(vx/d,0,vz/d);
                            steering.setMaxDistance(d);
                        }
                        return;
                    }
                    if(t.chain) {
                        Telemetry.emit("route_transition","id",id(chunk,i,ref),"from","JUMP","to","MANTLE");
                        t.chain=false;
                    }
                    if(!t.reserve(reservations,plan.top())) {
                        steering.clearTranslation();
                        t.waitFor(reservations,plan.top());
                        return;
                    }
                    t.upperTime=0;
                    t.release(); t.mantle=plan; t.phase=Mantle.Phase.JUMP;
                    t.age=t.carry=0;
                    t.impulse=launchImpulse(false);
                    steering.clearTranslation();
                    mc.setVelocity(new Vector3d(vx*3,lift,vz*3),t.impulse,false);
                    Telemetry.emit("mantle_start","id",id(chunk,i,ref),"rise",plan.rise(),"role",name,
                        "target",plan.top().toString(),"lift",lift);
                    return;
                }
                t.chain=false;
                t.mantleCooldown=pursued!=null && t.probeWait<=0 ? 0 : .10;
            }
            if(waitingAtGap || (planning && t.upperTime>0)) {
                steering.clearTranslation();
                return;
            }
            if(!undead) return;
            // A clear stair directly along the chase takes priority over gap detection.
            if(!ranged && t.drop==null && t.backup==null && q.y-p.y<-.75 && distance>.8 &&
               Math.max(Math.abs(dx),Math.abs(dz))>.91 && Math.abs(p.y-y)<.06) {
                Cell from=new Cell(x,y,z),to=new Cell(x+(int)Math.round(dx),y-1,z+(int)Math.round(dz));
                if(blocks.at(to.x(),y-2,to.z()).support() && !blocks.at(to.x(),y-1,to.z()).support()) {
                    var group=SquadBoard.inputFor(ref,store).orElse(null);
                    if(stepDown(ref,t,mc,steering,p,new Step(from,to,Move.WALK,0),
                        new Cell((int)Math.floor(q.x),(int)Math.floor(q.y),(int)Math.floor(q.z)),
                        body,new WorldTerrain(blocks,Actor.of(ref,store)),group==null?Set.of():group.occupied(),
                        width,g,run,dt,id(chunk,i,ref))) return;
                }
            }
            boolean crossing=t.drop==null && speed>=0 &&
                ((Math.abs(q.y-p.y)<.6 && body.gapAhead(profile,p.x,p.y,p.z,dx,dz,distance,travel,nominalTime))
                || body.ledgeAhead(profile,p.x,p.y,p.z,dx,dz,distance,travel,nominalTime,q.y-p.y,lift));
            var jump=(!forward && !crossing) || t.drop!=null ? null :
                body.choose(profile,p.x,p.y,p.z,dx,dz,speed,distance,travel,nominalTime,q.y-p.y,lift);
            if(crossing && jump==null && t.backup==null) {
                // Do not steer beyond the last supported stride without a valid launch.
                double stride=Math.max(.25,Math.max(0,speed)*dt+.1);
                if(body.supported(p.x+dx*stride,p.y,p.z+dz*stride) &&
                   body.open(p.x+dx*stride,p.y,p.z+dz*stride)) {
                    steering.setTranslation(dx,0,dz);
                    return;
                }
            }
            if(jump==null && t.drop==null && t.backup==null &&
               body.resumeChase(p.x,p.y,p.z,dx,dz,distance,q.y-p.y,t.carry,ranged)) {
                // Keep steering through the first few ticks of native replanning.
                if(t.resumePending) {
                    t.resumePending=false;
                    Telemetry.emit("landing_resume","id",id(chunk,i,ref),"distance",distance,"dt",.30-t.carry);
                }
                steering.setTranslation(dx,0,dz);
                return;
            }
            if(jump==null) {
                var player=store.getComponent(target,PlayerRef.getComponentType());
                if(ranged) { t.recovery=0; t.backup=null; }
                else if(player!=null && NpcRecorder.BLOCKED.blockedOn(ref,"player:"+player.getUsername()))
                    t.recovery=6; // the blocked signal clears as soon as the first step succeeds
                else t.recovery=Math.max(0,t.recovery-dt);
                boolean blocked=t.recovery>0;
                if(!ranged && player!=null && (blocked || (q.y-p.y>=1.95 && q.y-p.y<=2.25))
                   && t.backup==null && t.backupCooldown<=0 && t.drop==null && Math.abs(speed)<.35) {
                    t.backup=body.backUp(profile,p.x,p.y,p.z,dx,dz,distance,travel,nominalTime,q.y-p.y,lift);
                    t.backupCooldown=t.backup==null ? .25 : 3;
                    t.backupTime=1.5;
                    if(t.backup!=null) Telemetry.emit("ledge_runup","id",id(chunk,i,ref),"distance",distance);
                }
                if(t.backup!=null) {
                    var b=t.backup;
                    double bx=b.x()-p.x,bz=b.z()-p.z,remaining=Math.hypot(bx,bz);
                    if((t.backupTime-=dt)>0 && b.aligned(dx,dz,q.y-p.y) && remaining<=3 &&
                       body.walkLine(p.x,p.y,p.z,b.x(),b.z())) {
                        if(remaining>.18) {
                            steering.setTranslation(bx/remaining,0,bz/remaining);
                            return;
                        }
                        if(speed>=0) t.backup=null;
                        steering.setTranslation(dx,0,dz);
                        return;
                    }
                    // A moving target invalidates the old heading. Replan promptly
                    // without dropping the cooldown for a genuinely failed retreat.
                    if(!b.aligned(dx,dz,q.y-p.y)) t.backupCooldown=Math.min(t.backupCooldown,.15);
                    t.backup=null;
                }
                var input=SquadBoard.inputFor(ref,store).orElse(null);
                Cell goal=input==null ? null : input.goal();
                // Keep walkable ascents available even with no squad slot above the local jump window.
                if(blocked || goal!=null || (planning && q.y-p.y>4.2 && t.stationary>.35)) {
                    var actor=Actor.of(ref,store);
                    // Budget the same gravity used by the airborne controller.
                    if(actor.gravity()>0 && actor.gravity()<g)
                        actor=new Actor(actor.controller(),actor.width(),actor.height(),actor.maxClimb(),actor.maxDrop(),
                            g,actor.health(),actor.maxHealth(),actor.minRollSpeed(),actor.grounded());
                    var live=new WorldTerrain(blocks,actor);
                    Set<Cell> occupied=input==null?Set.of():input.occupied();
                    boolean fallback=goal==null;
                    goal=PursuitRoutes.goal(goal,new Cell((int)Math.floor(q.x),
                        (int)Math.floor(q.y+.01),(int)Math.floor(q.z)),live,occupied);
                    if(t.routes==null) {
                        t.routes=worlds.computeIfAbsent(world,k->new PursuitRoutes());
                        t.member=SquadInputs.stableId(ref,store);
                    }
                    Cell support=PursuitRoutes.supportCell(new Cell(x,y,z),t.drop!=null?t.drop:t.lastStep,p.x,p.y,p.z,width/2);
                    var order=t.routes.decide(world.getTick(),t.member,support,goal,blocked,
                        actor.health(),actor.maxHealth(),live,occupied,fallback?24:input.allowance());
                    if(order.state()==SquadMovement.State.WAIT) { steering.clearTranslation(); return; }
                    if(order.state()==SquadMovement.State.ARRIVED) t.recovery=0;
                    Step step=order.step();
                    if(step!=null) {
                        boolean changed=!step.equals(t.lastStep);
                        if(changed) {
                            t.lastStep=step;
                            Telemetry.emit("route_step","id",id(chunk,i,ref),"move",step.move().name(),
                                "to",step.to().toString(),"blocked",blocked,"damage",step.damage());
                        }
                        var to=step.to();
                        double vx=to.x()+.5-p.x,vz=to.z()+.5-p.z;
                        double length=Math.hypot(vx,vz);
                        if(step.move()==Move.LADDER && goal.y()<y && to.y()<=y) {
                            Cell bottom=PursuitRoutes.descent(step.from(),to,live,occupied);
                            if(bottom==null || !body.open(to.x()+.5,p.y,to.z()+.5)) {
                                if(changed) Telemetry.emit("descent_rejected","id",id(chunk,i,ref),
                                    "reason",bottom==null?"shaft_or_landing":"entry");
                                return;
                            }
                            if(t.ladderCooldown>0) return;
                            t.carry=0;
                            t.climb=new LadderExit(to.x(),bottom.y(),to.z(),y,0,0);
                            t.descending=true; t.age=0;
                            Telemetry.emit("ladder_start","id",id(chunk,i,ref),"top",y,"down",true);
                            return;
                        }
                        if(step.move()==Move.WALK && to.y()==y-1 &&
                           stepDown(ref,t,mc,steering,p,step,goal,body,live,occupied,width,g,run,dt,id(chunk,i,ref))) return;
                        if(step.move()==Move.DROP) {
                            // Keep approaching the lip. Never push to a staging point and
                            // wait for that external velocity to decay before the real launch.
                            if(length<.01) return;
                            boolean alongZ=to.x()==support.x();
                            double lateral=alongZ ? support.x()+.5-p.x : support.z()+.5-p.z;
                            double along=(p.x-support.x()-.5)*(to.x()-support.x())+
                                         (p.z-support.z()-.5)*(to.z()-support.z());
                            if(Math.abs(lateral)>Math.min(.12,Math.max(.01,.49-width/2-.001))) {
                                double ahead=Math.max(0,.36-along);
                                double scale=1/Math.hypot(ahead,lateral);
                                steering.setTranslation((alongZ?lateral:Math.copySign(ahead,vx))*scale,0,
                                    (alongZ?Math.copySign(ahead,vz):lateral)*scale);
                                return;
                            }
                            if(!step.equals(t.drop)) {
                                t.drop=step; t.dropTime=.85;
                                t.preferJump=JumpArc.preferJump(support.y()-to.y(),
                                    java.util.concurrent.ThreadLocalRandom.current().nextInt(100));
                                Telemetry.emit("drop_start","id",id(chunk,i,ref),"depth",support.y()-to.y(),
                                    "preferJump",t.preferJump,"damage",step.damage(),"goalY",goal.y(),"hpBefore",actor.health(),
                                    "hpAfterEstimate",actor.health()-step.damage(),
                                    "reserve",PursuitRoutes.Risk.of(actor.maxHealth(),blocked).reserve(),
                                    "reason",step.damage()>0?"lowest_damage_in_budget":"no_damage_expected");
                            }
                            java.util.function.Predicate<Cell> free=cell->!occupied.contains(cell) && live.floor(cell);
                            var hop=t.preferJump ? body.dropJump(p.x,p.y,p.z,step,g,lift,actor::fallDamage,goal,free)
                                : body.runOff(p.x,p.y,p.z,step,g,run,goal,free);
                            // A stationary launch preserves zero native speed at touchdown.
                            // Use the available lip for a moving takeoff, checking the arc again next tick.
                            if(hop!=null && hop.vy()>0 && hop.distance()>1.5 &&
                               JumpArc.buildMomentum(along,speed,run,.85-t.dropTime,dt)) {
                                steering.setTranslation(vx/length,0,vz/length);
                                return;
                            }
                            // On a one-cell landing, walk to the edge at normal speed
                            // before applying the shorter horizontal stride.
                            if(hop!=null && hop.vy()==0 && hop.target().equals(to) && along<.42) {
                                steering.setTranslation(vx/length,0,vz/length);
                                return;
                            }
                            if(!t.preferJump && hop==null && width>=.90)
                                hop=body.dropJump(p.x,p.y,p.z,step,g,0,actor::fallDamage,goal,free);
                            if(hop!=null) {
                                steering.clearTranslation();
                                t.drop=null;
                                t.leavingLip=hop.vy()==0;
                                t.wait=0; // flight gates steering until actual touchdown
                                t.launchY=t.peakY=p.y; t.launchX=p.x; t.launchZ=p.z;
                                t.age=t.carry=0; t.flight=t.dropFlight=true;
                                // Hops and walk-offs both need to release their own push at touchdown.
                                t.impulse=launchImpulse(t.leavingLip);
                                mc.setVelocity(new Vector3d(hop.vx(),hop.vy(),hop.vz()),t.impulse,false);
                                Telemetry.emit(hop.vy()==0?"drop_run":"drop_hop","id",id(chunk,i,ref),"depth",support.y()-to.y(),
                                    "target",hop.target().toString(),"planned",hop.distance(),"runUp",speed,"approachSeconds",.85-t.dropTime,
                                    "lift",hop.vy(),"speed",Math.hypot(hop.vx(),hop.vz()),"damage",step.damage());
                                return;
                            }
                            if(along<.36) steering.setTranslation(vx/length,0,vz/length);
                            else steering.clearTranslation();
                            return;
                        }
                        // The existing adjacent ladder controller takes over at the base.
                        if(length>.05) {
                            double scale=Math.min(1,length*2)/length;
                            steering.setTranslation(vx*scale,0,vz*scale);
                            return;
                        }
                    }
                } else t.release();
                if (!forward || !Features.enabled(Features.BOOST)) return;
                // Boost only a moving chase on a clear runway. Never shove a stopped NPC off a lip.
                if(speed>=profile.walk() && speed<profile.sprint() && distance>profile.sprint() &&
                   len>.05 && body.supported(p.x+dx,p.y,p.z+dz) && body.open(p.x+dx,p.y,p.z+dz)
                   && body.supported(p.x+dx*2,p.y,p.z+dz*2) && body.open(p.x+dx*2,p.y,p.z+dz*2)) {
                    double boost=Math.min(profile.sprint()-speed,profile.sprint()-profile.run());
                    if(boost>0 && mc.getCombinedExternalVelocityLength()<.1) {
                        mc.addVelocity(new Vector3d(dx*boost,0,dz*boost),null);
                        t.boosted=true;
                    }
                }
                return;
            }
            launchJump(t,mc,steering,p,dx,dz,jump,speed,g,id(chunk,i,ref));
        } catch(RuntimeException ex) {
            stop(chunk,i,ref,"error");
            Telemetry.emit("error","where","PursuitMovement","msg",ex.toString());
        }
    }
}
