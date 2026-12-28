package me.pirot.riftworks.nature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.HashSet;
import java.util.Set;

/**
 * Keeps scenery out of the structures in the "cleared" tag, so no tree grows in the middle of a boss
 * arena and no pond opens under a wall. The margin allows for things that spread out from where they
 * are placed.
 */
public final class ClearOfStructures extends PlacementFilter {
    static final MapCodec<ClearOfStructures> CODEC = Codec.intRange(0, 16).optionalFieldOf("margin", 0)
            .xmap(ClearOfStructures::new, filter -> filter.margin);

    private final int margin;

    private ClearOfStructures(int margin) {
        this.margin = margin;
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        if (!(context.getLevel() instanceof WorldGenRegion region)) return true; // placed by a command
        StructureManager structures = region.getLevel().structureManager().forWorldGenRegion(region);
        Registry<Structure> registry = region.registryAccess().registryOrThrow(Registries.STRUCTURE);
        // The corners cover every chunk within the margin, which is at most one chunk wide.
        Set<ChunkPos> chunks = new HashSet<>();
        for (int dx = -margin; dx <= margin; dx += Math.max(1, 2 * margin)) {
            for (int dz = -margin; dz <= margin; dz += Math.max(1, 2 * margin)) chunks.add(new ChunkPos(pos.offset(dx, 0, dz)));
        }
        chunks.add(new ChunkPos(pos));
        for (ChunkPos chunk : chunks) {
            for (StructureStart start : structures.startsForStructure(chunk, s -> cleared(registry, s))) {
                if (start.getBoundingBox().inflatedBy(margin).isInside(pos)) return false;
            }
        }
        return true;
    }

    private static boolean cleared(Registry<Structure> registry, Structure structure) {
        Holder<Structure> holder = registry.wrapAsHolder(structure);
        return holder.is(RiftNature.CLEARED);
    }

    @Override
    public PlacementModifierType<?> type() {
        return RiftNature.CLEAR_OF_STRUCTURES.get();
    }
}
