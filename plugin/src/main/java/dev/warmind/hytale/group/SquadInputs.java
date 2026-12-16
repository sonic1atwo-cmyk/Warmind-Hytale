package dev.warmind.hytale.group;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.role.support.MarkedEntitySupport;
import com.hypixel.hytale.server.npc.role.support.WorldSupport;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import org.joml.Vector3d;

import java.util.*;
import java.util.function.Predicate;

/**
 * Everything Astra's {@code SquadOrders.decide} needs from the decision side, for one world, built once per tick:
 * stable ids, party ranks, a fixed approach goal per leg, occupancy, and the per-actor node allowance.
 * One instance per world; call only on that world's thread. Reads the game; writes nothing.
 *
 * Usage per world tick: {@link #beginTick} with the world tick number and every NPC ref in the world (or near players), then
 * {@link #inputFor} for each actor SquadOrders is about to drive.
 */
public final class SquadInputs {
    /** Arguments for SquadOrders.decide (pursuit: follower=false, heading unused). goal == null means release. */
    public record Input(long id, Cell goal, int rank, Set<Cell> occupied, int allowance) { }

    private final Parties parties = new Parties();
    private final Map<Long, Approach> approaches = new HashMap<>(); // per party target
    private final Map<Long, Cell> goals = new HashMap<>();
    private final Map<Long, Integer> ranks = new HashMap<>();
    private final Map<Long, Cell> cells = new HashMap<>();
    private int searchers;
    private long tick;
    private final Map<Long, Integer> order = new HashMap<>();
    private final int policyNodes;
    private final Map<Long, String> shortIds = new HashMap<>();
    private List<Parties.Party> lastParties = List.of();

    /** Parties decided at the last beginTick. */
    public List<Parties.Party> parties() { return lastParties; }
    /** Recorder-style 8-character id for a stable id (for telemetry joins). */
    public String shortId(long id) { return shortIds.getOrDefault(id, Long.toHexString(id)); }
    /** Goal decided for a stable id at the last beginTick, or null. */
    public Cell goalOf(long id) { return goals.get(id); }

    public SquadInputs(int policyNodes) { this.policyNodes = policyNodes; }

    /** Stable across ticks and chunk reloads (Ref indices are not): the NPC's UUID folded to a long. */
    public static long stableId(Ref<EntityStore> ref, Store<EntityStore> store) {
        UUIDComponent u = store.getComponent(ref, UUIDComponent.getComponentType());
        if (u == null) return -1L - ref.getIndex();
        UUID id = u.getUuid();
        return id.getMostSignificantBits() ^ id.getLeastSignificantBits();
    }

    /**
     * @param npcs  NPC refs to consider this tick
     * @param floor standable test for approach cells (normally a WorldTerrain for the world)
     */
    public void beginTick(long tick, Collection<Ref<EntityStore>> npcs, Store<EntityStore> store, Predicate<Cell> floor) {
        this.tick = tick;
        goals.clear(); ranks.clear(); cells.clear(); order.clear();
        List<Parties.Member> members = new ArrayList<>();
        Map<Long, Approach.Who> who = new HashMap<>();
        Map<Long, Cell> targetCells = new HashMap<>();
        for (Ref<EntityStore> r : npcs) {
            if (r == null || !r.isValid()) continue;
            TransformComponent tf = store.getComponent(r, TransformComponent.getComponentType());
            if (tf == null) continue;
            long id = stableId(r, store);
            UUIDComponent uc = store.getComponent(r, UUIDComponent.getComponentType());
            if (uc != null) shortIds.put(id, uc.getUuid().toString().substring(0, 8));
            Vector3d p = tf.getPosition();
            Cell at = cell(p);
            cells.put(id, at);
            MarkedEntitySupport mk = store.getComponent(r, MarkedEntitySupport.getComponentType());
            Ref<EntityStore> t = mk == null ? null : mk.getMarkedEntityRef(MarkedEntitySupport.DEFAULT_TARGET_SLOT);
            if (t == null || !t.isValid()) continue;
            TransformComponent ttf = store.getComponent(t, TransformComponent.getComponentType());
            if (ttf == null) continue;
            long tid = stableId(t, store);
            targetCells.put(tid, cell(ttf.getPosition()));
            members.add(new Parties.Member(id, side(r, store), p.x, p.y, p.z, tid));
            who.put(id, new Approach.Who(id, at, kind(r, store)));
        }
        List<Parties.Party> list = parties.update(members);
        lastParties = list;
        if (shortIds.size() > 4096) shortIds.clear();
        Set<Long> liveTargets = new HashSet<>();
        Set<Cell> occupied = new HashSet<>(cells.values());
        for (Parties.Party party : list) {
            // one Approach per (target, leader): two parties on one target plan separately
            long key = party.target() * 31 + party.leader();
            liveTargets.add(key);
            List<Approach.Who> ranked = new ArrayList<>();
            for (long id : party.ranks()) ranked.add(who.get(id));
            Map<Long, Cell> g = approaches.computeIfAbsent(key, k -> new Approach())
                    .plan(targetCells.get(party.target()), ranked, occupied, floor);
            goals.putAll(g);
            for (int i = 0; i < party.ranks().size(); i++) ranks.put(party.ranks().get(i), i);
        }
        approaches.keySet().retainAll(liveTargets);
        searchers = goals.size();
        List<Long> ids = new ArrayList<>(goals.keySet());
        Collections.sort(ids); // stable order so the budget rotation is fair
        for (int i = 0; i < ids.size(); i++) order.put(ids.get(i), i);
    }

    public Input inputFor(Ref<EntityStore> ref, Store<EntityStore> store) {
        long id = stableId(ref, store);
        Set<Cell> occupied = new HashSet<>();
        cells.forEach((k, c) -> { if (k != id) occupied.add(c); });
        return new Input(id, goals.get(id), ranks.getOrDefault(id, 0), occupied,
                TickBudget.allowance(searchers, policyNodes, order.getOrDefault(id, 0), tick));
    }

    public Optional<Parties.Party> partyOf(long id) { return parties.of(id); }

    private static Cell cell(Vector3d p) {
        return new Cell((int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z));
    }

    /** Same side = same attitude group (the game's own grouping used by Attitude files). */
    private static String side(Ref<EntityStore> r, Store<EntityStore> store) {
        WorldSupport ws = store.getComponent(r, WorldSupport.getComponentType());
        return ws == null ? "?" : "ag" + ws.getAttitudeGroup();
    }

    /** First cut: role names with Archer/Ranger/Mage/Shaman hold at range; everyone else presses in. */
    static Approach.Kind kind(Ref<EntityStore> r, Store<EntityStore> store) {
        NPCComponent n = store.getComponent(r, NPCComponent.getComponentType());
        String role = n == null || n.getRoleName() == null ? "" : n.getRoleName().toLowerCase(Locale.ROOT);
        return role.contains("archer") || role.contains("ranger") || role.contains("mage") || role.contains("shaman")
                ? Approach.Kind.RANGED : Approach.Kind.MELEE;
    }
}
