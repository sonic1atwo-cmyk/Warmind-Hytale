package dev.warmind.hytale.nav;

import dev.warmind.hytale.bridge.Actor;
import dev.warmind.hytale.bridge.Blocks;
import dev.warmind.hytale.bridge.Block;
import dev.warmind.hytale.bridge.BlockSource;
import dev.warmind.hytale.nav.VerticalRoute.Cell;
import dev.warmind.hytale.nav.VerticalRoute.Move;

/**
 * Astra's {@link VerticalRoute.Terrain} on the live world, for one actor. A Cell is the block the actor's feet are in.
 * Reads loaded blocks only (see {@link Blocks}); anything unloaded or unknown is unsafe. Grid-based full-body checks:
 * the body is {@code ceil(height)} blocks tall and, if wider than one block, also needs the neighbouring columns.
 *
 * Limits (stated, not hidden): ladder facing and mount/dismount geometry are not checked beyond "the rung block is
 * climbable and the body fits"; partial blocks (slabs, stairs) count as solid support and as obstacles to the body,
 * which is conservative. Use on the world thread.
 */
public final class WorldTerrain implements VerticalRoute.Terrain {
    private final BlockSource blocks;
    private final Actor actor;
    private final int bodyBlocks, halfWidth;

    private final int dropLimit;
    public WorldTerrain(BlockSource blocks, Actor actor) {
        this(blocks,actor,32);
    }
    public WorldTerrain(BlockSource blocks, Actor actor,int dropLimit) {
        this.dropLimit=dropLimit;
        this.blocks = blocks;
        this.actor = actor;
        double h = Double.isNaN(actor.height()) ? 2.0 : actor.height();
        double w = Double.isNaN(actor.width()) ? 1.0 : actor.width();
        bodyBlocks = Math.max(1, (int) Math.ceil(h - 1e-6));
        halfWidth = w > 1.0 + 1e-6 ? 1 : 0; // wider than a block: also need the columns either side
    }

    @Override
    public boolean floor(Cell p) {
        return support(p.x(), p.y() - 1, p.z()) && body(p.x(), p.y(), p.z(), bodyBlocks, false);
    }

    @Override
    public boolean ladder(Cell p) {
        Block b = blocks.at(p.x(), p.y(), p.z());
        return b.loaded() && b.climbable() && b.damage() <= 0 && !b.fluid() && body(p.x(), p.y(), p.z(), bodyBlocks, true);
    }

    @Override
    public boolean clear(Cell from, Cell to, Move move) {
        int dx = to.x() - from.x(), dy = to.y() - from.y(), dz = to.z() - from.z();
        if (Math.abs(dx) + Math.abs(dz) > 1) return false; // only straight neighbours
        return switch (move) {
            case WALK -> {
                if (dy > 0 && !(actor.maxClimb() >= dy || Double.isNaN(actor.maxClimb()) && dy <= 1)) yield false;
                // stepping up needs headroom above the start for the moment the body rises
                int extra = Math.max(0, dy);
                yield body(from.x(), from.y(), from.z(), bodyBlocks + extra, false)
                        && body(to.x(), to.y(), to.z(), bodyBlocks, false);
            }
            case LADDER -> body(from.x(), from.y(), from.z(), bodyBlocks, true)
                    && body(to.x(), to.y(), to.z(), bodyBlocks, true)
                    && (dy == 0 || ladderOrFloor(from) && ladderOrFloor(to));
            case DROP -> {
                if (dy >= 0 || -dy > dropLimit) yield false;
                // step out over the edge at the start height, then fall straight down the target column
                if (!body(to.x(), from.y(), to.z(), bodyBlocks, false)) yield false;
                for (int y = from.y() - 1; y >= to.y(); y--) if (!body(to.x(), y, to.z(), 1, false)) yield false;
                yield true;
            }
        };
    }

    @Override
    public double damage(Cell from, Cell to) {
        return actor.fallDamage(from.y() - to.y() + JumpArc.HOP_HEIGHT);
    }

    private boolean ladderOrFloor(Cell c) { return ladder(c) || floor(c); }

    @Override public boolean ladderFoot(Cell p) {
        return support(p.x(),p.y()-1,p.z()) && body(p.x(),p.y(),p.z(),bodyBlocks,true);
    }

    private boolean support(int x, int y, int z) {
        Block b=blocks.at(x,y,z);
        return b.support() && !b.climbable() && !b.fluid() && !"(unknown)".equals(b.id());
    }

    /** Body of {@code tall} blocks from (x,y,z) upward is clear; ladders allowed only when {@code onLadder}. */
    private boolean body(int x, int y, int z, int tall, boolean onLadder) {
        for (int ox = -halfWidth; ox <= halfWidth; ox++)
            for (int oz = -halfWidth; oz <= halfWidth; oz++)
                for (int k = 0; k < tall; k++) {
                    Block b = blocks.at(x + ox, y + k, z + oz);
                    if (!b.bodySafe()) return false;
                    if (b.climbable() && !onLadder && b.solid()) return false;
                }
        return true;
    }
}
