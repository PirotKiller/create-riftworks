package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A giant cogwheel that fell out of the machine: standing on edge and sunk to about 60%, or lying
 * flat. Brass teeth and rim, casing spokes and hub, a few chunks broken off, and sometimes a small
 * cache chest at its foot. A standing gear has ploughed up earth on both sides and left a furrow
 * where it skidded in; a flat one is partly covered by the ground.
 */
final class FallenGear implements StructureDesign {
    private enum Shape { ALONG_X, ALONG_Z, FLAT }

    private enum Part { NONE, TOOTH, RIM, HUB, SPOKE }

    /** Spokes run along the axes; gears of radius 10 and up also get diagonal spokes. */
    private record Plan(int radius, int teeth, boolean diagonalSpokes, Shape shape, boolean cache) {
        int reach() {
            return radius + 2;
        }

        /** Height of the centre above the ground. */
        int lift() {
            return shape == Shape.FLAT ? 0 : Math.round(radius * 0.6f);
        }
    }

    private static Plan plan(long seed) {
        RandomSource random = RandomSource.create(seed);
        int radius = 7 + random.nextInt(6);
        Shape shape = random.nextInt(4) == 0 ? Shape.FLAT : random.nextBoolean() ? Shape.ALONG_X : Shape.ALONG_Z;
        // About one tooth and one gap per 5 blocks of rim, so each tooth is 2–3 blocks wide.
        int teeth = Math.max(8, (int) Math.round(2 * Math.PI * radius / 5));
        return new Plan(radius, teeth, radius >= 10, shape, random.nextBoolean());
    }

