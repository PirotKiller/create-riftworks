package me.pirot.riftworks.world;

import me.pirot.riftworks.RiftBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A natural wonder of the Steam Depths: stepped terraces of ashen basalt around a hot spring, with
 * vents breathing steam down the slopes and spires of pressure crystal standing round it.
 */
final class GeyserTerrace implements StructureDesign {
    private static final double RADIUS = 12;
    private static final int HEIGHT = 11;
    private static final int DEPTH = 14;
    private static final int TOP = 4;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Cavern.floor(context, x, z, 10, 9);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        int e = (int) RADIUS + 1;
        return new BoundingBox(o.getX() - e, o.getY() - DEPTH, o.getZ() - e, o.getX() + e, o.getY() + HEIGHT, o.getZ() + e);
    }

    @Override
    public void build(Builder b) {
        BlockState basalt = RiftBlocks.ASHEN_BASALT.get().defaultBlockState();
        BlockState crystal = RiftBlocks.PRESSURE_CRYSTAL_ORE.get().defaultBlockState();
        BlockState rim = Blocks.SMOOTH_BASALT.defaultBlockState();
        Cavern.level(b, RADIUS, HEIGHT, DEPTH);
        b.eachColumn((x, z) -> {
            double d = Math.hypot(x, z);
            if (d <= 2.3) {
                // The spring, held in by the rim around it.
                for (int dy = 0; dy < TOP - 2; dy++) b.set(x, dy, z, basalt);
                b.set(x, TOP - 2, z, d < 1 ? Blocks.MAGMA_BLOCK.defaultBlockState() : basalt);
                b.set(x, TOP - 1, z, Blocks.WATER.defaultBlockState());
                return;
            }
            int height = height(b, x, z);
            for (int dy = 0; dy < height; dy++) {
                boolean lip = dy == height - 1 && (d <= 3.8 || b.wave(x, z, 3) > 0.6);
                b.set(x, dy, z, lip ? rim : basalt);
            }
            if (height > 0 && d > 3.8 && b.noise(x, 61, z) < 0.09) b.set(x, height - 1, z, RiftBlocks.STEAM_VENT.get().defaultBlockState());
        });
        for (int k = 0; k < 6; k++) {
            double angle = (k + b.noise(k, 62, 0) * 0.6) * Math.PI / 3;
            int sx = (int) Math.round(Math.cos(angle) * 8.5);
            int sz = (int) Math.round(Math.sin(angle) * 8.5);
            int tall = 2 + (int) (b.noise(k, 63, 0) * 4);
            for (int dy = 0; dy < tall; dy++) b.set(sx, dy, sz, crystal);
            b.set(sx + 1, 0, sz, crystal);
            if (tall > 3) b.set(sx, 0, sz + 1, crystal);
        }
        b.chest(0, height(b, 0, 6), 6, Direction.SOUTH, "steam_ruin");
    }

    /** The terraces' height at a column: a full rim round the spring, then uneven steps down to the floor. */
    private static int height(Builder b, int x, int z) {
        double d = Math.hypot(x, z);
        if (d <= 3.8) return TOP;
        return Math.max(0, (int) Math.ceil(TOP - (d - 3.8) * (0.6 + 0.35 * b.wave(x, z, 5))));
    }
}
