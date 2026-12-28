package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * A ruined workshop where rogue automatons are still being assembled: crumbling brass walls, a
 * holed iron roof, workbenches, a loot chest, and an automaton spawner in the middle of the floor.
 * The ground has drifted up against its walls and through a collapsed corner.
 */
final class AutomatonWorkshop implements StructureDesign {
    private static final int HALF_X = 6;
    private static final int HALF_Z = 5;
    private static final int WALL_HEIGHT = 4;
    private static final int BANK = 11;

    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        return Site.flattest(context, x, z, 24, 9, 14);
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        return new BoundingBox(o.getX() - HALF_X - BANK, o.getY() - 20, o.getZ() - HALF_Z - BANK,
                o.getX() + HALF_X + BANK, o.getY() + 20, o.getZ() + HALF_Z + BANK);
    }

    @Override
    public void build(Builder b) {
        BlockState floor = AllBlocks.ANDESITE_CASING.getDefaultState();
        BlockState wall = AllBlocks.BRASS_CASING.getDefaultState();
        BlockState roof = RiftBlocks.FOUNDRY_STONE.get().defaultBlockState();
        Landscape.Shape walls = Landscape.box(-HALF_X, -HALF_Z, HALF_X, HALF_Z);
        new Landscape(b, Landscape.CLOCKWORK, BANK)
                .part(walls, 0, 2, 1.8)
                .part(Landscape.box(-1, HALF_Z + 1, 1, HALF_Z + 2), 0, 0, 0) // the doorstep
                .shape()
                .scatter(walls, 8, 0.09, wall, floor, roof, Landscape.CLOCKWORK.at(1));
        boolean[][][] standing = ruin(b);
        for (int dx = -HALF_X; dx <= HALF_X; dx++) {
            for (int dz = -HALF_Z; dz <= HALF_Z; dz++) {
                // The floor has worn through to the ground in places.
                b.set(dx, -1, dz, b.wave(dx, dz, 3) > 0.66 ? Landscape.CLOCKWORK.at(0) : floor);
                for (int dy = 0; dy < WALL_HEIGHT; dy++) {
                    if (standing[dx + HALF_X][dy][dz + HALF_Z]) b.set(dx, dy, dz, dy <= 1 && b.wave(dx, dy, dz, 3) > 0.58 ? roof : wall);
                    else b.air(dx, dy, dz);
                }
                if (standing[dx + HALF_X][WALL_HEIGHT][dz + HALF_Z]) b.set(dx, WALL_HEIGHT, dz, roof);
                else b.air(dx, WALL_HEIGHT, dz);
                b.clear(dx, WALL_HEIGHT + 1, dz);
            }
        }

        // Ground spilling in through the south-west corner.
        for (int[] at : new int[][]{{-5, 0, 4}, {-5, 1, 4}, {-5, 0, 3}, {-4, 0, 4}, {-6, 0, 4}, {-5, 0, 5}}) {
            b.set(at[0], at[1], at[2], Landscape.CLOCKWORK.at(at[1] == 0 && at[0] == -5 && at[2] == 4 ? 1 : 0));
        }
        b.set(-4, 0, -3, Blocks.CRAFTING_TABLE.defaultBlockState());
        b.set(-3, 0, -3, Blocks.CHIPPED_ANVIL.defaultBlockState().setValue(AnvilBlock.FACING, Direction.EAST));
        b.set(-2, 0, -3, Blocks.SMITHING_TABLE.defaultBlockState());
        b.set(-4, 0, 3, AllBlocks.BRASS_BLOCK.getDefaultState());
        b.set(-4, 1, 3, AllBlocks.BRASS_BLOCK.getDefaultState());
        b.set(-3, 0, 3, AllBlocks.ANDESITE_CASING.getDefaultState());
        b.set(-5, 0, -4, Blocks.LANTERN.defaultBlockState());
        b.set(5, 0, 4, Blocks.LANTERN.defaultBlockState());
        b.chest(4, 0, -3, Direction.SOUTH, "automaton_workshop");
        b.spawner(0, 0, 0, RiftEntities.ROGUE_AUTOMATON.get());
    }

    /**
     * Which wall and roof blocks are still up. Walls crumble more the higher they go and the roof has
     * holes in it; anything that no longer hangs together with the ground has come down.
     */
    private static boolean[][][] ruin(Builder b) {
        int sizeX = 2 * HALF_X + 1;
        int sizeZ = 2 * HALF_Z + 1;
        boolean[][][] whole = new boolean[sizeX][WALL_HEIGHT + 1][sizeZ];
        boolean[][][] standing = new boolean[sizeX][WALL_HEIGHT + 1][sizeZ];
        Deque<int[]> next = new ArrayDeque<>();
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {
                int dx = x - HALF_X;
                int dz = z - HALF_Z;
                boolean edge = Math.abs(dx) == HALF_X || Math.abs(dz) == HALF_Z;
                for (int dy = 0; dy < WALL_HEIGHT; dy++) {
                    whole[x][dy][z] = edge && !opening(dx, dy, dz) && b.noise(dx, dy, dz) >= 0.08 + 0.12 * dy;
                }
                whole[x][WALL_HEIGHT][z] = b.noise(dx, WALL_HEIGHT, dz) > 0.38;
                if (whole[x][0][z]) next.add(new int[]{x, 0, z});
            }
        }
        while (!next.isEmpty()) {
            int[] at = next.poll();
            int x = at[0], y = at[1], z = at[2];
            if (x < 0 || y < 0 || z < 0 || x >= sizeX || y > WALL_HEIGHT || z >= sizeZ || !whole[x][y][z] || standing[x][y][z]) continue;
            standing[x][y][z] = true;
            for (Direction side : Direction.values()) next.add(new int[]{x + side.getStepX(), y + side.getStepY(), z + side.getStepZ()});
        }
        return standing;
    }

    /** The doorway on the south wall and a window on each side. */
    private static boolean opening(int dx, int dy, int dz) {
        if (dz == HALF_Z && dx == 0 && dy <= 1) return true;
        if (dy != 2) return false;
        return (Math.abs(dz) == HALF_Z && Math.abs(dx) == 3) || (Math.abs(dx) == HALF_X && Math.abs(dz) == 2);
    }
}
