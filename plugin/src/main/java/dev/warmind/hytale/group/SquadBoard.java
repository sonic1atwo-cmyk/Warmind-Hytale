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
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.systems.RoleSystems;
import dev.warmind.hytale.bridge.Block;
import dev.warmind.hytale.bridge.Blocks;
import dev.warmind.hytale.feature.Features;
import dev.warmind.hytale.nav.PursuitMovement;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import dev.warmind.hytale.telemetry.Telemetry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Publishes squad decisions (parties, ranks, fight-role approach cells, occupancy, search allowance) once per world
 * tick for movement code to read (feature "squad"). It decides; it never moves anything. Runs after the behaviour
 * tick and before PursuitMovement, which is the only system that moves NPCs and may read {@link #inputFor}.
 *
 * Each world tick it builds on the NPCs it saw during the previous tick (one-tick lag, so it needs no "end of
 * tick" hook). One {@link SquadInputs} per world.
 */
public final class SquadBoard extends EntityTickingSystem<EntityStore> {
    /** Policy.nodes cap for one actor's search in a tick (Astra's SquadMovement policy default range). */
    public static final int POLICY_NODES = 256;

    private static final class WorldState {
        final SquadInputs inputs = new SquadInputs(POLICY_NODES);
        List<Ref<EntityStore>> collecting = new ArrayList<>();
        long tick = Long.MIN_VALUE;
        final Map<Long, String> lastRanks = new java.util.HashMap<>(); // leader -> ranks, to log changes only
    }

    private static final Map<String, WorldState> WORLDS = new ConcurrentHashMap<>();
    private static final Map<Ref<EntityStore>, String> WORLD_OF = new ConcurrentHashMap<>();

    /** Latest decision for this NPC, or empty if squads are off, it's in no party, or it isn't known yet. */
    public static Optional<SquadInputs.Input> inputFor(Ref<EntityStore> ref, Store<EntityStore> store) {
        if (!Features.enabled(Features.SQUAD) || ref == null) return Optional.empty();
        String w = WORLD_OF.get(ref);
        WorldState ws = w == null ? null : WORLDS.get(w);
        if (ws == null) return Optional.empty();
        long id = SquadInputs.stableId(ref, store);
        if (ws.inputs.partyOf(id).isEmpty()) return Optional.empty();
        return Optional.of(ws.inputs.inputFor(ref, store));
    }

    @Override public Query<EntityStore> getQuery() { return NPCComponent.getComponentType(); }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.AFTER, RoleSystems.BehaviourTickSystem.class),
                new SystemDependency<>(Order.BEFORE, PursuitMovement.class));
    }

    @Override
    public void tick(float dt, int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                     CommandBuffer<EntityStore> buffer) {
        if (!Features.enabled(Features.SQUAD)) return;
        try {
            var world = store.getExternalData().getWorld();
            String name = world.getName();
            WorldState ws = WORLDS.computeIfAbsent(name, k -> new WorldState());
            long tick = world.getTick();
            if (tick != ws.tick) { // first NPC of a new world tick: decide on last tick's NPCs
                ws.tick = tick;
                List<Ref<EntityStore>> seen = ws.collecting;
                ws.collecting = new ArrayList<>(seen.size() + 8);
                seen.removeIf(r -> !r.isValid());
                WORLD_OF.keySet().removeIf(r -> !r.isValid());
                Blocks blocks = new Blocks(world);
                ws.inputs.beginTick(ws.tick, seen, store, standable(blocks));
                logParties(ws);
            }
            Ref<EntityStore> me = chunk.getReferenceTo(index);
            ws.collecting.add(me);
            WORLD_OF.put(me, name);
        } catch (RuntimeException e) {
            Telemetry.emit("error", "where", "SquadBoard", "msg", e.toString());
        }
    }

    private static void logParties(WorldState ws) {
        Map<Long, String> now = new java.util.HashMap<>();
        for (Parties.Party p : ws.inputs.parties()) {
            if (p.ranks().size() < 2) continue; // a lone chaser is not a squad
            StringBuilder ranks = new StringBuilder();
            for (long id : p.ranks()) {
                if (ranks.length() > 0) ranks.append(',');
                ranks.append(ws.inputs.shortId(id));
                Cell g = ws.inputs.goalOf(id);
                if (g != null) ranks.append('@').append(g.x()).append('/').append(g.y()).append('/').append(g.z());
            }
            now.put(p.leader(), ranks.toString());
            if (!ranks.toString().equals(ws.lastRanks.get(p.leader())))
                Telemetry.emit("party", "leader", ws.inputs.shortId(p.leader()), "size", p.ranks().size(),
                        "ranks", ranks.toString());
        }
        ws.lastRanks.clear();
        ws.lastRanks.putAll(now);
    }

    /** A cell a mob can stand in: solid safe block below, two body-safe cells. Loaded-only (Blocks). */
    static Predicate<Cell> standable(Blocks b) {
        return c -> {
            Block below = b.at(c.x(), c.y() - 1, c.z());
            return below.support() && b.at(c.x(), c.y(), c.z()).bodySafe() && b.at(c.x(), c.y() + 1, c.z()).bodySafe();
        };
    }
}
