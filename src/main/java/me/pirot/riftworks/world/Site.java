package me.pirot.riftworks.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

/** Finds solid, reasonably flat ground for a structure, so it never ends up over a void or hanging off a slope. */
final class Site {
    private static final int GOOD_ENOUGH = 3;

    private Site() {}

    /** First air block above the ground, or null over open void. */
    @Nullable
    private static Integer height(Structure.GenerationContext context, int x, int z) {
        int y = context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
        return y <= context.heightAccessor().getMinBuildHeight() + 4 ? null : y;
    }

    /**
     * The flattest spot within {@code search} blocks where a structure reaching {@code reach} blocks
     * from its centre has ground under all of it, at that ground's mean height. Null if there is
     * none, or if the best one still rises and falls by more than {@code maxRelief}.
     */
    @Nullable
    static BlockPos flattest(Structure.GenerationContext context, int x, int z, int search, int reach, int maxRelief) {
        BlockPos best = null;
        int bestRelief = maxRelief + 1;
        // Nearest first, so a flat spot at the centre wins without looking further.
        int[][] offsets = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1},
                {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, 2}, {2, -2}, {-2, -2}};
        for (int[] offset : offsets) {
            BlockPos spot = new BlockPos(x + offset[0] * search / 2, 0, z + offset[1] * search / 2);
            int[] levels = levels(context, spot, reach);
            if (levels == null || levels[0] >= bestRelief) continue;
            bestRelief = levels[0];
            best = spot.atY(levels[1]);
            if (bestRelief <= GOOD_ENOUGH) break;
        }
        return best;
    }

    /** {relief, mean height} over the centre and a ring around it, or null if any of it is void. */
    @Nullable
    private static int[] levels(Structure.GenerationContext context, BlockPos spot, int reach) {
        int diagonal = Math.round(reach * 0.7f);
        int[][] samples = {{0, 0}, {reach, 0}, {-reach, 0}, {0, reach}, {0, -reach},
                {diagonal, diagonal}, {-diagonal, diagonal}, {diagonal, -diagonal}, {-diagonal, -diagonal}};
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        int sum = 0;
        for (int[] s : samples) {
            Integer y = height(context, spot.getX() + s[0], spot.getZ() + s[1]);
            if (y == null) return null;
            min = Math.min(min, y);
            max = Math.max(max, y);
            sum += y;
        }
        return new int[]{max - min, Math.round(sum / (float) samples.length)};
    }
}
