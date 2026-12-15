package dev.warmind.hytale.group;

import java.util.*;

/**
 * Who fights together (Claude's side of squad work; Astra's SquadOrders consumes ranks and goals).
 * Game-free. Call {@link #update} once per decision tick with every mob that has a target.
 *
 * A party = mobs on the same side (same ally key, e.g. attitude group) chasing the same target, chained together
 * within {@link #LINK} blocks. Leader and ranks are stable: a leader keeps the job while it stays in the party,
 * existing members keep their relative order, newcomers go to the back (nearest to the leader first). Rank is
 * zero-based; the leader is rank 0.
 */
public final class Parties {
    public static final double LINK = 16;

    public record Member(long id, String side, double x, double y, double z, Long target) { }
    public record Party(long target, String side, long leader, List<Long> ranks) {
        public int rankOf(long id) { return ranks.indexOf(id); }
    }

    private final Map<Long, Integer> lastRank = new HashMap<>();
    private final Set<Long> wasLeader = new HashSet<>();
    private Map<Long, Party> byMember = Map.of();

    public Optional<Party> of(long id) { return Optional.ofNullable(byMember.get(id)); }

    public List<Party> update(List<Member> members) {
        Map<String, List<Member>> buckets = new LinkedHashMap<>();
        for (Member m : members)
            if (m.target() != null) buckets.computeIfAbsent(m.side() + "|" + m.target(), k -> new ArrayList<>()).add(m);

        List<Party> out = new ArrayList<>();
        Map<Long, Party> index = new HashMap<>();
        Set<Long> leadersNow = new HashSet<>();
        Map<Long, Integer> ranksNow = new HashMap<>();
        for (List<Member> b : buckets.values()) {
            for (List<Member> group : chains(b)) {
                Member lead = group.stream().filter(m -> wasLeader.contains(m.id())).findFirst()
                        .orElseGet(() -> group.stream()
                                .min(Comparator.comparingInt((Member m) -> lastRank.getOrDefault(m.id(), Integer.MAX_VALUE))
                                        .thenComparingLong(Member::id)).orElseThrow());
                List<Member> rest = new ArrayList<>(group);
                rest.remove(lead);
                rest.sort(Comparator.comparingInt((Member m) -> lastRank.containsKey(m.id()) ? 0 : 1)
                        .thenComparingInt(m -> lastRank.getOrDefault(m.id(), 0))
                        .thenComparingDouble(m -> d(m, lead))
                        .thenComparingLong(Member::id));
                List<Long> ranks = new ArrayList<>();
                ranks.add(lead.id());
                for (Member m : rest) ranks.add(m.id());
                Party p = new Party(lead.target(), lead.side(), lead.id(), List.copyOf(ranks));
                out.add(p);
                leadersNow.add(lead.id());
                for (int i = 0; i < ranks.size(); i++) { ranksNow.put(ranks.get(i), i); index.put(ranks.get(i), p); }
            }
        }
        lastRank.clear(); lastRank.putAll(ranksNow);
        wasLeader.clear(); wasLeader.addAll(leadersNow);
        byMember = index;
        return out;
    }

    /** Connected groups where each member is within LINK of at least one other. */
    private static List<List<Member>> chains(List<Member> ms) {
        List<List<Member>> out = new ArrayList<>();
        boolean[] used = new boolean[ms.size()];
        for (int i = 0; i < ms.size(); i++) {
            if (used[i]) continue;
            List<Member> g = new ArrayList<>();
            Deque<Integer> q = new ArrayDeque<>(List.of(i));
            used[i] = true;
            while (!q.isEmpty()) {
                int a = q.poll();
                g.add(ms.get(a));
                for (int j = 0; j < ms.size(); j++)
                    if (!used[j] && d(ms.get(a), ms.get(j)) <= LINK) { used[j] = true; q.add(j); }
            }
            out.add(g);
        }
        return out;
    }

    private static double d(Member a, Member b) {
        double dx = a.x() - b.x(), dy = a.y() - b.y(), dz = a.z() - b.z();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
