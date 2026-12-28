package me.pirot.riftworks.world;

import com.simibubi.create.AllBlocks;
import me.pirot.riftworks.PressureValveBlock;
import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import me.pirot.riftworks.entity.Overpressure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * The Overpressure's boss dungeon, carved into the rock of the Steam Depths (a cave world, so it
 * sits at a fixed height above the boiling lakes rather than on a surface). A domed boiler hall
 * 29 blocks across, with eight copper pipe columns holding up the dome, a ring of glowing floor
 * lights, steam venting through floor grates, and four Pressure Valves on pedestals for the fight.
 * Two-block-wide tunnels lead out east, west and south to the caves: wide enough for players,
 * too narrow for the Overpressure. The vault behind the north wall is sealed with Overpressure
 * Seals that break when it dies.
 *
 * <p>Where the hall cuts through open caves it is wrapped in rough rock and stands on a stone root
 * that reaches the cave floor, so it never shows as a bare drum hanging in the air. The tunnels
 * cross open caves as broken causeways on stone piers, then wind down to the lakes, so there is a
 * way in on foot.
 *
 * <pre>
 *            [vault]         3 chests behind the seals
 *         /----SS----\
 *  ======|  P   v   P |======   tunnels east and west
 *        | v  (boss)  v|        P pipe columns, v pressure valves
 *         \----__----/
 *              ||               tunnel south
 * </pre>
 */
final class BoilerHall implements StructureDesign {
    private static final int FLOOR_Y = 44;       // above the lakes (sea level 32)
    private static final double HALL = 14;       // floor radius
    private static final double WALL = 16;       // outer edge of the wall
    private static final int TUNNEL_END = 30;
    private static final int PASSAGE = 20;       // rough passage beyond each tunnel's end
    private static final int LAKE_DROP = 12;     // from the hall's floor down to the lakes' shore
    private static final int ROOT = 36;          // how far down the rock under the hall may reach
    private static final int VAULT_HALF = 4;
    private static final int VAULT_BACK = -24;

    /** Moves around a little to find a spot where a passage comes out in an open cave, not in solid rock. */
    @Override
    public BlockPos site(Structure.GenerationContext context, int x, int z) {
        for (int ring = 0; ring <= 2; ring++) {
            for (int i = 0; i < (ring == 0 ? 1 : 8); i++) {
                int cx = x + (int) Math.round(Math.cos(i * Math.PI / 4) * ring * 16);
                int cz = z + (int) Math.round(Math.sin(i * Math.PI / 4) * ring * 16);
                if (opens(context, cx, cz + 1, 0, 1) || opens(context, cx, cz, 1, 0) || opens(context, cx, cz, -1, 0)) {
                    return new BlockPos(cx, FLOOR_Y, cz);
                }
            }
        }
        return null;
    }

    /** Whether the cave is open at the end of a passage and on past it, at the height where the passage comes out. */
    private static boolean opens(Structure.GenerationContext context, int x, int z, int stepX, int stepZ) {
        for (int out = PASSAGE - 2; out <= PASSAGE + 10; out += 4) {
            NoiseColumn column = context.chunkGenerator().getBaseColumn(x + stepX * (TUNNEL_END + out), z + stepZ * (TUNNEL_END + out),
                    context.heightAccessor(), context.randomState());
            for (int y = FLOOR_Y - LAKE_DROP + 1; y <= FLOOR_Y - LAKE_DROP + 3; y++) {
                if (column.getBlock(y).isSolid()) return false;
            }
        }
        return true;
    }

    @Override
    public BoundingBox bounds(BlockPos o, long seed) {
        return new BoundingBox(o.getX() - TUNNEL_END - PASSAGE, o.getY() - ROOT, o.getZ() + VAULT_BACK - 6,
                o.getX() + TUNNEL_END + PASSAGE, o.getY() + 22, o.getZ() + TUNNEL_END + PASSAGE);
    }

    /** Dome height above the floor at distance d from the centre: 14 in the middle, 8 at the wall. */
    private static int roof(double d) {
        return (int) Math.round(8 + 6 * (1 - (d / HALL) * (d / HALL)));
    }

