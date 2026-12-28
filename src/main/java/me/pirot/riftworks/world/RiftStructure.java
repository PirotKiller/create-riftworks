package me.pirot.riftworks.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** A Riftworks structure: one piece, built from its {@link RiftKind}'s design on the best site near the chunk centre. */
public final class RiftStructure extends Structure {
    public static final MapCodec<RiftStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            RiftKind.CODEC.fieldOf("kind").forGetter(structure -> structure.kind)
    ).apply(instance, RiftStructure::new));

    private final RiftKind kind;

    RiftStructure(StructureSettings settings, RiftKind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        BlockPos origin = kind.design.site(context, chunk.getMiddleBlockX(), chunk.getMiddleBlockZ());
        if (origin == null) return Optional.empty(); // nowhere solid to stand near here
        long seed = context.random().nextLong();
        return Optional.of(new GenerationStub(origin, pieces -> pieces.addPiece(new RiftPiece(kind, origin, seed))));
    }

    @Override
    public StructureType<?> type() {
        return RiftStructures.TYPE.get();
    }
}
