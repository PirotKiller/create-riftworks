package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import me.pirot.riftworks.entity.ScrapColossus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * The Scrap Colossus's boss dungeon: a round pit, 31 blocks across, sunk 6 blocks into the dunes
 * of the Rust Wastes. Rusted iron walls hold back the sand, an old crane gantry spans the pit,
 * and heaps of scrap lie everywhere: the Colossus rips them up to plate itself, so players break
 * them first. A 2-wide ramp climbs out to the south (the Colossus is too big for it), and a
 * bunker vault behind the north wall is sealed with Colossus Seals until it dies. The dunes bank up
 * to the rim, bury the bunker, and have spilled in along the foot of the walls.
 *
 * <pre>
 *          [bunker]        3 chests behind the seals
 *       /----SS-----\
 *      | x    x   x  |     x scrap heaps scattered around the floor
 *      |P==(boss)===P|     P crane pillars, = gantry beam overhead
 *      |  x   x    x |
 *       \----__-----/
 *            ||            ramp up to the dunes
 * </pre>
 */
final class ScrapyardPit implements StructureDesign {
    private static final int DEPTH = 6;          // floor below the dunes' mean height
    private static final double FLOOR = 15;
    private static final double WALL = 17;
    private static final int CLEAR_TOP = 24;
    private static final int WALL_TOP = 10;
    private static final int RAMP_END = 24;
    private static final int VAULT_HALF = 4;
    private static final int VAULT_BACK = -25;
    private static final int SCRAP_HEAPS = 14;
    private static final int BANK = 16;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        BlockPos dunes = Site.flattest(context, x, z, 24, 18, 24);
        return dunes == null ? null : dunes.below(DEPTH);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        return new BoundingBox(o.getX() - 18 - BANK, o.getY() - 20, o.getZ() + VAULT_BACK - BANK,
                o.getX() + 18 + BANK, o.getY() + 40, o.getZ() + RAMP_END + 3 + BANK);
    }

    @Override
    public void build(Builder b) {
        BlockState iron = AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState();
        BlockState rust = AllBlocks.WEATHERED_IRON_BLOCK.getDefaultState();
        BlockState base = RiftBlocks.RUST_SANDSTONE.get().defaultBlockState();
        BlockState seal = Riftworks.COLOSSUS_SEAL.get().defaultBlockState();

        Landscape.Shape pit = Landscape.circle(0, 0, WALL);
        new Landscape(b, Landscape.RUST, BANK)
                .part(pit, DEPTH, WALL_TOP - 1, 2.5)
                .part(Landscape.box(-VAULT_HALF, VAULT_BACK, VAULT_HALF, -17), DEPTH, WALL_TOP - 1, 1.5)
                .part(Landscape.box(-2, 18, 1, RAMP_END), DEPTH, DEPTH + 2, 0)
                .part(Landscape.box(-1, RAMP_END + 1, 0, RAMP_END + 3), DEPTH + 1, DEPTH + 1, 0) // the top of the ramp
                .shape()
                .scatter(pit, 14, 0.05, rust, iron, base, Landscape.RUST.at(4));

        for (int x = -18; x <= 18; x++) {
            for (int z = VAULT_BACK; z <= RAMP_END; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= FLOOR) {
                    floorColumn(b, x, z, d, iron, rust, base);
                } else if (d <= WALL) {
                    wallColumn(b, x, z, iron, rust, seal);
                } else if (Math.abs(x) <= VAULT_HALF && z < 0) {
                    bunkerColumn(b, x, z, iron, rust);
                } else if (z > 0 && x >= -2 && x <= 1) {
                    rampColumn(b, x, z, iron, base);
                }
            }
        }

        spilledSand(b);
        gantry(b, iron, rust);
        scrapHeaps(b);
        b.chest(-2, 0, VAULT_BACK + 1, Direction.SOUTH, "colossus_vault");
        b.chest(0, 0, VAULT_BACK + 1, Direction.SOUTH, "colossus_vault");
        b.chest(2, 0, VAULT_BACK + 1, Direction.SOUTH, "colossus_vault");
        b.set(-3, 0, VAULT_BACK + 2, Blocks.LANTERN.defaultBlockState());
        b.set(3, 0, VAULT_BACK + 2, Blocks.LANTERN.defaultBlockState());
        spawnBoss(b);
    }

    private static void floorColumn(Builder b, int x, int z, double d, BlockState iron, BlockState rust, BlockState base) {
        b.set(x, -2, z, base);
        BlockState top;
        if (d <= 3) top = rust;                                    // the plate the Colossus stands on
        else if (Math.abs(d - 8) < 0.6) top = iron;                // an iron ring
        else {
            double n = b.noise(x, -1, z);                          // patchy rust plates, rustrock and clay
            top = n < 0.3 ? rust : n < 0.65 ? RiftBlocks.RUSTROCK.get().defaultBlockState() : Blocks.BROWN_TERRACOTTA.defaultBlockState();
        }
        b.set(x, -1, z, top);
        for (int dy = 0; dy <= CLEAR_TOP; dy++) b.air(x, dy, z);
    }

    private static void wallColumn(Builder b, int x, int z, BlockState iron, BlockState rust, BlockState seal) {
        boolean passage = x == -1 || x == 0;
        b.set(x, -2, z, iron);
        b.set(x, -1, z, iron);
        for (int dy = 0; dy <= WALL_TOP; dy++) {
            if (passage && dy <= 2 && z > 0) b.air(x, dy, z);           // the way out to the ramp
            else if (passage && dy <= 2) b.set(x, dy, z, seal);         // the sealed way into the bunker
            else if (dy == 3 || dy == 7 || dy == WALL_TOP) b.set(x, dy, z, rust);
            // Rock showing through where the plating has rusted away.
            else b.set(x, dy, z, b.wave(x, dy, z, 4) > 0.6 ? Landscape.RUST.at(4) : iron);
        }
    }

    private static void bunkerColumn(Builder b, int x, int z, BlockState iron, BlockState rust) {
        if (z < VAULT_BACK) return;
        b.set(x, -2, z, iron);
        b.set(x, -1, z, rust);
        boolean wall = Math.abs(x) == VAULT_HALF || z == VAULT_BACK;
        for (int dy = 0; dy <= 3; dy++) {
            if (wall) b.set(x, dy, z, iron);
            else b.air(x, dy, z);
        }
        b.set(x, 4, z, iron);
    }

    /** A 2-wide stair ramp (x = -1..0) up to the dunes, with retaining walls on both sides (x = -2, 1). */
    private static void rampColumn(Builder b, int x, int z, BlockState iron, BlockState base) {
        int step = z - (int) WALL;                    // 1 at the foot of the ramp
        int top = Math.min(step, DEPTH + 1) - 1;      // height of this step
        boolean side = x == -2 || x == 1;
        for (int dy = -2; dy < top; dy++) b.set(x, dy, z, side ? iron : base);
        if (side) {
            for (int dy = top; dy <= DEPTH + 1; dy++) b.set(x, dy, z, iron);
            return;
        }
        b.set(x, top, z, Blocks.RED_SANDSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        for (int dy = top + 1; dy <= DEPTH + 4; dy++) b.air(x, dy, z);
    }

    /** Sand that has poured over the rim and piled up along the foot of the wall, clear of the doors. */
    private static void spilledSand(Builder b) {
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > FLOOR || d < 11.5 || Math.abs(x) <= 3) continue;
                int height = (int) Math.round((d - 11.5) * 1.5 * (b.wave(x, z, 5) - 0.25));
                for (int dy = 0; dy < height; dy++) b.set(x, dy, z, Landscape.RUST.at(height - 1 - dy));
            }
        }
    }

    /** An old crane gantry across the pit, with a chain and a heavy hook hanging over the middle. */
    private static void gantry(Builder b, BlockState iron, BlockState rust) {
        for (int side : new int[]{-11, 11}) {
            for (int dy = 0; dy <= 12; dy++) b.set(side, dy, 0, iron);
        }
        for (int x = -11; x <= 11; x++) b.set(x, 13, 0, rust);
        for (int dy = 8; dy <= 12; dy++) b.set(0, dy, 0, Blocks.CHAIN.defaultBlockState());
        b.set(0, 7, 0, Blocks.HEAVY_CORE.defaultBlockState());
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        b.set(-6, 12, 0, lantern);
        b.set(6, 12, 0, lantern);
    }

    /** Scrap heaps around the floor, some stacked two high, with a little clutter beside them. */
    private static void scrapHeaps(Builder b) {
        BlockState heap = Riftworks.SCRAP_HEAP.get().defaultBlockState();
        for (int k = 0; k < SCRAP_HEAPS; k++) {
            double angle = (k + b.noise(k, 1, 0) * 0.6) * Math.PI * 2 / SCRAP_HEAPS;
            double radius = 6 + b.noise(k, 2, 0) * 7;
            int x = (int) Math.round(radius * Math.cos(angle));
            int z = (int) Math.round(radius * Math.sin(angle));
            if (z == 0 && Math.abs(x) >= 10) continue;   // the crane pillars
            if (Math.abs(x) <= 1 && z >= 12) continue;   // the way to the ramp
            b.set(x, 0, z, heap);
            if (b.noise(k, 3, 0) < 0.4) b.set(x, 1, z, heap);
            if (b.noise(k, 4, 0) < 0.5) {
                BlockState clutter = b.noise(k, 5, 0) < 0.5 ? AllBlocks.ANDESITE_CASING.getDefaultState() : AllBlocks.BRASS_BLOCK.getDefaultState();
                b.set(x + 1, 0, z, clutter);
            }
        }
    }

    private static void spawnBoss(Builder b) {
        if (!b.inChunk(0, 0, 0)) return; // only the chunk holding the centre spawns it, so there is one
        ScrapColossus boss = RiftEntities.SCRAP_COLOSSUS.get().create(b.level.getLevel());
        if (boss == null) return;
        BlockPos centre = b.at(0, 0, 0);
        boss.moveTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5, 180, 0);
        boss.setDormant(true);
        b.level.addFreshEntityWithPassengers(boss);
    }
}
