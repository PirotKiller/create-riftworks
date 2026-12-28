package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A square brass clock tower whose clock stopped long ago. A Tinker keeps its workshop at the bottom,
 * with two Clockwork Guards at the door. A ladder inside the west wall climbs to the clock room, where
 * a chest stands behind the four faces.
 */
final class ClockTower implements StructureDesign {
    private static final int HALF = 4;
    private static final int LOFT = 11;     // surface of the clock room's floor
    private static final int EAVES = 19;
    private static final int BANK = 9;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 24, 6, 12);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        int e = HALF + BANK;
        return new BoundingBox(o.getX() - e, o.getY() - 18, o.getZ() - e, o.getX() + e, o.getY() + EAVES + 8, o.getZ() + e);
    }

    @Override
    public void build(Builder b) {
        BlockState brass = AllBlocks.BRASS_CASING.getDefaultState();
        BlockState stone = RiftBlocks.FOUNDRY_STONE.get().defaultBlockState();
        BlockState floor = AllBlocks.ANDESITE_CASING.getDefaultState();
        BlockState copper = Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState();
        Landscape.Shape walls = Landscape.box(-HALF, -HALF, HALF, HALF);
        new Landscape(b, Landscape.CLOCKWORK, BANK)
                .part(walls, 0, 2, 1.5)
                .part(Landscape.box(-1, HALF + 1, 1, HALF + 2), 0, 0, 0) // the doorstep
                .shape()
                .scatter(walls, 7, 0.07, brass, stone, copper);
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                boolean corner = Math.abs(x) == HALF && Math.abs(z) == HALF;
                boolean wall = Math.abs(x) == HALF || Math.abs(z) == HALF;
                b.set(x, -1, z, floor);
                for (int dy = 0; dy < EAVES; dy++) {
                    if (!wall) b.air(x, dy, z);
                    else if (z == HALF && x == 0 && dy <= 1) b.air(x, dy, z); // the door
                    else if (slit(x, dy, z)) b.set(x, dy, z, Blocks.IRON_BARS.defaultBlockState());
                    else b.set(x, dy, z, corner || dy < 3 || dy == LOFT - 1 ? stone : b.wave(x, dy, z, 3) > 0.7 ? floor : brass);
                }
                if (!wall && !(x == -HALF + 1 && z == 0)) {
                    b.set(x, LOFT - 1, z, floor);
                    if (Math.abs(x) + Math.abs(z) > 1) b.set(x, 5, z, floor); // the landing halfway, open in the middle
                }
                // A stepped roof coming to a point.
                int in = HALF + 1 - Math.max(Math.abs(x), Math.abs(z));
                for (int dy = 0; dy < in; dy++) b.set(x, EAVES + dy, z, copper);
            }
        }
        b.set(0, EAVES + HALF + 1, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
        for (Direction side : Direction.Plane.HORIZONTAL) face(b, side);
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int dy = 0; dy < LOFT; dy++) b.set(-HALF + 1, dy, 0, ladder);
        b.chest(2, LOFT, -2, Direction.SOUTH, "clockwork_ruin");
        b.set(2, LOFT, 2, Blocks.LANTERN.defaultBlockState());
        b.set(2, 0, -2, Blocks.LANTERN.defaultBlockState());
        b.set(-2, 0, 2, Blocks.SMITHING_TABLE.defaultBlockState());
        b.resident(1, 0, 1, RiftEntities.TINKER.get(), 8);
        b.resident(-1, 0, HALF + 2, RiftEntities.CLOCKWORK_GUARD.get(), 12);
        b.resident(1, 0, HALF + 2, RiftEntities.CLOCKWORK_GUARD.get(), 12);
    }

    private static boolean slit(int x, int dy, int z) {
        return (dy == 3 || dy == 8) && (x == 0 || z == 0) && !(z == 0 && x < 0);
    }

    /** A round quartz dial, five blocks across, standing one block proud of the wall. Each stopped at its own time. */
    private static void face(Builder b, Direction side) {
        Direction right = side.getClockWise();
        int middle = LOFT + 4;
        for (int u = -2; u <= 2; u++) {
            for (int v = -2; v <= 2; v++) {
                if (Math.abs(u) == 2 && Math.abs(v) == 2) continue;
                b.set(side.getStepX() * (HALF + 1) + right.getStepX() * u, middle + v,
                        side.getStepZ() * (HALF + 1) + right.getStepZ() * u, Blocks.SMOOTH_QUARTZ.defaultBlockState());
            }
        }
        int hour = (int) (b.noise(side.ordinal(), 41, 0) * 4);
        int[][] hands = {{0, 0}, {0, 1}, {new int[]{1, -1, 0, 1}[hour], new int[]{0, 0, -1, 1}[hour]}};
        for (int[] at : hands) {
            b.set(side.getStepX() * (HALF + 1) + right.getStepX() * at[0], middle + at[1],
                    side.getStepZ() * (HALF + 1) + right.getStepZ() * at[0], Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        }
    }
}
