package dev.warmind.hytale.bridge;

/** What a movement search needs to know about one block position (see {@link Blocks}). */
public record Block(boolean loaded, boolean solid, boolean passable, boolean fluid, boolean climbable,
                    int damage, String id) {
    public static final Block UNLOADED = new Block(false, false, false, false, false, 0, "(unloaded)");
    /** Safe to have a body part in: loaded, not solid, no fluid, doesn't hurt. Ladders count as passable. */
    public boolean bodySafe() { return loaded && passable && !fluid && damage <= 0; }
    /** Something you can stand on top of. */
    public boolean support() { return loaded && solid && damage <= 0; }
}
