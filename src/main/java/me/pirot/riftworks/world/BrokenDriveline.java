package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * A length of the giant drive shaft that once turned the realm, carried on casing pillars with a
 * cogwheel at each end. Its middle has snapped, and the missing piece lies half sunk below.
 */
final class BrokenDriveline implements StructureDesign {
    private static final int REACH = 22;
    private static final int LIFT = 11;       // the shaft's middle above the ground
    private static final int DEEPEST = 26;
    private static final int GEAR = 5;
    private static final int[] PILLARS = {-17, -8, 8, 17};

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 24, 16, 16);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        boolean alongX = alongX(seed);
        int ex = alongX ? REACH + 1 : GEAR + 3;
        int ez = alongX ? GEAR + 3 : REACH + 1;
        return new BoundingBox(o.getX() - ex, o.getY() - DEEPEST, o.getZ() - ez, o.getX() + ex, o.getY() + LIFT + GEAR + 1, o.getZ() + ez);
    }

    private static boolean alongX(long seed) {
        return (seed & 1) == 0;
    }

    @Override
    public void build(Builder b) {
        boolean alongX = alongX(b.seed);
        BlockState iron = AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState();
        BlockState casing = AllBlocks.ANDESITE_CASING.getDefaultState();
        BlockState brass = AllBlocks.BRASS_BLOCK.getDefaultState();
        BlockState bearing = AllBlocks.BRASS_CASING.getDefaultState();

        for (int u : PILLARS) {
            for (int du = -1; du <= 1; du++) {
                for (int v = -1; v <= 1; v++) {
                    b.set(x(alongX, u + du, v), LIFT - 1, z(alongX, u + du, v), bearing);
                    // A collar around the shaft.
                    if (Math.abs(v) == 1 && du == 0) b.set(x(alongX, u, v), LIFT, z(alongX, u, v), bearing);
                    b.footing(x(alongX, u + du, v), LIFT - 2, z(alongX, u + du, v), casing, DEEPEST);
                }
            }
            b.set(x(alongX, u, 0), LIFT + 1, z(alongX, u, 0), bearing);
        }
        for (int u = -REACH; u <= REACH; u++) {
            if (Math.abs(u) < 6 || Math.abs(u) == 6 && b.noise(u, 3, 0) < 0.5) continue;
            b.set(x(alongX, u, 0), LIFT, z(alongX, u, 0), iron);
        }
        gear(b, alongX, -21, brass, bearing);
        gear(b, alongX, 21, brass, bearing);

        // The snapped piece, lying at an angle where it fell.
        b.eachColumn((cx, cz) -> {
            int u = alongX ? cx : cz;
            int v = alongX ? cz : cx;
            if (Math.abs(u) > 5 || Math.abs(v - Math.round(u * 0.6f)) > 0) return;
            int ground = b.groundAt(cx, cz);
            if (ground == Landscape.VOID) return;
            b.set(cx, ground - 1, cz, iron);
            if (Math.abs(u) < 4) b.set(cx, ground, cz, iron);
        });
        int side = b.noise(1, 1, 1) < 0.5 ? 3 : -3;
        int cx = x(alongX, PILLARS[1], side);
        int cz = z(alongX, PILLARS[1], side);
        if (b.inChunk(cx, 0, cz) && b.groundAt(cx, cz) != Landscape.VOID) {
            b.chest(cx, b.groundAt(cx, cz), cz, Direction.SOUTH, "clockwork_ruin");
        }
    }

    private static int x(boolean alongX, int u, int v) {
        return alongX ? u : v;
    }

    private static int z(boolean alongX, int u, int v) {
        return alongX ? v : u;
    }

    /** A cogwheel on the end of the shaft, a block thick, with teeth all round. */
    private static void gear(Builder b, boolean alongX, int u, BlockState brass, BlockState hub) {
        for (int v = -GEAR; v <= GEAR; v++) {
            for (int dy = -GEAR; dy <= GEAR; dy++) {
                double d = Math.hypot(v, dy);
                double around = (Math.atan2(dy, v) + Math.PI) / (Math.PI * 2) * 10;
                boolean tooth = d <= GEAR + 0.3 && around - Math.floor(around) < 0.5;
                if (d > GEAR - 1 && !tooth) continue;
                b.set(x(alongX, u, v), LIFT + dy, z(alongX, u, v), d <= 1.5 ? hub : brass);
            }
        }
    }
}
