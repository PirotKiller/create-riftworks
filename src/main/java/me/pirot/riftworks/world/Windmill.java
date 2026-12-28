package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * An abandoned windmill on a sky island: a round cloudstone tower with a plank cap and four big
 * canvas sails, some of them torn. A ladder inside goes up to the miller's
 * loft. A Sky Trader has set up shop on the ground floor.
 */
final class Windmill implements StructureDesign {
    private static final int TOWER = 14;
    private static final int LOFT = 8;
    private static final int AXLE = 11;
    private static final int SAIL_Z = 6;
    private static final int BLADE = 9;
    private static final int BANK = 7;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 32, 6, 9);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        int e = 4 + BANK;
        return new BoundingBox(o.getX() - e, o.getY() - 14, o.getZ() - e, o.getX() + e, o.getY() + AXLE + BLADE + 1, o.getZ() + e);
    }

    private static double radius(int dy) {
        return 4.3 - dy * 0.07;
    }

    @Override
    public void build(Builder b) {
        BlockState stone = RiftBlocks.CLOUDSTONE.get().defaultBlockState();
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState dark = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState beam = Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
        Landscape.Shape foot = Landscape.circle(0, 0, 4.3);
        new Landscape(b, Landscape.SKYWORKS, BANK)
                .part(foot, 0, 1, 1.2)
                .part(Landscape.box(5, -1, 6, 1), 0, 0, 0) // the doorstep
                // Room for the sails to have turned.
                .part(Landscape.box(-BLADE, SAIL_Z, BLADE, SAIL_Z), Landscape.ANY_LOW, 1, 0)
                .shape();
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                double d = Math.hypot(x, z);
                if (d <= radius(0)) b.set(x, -1, z, planks);
                for (int dy = 0; dy < TOWER; dy++) {
                    double r = radius(dy);
                    if (d > r) continue;
                    if (d <= r - 1.1) {
                        if (dy == LOFT - 1 && !(x == -2 && z == 0)) b.set(x, dy, z, planks);
                        else b.air(x, dy, z);
                    } else if (x > 0 && z == 0 && dy <= 1) b.air(x, dy, z); // the door faces east, away from the sails
                    else if ((dy == 4 || dy == LOFT + 2) && x == 0 && z < 0) b.set(x, dy, z, Blocks.GLASS.defaultBlockState());
                    else b.set(x, dy, z, dy == LOFT - 1 ? dark : stone);
                }
                // The cap: a low cone overhanging the tower by a little.
                int cap = (int) Math.ceil(4.6 - d);
                for (int dy = 0; dy < cap; dy++) b.set(x, TOWER + dy, z, dark);
            }
        }
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int dy = 0; dy < LOFT; dy++) {
            b.set(-3, dy, 0, stone); // something for the ladder to hang on all the way up
            b.set(-2, dy, 0, ladder);
        }
        sails(b, beam);
        b.set(0, 0, 0, Blocks.GRINDSTONE.defaultBlockState());
        b.set(1, 0, 2, Blocks.HAY_BLOCK.defaultBlockState());
        b.set(2, 0, 1, Blocks.HAY_BLOCK.defaultBlockState());
        b.set(0, LOFT - 2, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        b.set(1, LOFT, -1, Blocks.LANTERN.defaultBlockState());
        b.chest(1, LOFT, 1, Direction.WEST, "sky_ruin");
        b.resident(1, 0, 0, RiftEntities.SKY_TRADER.get(), 9);
    }

    /** Four blades on an axle: a wooden arm with canvas along one side of it, torn away towards the tip. */
    private static void sails(Builder b, BlockState beam) {
        BlockState brass = AllBlocks.BRASS_CASING.getDefaultState();
        BlockState canvas = Blocks.WHITE_WOOL.defaultBlockState();
        for (int z = 2; z <= SAIL_Z; z++) b.set(0, AXLE, z, brass);
        int[][] arms = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
        for (int k = 0; k < 4; k++) {
            int ax = arms[k][0], ay = arms[k][1];
            int whole = 4 + (int) (b.noise(k, 71, 0) * 6); // how far out the canvas is still whole
            for (int r = 1; r <= BLADE; r++) {
                b.set(ax * r, AXLE + ay * r, SAIL_Z, beam);
                if (r < 3 || r > whole) continue;
                for (int w = 1; w <= 2; w++) b.set(ax * r + ay * w, AXLE + ay * r - ax * w, SAIL_Z, canvas);
            }
        }
    }
}
