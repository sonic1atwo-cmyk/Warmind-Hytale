package dev.warmind.hytale.telemetry;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Read-only "this NPC is in a blocked chase" signal for movement code (Astra's PursuitMovement), fed by the
 * recorder's {@link Episodes}. Game-free; the game instance is {@link NpcRecorder#BLOCKED} keyed by Ref.
 *
 * Set when Episodes emits {@code blocked} (target out of reach, not even asking to move) or {@code stuck} with a target
 * (asking to move, going nowhere); cleared by the matching {@code unblocked}/{@code unstuck}, by a target change
 * ({@link #retarget}), when the NPC is removed, and by {@link #prune}. A signal always names the
 * target it was raised for, so a reader must check it still matches its own target ({@link #blockedOn}).
 * Only NPCs the recorder tracks (first seen within 64 blocks of a player) can be signalled.
 */
public final class BlockedBoard<K> {
    /** since = recorder time the episode started; dy = target height minus NPC height at that moment. */
    public record Signal(String target, double since, double x, double y, double z, double dy, String kind) {
        public Signal(String target, double since, double x, double y, double z, double dy) {
            this(target, since, x, y, z, dy, "blocked");
        }
    }

    private final Map<K, Signal> signals = new ConcurrentHashMap<>();

    public Optional<Signal> of(K npc) { return Optional.ofNullable(signals.get(npc)); }

    /** True only if blocked and the episode is about this same target. */
    public boolean blockedOn(K npc, String target) {
        Signal s = signals.get(npc);
        return s != null && target != null && target.equals(s.target());
    }

    public void raise(K npc, Signal s) { signals.put(npc, s); }

    public void clear(K npc) { signals.remove(npc); }

    /** Apply one Episodes event for this NPC (recorder only; movement code just reads). */
    public void apply(K npc, Episodes.Event e, String target, double now, double x, double y, double z, double dy) {
        switch (e.kind()) {
            case "blocked" -> raise(npc, new Signal(target, now - e.after(), x, y, z, dy, "blocked"));
            case "unblocked" -> { Signal s = signals.get(npc); if (s != null && "blocked".equals(s.kind())) clear(npc); }
            // Pressing into a wall with a target (vanilla still steering, going nowhere) is a blocked chase too.
            case "stuck" -> { if (target != null && !signals.containsKey(npc))
                    raise(npc, new Signal(target, now - e.after(), x, y, z, dy, "stuck")); }
            case "unstuck" -> { Signal s = signals.get(npc); if (s != null && "stuck".equals(s.kind())) clear(npc); }
            default -> { }
        }
    }

    /** Stuck signals don't reset on a target change by themselves (Episodes' stuck ignores targets); do it here. */
    public void retarget(K npc, String target) {
        Signal s = signals.get(npc);
        if (s != null && "stuck".equals(s.kind()) && !java.util.Objects.equals(s.target(), target)) clear(npc);
    }

    public void prune(Predicate<K> alive) { signals.keySet().removeIf(k -> !alive.test(k)); }

    public int size() { return signals.size(); }
}
