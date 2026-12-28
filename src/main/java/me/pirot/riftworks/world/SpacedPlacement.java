package me.pirot.riftworks.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.List;

/**
 * Vanilla's random spread, but keeping clear of any number of other structure sets instead of one.
 * Two sets must not keep clear of each other, or working out where either goes would never end.
 */
public final class SpacedPlacement extends RandomSpreadStructurePlacement {
    static final MapCodec<SpacedPlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("spacing").forGetter(RandomSpreadStructurePlacement::spacing),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("separation").forGetter(RandomSpreadStructurePlacement::separation),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(placement -> placement.salt()),
            ExclusionZone.CODEC.listOf().fieldOf("keep_clear_of").forGetter(placement -> placement.others)
    ).apply(instance, SpacedPlacement::new));

    private final List<ExclusionZone> others;

    private SpacedPlacement(int spacing, int separation, int salt, List<ExclusionZone> others) {
        super(spacing, separation, RandomSpreadType.LINEAR, salt);
        this.others = others;
    }

    @Override
    public boolean applyInteractionsWithOtherStructures(ChunkGeneratorStructureState state, int x, int z) {
        for (ExclusionZone other : others) {
            if (state.hasStructureChunkInRange(other.otherSet(), x, z, other.chunkCount())) return false;
        }
        return true;
    }

    @Override
    public StructurePlacementType<?> type() {
        return RiftStructures.SPACED.get();
    }
}