    /** How far ahead of a standing gear its furrow runs. */
    private static final int FURROW = 10;
    /** How far to the sides the ground around the gear is reshaped. */
    private static final int BANK = 9;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 16, 9, 12);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        Plan p = plan(seed);
        int e = p.reach();
        return switch (p.shape) {
            case FLAT -> new BoundingBox(o.getX() - e - BANK, o.getY() - 20, o.getZ() - e - BANK,
                    o.getX() + e + BANK, o.getY() + 20, o.getZ() + e + BANK);
            case ALONG_X -> new BoundingBox(o.getX() - e - FURROW, o.getY() + p.lift() - e, o.getZ() - BANK,
                    o.getX() + e + FURROW, o.getY() + p.lift() + e, o.getZ() + BANK);
            case ALONG_Z -> new BoundingBox(o.getX() - BANK, o.getY() + p.lift() - e, o.getZ() - e - FURROW,
                    o.getX() + BANK, o.getY() + p.lift() + e, o.getZ() + e + FURROW);
        };
    }

    @Override
    public void build(Builder b) {
        Plan p = plan(b.seed);
        int e = p.reach();
        Landscape land = land(b, p);
        BlockState teeth = AllBlocks.BRASS_BLOCK.getDefaultState();
        BlockState hub = AllBlocks.ANDESITE_CASING.getDefaultState();
        BlockState spoke = AllBlocks.BRASS_CASING.getDefaultState();
        for (int u = -e; u <= e; u++) {
            for (int v = -e; v <= e; v++) {
                Part part = part(p, u, v);
                if (part == Part.NONE) continue;
                // A few chipped teeth, only at their tips so no piece is left hanging loose.
                if (part == Part.TOOTH && Math.hypot(u, v) > p.radius + 1 && (b.noise(u, v, 7) < 0.08 || !held(p, u, v))) continue;
                BlockState state = part == Part.HUB ? hub : part == Part.SPOKE ? spoke : teeth;
                int[] layers = p.shape == Shape.FLAT
                        ? (part == Part.SPOKE ? new int[]{0} : new int[]{-1, 0})
                        : (part == Part.SPOKE ? new int[]{0} : new int[]{-1, 0, 1});
                for (int t : layers) {
                    switch (p.shape) {
                        case FLAT -> {
                            // Where the ground has crept over the gear, leave it buried.
                            if (b.inChunk(u, t, v) && land.surface(u, v) <= 0) b.set(u, t, v, state);
                        }
                        case ALONG_X -> b.set(u, p.lift() + v, t, state);
                        case ALONG_Z -> b.set(t, p.lift() + v, u, state);
                    }
                }
            }
        }
        if (p.cache) cache(b, p, land);
    }

    /** Whether a tooth's tip has unchipped gear right behind it, so chipping can't leave it hanging loose. */
    private static boolean held(Plan p, int u, int v) {
        int iu = u - Integer.signum(u);
        int iv = v - Integer.signum(v);
        return iu != u && part(p, iu, v) != Part.NONE && Math.hypot(iu, v) <= p.radius + 1
                || iv != v && part(p, u, iv) != Part.NONE && Math.hypot(u, iv) <= p.radius + 1;
    }

    /** The ground around the gear: ploughed up by a standing one, creeping over a flat one. */
    private static Landscape land(Builder b, Plan p) {
        Landscape land = new Landscape(b, Landscape.CLOCKWORK, BANK - 1);
        BlockState[] debris = {AllBlocks.BRASS_BLOCK.getDefaultState(), AllBlocks.BRASS_CASING.getDefaultState(),
                Landscape.CLOCKWORK.at(1), Landscape.CLOCKWORK.at(4)};
        if (p.shape == Shape.FLAT) {
            Landscape.Shape disc = Landscape.circle(0, 0, p.reach());
            land.part(disc, 0, 0, 0).shape();
            b.eachColumn((x, z) -> {
                if (disc.distance(x, z) == 0 && b.wave(x, z, 5) > 0.62) land.level(x, z, 1);
            });
            return land.scatter(disc, 8, 0.08, debris);
        }
        // Half the gear's width where it enters the ground.
        int chord = (int) Math.round(Math.sqrt(p.reach() * p.reach() - p.lift() * p.lift()));
        int side = (b.seed & 1) == 0 ? 1 : -1;
        land.mound(along(p, side * (chord + 1), side * (chord + FURROW - 3), 1), 3, -2.2);
        Landscape.Shape foot = along(p, -chord, chord, 1);
        return land.mound(foot, 6, 3).scatter(foot, 8, 0.08, debris);
    }

    /** A strip along a standing gear's plane, from u0 to u1 and {@code half} blocks to each side of it. */
    private static Landscape.Shape along(Plan p, int u0, int u1, int half) {
        int from = Math.min(u0, u1);
        int to = Math.max(u0, u1);
        return p.shape == Shape.ALONG_X ? Landscape.box(from, -half, to, half) : Landscape.box(-half, from, half, to);
    }

    /**
     * Which part of the wheel a cell in its plane is. Shaped for blocks: a 2-deep band of evenly
     * spaced teeth, a solid 2-thick rim, a solid hub with a one-block axle hole, and 3-wide straight
     * spokes. (Thin or curved shapes break up into scattered blocks at this scale.)
     */
    private static Part part(Plan p, int u, int v) {
        double d = Math.sqrt(u * u + v * v);
        int r = p.radius;
        if (d > r + 2) return Part.NONE;
        if (d > r) {
            double around = (Math.atan2(v, u) + Math.PI) / (Math.PI * 2) * p.teeth;
            return around - Math.floor(around) < 0.5 ? Part.TOOTH : Part.NONE;
        }
        if (d > r - 2) return Part.RIM;
        if (d < 1) return Part.NONE; // the axle hole
        if (d <= Math.max(2.5, r * 0.28)) return Part.HUB;
        int au = Math.abs(u);
        int av = Math.abs(v);
        if (au <= 1 || av <= 1) return Part.SPOKE;
        if (p.diagonalSpokes && Math.abs(au - av) <= 1) return Part.SPOKE;
        return Part.NONE;
    }

    private static void cache(Builder b, Plan p, Landscape land) {
        int dx = switch (p.shape) { case ALONG_X -> 2; case ALONG_Z -> 3; case FLAT -> p.reach() + 1; };
        int dz = switch (p.shape) { case ALONG_X -> 3; case ALONG_Z -> 2; case FLAT -> 0; };
        if (!b.inChunk(dx, 0, dz)) return;
        b.chest(dx, land.surface(dx, dz), dz, Direction.WEST, "fallen_gear_cache");
    }
}
