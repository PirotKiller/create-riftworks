package me.pirot.riftworks.worldtest;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import me.pirot.riftworks.RiftEntities;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.bus.api.IEventBus;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Generates every Riftworks structure in its real dimension without opening the game, draws each one
 * to a PNG and reports blocks that hang in the air. Run with {@code gradlew runWorldTest}; the pictures
 * and report.txt go to build/worldtest. Not part of the mod's jar.
 */
@Mod("riftworks_worldtest")
public final class WorldTest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final File OUT = new File(System.getProperty("riftworks.worldtest.out", "."));
    private static final int SITES = Integer.getInteger("riftworks.worldtest.sites", 3);
    private static final long SEED = Long.getLong("riftworks.worldtest.seed", 20261221L);
    /** Each realm with its structures. */
    private static final String[][] REALMS = {
            {"clockwork_realm", "fallen_gear", "steam_vent", "automaton_workshop", "clock_tower", "broken_driveline", "governor_sanctum"},
            {"steam_depths", "pump_house", "geyser_terrace", "boiler_hall"},
            {"skyworks", "windmill", "wind_shrine", "sky_dock"},
            {"rust_wastes", "smokestacks", "crane_wreck", "scrapyard_pit"}};
    /** Structures with no inside to walk into. */
    private static final Set<String> OPEN_AIR = Set.of("fallen_gear", "steam_vent", "broken_driveline", "geyser_terrace", "crane_wreck");

    /** Structures nobody lives in. */
    private static final Set<String> EMPTY = Set.of("fallen_gear", "steam_vent", "broken_driveline", "geyser_terrace", "automaton_workshop", "pump_house", "smokestacks");

    private final List<String> report = new ArrayList<>();

    public WorldTest(IEventBus bus) {
        if (Boolean.getBoolean("riftworks.mobtest")) {
            bus.addListener((RegisterGameTestsEvent event) -> event.register(MobTests.class));
            return;
        }
        bus.addListener((RegisterGameTestsEvent event) -> event.register(WorldTest.class));
        NeoForge.EVENT_BUS.addListener(this::run);
    }

    /** The test server refuses to start without a test; the work is done before it would run. */
    @GameTest(templateNamespace = "minecraft", template = "igloo/top")
    public static void placeholder(GameTestHelper helper) {
        helper.succeed();
    }

    private void run(ServerStartingEvent event) {
        int exit = 0;
        try {
            OUT.mkdirs();
            // The test server's world has structures turned off.
            Field options = PrimaryLevelData.class.getDeclaredField("worldOptions");
            options.setAccessible(true);
            options.set(event.getServer().getWorldData(), new WorldOptions(SEED, true, false));
            for (String[] realm : REALMS) {
                ServerLevel level = open(event.getServer(), realm[0]);
                scenery(level, realm[0]);
                for (int i = 1; i < realm.length; i++) draw(level, realm[i]);
                if (realm[0].equals("skyworks")) skyTraderMap(level);
            }
        } catch (Throwable t) {
            LOG.error("World test failed", t);
            report.add("FAILED: " + t);
            exit = 1;
        }
        try {
            java.nio.file.Files.write(new File(OUT, "report.txt").toPath(), report);
        } catch (java.io.IOException e) {
            LOG.error("Could not write the report", e);
        }
        Runtime.getRuntime().halt(exit);
    }

    /** The test server only makes flat vanilla dimensions, so make ours from its dimension JSON. */
    private static ServerLevel open(MinecraftServer server, String realm) throws Exception {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("create_riftworks", realm);
        LevelStem stem;
        try (var in = new InputStreamReader(server.getResourceManager().open(id.withPath("dimension/" + realm + ".json")), StandardCharsets.UTF_8)) {
            stem = LevelStem.CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseReader(in)).getOrThrow();
        }
        Field storage = MinecraftServer.class.getDeclaredField("storageSource");
        storage.setAccessible(true);
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
        ServerLevel level = new ServerLevel(server, Util.backgroundExecutor(), (LevelStorageSource.LevelStorageAccess) storage.get(server),
                (ServerLevelData) server.overworld().getLevelData(), key, stem, LoggerChunkProgressListener.createFromGameruleRadius(0),
                false, 0, List.of(), false, null);
        server.forgeGetWorldMap().put(key, level);
        server.markWorldsDirty();
        return level;
    }

    /** Who was placed in a structure when it generated. */
    private static String residents(ServerLevel level, BoundingBox box) {
        // The chunks just made take a moment to open up, and their creatures can't be seen until they have.
        List<Mob> mobs = List.of();
        for (long end = System.nanoTime() + 400_000_000L; mobs.isEmpty() && System.nanoTime() < end; ) {
            if (!level.getChunkSource().pollTask()) Thread.onSpinWait();
            mobs = level.getEntitiesOfClass(Mob.class, AABB.of(box));
        }
        Map<String, Integer> found = new TreeMap<>();
        for (Mob mob : mobs) {
            found.merge(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath() + (mob.hasRestriction() ? "" : " (no home)"), 1, Integer::sum);
        }
        return found.isEmpty() ? ", NOBODY HOME" : ", residents " + found;
    }

    /** The map a Sky Trader sells must lead to a real dock, found quickly enough not to freeze the game. */
    private void skyTraderMap(ServerLevel level) {
        var trader = RiftEntities.SKY_TRADER.get().create(level);
        trader.moveTo(500, 100, 500);
        long start = System.nanoTime();
        boolean map = trader.getOffers().stream().anyMatch(offer -> offer.getResult().is(Items.FILLED_MAP));
        report.add("sky trader map: " + (map ? "found a dock" : "NO MAP") + " in " + (System.nanoTime() - start) / 1_000_000 + " ms");
    }

    /** Draws a stretch of open country and counts what grows on it. */
    private void scenery(ServerLevel level, String realm) throws Exception {
        int top = Math.min(level.getMaxBuildHeight() - 1, 170);
        for (int i = 0; i < 3; i++) {
            int x = 4000 + i * 700;
            Region r = new Region(level, new BoundingBox(x, realm.equals("steam_depths") ? 30 : 60, 4000, x + 110, top, 4110));
            // A cave world can only be seen into from a cut.
            boolean cave = realm.equals("steam_depths");
            ImageIO.write(r.oblique(cave ? r.middleZ() : Integer.MAX_VALUE), "png", new File(OUT, realm + "-scenery-" + (i + 1) + ".png"));
            r.dump(new File(OUT, realm + "-scenery-" + (i + 1) + ".blocks"), new BlockPos(x + 55, 0, 4055));
            Map<String, Integer> plants = new TreeMap<>();
            for (BlockState state : r.blocks) {
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
                if (id.getNamespace().equals("create_riftworks") && (state.ignitedByLava() || !state.blocksMotion() || id.getPath().contains("steamcap"))
                        || state.is(Blocks.WATER)) plants.merge(id.getPath(), 1, Integer::sum);
            }
            report.add(realm + " scenery " + (i + 1) + ": " + plants);
            LOG.info(report.getLast());
        }
    }

    private void draw(ServerLevel level, String name) throws Exception {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("create_riftworks", name);
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, id));
        StructureSet set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).stream()
                .filter(s -> s.structures().stream().anyMatch(entry -> entry.structure().is(id))).findFirst().orElseThrow();
        RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) set.placement();
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        int found = 0;
        int tried = 0;
        for (int region = 1; found < SITES && region < 60; region++) {
            ChunkPos chunk = placement.getPotentialStructureChunk(seed, region * placement.spacing(), (region % 5) * placement.spacing());
            tried++;
            StructureStart start = level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure);
            if (start == null || !start.isValid()) continue;
            found++;
            var tag = start.getPieces().getFirst().createTag(StructurePieceSerializationContext.fromLevel(level));
            BlockPos origin = new BlockPos(tag.getInt("OriginX"), tag.getInt("OriginY"), tag.getInt("OriginZ"));
            Region r = new Region(level, start.getBoundingBox());
            String label = name + "-" + found;
            r.dump(new File(OUT, label + ".blocks"), origin);
            ImageIO.write(r.oblique(Integer.MAX_VALUE), "png", new File(OUT, label + ".png"));
            ImageIO.write(r.oblique(r.middleZ()), "png", new File(OUT, label + "-cut.png"));
            report.add(label + " at " + start.getBoundingBox().getCenter().toShortString() + " (origin " + origin.toShortString() + ")" + ": " + r.floating() + (OPEN_AIR.contains(name) ? "" : r.reachable(origin) ? ", way in is open" : ", NO WAY IN") + (EMPTY.contains(name) ? "" : residents(level, start.getBoundingBox())));
            LOG.info(report.getLast());
        }
        report.add(name + ": " + found + " placed out of " + tried + " tries");
    }

    /** A copy of the blocks around one structure. */
    private static final class Region {
        final BoundingBox box;
        final int w, h, l;
        final BlockState[] blocks;
        final ServerLevel level;

        Region(ServerLevel level, BoundingBox s) {
            this.level = level;
            int minY = Math.max(level.getMinBuildHeight(), s.minY() - 6);
            int maxY = Math.min(level.getMaxBuildHeight() - 1, s.maxY() + 6);
            box = new BoundingBox(s.minX() - 8, minY, s.minZ() - 8, s.maxX() + 8, maxY, s.maxZ() + 8);
            w = box.getXSpan();
            h = box.getYSpan();
            l = box.getZSpan();
            blocks = new BlockState[w * h * l];
            // Asking for the whole area at once lets the chunks generate side by side.
            ChunkPos middle = new ChunkPos(box.getCenter());
            level.getChunkSource().addRegionTicket(TicketType.START, middle, Math.max(w, l) / 32 + 2, Unit.INSTANCE);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = 0; x < w; x++) for (int z = 0; z < l; z++) for (int y = 0; y < h; y++) {
                blocks[at(x, y, z)] = level.getBlockState(pos.set(box.minX() + x, minY + y, box.minZ() + z));
            }
        }

        int at(int x, int y, int z) {
            return (y * l + z) * w + x;
        }

        /** Saves the blocks for tools/StructureShots.java, which draws them with their real textures. */
        void dump(File file, BlockPos origin) throws java.io.IOException {
            Map<BlockState, Integer> palette = new java.util.LinkedHashMap<>();
            for (BlockState state : blocks) palette.putIfAbsent(state, palette.size());
            try (var out = new java.io.DataOutputStream(new java.io.BufferedOutputStream(new java.io.FileOutputStream(file)))) {
                for (int n : new int[]{w, h, l, origin.getX() - box.minX(), origin.getY() - box.minY(), origin.getZ() - box.minZ(), palette.size()}) out.writeInt(n);
                for (BlockState state : palette.keySet()) {
                    out.writeUTF(state.toString().replace("Block{", "").replace("}", ""));
                    out.writeBoolean(state.isAir());
                    out.writeBoolean(state.isSolidRender(level, BlockPos.ZERO) || state.is(BlockTags.LEAVES));
                }
                for (BlockState state : blocks) out.writeShort(palette.get(state));
            }
        }

        int middleZ() {
            return l / 2;
        }

        /** Seen from the south and above; everything south of {@code cut} is left out. */
        BufferedImage oblique(int cut) {
            int s = 6;
            int d = 3;
            BufferedImage image = new BufferedImage(w * s, h * s + l * d, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) image.setRGB(x, y, 0x9FC4E0);
            for (int z = 0; z < Math.min(l, cut); z++) for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                BlockState state = blocks[at(x, y, z)];
                if (state.isAir()) continue;
                int color = state.getMapColor(level, new BlockPos(box.minX() + x, box.minY() + y, box.minZ() + z)).col;
                if (color == 0) color = 0xFFE080; // lanterns and the like have no map colour
                double speckle = 0.94 + 0.12 * ((x * 31 + y * 17 + z * 7) % 5) / 5.0;
                int top = (h - 1 - y) * s + z * d;
                fill(image, x * s, top, s, d, shade(color, 1.12 * speckle));
                fill(image, x * s, top + d, s, s, shade(color, (cut <= l && z == cut - 1 ? 0.5 : 0.75) * speckle));
            }
            return image;
        }

        private static void fill(BufferedImage image, int x0, int y0, int w, int h, int rgb) {
            for (int y = y0; y < Math.min(y0 + h, image.getHeight()); y++) for (int x = x0; x < x0 + w; x++) image.setRGB(x, y, rgb);
        }

        private static int shade(int rgb, double f) {
            int r = (int) Math.min(255, (rgb >> 16 & 255) * f);
            int g = (int) Math.min(255, (rgb >> 8 & 255) * f);
            int b = (int) Math.min(255, (rgb & 255) * f);
            return r << 16 | g << 8 | b;
        }

        private boolean ladder(int x, int y, int z) {
            return y >= 0 && y < h && blocks[at(x, y, z)].is(BlockTags.CLIMBABLE);
        }

        private boolean clear(int x, int y, int z) {
            return y >= h || !blocks[at(x, y, z)].blocksMotion();
        }

        /** Whether a player fits here with something to stand on, swim in or climb. */
        private boolean standable(int x, int y, int z) {
            return x >= 0 && z >= 0 && x < w && z < l && y > 0 && y < h && clear(x, y, z) && clear(x, y + 1, z)
                    && (!clear(x, y - 1, z) || !blocks[at(x, y, z)].getFluidState().isEmpty() || ladder(x, y, z) || ladder(x, y - 1, z));
        }

        /** Whether a player can walk, jump, swim or climb from the edge of the region to the structure's middle. */
        boolean reachable(BlockPos origin) {
            boolean[] seen = new boolean[blocks.length];
            IntArrayFIFOQueue queue = new IntArrayFIFOQueue();
            for (int x = 0; x < w; x++) for (int z = 0; z < l; z++) for (int y = 0; y < h; y++) {
                if ((x == 0 || z == 0 || x == w - 1 || z == l - 1) && standable(x, y, z)) {
                    seen[at(x, y, z)] = true;
                    queue.enqueue(at(x, y, z));
                }
            }
            while (!queue.isEmpty()) {
                int c = queue.dequeueInt();
                int x = c % w, z = c / w % l, y = c / w / l;
                if (Math.abs(box.minX() + x - origin.getX()) <= 3 && Math.abs(box.minZ() + z - origin.getZ()) <= 3
                        && Math.abs(box.minY() + y - origin.getY()) <= 2) return true;
                for (int[] n : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0, 0}}) {
                    for (int dy = 1; dy >= -4; dy--) {
                        int nx = x + n[0], ny = y + dy, nz = z + n[1];
                        if (!standable(nx, ny, nz) || seen[at(nx, ny, nz)]) continue;
                        if (dy == 1 && !clear(x, y + 2, z)) continue;
                        if (n[0] == 0 && n[1] == 0 && dy > 0 && !ladder(x, y, z)) continue;
                        seen[at(nx, ny, nz)] = true;
                        queue.enqueue(at(nx, ny, nz));
                    }
                }
            }
            return false;
        }

        /** Groups of blocks joined to nothing that reaches the edge of the region. */
        String floating() {
            int[] group = new int[blocks.length];
            List<String> loose = new ArrayList<>();
            int next = 1;
            for (int i = 0; i < blocks.length; i++) {
                if (group[i] != 0 || blocks[i].isAir()) continue;
                IntArrayFIFOQueue queue = new IntArrayFIFOQueue();
                queue.enqueue(i);
                group[i] = next;
                int size = 0;
                boolean anchored = false;
                while (!queue.isEmpty()) {
                    int c = queue.dequeueInt();
                    size++;
                    int x = c % w, z = c / w % l, y = c / w / l;
                    if (x == 0 || z == 0 || y == 0 || y == h - 1 || x == w - 1 || z == l - 1) anchored = true;
                    for (int[] n : new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                        int nx = x + n[0], ny = y + n[1], nz = z + n[2];
                        if (nx < 0 || ny < 0 || nz < 0 || nx >= w || ny >= h || nz >= l) continue;
                        int j = at(nx, ny, nz);
                        if (group[j] != 0 || blocks[j].isAir()) continue;
                        group[j] = next;
                        queue.enqueue(j);
                    }
                }
                // Branches and fungus caps that only touch at their corners are how the game grows them.
                boolean growth = blocks[i].is(BlockTags.LOGS) || blocks[i].is(BlockTags.LEAVES) || blocks[i].getBlock().getDescriptionId().contains("steamcap");
                if (!anchored && !growth) loose.add(size + "x " + blocks[i].getBlock().getDescriptionId().replaceAll(".*\\.", "")
                        + " at " + Arrays.toString(new int[]{box.minX() + i % w, box.minY() + i / w / l, box.minZ() + i / w % l}));
                next++;
            }
            return loose.isEmpty() ? "nothing floating" : "FLOATING " + loose.size() + " groups: " + String.join("; ", loose.subList(0, Math.min(8, loose.size())));
        }
    }
}
