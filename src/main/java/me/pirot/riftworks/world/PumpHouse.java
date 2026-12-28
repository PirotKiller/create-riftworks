package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A copper pump house on a cave floor, still steaming: a low engine room between two riveted tanks,
 * with a pipe running from one to the other over its roof. Valve Imps have moved in.
 */
final class PumpHouse implements StructureDesign {
    private static final double CLEARING = 13;
    private static final int HEIGHT = 11;
    private static final int DEPTH = 14;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Cavern.floor(context, x, z, 11, 9);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        int e = (int) CLEARING + 1;
        return new BoundingBox(o.getX() - e, o.getY() - DEPTH, o.getZ() - e, o.getX() + e, o.getY() + HEIGHT, o.getZ() + e);
    }

    @Override
    public void build(Builder b) {
        BlockState copper = AllBlocks.COPPER_CASING.getDefaultState();
        BlockState iron = AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState();
        BlockState stone = RiftBlocks.BOILER_STONE.get().defaultBlockState();
        BlockState pipe = Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState();
        Cavern.level(b, CLEARING, HEIGHT, DEPTH);
        for (int x = -4; x <= 4; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean wall = Math.abs(x) == 4 || Math.abs(z) == 3;
                boolean door = z == 3 && x == 0;
                boolean window = Math.abs(z) == 3 && Math.abs(x) == 2;
                b.set(x, -1, z, iron);
                for (int dy = 0; dy < 4; dy++) {
                    if (!wall || door && dy <= 1) b.air(x, dy, z);
                    else if (window && dy == 1) b.set(x, dy, z, Blocks.IRON_BARS.defaultBlockState());
                    else b.set(x, dy, z, dy == 0 ? stone : copper);
                }
                b.set(x, 4, z, wall ? copper : iron);
            }
        }
        tank(b, -8, copper, iron);
        tank(b, 8, copper, iron);
        // The pipe over the roof, tank to tank.
        for (int x = -8; x <= 8; x++) b.set(x, 7, 0, pipe);
        for (int dy = 5; dy <= 6; dy++) b.set(0, dy, 0, pipe);
        // The firebox: a fire under a grate in the middle of the floor.
        b.set(0, -2, 0, stone);
        b.set(0, -1, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, true));
        b.set(0, 0, 0, Blocks.WAXED_COPPER_GRATE.defaultBlockState());
        b.set(-3, 0, 2, Blocks.LANTERN.defaultBlockState());
        b.set(3, 0, 2, Blocks.LANTERN.defaultBlockState());
        b.chest(3, 0, -2, Direction.SOUTH, "steam_ruin");
        b.spawner(-3, 0, -2, RiftEntities.VALVE_IMP.get());
    }

    /** A riveted upright tank, five blocks across. */
    private static void tank(Builder b, int cx, BlockState copper, BlockState iron) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                for (int dy = 0; dy <= 6; dy++) b.set(cx + x, dy, z, dy % 3 == 0 ? iron : copper);
            }
        }
    }
}
