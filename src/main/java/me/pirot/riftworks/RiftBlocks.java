package me.pirot.riftworks;

import net.minecraft.util.ColorRGBA;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Supplier;

/**
 * The terrain blocks each realm is built from (see each realm's worldgen/noise_settings and its
 * biome's ore features). Grouped by realm; every block also gets an item.
 */
public final class RiftBlocks {
    // The Clockwork Realm
    public static final DeferredBlock<Block> FOUNDRY_STONE = stone("foundry_stone", MapColor.METAL, SoundType.NETHERITE_BLOCK, 1.8f);
    public static final DeferredBlock<Block> GEARWORK = stone("gearwork", MapColor.GOLD, SoundType.METAL, 2.0f);
    public static final DeferredBlock<Block> CLOCKWORK_PLATE = stone("clockwork_plate", MapColor.GOLD, SoundType.METAL, 2.5f);
    public static final DeferredBlock<DropExperienceBlock> BRASS_VEIN = ore("brass_vein", MapColor.METAL, SoundType.NETHERITE_BLOCK);

    // The Steam Depths
    public static final DeferredBlock<Block> BOILER_STONE = stone("boiler_stone", MapColor.COLOR_BLACK, SoundType.BASALT, 1.25f);
    public static final DeferredBlock<Block> ASHEN_BASALT = stone("ashen_basalt", MapColor.COLOR_GRAY, SoundType.BASALT, 1.25f);
    public static final DeferredBlock<SteamVentBlock> STEAM_VENT = register("steam_vent", () -> new SteamVentBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(1.25f, 4.2f).sound(SoundType.BASALT).lightLevel(state -> 3)));
    public static final DeferredBlock<DropExperienceBlock> PRESSURE_CRYSTAL_ORE = ore("pressure_crystal_ore", MapColor.COLOR_BLACK, SoundType.BASALT);

    // The Skyworks
    public static final DeferredBlock<Block> CLOUDSTONE = stone("cloudstone", MapColor.SNOW, SoundType.CALCITE, 1.0f);
    public static final DeferredBlock<Block> CLOUD_SOIL = register("cloud_soil", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.5f).sound(SoundType.ROOTED_DIRT)));
    public static final DeferredBlock<Block> AETHER_TURF = register("aether_turf", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6f).sound(SoundType.GRASS)));

    // The Rust Wastes
    public static final DeferredBlock<Block> RUSTROCK = stone("rustrock", MapColor.TERRACOTTA_ORANGE, SoundType.STONE, 1.5f);
    public static final DeferredBlock<Block> RUST_SANDSTONE = stone("rust_sandstone", MapColor.COLOR_ORANGE, SoundType.STONE, 0.8f);
    public static final DeferredBlock<ColoredFallingBlock> RUST_SAND = register("rust_sand", () -> new ColoredFallingBlock(
            new ColorRGBA(0xB0603A), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
                    .instrument(NoteBlockInstrument.SNARE).strength(0.5f).sound(SoundType.SAND)));
    public static final DeferredBlock<DropExperienceBlock> SCRAP_VEIN = ore("scrap_vein", MapColor.TERRACOTTA_ORANGE, SoundType.STONE);

    private RiftBlocks() {}

    /** Forces the class to load so its blocks are registered before the registers are added to the bus. */
    static void init() {}

    private static <B extends Block> DeferredBlock<B> register(String name, Supplier<B> block) {
        return Riftworks.registerWithItem(name, block);
    }

    private static DeferredBlock<Block> stone(String name, MapColor color, SoundType sound, float hardness) {
        return register(name, () -> new Block(BlockBehaviour.Properties.of().mapColor(color)
                .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(hardness, 6.0f).sound(sound)));
    }

    /** An ore that drops experience when mined without Silk Touch, like vanilla ores. */
    private static DeferredBlock<DropExperienceBlock> ore(String name, MapColor color, SoundType sound) {
        return register(name, () -> new DropExperienceBlock(UniformInt.of(1, 4), BlockBehaviour.Properties.of()
                .mapColor(color).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .strength(3.0f, 3.0f).sound(sound)));
    }
}
