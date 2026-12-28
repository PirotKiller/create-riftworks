package me.pirot.riftworks;

import com.simibubi.create.api.stress.BlockStressValues;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import me.pirot.riftworks.client.RiftworksClient;
import me.pirot.riftworks.entity.Scavenger;
import me.pirot.riftworks.nature.RiftNature;
import me.pirot.riftworks.weapon.RiftWeapons;
import me.pirot.riftworks.world.RiftStructures;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@Mod(Riftworks.MODID)
public final class Riftworks {
    public static final String MODID = "create_riftworks";
    public static final TagKey<Block> FRAMES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(MODID, "rift_frames"));

    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<Block> FRAME = BLOCKS.register("rift_frame", () -> new Block(brass()));
    public static final DeferredBlock<RiftDriveBlock> DRIVE = BLOCKS.register("rift_drive", () -> new RiftDriveBlock(brass()));
    public static final DeferredBlock<RealmPortalBlock> PORTAL = BLOCKS.register("rift_portal", () ->
            new RealmPortalBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable()
                    .strength(-1, 3600000).lightLevel(state -> 11).sound(SoundType.GLASS)));
    /** Seals the treasure vault in the Governor's sanctum. Unbreakable; the Governor's death breaks it. */
    public static final DeferredBlock<Block> GOVERNOR_SEAL = BLOCKS.register("governor_seal", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1, 3600000)
                    .noLootTable().lightLevel(state -> 5).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));
    /** Seals the treasure vault in the Overpressure's Boiler Hall; the Overpressure's death breaks it. */
    public static final DeferredBlock<Block> OVERPRESSURE_SEAL = BLOCKS.register("overpressure_seal", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(-1, 3600000)
                    .noLootTable().lightLevel(state -> 5).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));
    /** Seals the treasure vault on the Dreadnought's sky dock; the Dreadnought's death breaks it. */
    public static final DeferredBlock<Block> DREADNOUGHT_SEAL = BLOCKS.register("dreadnought_seal", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1, 3600000)
                    .noLootTable().lightLevel(state -> 5).sound(SoundType.WOOD).pushReaction(PushReaction.BLOCK)));
    /** Seals the bunker vault in the Scrapyard Pit; the Scrap Colossus's death breaks it. */
    public static final DeferredBlock<Block> COLOSSUS_SEAL = BLOCKS.register("colossus_seal", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(-1, 3600000)
                    .noLootTable().lightLevel(state -> 5).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)));
    /** Heaps of rusted scrap in the Scrapyard Pit. The Scrap Colossus rips them up to plate itself (tag colossus_scrap); breaking them first weakens it. */
    public static final DeferredBlock<Block> SCRAP_HEAP = BLOCKS.register("scrap_heap", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(2.5f, 6)
                    .requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK)));
    /** Turned during the Overpressure fight to bleed its pressure. Unbreakable so the arena can't be broken. */
    public static final DeferredBlock<PressureValveBlock> PRESSURE_VALVE = BLOCKS.register("pressure_valve", () ->
            new PressureValveBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(-1, 3600000)
                    .noLootTable().lightLevel(state -> state.getValue(PressureValveBlock.VENTED) ? 3 : 7)
                    .sound(SoundType.COPPER).pushReaction(PushReaction.BLOCK)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftDriveBlockEntity>> DRIVE_ENTITY =
            ENTITIES.register("rift_drive", () -> BlockEntityType.Builder.of(RiftDriveBlockEntity::new, DRIVE.get()).build(null));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    /** Registers a block and its item. Only before the registers are added to the bus. */
    public static <B extends Block> DeferredBlock<B> registerWithItem(String name, Supplier<B> block) {
        DeferredBlock<B> holder = BLOCKS.register(name, block);
        ITEMS.registerSimpleBlockItem(holder);
        return holder;
    }

    private static BlockBehaviour.Properties brass() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(5, 6)
                .requiresCorrectToolForDrops().sound(SoundType.METAL);
    }

    public Riftworks(IEventBus bus, ModContainer container) {
        ITEMS.registerSimpleBlockItem(FRAME);
        ITEMS.registerSimpleBlockItem(DRIVE);
        ITEMS.registerSimpleBlockItem(GOVERNOR_SEAL);
        ITEMS.registerSimpleBlockItem(OVERPRESSURE_SEAL);
        ITEMS.registerSimpleBlockItem(PRESSURE_VALVE);
        ITEMS.registerSimpleBlockItem(DREADNOUGHT_SEAL);
        ITEMS.registerSimpleBlockItem(COLOSSUS_SEAL);
        ITEMS.registerSimpleBlockItem(SCRAP_HEAP);
        // The portal has no item: only a powered rift drive can create it.
        for (Realm realm : Realm.values()) {
            ITEMS.register(realm.cylinderId, () -> new RiftCylinderItem(realm));
        }
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.create_riftworks"))
                .icon(() -> DRIVE.get().asItem().getDefaultInstance())
                .displayItems((params, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                .build());

        // These register blocks, creatures and their items, so they must run before BLOCKS and ITEMS are added to the bus.
        RiftBlocks.init();
        RiftNature.register(bus);
        RiftEntities.register(bus);
        RiftWeapons.register(ITEMS);
        RiftStructures.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        container.registerConfig(ModConfig.Type.COMMON, RiftConfig.SPEC);
        bus.addListener(this::setup);
        NeoForge.EVENT_BUS.addListener(Scavenger::onChestOpened);
        NeoForge.EVENT_BUS.addListener(Scavenger::onChestBroken);
        if (FMLEnvironment.dist.isClient()) RiftworksClient.init(bus);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> BlockStressValues.IMPACTS.register(DRIVE.get(), RiftConfig.STRESS_IMPACT::get));
    }
}
