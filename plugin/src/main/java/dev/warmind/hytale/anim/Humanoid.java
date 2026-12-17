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
 * {@link #mantleFlag} says which movement state to show while the mob tops out. "mantling" only when the model has
 * a Mantle* animation set (Astra: only Player.json does in 0.8.2). Otherwise "climbing", the pose skeletons already
 * play on ladders.
 */
public final class Humanoid {
    public static final double MIN_HEIGHT = 1.4, MAX_HEIGHT = 2.4, MAX_WIDTH = 1.0;

    private Humanoid() { }

    public static boolean of(Set<String> animationSets, double height, double width, double depth) {
        if (animationSets == null || !(height >= MIN_HEIGHT && height <= MAX_HEIGHT)) return false;
        if (!(width > 0 && width <= MAX_WIDTH && depth > 0 && depth <= MAX_WIDTH)) return false;
        return has(animationSets, "climb");
    }

    /** "mantling" if the model animates it, else "climbing". */
    public static String mantleFlag(Set<String> animationSets) {
        return animationSets != null && has(animationSets, "mantle") ? "mantling" : "climbing";
    }

    static boolean has(Set<String> keys, String part) {
        for (String k : keys) if (k != null && k.toLowerCase(Locale.ROOT).contains(part)) return true;
        return false;
    }
}
