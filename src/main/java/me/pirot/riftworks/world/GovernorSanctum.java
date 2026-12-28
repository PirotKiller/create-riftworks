package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import me.pirot.riftworks.entity.Governor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * The Governor's boss dungeon. A round walled arena, 31 blocks across, with a raised dais where the
 * Governor stands dormant until a player comes close. The entrance gate on the south side is two
 * blocks wide, too narrow for the Governor to leave through. Behind the north wall is a vault of
 * treasure, sealed with Governor Seals that only break when the Governor dies. The land banks up
 * against the walls and right over the vault, which shows only as a mound.
 *
 * Layout, seen from above (north is up):
 * <pre>
 *        [vault]          3 chests, sealed passage into the arena
 *      /---------\
 *     |  ·  ·  ·  |       8 brass pillars with lanterns
 *     |   (dais)  |       the Governor waits here
 *     |  ·  ·  ·  |
 *      \---==---/         2-wide gate
 *          ||             paved approach
 * </pre>
 */
final class GovernorSanctum implements StructureDesign {
    private static final double ARENA = 15.5;    // open floor radius
    private static final double WALL = 17.5;     // outer edge of the wall
    private static final int WALL_TOP = 9;
    private static final int CLEAR_TOP = 11;
    private static final int VAULT_HALF = 4;
    private static final int VAULT_BACK = -26;
    private static final int PATH_END = 21;
    private static final int BANK = 18;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 24, 18, 30);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        return new BoundingBox(o.getX() - 18 - BANK, o.getY() - 30, o.getZ() + VAULT_BACK - BANK,
                o.getX() + 18 + BANK, o.getY() + 40, o.getZ() + PATH_END + BANK);
    }

    @Override
    public void build(Builder b) {
        BlockState iron = RiftBlocks.FOUNDRY_STONE.get().defaultBlockState();
        BlockState brass = AllBlocks.BRASS_BLOCK.getDefaultState();
        BlockState brassCasing = AllBlocks.BRASS_CASING.getDefaultState();
        BlockState andesite = AllBlocks.ANDESITE_CASING.getDefaultState();
        BlockState seal = Riftworks.GOVERNOR_SEAL.get().defaultBlockState();

        Landscape.Shape arena = Landscape.circle(0, 0, WALL);
        new Landscape(b, Landscape.CLOCKWORK, BANK)
                .part(arena, 0, 5, 2.5)
                .part(Landscape.box(-VAULT_HALF, VAULT_BACK, VAULT_HALF, -17), 5, 7, 1.2)
                .part(Landscape.box(-2, 17, 2, PATH_END), 0, 0, 0)
                .shape()
                .scatter(arena, 12, 0.04, iron, andesite, brassCasing, Landscape.CLOCKWORK.at(1));

        for (int x = -18; x <= 18; x++) {
            for (int z = VAULT_BACK; z <= PATH_END; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= WALL) {
                    arenaColumn(b, x, z, d, iron, brass, brassCasing, andesite, seal);
                } else if (Math.abs(x) <= VAULT_HALF && z < 0) {
                    vaultColumn(b, x, z, iron, brass);
                } else if (Math.abs(x) <= 2 && z > 0) {
                    pathColumn(b, x, z, iron, andesite);
                }
            }
        }

        pillars(b, brass);
        b.chest(-2, 0, VAULT_BACK + 1, Direction.SOUTH, "governor_vault");
        b.chest(0, 0, VAULT_BACK + 1, Direction.SOUTH, "governor_vault");
        b.chest(2, 0, VAULT_BACK + 1, Direction.SOUTH, "governor_vault");
        b.set(-3, 0, VAULT_BACK + 2, Blocks.LANTERN.defaultBlockState());
        b.set(3, 0, VAULT_BACK + 2, Blocks.LANTERN.defaultBlockState());
        for (int side : new int[]{-2, 2}) {
            b.set(side, 0, 19, iron);
            b.set(side, 1, 19, Blocks.LANTERN.defaultBlockState());
        }
        spawnGovernor(b);
    }

    private static void arenaColumn(Builder b, int x, int z, double d, BlockState iron, BlockState brass,
                                    BlockState brassCasing, BlockState andesite, BlockState seal) {
        b.set(x, -2, z, iron);
        boolean ring = Math.abs(d - 6) < 0.6 || Math.abs(d - 11) < 0.6;
        b.set(x, -1, z, d <= 2.5 ? brass : ring ? andesite : d <= ARENA ? RiftBlocks.CLOCKWORK_PLATE.get().defaultBlockState() : iron);
        if (d <= ARENA) {
            for (int dy = 0; dy <= CLEAR_TOP; dy++) b.air(x, dy, z);
            if (d <= 2.5) b.set(x, 0, z, brass); // the dais
            return;
        }
        boolean passage = x == -1 || x == 0;
        double angle = Math.atan2(z, x);
        boolean merlon = Math.floorMod((int) Math.floor((angle + Math.PI) / (Math.PI * 2) * 48), 2) == 0;
        for (int dy = 0; dy <= CLEAR_TOP; dy++) {
            if (passage && dy <= 2 && z > 0) b.air(x, dy, z);          // the gate
            else if (passage && dy <= 2) b.set(x, dy, z, seal);        // the sealed way into the vault
            else if (dy < WALL_TOP) b.set(x, dy, z, dy == 4 ? brassCasing : iron);
            else if (dy == WALL_TOP && merlon) b.set(x, dy, z, iron);  // battlements
            else b.air(x, dy, z);
        }
    }

    private static void vaultColumn(Builder b, int x, int z, BlockState iron, BlockState brass) {
        b.set(x, -2, z, iron);
        b.set(x, -1, z, brass);
        boolean wall = Math.abs(x) == VAULT_HALF || z == VAULT_BACK;
        for (int dy = 0; dy <= 3; dy++) {
            if (wall) b.set(x, dy, z, iron);
            else b.air(x, dy, z);
        }
        b.set(x, 4, z, iron);
    }

    private static void pathColumn(Builder b, int x, int z, BlockState iron, BlockState andesite) {
        b.set(x, -2, z, iron);
        // The paving breaks up into bare ground towards its edges and its far end.
        double worn = 0.12 * Math.abs(x) + 0.12 * (z - 17);
        b.set(x, -1, z, b.noise(x, -1, z) < worn ? Landscape.CLOCKWORK.at(0) : andesite);
        for (int dy = 0; dy <= 3; dy++) b.air(x, dy, z);
    }

    /** Eight brass pillars topped with lanterns, set between the gate and the vault passage. */
    private static void pillars(Builder b, BlockState brass) {
        for (int k = 0; k < 8; k++) {
            double angle = k * Math.PI / 4 + Math.PI / 8;
            int px = (int) Math.round(12.5 * Math.cos(angle));
            int pz = (int) Math.round(12.5 * Math.sin(angle));
            for (int dy = 0; dy <= 6; dy++) b.set(px, dy, pz, brass);
            b.set(px, 7, pz, Blocks.LANTERN.defaultBlockState());
        }
    }

    private static void spawnGovernor(Builder b) {
        if (!b.inChunk(0, 1, 0)) return; // only the chunk holding the dais spawns it, so there is one
        Governor governor = RiftEntities.GOVERNOR.get().create(b.level.getLevel());
        if (governor == null) return;
        BlockPos dais = b.at(0, 1, 0);
        governor.moveTo(dais.getX() + 0.5, dais.getY(), dais.getZ() + 0.5, 180, 0);
        governor.setDormant(true);
        b.level.addFreshEntityWithPassengers(governor);
    }
}
