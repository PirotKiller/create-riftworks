package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import me.pirot.riftworks.entity.Dreadnought;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * The Dreadnought's dock: a round planked deck, 31 blocks across, raised on four iron pylons 14
 * blocks above a Skyworks island. A ladder up the south pylon comes out through a hatch in the
 * deck. Four mooring masts carry canvas sails, and a deckhouse at the north end holds the vault,
 * its doorway sealed with Dreadnought Seals until the ship is destroyed. The Dreadnought hovers
 * dormant above the middle of the deck. The north end rests on a crag that rises out of the island,
 * its turf growing on over the planks, and the other pylons are bedded in mounds of cloudstone.
 *
 * <pre>
 *          [deckhouse]      3 chests, sealed doorway facing the deck
 *        /----SS-----\
 *       | M    |    M |     M masts, | and - iron pylons below
 *       | -  (ship) - |
 *       | M    |    M |
 *        \-----H-----/      H ladder hatch on the south pylon
 * </pre>
 */
final class SkyDock implements StructureDesign {
    private static final int LIFT = 14;          // deck height above the island
    private static final double DECK = 15;
    private static final int PYLON_REACH = 46;   // how far down a pylon may go looking for ground
    private static final int[][] PYLONS = {{8, 0}, {-8, 0}, {0, 8}, {0, -8}};
    private static final int BANK = 14;
    private static final int CRAG_Z = -10;       // the crag's middle, under the deckhouse
    private static final double CRAG_TOP = 6;    // its radius where it meets the deck
    private static final int LADDER_X = 0;
    private static final int LADDER_Z = 9;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        // Reaching a little past the pylons, so all four stand on the island and none hangs over the void.
        BlockPos island = Site.flattest(context, x, z, 40, 11, 20);
        if (island == null) return null;
        return island.atY(Math.min(island.getY() + LIFT, context.heightAccessor().getMaxBuildHeight() - 16));
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        return new BoundingBox(o.getX() - 16 - BANK, o.getY() - PYLON_REACH - 2, o.getZ() - 16 - BANK,
                o.getX() + 16 + BANK, o.getY() + 30, o.getZ() + 16 + BANK);
    }

    @Override
    public void build(Builder b) {
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState stripe = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState rim = AllBlocks.BRASS_CASING.getDefaultState();
        BlockState iron = AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState();
        BlockState rail = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();

        land(b);
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > DECK) continue;
                boolean edge = d > DECK - 1;
                b.set(x, -1, z, edge ? rim : Math.floorMod(z, 4) == 0 ? stripe : planks);
                // Girders under the deck: a cross and a ring.
                if (x == 0 || z == 0 || Math.abs(d - 10) < 0.6) b.set(x, -2, z, iron);
                b.set(x, 0, z, edge ? rail : Blocks.AIR.defaultBlockState());
                for (int dy = 1; dy <= 11; dy++) b.air(x, dy, z);
            }
        }

        for (int[] p : PYLONS) pylon(b, p[0], p[1], iron);
        ladder(b);
        for (int k = 0; k < 4; k++) {
            double angle = k * Math.PI / 2 + Math.PI / 4;
            mast(b, (int) Math.round(11 * Math.cos(angle)), (int) Math.round(11 * Math.sin(angle)));
        }
        overgrowth(b);
        deckhouse(b);
        spawnShip(b);
    }

    /** Keeps the island's hills out from under the deck, then raises the crag and the pylons' mounds. */
    private static void land(Builder b) {
        Landscape land = new Landscape(b, Landscape.SKYWORKS, BANK)
                .part(Landscape.circle(0, 0, DECK), Landscape.ANY_LOW, -4, 0)
                .shape();
        for (int[] p : PYLONS) land.mound(Landscape.box(p[0], p[1], p[0], p[1]), 5, 3);
        b.eachColumn((x, z) -> {
            int ground = land.surface(x, z);
            if (ground == Landscape.VOID || ground < -LIFT - 20) return;
            // Widens by about a block for every two it goes down.
            double beyond = Math.hypot(x, z - CRAG_Z) - CRAG_TOP - (b.wave(x, z, 4) - 0.5) * 3.5;
            int top = -2 - (int) Math.ceil(Math.max(0, beyond) * (1.6 + b.wave(x + 50, z, 6)));
            if (top > ground) land.level(x, z, top);
        });
    }

    /** Turf and soil creeping over the deck where the crag holds it up. */
    private static void overgrowth(Builder b) {
        b.eachColumn((x, z) -> {
            double d = Math.hypot(x, z - CRAG_Z);
            if (Math.hypot(x, z) > DECK - 1 || d > 9 || b.wave(x, z, 3) < d / 11) return;
            b.set(x, -1, z, Landscape.SKYWORKS.at(0));
            b.set(x, -2, z, Landscape.SKYWORKS.at(1));
        });
    }

    /** An iron column from under the deck down to the island (or as far as PYLON_REACH). */
    private static void pylon(Builder b, int x, int z, BlockState iron) {
        if (!b.inChunk(x, 0, z)) return;
        // Start below the deck's girders (dy -2), which run right over the pylons.
        for (int dy = -3; dy >= -PYLON_REACH; dy--) {
            if (solid(b, x, dy, z)) return;
            b.set(x, dy, z, iron);
        }
    }

    /** A ladder up the south pylon's outer face, coming out through a hatch in the deck. */
    private static void ladder(Builder b) {
        if (!b.inChunk(LADDER_X, 0, LADDER_Z)) return;
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        // Scan from below the deck's girders down to the ground; the ladder then replaces the
        // girder and deck plank it passes through, which makes the hatch.
        int bottom = -3;
        while (bottom > -PYLON_REACH && !solid(b, LADDER_X, bottom - 1, LADDER_Z)) bottom--;
        for (int dy = bottom; dy <= -1; dy++) b.set(LADDER_X, dy, LADDER_Z, ladder);
    }

    private static boolean solid(Builder b, int x, int dy, int z) {
        BlockState state = b.level.getBlockState(b.at(x, dy, z));
        return !state.isAir() && !state.canBeReplaced() && !state.is(Blocks.LADDER);
    }

    /** A spruce mast with a yard, a white canvas sail and a lantern at the top. */
    private static void mast(Builder b, int x, int z) {
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        for (int dy = 0; dy <= 9; dy++) b.set(x, dy, z, log);
        for (int dx = -2; dx <= 2; dx++) {
            if (dx != 0) b.set(x + dx, 8, z, log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            if (Math.abs(dx) <= 1 && dx != 0) {
                for (int dy = 4; dy <= 7; dy++) b.set(x + dx, dy, z, Blocks.WHITE_WOOL.defaultBlockState());
            }
        }
        b.set(x, 10, z, Blocks.LANTERN.defaultBlockState());
    }

    /** The vault: a brass deckhouse at the north end, its doorway sealed. */
    private static void deckhouse(Builder b) {
        BlockState wall = AllBlocks.BRASS_CASING.getDefaultState();
        BlockState corner = AllBlocks.ANDESITE_CASING.getDefaultState();
        BlockState roof = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState seal = Riftworks.DREADNOUGHT_SEAL.get().defaultBlockState();
        for (int x = -4; x <= 4; x++) {
            for (int z = -13; z <= -7; z++) {
                boolean side = Math.abs(x) == 4 || z == -13 || z == -7;
                boolean cornerPost = Math.abs(x) == 4 && (z == -13 || z == -7);
                boolean door = z == -7 && (x == -1 || x == 0);
                for (int dy = 0; dy <= 4; dy++) {
                    if (door && dy <= 2) b.set(x, dy, z, seal);
                    else if (side) b.set(x, dy, z, cornerPost ? corner : wall);
                    else b.air(x, dy, z);
                }
                b.set(x, 5, z, roof);
            }
        }
        b.chest(-2, 0, -12, Direction.SOUTH, "dreadnought_vault");
        b.chest(0, 0, -12, Direction.SOUTH, "dreadnought_vault");
        b.chest(2, 0, -12, Direction.SOUTH, "dreadnought_vault");
        b.set(-3, 0, -11, Blocks.LANTERN.defaultBlockState());
        b.set(3, 0, -11, Blocks.LANTERN.defaultBlockState());
    }

    private static void spawnShip(Builder b) {
        if (!b.inChunk(0, 7, 0)) return; // only the chunk under the ship spawns it, so there is one
        Dreadnought ship = RiftEntities.DREADNOUGHT.get().create(b.level.getLevel());
        if (ship == null) return;
        BlockPos above = b.at(0, 7, 0);
        ship.moveTo(above.getX() + 0.5, above.getY(), above.getZ() + 0.5, 180, 0);
        ship.setDormant(true);
        b.level.addFreshEntityWithPassengers(ship);
    }
}
