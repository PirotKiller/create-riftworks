package me.pirot.riftworks.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** The single piece of a Riftworks structure. Saves its kind, origin and seed, and rebuilds from them. */
public final class RiftPiece extends StructurePiece {
    private final RiftKind kind;
    private final BlockPos origin;
    private final long seed;

    RiftPiece(RiftKind kind, BlockPos origin, long seed) {
        super(RiftStructures.PIECE.get(), 0, kind.design.bounds(origin, seed));
        this.kind = kind;
        this.origin = origin;
        this.seed = seed;
    }

    public RiftPiece(CompoundTag tag) {
        super(RiftStructures.PIECE.get(), tag);
        kind = RiftKind.byName(tag.getString("Kind"));
        origin = new BlockPos(tag.getInt("OriginX"), tag.getInt("OriginY"), tag.getInt("OriginZ"));
        seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.getSerializedName());
        tag.putInt("OriginX", origin.getX());
        tag.putInt("OriginY", origin.getY());
        tag.putInt("OriginZ", origin.getZ());
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        kind.design.build(new Builder(level, chunkBox, origin, seed));
    }
}
