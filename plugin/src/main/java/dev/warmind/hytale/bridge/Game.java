package dev.warmind.hytale.bridge;

import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.npc.asset.builder.BuilderInfo;
import com.hypixel.hytale.server.npc.asset.builder.BuilderManager;

/**
 * Every call into Hytale's own code goes through this package, so a game update that renames something only
 * breaks one place. Checked against server 0.8.1.
 */
public final class Game {
    private Game() { }

    /** Which file the game loaded an NPC role from, or a reason it couldn't tell. */
    public static String roleSource(String roleName) {
        try {
            BuilderManager builders = NPCPlugin.get().getBuilderManager();
            int index = builders.getIndex(roleName);
            if (index < 0) return "(role not found)";
            BuilderInfo info = builders.tryGetBuilderInfo(index);
            return info == null ? "(no builder info)" : String.valueOf(info.getPath());
        } catch (RuntimeException e) {
            return "(lookup failed: " + e + ")";
        }
    }
}
