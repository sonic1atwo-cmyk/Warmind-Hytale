package dev.warmind.hytale.anim;

import java.util.Locale;
import java.util.Set;

/**
 * Game-free rule for "this mob can grab a ledge like a player" (owner objective 2026-12-16: give humanoid mobs the
 * player's ledge grab). Decided from the model, not the role name, so modded or new humanoids qualify on their own:
 * <ul>
 *   <li>body: hitbox 1.4..2.4 high, at most 1.0 wide and deep (person-sized and upright; wolves, spiders and
 *       golems fail);</li>
 *   <li>rig: the model has a climb animation set (a key containing "climb"), which means arms and legs that
 *       can show a hang-and-pull.</li>
 * </ul>
 * {@link #mantleFlag} says which movement state to show while the mob tops out. It's always "climbing" (the
 * ClimbUp pose skeletons already play on ladders). Owner run 2026-12-17 18:43: with the native "mantling" flag, a
 * Skeleton_Fighter that does list MantleUp/MantleIdle showed no animation while climbing. The client doesn't
 * animate mantling on NPCs, so the flag isn't used.
 */
public final class Humanoid {
    public static final double MIN_HEIGHT = 1.4, MAX_HEIGHT = 2.4, MAX_WIDTH = 1.0;

    private Humanoid() { }

    public static boolean of(Set<String> animationSets, double height, double width, double depth) {
        if (animationSets == null || !(height >= MIN_HEIGHT && height <= MAX_HEIGHT)) return false;
        if (!(width > 0 && width <= MAX_WIDTH && depth > 0 && depth <= MAX_WIDTH)) return false;
        return has(animationSets, "climb");
    }

    /** Always "climbing" (see class note). Kept as a method so a future client that animates NPC mantling can opt in. */
    public static String mantleFlag(Set<String> animationSets) {
        return "climbing";
    }

    /**
     * The player's ledge pull-up animation set on this model, played on the selected slot during a mantle. Owner
     * 2026-12-17: "is there a way to use the player animation for climbing up a ledge block". Skeleton_Fighter lists
     * MantleUp. The climbing flag is the fallback if the clip cannot play. Null when the rig has none.
     */
    public static String mantleAnimation(Set<String> animationSets) {
        if (animationSets == null) return null;
        if (animationSets.contains("MantleUp")) return "MantleUp";
        for (String k : animationSets) if (k != null && k.toLowerCase(Locale.ROOT).startsWith("mantleup")) return k;
        return null;
    }

    /** A later status (for example a hurt reaction) belongs to its own system. */
    public static boolean ownsPull(String started, String current) {
        return started != null && started.equals(current);
    }

    static boolean has(Set<String> keys, String part) {
        for (String k : keys) if (k != null && k.toLowerCase(Locale.ROOT).contains(part)) return true;
        return false;
    }
}
