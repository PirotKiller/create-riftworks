package me.pirot.riftworks.world;

import me.pirot.riftworks.RiftBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Shapes the ground around a structure so it looks like part of the land. Each {@link #part} of the
 * structure says how low and how high the ground may be where it meets it; further out the ground is
 * allowed to stray more and more, until it is the untouched terrain. That fills the gap under the
 * downhill side, cuts a sloping bank on the uphill side, and leaves everything else alone.
 *
 * <p>Use it before placing the structure's own blocks. Heights are "surface" heights relative to the
 * origin: the first air block above the ground, so a floor whose blocks are at dy -1 has surface 0.
 * It works on the ground's top surface, so it is for the open realms, not the cave world.
 */
final class Landscape {
    /** The layers a realm's surface is made of: one top block, three under it, then the base rock. */
    record Palette(Supplier<? extends Block> top, Supplier<? extends Block> under, Supplier<? extends Block> base) {
        /** The block at a depth below the surface, 0 being the top one. */
        BlockState at(int depth) {
            return (depth == 0 ? top : depth <= 3 ? under : base).get().defaultBlockState();
        }
    }

    static final Palette CLOCKWORK = new Palette(RiftBlocks.CLOCKWORK_PLATE, RiftBlocks.GEARWORK, RiftBlocks.FOUNDRY_STONE);
    static final Palette SKYWORKS = new Palette(RiftBlocks.AETHER_TURF, RiftBlocks.CLOUD_SOIL, RiftBlocks.CLOUDSTONE);
    static final Palette RUST = new Palette(RiftBlocks.RUST_SAND, RiftBlocks.RUST_SANDSTONE, RiftBlocks.RUSTROCK);

    /** No lower or upper limit on the ground beside a part. */
    static final int ANY_LOW = -1000;
    static final int ANY_HIGH = 1000;
    /** {@link #surface} of a column with no ground at all (open void). */
    static final int VOID = Integer.MIN_VALUE;

    /** Distance from a column to a footprint, seen from above; 0 inside it. */
    interface Shape {
        double distance(int x, int z);
    }

    static Shape circle(double cx, double cz, double radius) {
        return (x, z) -> Math.max(0, Math.hypot(x - cx, z - cz) - radius);
    }

    static Shape box(int x0, int z0, int x1, int z1) {
        return (x, z) -> Math.hypot(Math.max(0, Math.max(x0 - x, x - x1)), Math.max(0, Math.max(z0 - z, z - z1)));
    }

    private record Part(Shape shape, double low, double high, double drift) {
        /** A part with one exact ground level is a way in or out, which nothing may block. */
        boolean walkway() {
            return low == high;
        }
    }

    private final Builder b;
    private final Palette palette;
    private final int margin;
    private final List<Part> parts = new ArrayList<>();
    private final int[] surfaces = new int[256];

    /** @param margin how many blocks around the parts may be reshaped; the design's bounds must include it */
    Landscape(Builder b, Palette palette, int margin) {
        this.b = b;
        this.palette = palette;
        this.margin = margin;
        b.eachColumn((x, z) -> surfaces[index(x, z)] = b.groundAt(x, z));
    }

    /**
     * Keeps the ground beside (and under) a footprint between two heights.
     *
     * @param drift how much higher than {@code low} the ground may be heaped up here and there
     */
    Landscape part(Shape shape, int low, int high, double drift) {
        parts.add(new Part(shape, low, high, drift));
        return this;
    }

    /** Reshapes the ground to fit the parts. Where two parts disagree the lower limit on height wins, so ways in stay open. */
    Landscape shape() {
        b.eachColumn((x, z) -> {
            int natural = surface(x, z);
            if (natural == VOID) return;
            double low = Double.NEGATIVE_INFINITY;
            double high = Double.POSITIVE_INFINITY;
            for (Part part : parts) {
                double t = part.shape.distance(x, z);
                if (t > margin) continue;
                // Gentle at first, steeper further out, and a little uneven so it doesn't look machined.
                double stray = 0.5 * t + 0.05 * t * t + (b.wave(x, z, 5) - 0.5) * Math.min(t, 4) * 0.6;
                low = Math.max(low, part.low - stray + part.drift * b.wave(x + 71, z - 37, 4));
                high = Math.min(high, part.high + stray);
            }
            if (low == Double.NEGATIVE_INFINITY && high == Double.POSITIVE_INFINITY) return;
            level(x, z, (int) Math.round(Math.min(Math.max(natural, low), high)));
        });
        return this;
    }

    /** Heaps ground up over a footprint, sloping off over {@code reach} blocks; a negative height digs a hollow. */
    Landscape mound(Shape shape, double reach, double height) {
        b.eachColumn((x, z) -> {
            int natural = surface(x, z);
            double t = shape.distance(x, z);
            if (natural == VOID || t >= reach) return;
            double slope = 1 - t / reach;
            level(x, z, natural + (int) Math.round(height * slope * (0.7 + 0.6 * b.wave(x, z, 3))));
        });
        return this;
    }

    /** Half-buries loose blocks around a footprint, fewer further away. Leaves walkways clear. */
    Landscape scatter(Shape shape, double reach, double chance, BlockState... debris) {
        b.eachColumn((x, z) -> {
            int y = surface(x, z);
            double t = shape.distance(x, z);
            if (y == VOID || t < 1 || t > reach || b.noise(x, 977, z) >= chance * (1 - t / (reach + 1))) return;
            for (Part part : parts) {
                if (part.walkway() && part.shape.distance(x, z) < 3) return;
            }
            BlockState state = debris[(int) (b.noise(x, 978, z) * debris.length)];
            b.set(x, b.noise(x, 979, z) < 0.5 ? y - 1 : y, z, state);
        });
        return this;
    }

    /** The ground's height at a column of this chunk after reshaping, or {@link #VOID}. */
    int surface(int x, int z) {
        return surfaces[index(x, z)];
    }

    /** Raises or cuts one column to a new surface height and lays the realm's layers on it again. */
    void level(int x, int z, int target) {
        int old = surface(x, z);
        if (target == old || old == VOID) return;
        if (target < old) {
            // One block further up too, in case another structure left debris lying on the old surface.
            for (int y = target; y <= old; y++) b.air(x, y, z);
            target = dropThinLips(x, z, target);
            surfaces[index(x, z)] = target;
            if (target == VOID) return;
        }
        for (int y = Math.min(target, old) - 4; y < target; y++) {
            // Below the old surface only swap solid blocks, so an overhang isn't given a floating floor.
            if (y >= old || !b.open(x, y, z)) b.set(x, y, z, palette.at(target - 1 - y));
        }
        surfaces[index(x, z)] = target;
    }

    /** After a cut, removes slivers of ground with open space under them. Returns the surface of solid ground, or {@link #VOID}. */
    private int dropThinLips(int x, int z, int surface) {
        int bottom = b.bottom();
        while (surface > bottom) {
            int y = surface - 1;
            while (y > bottom && y > surface - 5 && !b.open(x, y, z)) y--;
            if (y <= surface - 5) return surface;
            for (int lip = y + 1; lip < surface; lip++) b.air(x, lip, z);
            while (y > bottom && b.open(x, y, z)) y--;
            surface = y > bottom ? y + 1 : bottom;
        }
        return VOID;
    }

    private int index(int x, int z) {
        return (b.originX() + x & 15) << 4 | (b.originZ() + z & 15);
    }
}
