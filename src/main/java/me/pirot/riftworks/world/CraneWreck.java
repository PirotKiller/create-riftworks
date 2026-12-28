package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A rusted tower crane still holding its last load: a lattice mast with a cab halfway up the ladder,
 * a jib with a chain hanging from it, and a copper shipping crate half buried in the sand below.
 * Scavengers have claimed the crate, and the chest in it.
 */
final class CraneWreck implements StructureDesign {
    private static final int MAST = 18;
    private static final int JIB = 15;
    private static final int TAIL = 6;
    private static final int LOAD_X = 11;
    private static final int BANK = 8;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 24, 11, 14);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        return new BoundingBox(o.getX() - 3 - BANK, o.getY() - 20, o.getZ() - 3 - BANK,
                o.getX() + JIB + BANK, o.getY() + MAST + 6, o.getZ() + 3 + BANK);
    }

    @Override
    public void build(Builder b) {
        BlockState rust = AllBlocks.WEATHERED_IRON_BLOCK.getDefaultState();
        BlockState iron = AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState();
        BlockState crate = Blocks.WAXED_EXPOSED_CUT_COPPER.defaultBlockState();
        Landscape.Shape foot = Landscape.box(-2, -2, 2, 2);
        Landscape.Shape load = Landscape.box(LOAD_X - 3, -2, LOAD_X + 3, 2);
        new Landscape(b, Landscape.RUST, BANK)
                .part(foot, 0, 1, 1)
                .part(load, 0, 2, 1.8)
                .part(Landscape.box(LOAD_X - 1, 3, LOAD_X + 1, 4), 0, 0, 0) // the crate's open end
                .shape()
                .scatter(foot, 7, 0.08, rust, iron, Landscape.RUST.at(4));

        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) b.set(x, -1, z, iron);
        for (int dy = 0; dy <= MAST; dy++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    boolean corner = x != 0 && z != 0;
                    boolean brace = dy % 4 == 3 && (x != 0 || z != 0);
                    if (corner || brace) b.set(x, dy, z, b.noise(x, dy, z) < 0.3 ? iron : rust);
                    else if (dy < MAST) b.air(x, dy, z);
                }
            }
        }
        // The back of the mast carries the ladder up to the jib.
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int dy = 0; dy <= MAST; dy++) {
            b.set(0, dy, -1, rust);
            b.set(0, dy, 0, ladder);
        }
        // The jib, its last few blocks drooping, and the counterweight behind.
        for (int x = -TAIL; x <= JIB; x++) {
            if (x == 0) continue;
            int sag = x > 12 ? x - 12 : 0;
            for (int s = Math.max(0, sag - 1); s <= sag; s++) b.set(x, MAST - s, 0, rust);
            if (Math.abs(x) <= 10 && x % 3 == 0 && x > -TAIL) b.set(x, MAST + 1, 0, iron);
        }
        for (int dy = 1; dy <= 3; dy++) b.set(0, MAST + dy, -1, iron);
        for (int x = -TAIL; x <= -TAIL + 1; x++) for (int z = -1; z <= 1; z++) for (int dy = -2; dy <= 0; dy++) b.set(x, MAST + dy, z, iron);

        // The load: a crate five wide, open at one end, with the chain still on it.
        for (int x = LOAD_X - 2; x <= LOAD_X + 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean wall = Math.abs(x - LOAD_X) == 2 || z == -2;
                b.set(x, -1, z, iron);
                for (int dy = 0; dy < 3; dy++) {
                    if (wall) b.set(x, dy, z, crate);
                    else b.air(x, dy, z);
                }
                b.set(x, 3, z, crate);
            }
        }
        for (int dy = 4; dy < MAST; dy++) b.set(LOAD_X, dy, 0, Blocks.CHAIN.defaultBlockState());
        b.set(LOAD_X + 1, 0, 1, Blocks.LANTERN.defaultBlockState());
        b.chest(LOAD_X, 0, -1, Direction.SOUTH, "rust_ruin");
        b.resident(LOAD_X - 1, 0, 3, RiftEntities.SCAVENGER.get(), 9);
        b.resident(LOAD_X + 1, 0, 4, RiftEntities.SCAVENGER.get(), 9);
    }
}