    @Override
    public void build(Builder b) {
        BlockState iron = AllBlocks.INDUSTRIAL_IRON_BLOCK.getDefaultState();
        BlockState copper = AllBlocks.COPPER_CASING.getDefaultState();
        BlockState basalt = RiftBlocks.BOILER_STONE.get().defaultBlockState();
        BlockState smooth = RiftBlocks.ASHEN_BASALT.get().defaultBlockState();
        BlockState light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        BlockState seal = Riftworks.OVERPRESSURE_SEAL.get().defaultBlockState();

        b.eachColumn((x, z) -> {
            rockShell(b, x, z);
            passage(b, x, z);
        });
        for (int x = -TUNNEL_END; x <= TUNNEL_END; x++) {
            for (int z = VAULT_BACK; z <= TUNNEL_END; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= HALL) {
                    b.set(x, -2, z, smooth);
                    boolean lightRing = Math.abs(d - 7) < 0.6;
                    boolean copperRing = Math.abs(d - 11) < 0.6;
                    b.set(x, -1, z, lightRing ? light : copperRing ? copper : iron);
                    int top = roof(d);
                    for (int dy = 0; dy < top; dy++) b.air(x, dy, z);
                    b.set(x, top, z, smooth);
                    b.set(x, top + 1, z, smooth);
                } else if (d <= WALL) {
                    wallColumn(b, x, z, iron, copper, basalt, smooth, seal);
                } else if (Math.abs(x) <= VAULT_HALF && z < 0 && z >= VAULT_BACK) {
                    vaultColumn(b, x, z, copper, basalt);
                } else if (inTunnel(x, z)) {
                    tunnelColumn(b, x, z, smooth, basalt);
                } else if (besideTunnel(x, z)) {
                    tunnelLining(b, x, z, basalt);
                }
            }
        }

