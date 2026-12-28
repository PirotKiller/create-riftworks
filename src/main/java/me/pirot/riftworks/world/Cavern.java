package me.pirot.riftworks.world;

import me.pirot.riftworks.RiftBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

/** Finds and prepares cave floors in the Steam Depths, where the surface height says nothing useful. */
final class Cavern {
    private static final int LOWEST = 33;    // just above the lakes
    private static final int HIGHEST = 84;
    private static final int[][] AROUND = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private Cavern() {}

    /**
     * A dry cave floor near a column with {@code headroom} blocks of open air over it, which carries on
     * at about the same level {@code reach} blocks away on at least three sides. Null if there is none.
     */
    @Nullable
    static BlockPos floor(Structure.GenerationContext context, int x, int z, int reach, int headroom) {
        for (int ring = 0; ring <= 3; ring++) {
            for (int i = 0; i < (ring == 0 ? 1 : 8); i++) {
                double angle = i * Math.PI / 4;
                int cx = x + (int) Math.round(Math.cos(angle) * ring * 9);
                int cz = z + (int) Math.round(Math.sin(angle) * ring * 9);
                NoiseColumn middle = column(context, cx, cz);
                for (int y = LOWEST; y <= HIGHEST; y++) {
                    if (!floorAt(middle, y, headroom)) continue;
                    int sides = 0;
                    for (int[] side : AROUND) {
                        NoiseColumn edge = column(context, cx + side[0] * reach, cz + side[1] * reach);
                        for (int dy = -3; dy <= 3; dy++) {
                            if (y + dy < LOWEST || !floorAt(edge, y + dy, 4)) continue;
                            sides++;
                            break;
                        }
                    }
                    if (sides >= 3) return new BlockPos(cx, y, cz);
                }
            }
        }
        return null;
    }

    private static NoiseColumn column(Structure.GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseColumn(x, z, context.heightAccessor(), context.randomState());
    }

    /** Whether y is the first open block above a floor. */
    private static boolean floorAt(NoiseColumn column, int y, int headroom) {
        if (!column.getBlock(y - 1).isSolid()) return false;
        for (int up = 0; up < headroom; up++) {
            if (!column.getBlock(y + up).isAir()) return false;
        }
        return true;
    }

    /**
     * Levels a round floor at dy 0 and opens the cave above it: hollows are filled with rough rock,
     * and rock in the way is cut to a vault that comes down to the floor's edge.
     */
    static void level(Builder b, double radius, int height, int depth) {
        b.eachColumn((x, z) -> {
            double d = Math.hypot(x, z) + (b.wave(x, z, 4) - 0.5) * 2;
            if (d > radius) return;
            int roof = 2 + (int) Math.round((height - 2) * Math.sqrt(1 - d / radius * (d / radius)));
            for (int dy = 0; dy < roof; dy++) b.clear(x, dy, z);
            for (int dy = -1; dy > -depth && b.open(x, dy, z); dy--) b.set(x, dy, z, rock(b, x, dy, z));
            b.set(x, -1, z, RiftBlocks.ASHEN_BASALT.get().defaultBlockState());
        });
    }

    static BlockState rock(Builder b, int x, int dy, int z) {
        return (b.wave(x, dy, z, 4) > 0.6 ? RiftBlocks.ASHEN_BASALT : RiftBlocks.BOILER_STONE).get().defaultBlockState();
    }
}
