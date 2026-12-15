package dev.warmind.hytale.nav;

import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;

/** Read from an already loaded block only. Facing and clearance are separate checks. */
public final class ClimbSurface {
    private ClimbSurface() {}
    public static boolean climbable(BlockType block) {
        return block != null && block.getMovementSettings() != null
            && block.getMovementSettings().isClimbable();
    }
}
