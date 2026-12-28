package me.pirot.riftworks.world;

import me.pirot.riftworks.Riftworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Places a design's blocks, in coordinates relative to the structure's origin, keeping only those
 * inside the chunk being generated. Designs must call it the same way in every chunk; use
 * {@link #noise} for per-block randomness, which depends only on the seed and the position.
 */
final class Builder {
    private static final int FLAGS = 2;

    final WorldGenLevel level;
    final long seed;
    private final BoundingBox chunkBox;
    private final BlockPos origin;

    Builder(WorldGenLevel level, BoundingBox chunkBox, BlockPos origin, long seed) {
        this.level = level;
        this.chunkBox = chunkBox;
        this.origin = origin;
        this.seed = seed;
    }

    BlockPos at(int dx, int dy, int dz) {
        return origin.offset(dx, dy, dz);
    }

    boolean inChunk(int dx, int dy, int dz) {
        return chunkBox.isInside(at(dx, dy, dz));
    }

    void set(int dx, int dy, int dz, BlockState state) {
        BlockPos pos = at(dx, dy, dz);
        if (chunkBox.isInside(pos)) level.setBlock(pos, state, FLAGS);
    }

    void air(int dx, int dy, int dz) {
        set(dx, dy, dz, Blocks.AIR.defaultBlockState());
    }

    /** Air only where there is something solid now, so caves and water stay as they are. */
    void clear(int dx, int dy, int dz) {
        BlockPos pos = at(dx, dy, dz);
        if (chunkBox.isInside(pos) && !level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
    }

    /** Carries a block down from a height until it stands on something solid, at most {@code max} blocks. */
    void footing(int dx, int dy, int dz, BlockState state, int max) {
        if (!inChunk(dx, dy, dz)) return;
        for (int y = dy; y > dy - max && y > bottom() && open(dx, y, dz); y--) set(dx, y, dz, state);
    }

    void chest(int dx, int dy, int dz, Direction facing, String lootTable) {
        BlockPos pos = at(dx, dy, dz);
        if (!chunkBox.isInside(pos)) return;
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), FLAGS);
        RandomizableContainer.setBlockEntityLootTable(level, level.getRandom(), pos,
                ResourceKey.create(Registries.LOOT_TABLE, Riftworks.id("chests/" + lootTable)));
    }

    void spawner(int dx, int dy, int dz, EntityType<?> type) {
        BlockPos pos = at(dx, dy, dz);
        if (!chunkBox.isInside(pos)) return;
        level.setBlock(pos, Blocks.SPAWNER.defaultBlockState(), FLAGS);
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) spawner.setEntityId(type, level.getRandom());
    }

    /** Someone who lives here: stands at this spot, keeps within {@code radius} blocks of it and never despawns. */
    void resident(int dx, int dy, int dz, EntityType<? extends Mob> type, int radius) {
        if (!inChunk(dx, dy, dz)) return;
        Mob mob = type.create(level.getLevel());
        if (mob == null) return;
        BlockPos pos = at(dx, dy, dz);
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, (float) (noise(dx, dy, dz) * 360), 0);
        mob.restrictTo(pos, radius);
        mob.setPersistenceRequired();
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        level.addFreshEntityWithPassengers(mob);
    }

    /**
     * Height of the first air block above the natural ground at a column, relative to the origin, or
     * {@link Landscape#VOID} if there is none. Only valid in this chunk. The heightmap is from before
     * any structure was placed, so it doesn't change as the design builds.
     */
    int groundAt(int dx, int dz) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX() + dx, origin.getZ() + dz);
        return y <= level.getMinBuildHeight() + 4 ? Landscape.VOID : y - origin.getY();
    }

    interface Column {
        void accept(int dx, int dz);
    }

    /** Visits every column of the chunk being generated, in coordinates relative to the origin. */
    void eachColumn(Column column) {
        for (int x = chunkBox.minX(); x <= chunkBox.maxX(); x++) {
            for (int z = chunkBox.minZ(); z <= chunkBox.maxZ(); z++) column.accept(x - origin.getX(), z - origin.getZ());
        }
    }

    /** The bottom of the world, relative to the origin. */
    int bottom() {
        return level.getMinBuildHeight() - origin.getY();
    }

    int originX() {
        return origin.getX();
    }

    int originZ() {
        return origin.getZ();
    }

    /** Whether a block in this chunk is air, water or anything else that holds nothing up. */
    boolean open(int dx, int dy, int dz) {
        BlockState state = level.getBlockState(at(dx, dy, dz));
        return state.isAir() || state.canBeReplaced();
    }

    /** A number in [0, 1) that depends only on the seed and the position. */
    double noise(int dx, int dy, int dz) {
        long h = seed ^ dx * 0x9E3779B97F4A7C15L ^ dy * 0xC2B2AE3D27D4EB4FL ^ dz * 0x165667B19E3779F9L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Like {@link #noise}, but changing smoothly over about {@code size} blocks: for drifts, patches and rough rock. */
    double wave(int dx, int dy, int dz, int size) {
        int x = Math.floorDiv(dx, size);
        int y = Math.floorDiv(dy, size);
        int z = Math.floorDiv(dz, size);
        double fx = Mth.smoothstep(Math.floorMod(dx, size) / (double) size);
        double fy = Mth.smoothstep(Math.floorMod(dy, size) / (double) size);
        double fz = Mth.smoothstep(Math.floorMod(dz, size) / (double) size);
        return Mth.lerp3(fx, fy, fz,
                noise(x, y, z), noise(x + 1, y, z), noise(x, y + 1, z), noise(x + 1, y + 1, z),
                noise(x, y, z + 1), noise(x + 1, y, z + 1), noise(x, y + 1, z + 1), noise(x + 1, y + 1, z + 1));
    }

    double wave(int dx, int dz, int size) {
        return wave(dx, 0, dz, size);
    }
}
