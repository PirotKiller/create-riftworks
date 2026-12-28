package me.pirot.riftworks.nature;

import me.pirot.riftworks.Riftworks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * What grows in the realms: a kind of tree (giant fungi in the Steam Depths) and small plants for
 * each. The trees' shapes and how often things grow are in worldgen/configured_feature and
 * worldgen/placed_feature; each realm's biome lists what it has.
 */
public final class RiftNature {
    /** Ground that realm plants grow on, besides ordinary dirt. */
    static final TagKey<Block> SOIL = TagKey.create(Registries.BLOCK, Riftworks.id("realm_soil"));
    /** Structures that trees and plants keep out of. */
    static final TagKey<Structure> CLEARED = TagKey.create(Registries.STRUCTURE, Riftworks.id("cleared"));

    private static final DeferredRegister<PlacementModifierType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, Riftworks.MODID);
    static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<ClearOfStructures>> CLEAR_OF_STRUCTURES =
            PLACEMENTS.register("clear_of_structures", () -> () -> ClearOfStructures.CODEC);

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Riftworks.MODID);
    static final DeferredHolder<Feature<?>, PondFeature> POND =
            FEATURES.register("pond", () -> new PondFeature(BlockStateConfiguration.CODEC));

    // The Clockwork Realm
    public static final DeferredBlock<RotatedPillarBlock> BRASSWOOD_LOG = log("brasswood_log", MapColor.GOLD, SoundType.WOOD);
    public static final DeferredBlock<LeavesBlock> BRASSWOOD_LEAVES = leaves("brasswood_leaves", MapColor.COLOR_YELLOW, SoundType.AZALEA_LEAVES);
    public static final DeferredBlock<RiftSapling> BRASSWOOD_SAPLING = sapling("brasswood_sapling", MapColor.COLOR_YELLOW, "brasswood", 0);
    public static final DeferredBlock<RiftPlant> SPRING_GRASS = plant("spring_grass", MapColor.GOLD, true, 0);
    public static final DeferredBlock<RiftPlant> COGBLOOM = plant("cogbloom", MapColor.COLOR_ORANGE, false, 0);

    // The Steam Depths
    public static final DeferredBlock<RotatedPillarBlock> STEAMCAP_STEM = log("steamcap_stem", MapColor.WOOL, SoundType.STEM);
    public static final DeferredBlock<Block> STEAMCAP = register("steamcap", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.BASS).strength(0.2f).sound(SoundType.SHROOMLIGHT)
            .lightLevel(state -> 7)));
    /** A small fungus that grows into a giant steamcap. */
    public static final DeferredBlock<RiftSapling> KETTLE_SHROOM = sapling("kettle_shroom", MapColor.COLOR_ORANGE, "steamcap", 6);
    public static final DeferredBlock<RiftPlant> STEAM_REED = plant("steam_reed", MapColor.COLOR_CYAN, true, 0);

    // The Skyworks
    public static final DeferredBlock<RotatedPillarBlock> WINDWILLOW_LOG = log("windwillow_log", MapColor.SAND, SoundType.CHERRY_WOOD);
    public static final DeferredBlock<LeavesBlock> WINDWILLOW_LEAVES = leaves("windwillow_leaves", MapColor.COLOR_PINK, SoundType.CHERRY_LEAVES);
    public static final DeferredBlock<RiftSapling> WINDWILLOW_SAPLING = sapling("windwillow_sapling", MapColor.COLOR_PINK, "windwillow", 0);
    public static final DeferredBlock<RiftPlant> AETHER_GRASS = plant("aether_grass", MapColor.COLOR_LIGHT_BLUE, true, 0);
    public static final DeferredBlock<RiftPlant> CLOUDBELL = plant("cloudbell", MapColor.SNOW, false, 0);

    // The Rust Wastes
    public static final DeferredBlock<RotatedPillarBlock> RUSTWOOD_LOG = log("rustwood_log", MapColor.COLOR_BROWN, SoundType.WOOD);
    public static final DeferredBlock<LeavesBlock> RUSTWOOD_LEAVES = leaves("rustwood_leaves", MapColor.COLOR_RED, SoundType.GRASS);
    public static final DeferredBlock<RiftSapling> RUSTWOOD_SAPLING = sapling("rustwood_sapling", MapColor.COLOR_RED, "rustwood", 0);
    public static final DeferredBlock<RiftPlant> RUST_THISTLE = plant("rust_thistle", MapColor.COLOR_RED, false, 0);
    public static final DeferredBlock<RiftPlant> WIRE_BRAMBLE = plant("wire_bramble", MapColor.COLOR_BROWN, true, 0);

    private RiftNature() {}

    /** Also loads the class, so its blocks are registered before the block register is added to the bus. */
    public static void register(IEventBus bus) {
        PLACEMENTS.register(bus);
        FEATURES.register(bus);
    }

    private static <B extends Block> DeferredBlock<B> register(String name, Supplier<B> block) {
        return Riftworks.registerWithItem(name, block);
    }

    private static DeferredBlock<RotatedPillarBlock> log(String name, MapColor color, SoundType sound) {
        return register(name, () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(color)
                .instrument(NoteBlockInstrument.BASS).strength(2.0f).sound(sound).ignitedByLava()));
    }

    private static DeferredBlock<LeavesBlock> leaves(String name, MapColor color, SoundType sound) {
        return register(name, () -> new LeavesBlock(BlockBehaviour.Properties.of().mapColor(color).strength(0.2f)
                .randomTicks().sound(sound).noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)
                .isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false)));
    }

    private static BlockBehaviour.Properties small(MapColor color, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().instabreak().sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY).lightLevel(state -> light);
    }

    /** @param tree the configured feature it grows into */
    private static DeferredBlock<RiftSapling> sapling(String name, MapColor color, String tree, int light) {
        TreeGrower grower = new TreeGrower(Riftworks.MODID + ":" + tree, Optional.empty(),
                Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, Riftworks.id(tree))), Optional.empty());
        return register(name, () -> new RiftSapling(grower, small(color, light).randomTicks()));
    }

    /** @param grassy whether building over it replaces it, as with grass */
    private static DeferredBlock<RiftPlant> plant(String name, MapColor color, boolean grassy, int light) {
        return register(name, () -> {
            BlockBehaviour.Properties properties = small(color, light).offsetType(BlockBehaviour.OffsetType.XZ);
            return new RiftPlant(grassy ? properties.replaceable() : properties);
        });
    }
}
