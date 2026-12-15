package dev.warmind.hytale.nav;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import dev.warmind.hytale.bridge.Actor;
import dev.warmind.hytale.bridge.Blocks;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import java.util.Set;

/** Per-world decision adapter. Invoke only on the owning world thread.
 * Consuming a STEP requires a final controller probe and ladder alignment check.
 * No direct position writes or synthetic damage.
 */
public final class SquadOrders {
    private final SquadMovement movement;
    public SquadOrders(SquadMovement.Policy policy) { movement = new SquadMovement(policy); }
    public void beginTick(long tick) { movement.sweep(tick); }
    public void cancel(long id) { movement.cancel(id); }

    /** A null goal releases a previous task. Rank is zero-based within a party.
     * For a follower the goal is the leader position and heading is cardinal.
     * For pursuit the goal is a stable, unoccupied approach cell.
     */
    public SquadMovement.Order decide(Ref<EntityStore> ref, Store<EntityStore> store,
            long id, long tick, Cell goal, int dx, int dz, int rank, boolean follower,
            Set<Cell> occupied, int allowance) {
        if (goal==null || !ref.isValid()) return release(id);
        TransformComponent transform=store.getComponent(ref,TransformComponent.getComponentType());
        if (transform==null) return release(id);
        Actor actor=Actor.of(ref,store);
        if (!"Walk".equals(actor.controller()) || !(actor.health()>0) ||
                !(actor.width()>0 && actor.width()<=1) || !(actor.height()>0 && actor.height()<=3))
            return release(id);
        var p=transform.getPosition();
        Cell here=new Cell((int)Math.floor(p.x),(int)Math.floor(p.y),(int)Math.floor(p.z));
        WorldTerrain live=new WorldTerrain(new Blocks(store.getExternalData().getWorld()),actor);
        if (follower) {
            var slot=movement.formation(id,goal,dx,dz,rank,live,occupied,tick);
            if (slot.isEmpty()) {
                movement.cancel(id);
                return new SquadMovement.Order(SquadMovement.State.WAIT,null);
            }
            goal=slot.get();
        }
        return movement.tick(id,tick,here,goal,!follower,actor.grounded(),actor.health(),
                             live,occupied,allowance);
    }

    private SquadMovement.Order release(long id) {
        movement.cancel(id);
        return new SquadMovement.Order(SquadMovement.State.NATIVE,null);
    }
}
