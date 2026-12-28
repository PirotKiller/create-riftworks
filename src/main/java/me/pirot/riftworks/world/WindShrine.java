package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A ring of weathered cloudstone pillars around a glowing altar. Where two neighbours still stand at
 * full height a lintel joins them; the rest have broken off, and turf has crept over the floor.
 * Two Wind Monks still tend it.
 */
final class WindShrine implements StructureDesign {
    private static final int PILLARS = 8;
    private static final double RING = 8;
    private static final int TALL = 7;
    private static final int BANK = 7;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 32, 9, 10);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        int e = 10 + BANK;
        return new BoundingBox(o.getX() - e, o.getY() - 14, o.getZ() - e, o.getX() + e, o.getY() + 12, o.getZ() + e);
    }

    private static int pillarX(int k) {
        return (int) Math.round(RING * Math.cos((k + 0.5) * 2 * Math.PI / PILLARS));
    }

    private static int pillarZ(int k) {
        return (int) Math.round(RING * Math.sin((k + 0.5) * 2 * Math.PI / PILLARS));
    }

    /** At least two neighbours, picked by the seed, always stand; the others may be stumps. */
    private static int pillarHeight(Builder b, int k) {
        k = Math.floorMod(k, PILLARS);
        int kept = (int) (b.noise(0, 81, 0) * PILLARS);
        if (k == kept || k == (kept + 1) % PILLARS || b.noise(k, 82, 0) < 0.45) return TALL;
        return 1 + (int) (b.noise(k, 83, 0) * 5);
    }

    @Override
    public void build(Builder b) {
        BlockState stone = RiftBlocks.CLOUDSTONE.get().defaultBlockState();
        BlockState carved = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
        BlockState step = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        Landscape.Shape floor = Landscape.circle(0, 0, 10);
        Landscape land = new Landscape(b, Landscape.SKYWORKS, BANK).part(floor, 0, 0, 0).shape().scatter(floor, 6, 0.06, stone, step);
        b.eachColumn((x, z) -> {
            double d = Math.hypot(x, z);
            if (d > 9.5 || land.surface(x, z) == Landscape.VOID) return;
            if (b.wave(x, z, 4) + d * 0.02 < 0.62) b.set(x, -1, z, Math.abs(d - 5) < 0.6 ? step : stone);
            for (int dy = 0; dy < 10; dy++) b.clear(x, dy, z);
        });
        for (int k = 0; k < PILLARS; k++) {
            int height = pillarHeight(b, k);
            b.footing(pillarX(k), -1, pillarZ(k), stone, 12);
            for (int dy = 0; dy < height; dy++) b.set(pillarX(k), dy, pillarZ(k), dy == 0 || dy == TALL - 1 ? carved : stone);
            if (height == TALL && pillarHeight(b, k + 1) == TALL) lintel(b, k, stone);
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) + Math.abs(z) <= 3) b.set(x, 0, z, step);
            }
        }
        b.set(0, 1, 0, AllBlocks.BRASS_CASING.getDefaultState());
        b.set(0, 2, 0, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        b.chest(0, 1, -1, Direction.NORTH, "sky_ruin");
        b.resident(4, 0, 0, RiftEntities.WIND_MONK.get(), 8);
        b.resident(-4, 0, 0, RiftEntities.WIND_MONK.get(), 8);
    }

    /** A beam from one pillar's top to the next, stepping one way at a time so it holds together. */
    private static void lintel(Builder b, int k, BlockState stone) {
        int x = pillarX(k), z = pillarZ(k);
        int tx = pillarX((k + 1) % PILLARS), tz = pillarZ((k + 1) % PILLARS);
        b.set(x, TALL, z, stone);
        while (x != tx || z != tz) {
            if (Math.abs(tx - x) >= Math.abs(tz - z)) x += Integer.signum(tx - x);
            else z += Integer.signum(tz - z);
            b.set(x, TALL, z, stone);
        }
    }
}
