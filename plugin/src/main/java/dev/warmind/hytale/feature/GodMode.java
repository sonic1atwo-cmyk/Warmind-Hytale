package dev.warmind.hytale.feature;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A session-only opt-in for the command sender, independent of game mode and NPC perception. */
public final class GodMode {
    private GodMode() {}
    private static final Set<UUID> protectedPlayers = ConcurrentHashMap.newKeySet();

    public static boolean apply(UUID player, String action) {
        if ("on".equalsIgnoreCase(action)) protectedPlayers.add(player);
        else if ("off".equalsIgnoreCase(action)) protectedPlayers.remove(player);
        else if (!"status".equalsIgnoreCase(action)) return false;
        return true;
    }

    public static boolean enabled(UUID player) { return protectedPlayers.contains(player); }
    public static void disconnect(UUID player) { protectedPlayers.remove(player); }
    public static void clear() { protectedPlayers.clear(); }
}
