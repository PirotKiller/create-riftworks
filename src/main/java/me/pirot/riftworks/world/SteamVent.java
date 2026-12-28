package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A weathered copper exhaust stack on a casing base, venting a tall plume of steam (campfire smoke).
 * The ground has built up around its foot, with the gearwork showing through where it has cracked.
 */
final class SteamVent implements StructureDesign {
    private static final int BANK = 6;

    private static int height(long seed) {
        return 5 + RandomSource.create(seed).nextInt(4);
    }

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 12, 3, 8);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        return new BoundingBox(o.getX() - BANK - 1, o.getY() - 10, o.getZ() - BANK - 1,
                o.getX() + BANK + 1, o.getY() + height(seed), o.getZ() + BANK + 1);
    }

    @Override
    public void build(Builder b) {
        int height = height(b.seed);
        Landscape.Shape foot = Landscape.box(-1, -1, 1, 1);
        Landscape land = new Landscape(b, Landscape.CLOCKWORK, BANK)
                .part(foot, 0, 0, 0).shape()
                .mound(foot, 4, 1.4);
        b.eachColumn((x, z) -> {
            // Cracked ground around the vent.
            double t = foot.distance(x, z);
            if (t > 0 && t <= 5 && b.wave(x, z, 2) > 0.45 + 0.08 * t) b.set(x, land.surface(x, z) - 1, z, Landscape.CLOCKWORK.at(1));
        });
        BlockState casing = AllBlocks.COPPER_CASING.getDefaultState();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                b.set(dx, -1, dz, casing);
                // A cross-shaped collar around the foot of the stack.
                if ((dx == 0) != (dz == 0)) b.set(dx, 0, dz, casing);
            }
        }
        for (int dy = 0; dy < height; dy++) {
            b.set(0, dy, 0, dy % 3 == 2 ? Blocks.WAXED_WEATHERED_COPPER_GRATE.defaultBlockState()
                    : Blocks.WAXED_WEATHERED_COPPER.defaultBlockState());
        }
        // A signal campfire's smoke rises high enough to read as a steam plume.
        b.set(0, height, 0, Blocks.CAMPFIRE.defaultBlockState()
                .setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, true));
    }
}
