package dev.warmind.hytale.bridge;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.BlockMaterial;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.FluidSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import java.util.HashMap;
import java.util.Map;

/**
 * Loaded-only block reads for one world, cached for the life of one search.
 *
 * Never loads or generates anything: {@code ChunkStore.getChunkSectionReferenceAtBlock} is a lookup in the map of
 * sections already in memory (checked in the 0.8.2 bytecode), and an absent/invalid section is reported as
 * {@link Block#UNLOADED}. Callers must treat unloaded as unsafe. Must be used on the world's own thread.
 */
public final class Blocks implements BlockSource {

    private final ChunkStore chunks;
    private final Map<Long, Block> cache = new HashMap<>();

    public Blocks(World world) { this.chunks = world.getChunkStore(); }

    @Override
    public Block at(int x, int y, int z) {
        long key = ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | (y & 0xFFF);
        Block b = cache.get(key);
        if (b == null) { b = read(x, y, z); cache.put(key, b); }
        return b;
    }

    private Block read(int x, int y, int z) {
        try {
            Ref<ChunkStore> section = chunks.getChunkSectionReferenceAtBlock(x, y, z);
            if (section == null || !section.isValid()) return Block.UNLOADED;
            BlockSection blocks = chunks.getStore().getComponent(section, BlockSection.getComponentType());
            if (blocks == null) return Block.UNLOADED;
            FluidSection fluids = chunks.getStore().getComponent(section, FluidSection.getComponentType());
            boolean fluid = fluids != null && fluids.getFluidId(x, y, z) != 0;
            int id = blocks.get(x, y, z);
            BlockType type = id == 0 ? null : BlockType.getAssetMap().getAsset(id);
            if (type == null || type.isUnknown()) {
                // id 0 is air; an unknown type is treated as solid so we never path through it
                return id == 0 ? new Block(true, false, true, fluid, false, 0, "air")
                               : new Block(true, true, false, fluid, false, 0, "(unknown)");
            }
            boolean climbable = type.getMovementSettings() != null && type.getMovementSettings().isClimbable();
            boolean solid = type.getMaterial() == BlockMaterial.Solid;
            return new Block(true, solid, !solid || climbable, fluid, climbable, type.getDamageToEntities(),
                    type.getId());
        } catch (RuntimeException e) {
            return Block.UNLOADED;
        }
    }
}
