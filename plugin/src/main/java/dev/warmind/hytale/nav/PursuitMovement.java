package dev.warmind.hytale.nav;

import com.hypixel.hytale.component.*;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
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
import org.joml.Vector3d;

/** Walk-controller assist, restricted to undead in an actual chase. */
public final class PursuitMovement extends EntityTickingSystem<EntityStore> {
    private static final class Track {
        double x,z,wait,age,launchX,launchZ;
        boolean sample,flight,boosted;
        LadderExit climb;
        Ref<EntityStore> target;
    }
    private final Map<Ref<EntityStore>,Track> tracks=Collections.synchronizedMap(new WeakHashMap<>());
    private static String id(ArchetypeChunk<EntityStore> chunk,int i,Ref<EntityStore> ref) {
        var uuid=chunk.getComponent(i,UUIDComponent.getComponentType());
        return uuid==null?"#"+ref.getIndex():uuid.getUuid().toString().substring(0,8);
    }
    private static void finish(Track t,ArchetypeChunk<EntityStore> chunk,int i,Ref<EntityStore> ref,String reason) {
        if(t==null || t.climb==null) return;
        t.climb=null;
        t.wait=1;
        Telemetry.emit("ladder_end","id",id(chunk,i,ref),"landed","landed".equals(reason),
                       "reason",reason,"seconds",t.age);
    }
    private void stop(ArchetypeChunk<EntityStore> chunk,int i,Ref<EntityStore> ref,String reason) {
        finish(tracks.remove(ref),chunk,i,ref,reason);
    }
    @Override public Query<EntityStore> getQuery(){return NPCComponent.getComponentType();}
    @Override public Set<Dependency<EntityStore>> getDependencies(){
        return Set.of(new SystemDependency<>(Order.AFTER,RoleSystems.BehaviourTickSystem.class));
    }
    @Override public void tick(float dt,int i,ArchetypeChunk<EntityStore> chunk,
                               Store<EntityStore> store,CommandBuffer<EntityStore> buffer) {
        var ref=chunk.getReferenceTo(i);
        if (!Features.enabled(Features.PURSUIT)) { stop(chunk,i,ref,"disabled"); return; }
        try {
            var npc=chunk.getComponent(i,NPCComponent.getComponentType());
            String name=npc.getRoleName();
            if(name==null || !(name.startsWith("Skeleton_") || name.equals("Zombie") || name.startsWith("Zombie_"))) {
                stop(chunk,i,ref,"role"); return;
            }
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
            if(!LadderExit.permits(state==null?null:state.getStateName(),prior!=null && prior.climb!=null)) {
                stop(chunk,i,ref,"state"); return;
            }
            if(role==null || !(role.getActiveMotionController() instanceof MotionControllerWalk mc)) {
                stop(chunk,i,ref,"controller"); return;
            }
            if(mc.inWater() || !(dt>0 && dt<.25)) { stop(chunk,i,ref,mc.inWater()?"water":"dt"); return; }
            var transform=chunk.getComponent(i,TransformComponent.getComponentType());
            var other=store.getComponent(target,TransformComponent.getComponentType());
            if(transform==null || other==null) { stop(chunk,i,ref,"transform"); return; }
            var p=transform.getPosition();
            var q=other.getPosition();
            Track t=tracks.computeIfAbsent(ref,k->new Track());
            t.target=target;
            double distance=Math.hypot(q.x-p.x,q.z-p.z);
            double dx=(q.x-p.x)/Math.max(distance,.001),dz=(q.z-p.z)/Math.max(distance,.001);
            double speed=t.sample?((p.x-t.x)*dx+(p.z-t.z)*dz)/dt:0;
            t.sample=true; t.x=p.x; t.z=p.z; t.wait-=dt; t.age+=dt;
            if(t.flight) {
                if(!mc.onGround() || t.age<.12) return;
                Telemetry.emit("jump_end","id",id(chunk,i,ref),"travel",Math.hypot(p.x-t.launchX,p.z-t.launchZ),"seconds",t.age);
                t.flight=false;
            }
            if(t.wait>0 || (t.climb==null && (!mc.onGround() || !mc.canSteer(ref,store)
                || mc.getCombinedExternalVelocityLength()>(t.boosted?2.0:.1)))) return;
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
            if(t.climb==null && q.y>p.y+1) {
                for(int d=0;d<5;d++) {
                    int a=x+(d==0?1:d==1?-1:0),b=z+(d==2?1:d==3?-1:0);
                    if(Math.hypot(a+.5-p.x,b+.5-p.z)>1.25 || !LadderExit.rung(blocks.at(a,y,b))) continue;
                    var exit=LadderExit.find(blocks,body,a,y,b,q.x,q.z,32);
                    if(exit==null || Math.abs(exit.top()-q.y)>=q.y-p.y) continue;
                    t.climb=exit; t.age=0;
                    Telemetry.emit("ladder_start","id",id(chunk,i,ref),"top",exit.top());
                    break;
                }
            }
            var steering=role.getBodySteering();
            if(t.climb!=null) {
                var l=t.climb;
                double cx=l.x()+.5,cz=l.z()+.5;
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
                if(!contact && !exit && !mc.onGround() && t.age>.6 && (x!=l.x() || z!=l.z())) {
                    finish(t,chunk,i,ref,"contact"); return;
                }
                if(steering!=null) steering.clearTranslation();
                if(exit && Math.hypot(p.x-(cx+l.dx()),p.z-(cz+l.dz()))<.25) return;
                double up=PlayerTravel.of(world).ladderSpeed(Math.min(cfg.getBaseSpeed(),cfg.getClimbSpeed()*100));
                if(!(up>0 && up<15)) { finish(t,chunk,i,ref,"speed"); return; }
                mc.setVelocity(new Vector3d((vx+(exit?l.dx():0))*4,exit?0:contact?up:0,
                                            (vz+(exit?l.dz():0))*4),null,false);
                return;
            }
            if(mc.getCombinedExternalVelocityLength()<.1) t.boosted=false;
            if(distance<1 || speed<0 || steering==null) return;
            var dir=steering.getTranslation();
            double len=Math.hypot(dir.x,dir.z);
            if(len>.05 && (dir.x*dx+dir.z*dz)<len*.85) return;
            double base=cfg.getBaseSpeed(),run=base*cfg.getForwardRunSpeedMultiplier();
            double g=Math.abs(mc.getGravity()), modelG=cfg.getVariableJumpFallForce();
            if(!(g>0 && modelG>0)) return;
            var profile=new JumpArc.Profile(base*cfg.getForwardWalkSpeedMultiplier(),run,
                base*cfg.getForwardSprintSpeedMultiplier(),PlayerTravel.of(world).lift(g,cfg.getJumpForce()*Math.sqrt(g/modelG)),g);
            var jump=body.choose(profile,p.x,p.y,p.z,dx,dz,speed,distance,PlayerTravel.of(world),2*cfg.getJumpForce()/modelG,q.y-p.y);
            if(jump==null) {
                if (!Features.enabled(Features.BOOST)) return;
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
            t.boosted=false;
            t.launchX=p.x;t.launchZ=p.z;t.flight=true;t.age=0;t.wait=.6;
            steering.clearTranslation();
            mc.setVelocity(new Vector3d(dx*jump.speed(),jump.lift(),dz*jump.speed()),null,false);
            Telemetry.emit("jump","id",id(chunk,i,ref),"gait",jump.gait(),"planned",jump.distance(),
                           "rise",jump.rise(),"speed",jump.speed(),"lift",jump.lift(),"runUp",speed);
        } catch(RuntimeException ex) {
            stop(chunk,i,ref,"error");
            Telemetry.emit("error","where","PursuitMovement","msg",ex.toString());
        }
    }
}