        rubble(b);
        columns(b, copper);
        valves(b, iron);
        steamGrates(b);
        tunnelLights(b);
        b.chest(-2, 0, VAULT_BACK + 1, Direction.SOUTH, "overpressure_vault");
        b.chest(0, 0, VAULT_BACK + 1, Direction.SOUTH, "overpressure_vault");
        b.chest(2, 0, VAULT_BACK + 1, Direction.SOUTH, "overpressure_vault");
        b.set(-3, 0, VAULT_BACK + 2, Blocks.LANTERN.defaultBlockState());
        b.set(3, 0, VAULT_BACK + 2, Blocks.LANTERN.defaultBlockState());
        spawnBoss(b);
    }

    private static void wallColumn(Builder b, int x, int z, BlockState iron, BlockState copper,
                                   BlockState basalt, BlockState smooth, BlockState seal) {
        b.set(x, -2, z, smooth);
        b.set(x, -1, z, iron);
        boolean southDoor = z > 0 && (x == -1 || x == 0);
        boolean sideDoor = x != 0 && (z == -1 || z == 0) && Math.abs(x) > Math.abs(z);
        boolean vaultDoor = z < 0 && (x == -1 || x == 0);
        for (int dy = 0; dy <= 11; dy++) {
            if ((southDoor || sideDoor) && dy <= 2) b.air(x, dy, z);
            else if (vaultDoor && dy <= 2) b.set(x, dy, z, seal);
            else if (dy == 3 || dy == 7) b.set(x, dy, z, copper);
            else b.set(x, dy, z, b.wave(x, dy, z, 4) > 0.55 ? smooth : basalt);
        }
    }

    private static void vaultColumn(Builder b, int x, int z, BlockState copper, BlockState basalt) {
        b.set(x, -2, z, basalt);
        b.set(x, -1, z, copper);
        boolean wall = Math.abs(x) == VAULT_HALF || z == VAULT_BACK;
        for (int dy = 0; dy <= 3; dy++) {
            if (wall) b.set(x, dy, z, basalt);
            else b.air(x, dy, z);
        }
        b.set(x, 4, z, basalt);
    }

    /** Two-wide tunnels: south along x = -1..0, east and west along z = -1..0. */
    private static boolean inTunnel(int x, int z) {
        boolean south = z > 0 && (x == -1 || x == 0);
        boolean sides = x != 0 && (z == -1 || z == 0);
        return south || sides;
    }

    private static boolean besideTunnel(int x, int z) {
        boolean south = z > 0 && (x == -2 || x == 1);
        boolean sides = x != 0 && (z == -2 || z == 1);
        return south || sides;
    }

    private static void tunnelColumn(Builder b, int x, int z, BlockState smooth, BlockState basalt) {
        b.set(x, -2, z, smooth);
        b.set(x, -1, z, smooth);
        for (int dy = 0; dy <= 2; dy++) b.air(x, dy, z);
        if (!b.inChunk(x, 3, z)) return;
        if (!fallenIn(b, x, z)) b.set(x, 3, z, basalt);
        else if (b.open(x, 4, z)) b.clear(x, 3, z); // a rock tip with nothing above to hold it
        else if (!b.open(x, 3, z)) b.set(x, 3, z, basalt);
    }

    private static void tunnelLining(Builder b, int x, int z, BlockState basalt) {
        for (int dy = -1; dy <= 3; dy++) {
            if (!broken(b, x, dy, z)) b.set(x, dy, z, basalt);
        }
    }

    /**
     * Whether a piece of tunnel wall or roof has fallen away: only where it crosses an open cave. Whole
     * slices of the tunnel go at once, down to a ragged parapet, so no piece is left hanging.
     */
    private static boolean broken(Builder b, int x, int dy, int z) {
        return b.inChunk(x, dy, z) && b.open(x, dy, z) && fallenIn(b, x, z) && dy > b.noise(x, 5, z) * 3 - 1;
    }

    /** Whether the slice of tunnel at this column is one that gives way where it crosses open space. */
    private static boolean fallenIn(Builder b, int x, int z) {
        boolean south = z > 0 && x >= -2 && x <= 1;
        return b.wave(south ? z : x, south ? 300 : 340, 5) > 0.45;
    }

    /** Fills only open space, so solid rock keeps its own blocks. */
    private static void rock(Builder b, int x, int dy, int z) {
        if (b.open(x, dy, z)) b.set(x, dy, z, (b.wave(x, dy, z, 4) > 0.6 ? RiftBlocks.ASHEN_BASALT : RiftBlocks.BOILER_STONE).get().defaultBlockState());
    }

    /** Rough rock around the hall and vault, a root under them down to the cave floor, and a ledge under the tunnels. */
    private static void rockShell(Builder b, int x, int z) {
        double hall = Math.hypot(x, z) - WALL;
        double vault = Landscape.box(-VAULT_HALF, VAULT_BACK, VAULT_HALF, -14).distance(x, z);
        for (int dy = -2; dy <= 21; dy++) {
            // Over the dome the thickness must not change with height, or lumps would float above it.
            double thick = 1 + 3 * (hall <= 0 ? b.wave(x, z, 6) : b.wave(x, dy, z, 6));
            double above = hall <= HALL - WALL ? dy - roof(hall + WALL) - 1 : dy - 11;
            boolean aroundHall = Math.max(0, hall) + Math.max(0, above) <= thick;
            boolean aroundVault = vault + Math.max(0, dy - 4) <= thick;
            if (aroundHall || aroundVault) rock(b, x, dy, z);
        }
        for (int down = 1; down <= ROOT - 2; down++) {
            int dy = -2 - down;
            double rough = (b.wave(x, dy, z, 5) - 0.5) * 4;
            // Narrows to a pillar about 14 blocks thick.
            boolean root = hall + WALL <= Math.max(7, WALL + 2 - down * 0.8) + rough;
            boolean vaultRoot = vault <= 2 - down * 0.7 + rough;
            boolean ledge = down <= 4 && tunnelOffset(x, z) <= 3 - down * 0.7 + rough * 0.5;
            boolean pier = pier(x, z, rough);
            if (!root && !vaultRoot && !ledge && !pier) continue;
            if (!b.open(x, dy, z)) break; // standing on solid rock
            rock(b, x, dy, z);
        }
    }

    /** Whether a column is in one of the rough stone piers, two to a tunnel, that hold the tunnels up. */
    private static boolean pier(int x, int z, double rough) {
        double radius = 2.6 + rough * 0.4;
        for (int out : new int[]{22, 29}) {
            if (Math.hypot(x + 0.5, z - out) <= radius || Math.hypot(Math.abs(x) - out, z + 0.5) <= radius) return true;
        }
        return false;
    }

    /** How far a column is from the nearest tunnel's middle line, or a large number beside none. */
    private static double tunnelOffset(int x, int z) {
        double south = z > 0 && z <= TUNNEL_END ? Math.abs(x + 0.5) : 99;
        double sides = Math.abs(x) <= TUNNEL_END ? Math.abs(z + 0.5) : 99;
        return Math.min(south, sides);
    }

    /** Carries each tunnel on as a winding, uneven passage down to the level of the lakes. */
    private static void passage(Builder b, int x, int z) {
        passage(b, x, z, z, x, 1);
        passage(b, x, z, x, z, 2);
        passage(b, x, z, -x, z, 3);
    }

    /** @param along distance out from the hall, @param across distance to the side of the tunnel */
    private static void passage(Builder b, int x, int z, int along, int across, int tunnel) {
        int out = along - TUNNEL_END;
        if (out <= 0 || out > PASSAGE || Math.abs(across) > 9) return;
        // Starts in line with the tunnel, then wanders.
        double middle = -0.5 + (b.wave(along, tunnel * 40, 6) - 0.5) * Math.min(out, 8);
        double offset = Math.abs(across - middle);
        double width = 1.6 + 1.8 * b.wave(along, tunnel * 40 + 20, 4);
        if (offset > width + 1) return;
        // Steps down a block at a time to just above the lakes. Over open caves it runs on a spur of rock.
        int floor = -Math.min(out, LAKE_DROP);
        rock(b, x, floor - 1, z);
        for (int dy = floor - 2; dy > -ROOT && b.open(x, dy, z); dy--) rock(b, x, dy, z);
        if (offset > width) return;
        int height = 3 + (int) Math.round((1 - offset / width) * 2 * b.wave(x, z, 3));
        for (int dy = floor; dy < floor + height; dy++) b.clear(x, dy, z);
    }

    /** Rock that has come down along the foot of the wall, clear of the doors. */
    private static void rubble(Builder b) {
        b.eachColumn((x, z) -> {
            double d = Math.hypot(x, z);
            if (d > HALL || d < 12.5 || Math.abs(x) <= 3 || Math.abs(z) <= 3) return;
            int height = (int) Math.round((d - 12) * 2 * (b.wave(x, z, 4) - 0.3));
            for (int dy = 0; dy < height; dy++) rock(b, x, dy, z);
        });
    }

    /** Eight copper pipe columns from floor to dome, between the doors. */
    private static void columns(Builder b, BlockState copper) {
        for (int k = 0; k < 8; k++) {
            double angle = k * Math.PI / 4 + Math.PI / 8;
            int px = (int) Math.round(11.5 * Math.cos(angle));
            int pz = (int) Math.round(11.5 * Math.sin(angle));
            int top = roof(Math.sqrt(px * px + pz * pz));
            for (int dy = 0; dy < top; dy++) b.set(px, dy, pz, copper);
        }
    }

    /** Four Pressure Valves on iron pedestals, on the diagonals. */
    private static void valves(Builder b, BlockState iron) {
        BlockState valve = Riftworks.PRESSURE_VALVE.get().defaultBlockState().setValue(PressureValveBlock.VENTED, false);
        for (int[] at : new int[][]{{6, 6}, {-6, 6}, {6, -6}, {-6, -6}}) {
            b.set(at[0], 0, at[1], iron);
            b.set(at[0], 1, at[1], valve);
        }
    }

    /** Campfires under copper grates in the floor, so steam rises through it. */
    private static void steamGrates(Builder b) {
        BlockState fire = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, true);
        for (int[] at : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            b.set(at[0], -2, at[1], fire);
            b.set(at[0], -1, at[1], Blocks.WAXED_COPPER_GRATE.defaultBlockState());
        }
    }

    private static void tunnelLights(Builder b) {
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int i = 18; i <= TUNNEL_END; i += 6) {
            hang(b, 0, i, lantern);
            hang(b, i, 0, lantern);
            hang(b, -i, 0, lantern);
        }
    }

    /** Hangs a lantern from the tunnel roof, if there is any roof left there. */
    private static void hang(Builder b, int x, int z, BlockState lantern) {
        if (b.inChunk(x, 3, z) && !b.open(x, 3, z)) b.set(x, 2, z, lantern);
    }

    private static void spawnBoss(Builder b) {
        if (!b.inChunk(0, 0, 0)) return; // only the chunk holding the centre spawns it, so there is one
        Overpressure boss = RiftEntities.OVERPRESSURE.get().create(b.level.getLevel());
        if (boss == null) return;
        BlockPos centre = b.at(0, 0, 0);
        boss.moveTo(centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5, 180, 0);
        boss.setDormant(true);
        b.level.addFreshEntityWithPassengers(boss);
    }
}
