package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * The top of a buried factory: three brick chimneys, each broken off at its own height, over the
 * crumbling walls of a furnace hall that the dunes are slowly filling.
 */
final class Smokestacks implements StructureDesign {
    private static final int HALF_X = 10;
    private static final int HALF_Z = 6;
    private static final int BANK = 10;
    /** x, z, radius, height of each chimney. */
    private static final int[][] STACKS = {{-6, -2, 3, 21}, {1, -3, 2, 14}, {7, -2, 2, 9}};

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 24, 10, 14);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        return new BoundingBox(o.getX() - HALF_X - BANK, o.getY() - 20, o.getZ() - HALF_Z - BANK,
                o.getX() + HALF_X + BANK, o.getY() + 23, o.getZ() + HALF_Z + BANK);
    }

    @Override
    public void build(Builder b) {
        BlockState rust = AllBlocks.WEATHERED_IRON_BLOCK.getDefaultState();
        BlockState scrap = Riftworks.SCRAP_HEAP.get().defaultBlockState();
        BlockState sand = Landscape.RUST.at(0);
        Landscape.Shape hall = Landscape.box(-HALF_X, -HALF_Z, HALF_X, HALF_Z);
        new Landscape(b, Landscape.RUST, BANK)
                .part(hall, 0, 2, 2.2)
                .part(Landscape.box(-1, HALF_Z + 1, 1, HALF_Z + 2), 0, 0, 0) // the way in
                .shape()
                .scatter(hall, 8, 0.08, Blocks.BRICKS.defaultBlockState(), rust, scrap);
        for (int x = -HALF_X; x <= HALF_X; x++) {
            for (int z = -HALF_Z; z <= HALF_Z; z++) {
                boolean wall = Math.abs(x) == HALF_X || Math.abs(z) == HALF_Z;
                b.set(x, -2, z, Landscape.RUST.at(1)); // so the sand above has something to lie on
                b.set(x, -1, z, b.wave(x, z, 3) > 0.62 ? sand : rust);
                // Walls of uneven height, so nothing is left hanging.
                int height = !wall || z == HALF_Z && Math.abs(x) <= 1 ? 0 : 1 + (int) (b.wave(x, z, 4) * 6);
                for (int dy = 0; dy < 7; dy++) {
                    if (dy < height) b.set(x, dy, z, brick(b, x, dy, z));
                    else b.air(x, dy, z);
                }
                // Dunes creeping in along the walls.
                int drift = wall ? 0 : (int) Math.round(3 * (b.wave(x + 90, z, 5) - 0.62) * Math.max(0, 6 - Math.min(HALF_X - Math.abs(x), HALF_Z - Math.abs(z))));
                if (z < HALF_Z - 1 || Math.abs(x) > 2) for (int dy = 0; dy < drift; dy++) b.set(x, dy, z, sand);
            }
        }
        for (int[] s : STACKS) stack(b, s[0], s[1], s[2], s[3]);
        for (int[] at : new int[][]{{8, 3}, {8, 4}, {7, 4}, {-9, 4}}) {
            b.set(at[0], 0, at[1], scrap);
        }
        b.set(8, 1, 4, scrap);
        b.air(-4, 0, 3);
        b.set(-4, 0, 3, Blocks.LANTERN.defaultBlockState());
        b.chest(4, 0, 2, Direction.SOUTH, "rust_ruin");
        b.spawner(0, 0, 1, RiftEntities.RUST_MITE.get());
    }

    private static BlockState brick(Builder b, int x, int dy, int z) {
        double n = b.wave(x, dy, z, 3);
        return n > 0.68 ? Blocks.BROWN_TERRACOTTA.defaultBlockState()
                : n < 0.25 ? RiftBlocks.RUSTROCK.get().defaultBlockState() : Blocks.BRICKS.defaultBlockState();
    }

    /** A hollow round chimney with iron bands, its broken rim higher on one side. A hearth opens to the south. */
    private static void stack(Builder b, int cx, int cz, int radius, int height) {
        double lean = b.noise(cx, 91, cz) * Math.PI * 2;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.hypot(x, z);
                if (d > radius + 0.4) continue;
                boolean shell = d > radius - 0.7;
                double tilt = (x * Math.cos(lean) + z * Math.sin(lean)) / radius;
                int top = height - 2 + (int) Math.round(tilt * 2);
                b.set(cx + x, -1, cz + z, Blocks.BRICKS.defaultBlockState());
                for (int dy = 0; dy < height + 1; dy++) {
                    boolean hearth = x == 0 && z > 0 && dy <= 1;
                    if (!shell || hearth || dy >= top) b.air(cx + x, dy, cz + z);
                    else b.set(cx + x, dy, cz + z, dy % 6 == 5 ? AllBlocks.WEATHERED_IRON_BLOCK.getDefaultState() : brick(b, cx + x, dy, cz + z));
                }
            }
        }
        b.set(cx, 0, cz, Blocks.COAL_BLOCK.defaultBlockState());
    }
}
