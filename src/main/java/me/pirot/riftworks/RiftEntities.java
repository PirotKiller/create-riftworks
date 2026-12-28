package me.pirot.riftworks;

import me.pirot.riftworks.entity.BoilerGolem;
import me.pirot.riftworks.entity.ClockworkGuard;
import me.pirot.riftworks.entity.Diver;
import me.pirot.riftworks.entity.Dreadnought;
import me.pirot.riftworks.entity.DreadnoughtEngine;
import me.pirot.riftworks.entity.DreadnoughtShell;
import me.pirot.riftworks.entity.FlyingMachineMob;
import me.pirot.riftworks.entity.GearSpider;
import me.pirot.riftworks.entity.HotCoal;
import me.pirot.riftworks.entity.KiteRay;
import me.pirot.riftworks.entity.MagnetCrow;
import me.pirot.riftworks.entity.Governor;
import me.pirot.riftworks.entity.Overpressure;
import me.pirot.riftworks.entity.PropellerDrone;
import me.pirot.riftworks.entity.RealmFolk;
import me.pirot.riftworks.entity.RogueAutomaton;
import me.pirot.riftworks.entity.RustMite;
import me.pirot.riftworks.entity.ScaldEel;
import me.pirot.riftworks.entity.Scavenger;
import me.pirot.riftworks.entity.ScrapChunk;
import me.pirot.riftworks.entity.ScrapColossus;
import me.pirot.riftworks.entity.ScrapGolem;
import me.pirot.riftworks.entity.SkySalvager;
import me.pirot.riftworks.entity.SkyTrader;
import me.pirot.riftworks.entity.SpringHound;
import me.pirot.riftworks.entity.Stoker;
import me.pirot.riftworks.entity.Tinker;
import me.pirot.riftworks.entity.ValveImp;
import me.pirot.riftworks.entity.Welder;
import me.pirot.riftworks.entity.WindMonk;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Creatures and the items that belong to them. Each realm's creatures are grouped together. */
public final class RiftEntities {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Riftworks.MODID);

    // The Clockwork Realm
    public static final DeferredHolder<EntityType<?>, EntityType<GearSpider>> GEAR_SPIDER =
            type("gear_spider", GearSpider::new, 1.0f, 0.6f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<RogueAutomaton>> ROGUE_AUTOMATON =
            type("rogue_automaton", RogueAutomaton::new, 0.7f, 2.0f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<SpringHound>> SPRING_HOUND =
            type("spring_hound", SpringHound::new, 0.9f, 0.85f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<Governor>> GOVERNOR =
            type("governor", Governor::new, 2.4f, 4.0f, 10);

    // The Steam Depths (the golem and the imp walk on magma, so they don't burn)
    public static final DeferredHolder<EntityType<?>, EntityType<BoilerGolem>> BOILER_GOLEM =
            type("boiler_golem", BoilerGolem::new, 1.2f, 2.2f, 8, true);
    public static final DeferredHolder<EntityType<?>, EntityType<ScaldEel>> SCALD_EEL =
            type("scald_eel", ScaldEel::new, 0.9f, 0.5f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<ValveImp>> VALVE_IMP =
            type("valve_imp", ValveImp::new, 0.6f, 0.9f, 8, true);
    public static final DeferredHolder<EntityType<?>, EntityType<Overpressure>> OVERPRESSURE =
            type("overpressure", Overpressure::new, 3.0f, 3.4f, 10, true);

    // The Skyworks
    public static final DeferredHolder<EntityType<?>, EntityType<KiteRay>> KITE_RAY =
            type("kite_ray", KiteRay::new, 1.6f, 0.5f, 10);
    public static final DeferredHolder<EntityType<?>, EntityType<PropellerDrone>> PROPELLER_DRONE =
            type("propeller_drone", PropellerDrone::new, 0.6f, 0.5f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<SkySalvager>> SKY_SALVAGER =
            type("sky_salvager", SkySalvager::new, 0.6f, 1.95f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<Dreadnought>> DREADNOUGHT =
            type("dreadnought", Dreadnought::new, 5.0f, 3.5f, 12);
    // The Rust Wastes
    public static final DeferredHolder<EntityType<?>, EntityType<RustMite>> RUST_MITE =
            type("rust_mite", RustMite::new, 0.6f, 0.4f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<ScrapGolem>> SCRAP_GOLEM =
            type("scrap_golem", ScrapGolem::new, 1.4f, 2.6f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<MagnetCrow>> MAGNET_CROW =
            type("magnet_crow", MagnetCrow::new, 0.7f, 0.6f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<ScrapColossus>> SCRAP_COLOSSUS =
            type("scrap_colossus", ScrapColossus::new, 3.0f, 5.0f, 10);
    public static final DeferredHolder<EntityType<?>, EntityType<ScrapChunk>> SCRAP_CHUNK =
            TYPES.register("scrap_chunk", () -> EntityType.Builder.<ScrapChunk>of(ScrapChunk::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f).clientTrackingRange(6).updateInterval(10).build("scrap_chunk"));

    // Villager-sized: the friendly folk first, then the fighters
    public static final DeferredHolder<EntityType<?>, EntityType<Tinker>> TINKER = folk("tinker", Tinker::new, 0.6f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<ClockworkGuard>> CLOCKWORK_GUARD = folk("clockwork_guard", ClockworkGuard::new, 0.7f, 2.0f);
    public static final DeferredHolder<EntityType<?>, EntityType<SkyTrader>> SKY_TRADER = folk("sky_trader", SkyTrader::new, 0.6f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<Scavenger>> SCAVENGER = folk("scavenger", Scavenger::new, 0.6f, 1.95f);
    public static final DeferredHolder<EntityType<?>, EntityType<Stoker>> STOKER = type("stoker", Stoker::new, 0.7f, 1.95f, 8, true);
    public static final DeferredHolder<EntityType<?>, EntityType<Diver>> DIVER = type("diver", Diver::new, 0.7f, 1.95f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<WindMonk>> WIND_MONK = type("wind_monk", WindMonk::new, 0.6f, 1.95f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<Welder>> WELDER = type("welder", Welder::new, 0.6f, 1.95f, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<HotCoal>> HOT_COAL =
            TYPES.register("hot_coal", () -> EntityType.Builder.<HotCoal>of(HotCoal::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).clientTrackingRange(4).updateInterval(10).build("hot_coal"));

    /** The Dreadnought's engines and shells are not counted against the monster spawn cap. */
    public static final DeferredHolder<EntityType<?>, EntityType<DreadnoughtEngine>> DREADNOUGHT_ENGINE =
            TYPES.register("dreadnought_engine", () -> EntityType.Builder.of(DreadnoughtEngine::new, MobCategory.MISC)
                    .sized(1.2f, 1.2f).clientTrackingRange(12).updateInterval(1).build("dreadnought_engine"));
    public static final DeferredHolder<EntityType<?>, EntityType<DreadnoughtShell>> DREADNOUGHT_SHELL =
            TYPES.register("dreadnought_shell", () -> EntityType.Builder.<DreadnoughtShell>of(DreadnoughtShell::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(10).build("dreadnought_shell"));

    public static final DeferredItem<Item> PRECISION_GEAR = Riftworks.ITEMS.registerSimpleItem("precision_gear");
    public static final DeferredItem<MainspringKeyItem> MAINSPRING_KEY = Riftworks.ITEMS.register("mainspring_key",
            () -> new MainspringKeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> GOVERNOR_FLYWHEEL = Riftworks.ITEMS.registerSimpleItem("governor_flywheel",
            new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    /** Steam Depths fuel. Its burn time (4x coal) is set in data/neoforge/data_maps/item/furnace_fuels.json. */
    public static final DeferredItem<Item> PRESSURE_CRYSTAL = Riftworks.ITEMS.registerSimpleItem("pressure_crystal");
    public static final DeferredItem<Item> OVERPRESSURE_CORE = Riftworks.ITEMS.registerSimpleItem("overpressure_core",
            new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    /** Skyworks sail fabric; crafts into Create windmill sails. */
    public static final DeferredItem<Item> AETHER_CLOTH = Riftworks.ITEMS.registerSimpleItem("aether_cloth");
    /** Rust Wastes salvage; Create's crushing wheels break it into metal nuggets (data/create_riftworks/recipe/crushing). */
    public static final DeferredItem<Item> SCRAP_SALVAGE = Riftworks.ITEMS.registerSimpleItem("scrap_salvage");
    public static final DeferredItem<Item> COLOSSUS_CORE = Riftworks.ITEMS.registerSimpleItem("colossus_core",
            new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    public static final DeferredItem<Item> DREADNOUGHT_WHEEL = Riftworks.ITEMS.registerSimpleItem("dreadnought_wheel",
            new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    static {
        egg("gear_spider", GEAR_SPIDER, 0xC9A24A, 0x3A2E22);
        egg("rogue_automaton", ROGUE_AUTOMATON, 0x8B8E86, 0xD6A536);
        egg("spring_hound", SPRING_HOUND, 0xB87333, 0x2C7A71);
        egg("governor", GOVERNOR, 0xD6A536, 0xE0663A);
        egg("boiler_golem", BOILER_GOLEM, 0x5A5F5C, 0xE0663A);
        egg("scald_eel", SCALD_EEL, 0xB87333, 0xE3E8EA);
        egg("valve_imp", VALVE_IMP, 0xD6A536, 0xB03A2E);
        egg("overpressure", OVERPRESSURE, 0x3F423D, 0xFFB066);
        egg("kite_ray", KITE_RAY, 0xE8E2CF, 0x61EBFF);
        egg("propeller_drone", PROPELLER_DRONE, 0x8B8E86, 0x61EBFF);
        egg("sky_salvager", SKY_SALVAGER, 0x6B5A3A, 0xE8E2CF);
        egg("dreadnought", DREADNOUGHT, 0x6B5A3A, 0xD6A536);
        egg("rust_mite", RUST_MITE, 0x8A4A2A, 0x2C7A71);
        egg("scrap_golem", SCRAP_GOLEM, 0x6E4532, 0x8B8E86);
        egg("magnet_crow", MAGNET_CROW, 0x3A2E2A, 0xB03A2E);
        egg("scrap_colossus", SCRAP_COLOSSUS, 0x6E4532, 0xFF6A3A);
        egg("tinker", TINKER, 0xD6A536, 0x6B4A2E);
        egg("clockwork_guard", CLOCKWORK_GUARD, 0xB8862E, 0x2C7A71);
        egg("sky_trader", SKY_TRADER, 0xE8E2CF, 0xD06A8A);
        egg("scavenger", SCAVENGER, 0x8A5A3A, 0xC9B27A);
        egg("stoker", STOKER, 0x2B2B2E, 0xFF7A2A);
        egg("diver", DIVER, 0xC98A3A, 0x3FA7A0);
        egg("wind_monk", WIND_MONK, 0xF4F0E6, 0x61EBFF);
        egg("welder", WELDER, 0x6E4532, 0xFFE27A);
    }

    private RiftEntities() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(RiftEntities::attributes);
        bus.addListener(RiftEntities::spawnPlacements);
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> type(
            String name, EntityType.EntityFactory<T> factory, float width, float height, int trackingRange) {
        return type(name, factory, width, height, trackingRange, false);
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> type(
            String name, EntityType.EntityFactory<T> factory, float width, float height, int trackingRange, boolean fireImmune) {
        return TYPES.register(name, () -> {
            EntityType.Builder<T> builder = EntityType.Builder.of(factory, MobCategory.MONSTER)
                    .sized(width, height).clientTrackingRange(trackingRange);
            if (fireImmune) builder.fireImmune();
            return builder.build(name);
        });
    }

    /** Not a monster: stays on Peaceful and has its own small spawn cap. */
    private static <T extends RealmFolk> DeferredHolder<EntityType<?>, EntityType<T>> folk(
            String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return TYPES.register(name, () -> EntityType.Builder.of(factory, MobCategory.CREATURE)
                .sized(width, height).clientTrackingRange(8).build(name));
    }

    private static void egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int base, int spots) {
        Riftworks.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, base, spots, new Item.Properties()));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(GEAR_SPIDER.get(), GearSpider.attributes().build());
        event.put(ROGUE_AUTOMATON.get(), RogueAutomaton.attributes().build());
        event.put(SPRING_HOUND.get(), SpringHound.attributes().build());
        event.put(GOVERNOR.get(), Governor.attributes().build());
        event.put(BOILER_GOLEM.get(), BoilerGolem.attributes().build());
        event.put(SCALD_EEL.get(), ScaldEel.attributes().build());
        event.put(VALVE_IMP.get(), ValveImp.attributes().build());
        event.put(OVERPRESSURE.get(), Overpressure.attributes().build());
        event.put(KITE_RAY.get(), KiteRay.attributes().build());
        event.put(PROPELLER_DRONE.get(), PropellerDrone.attributes().build());
        event.put(SKY_SALVAGER.get(), SkySalvager.attributes().build());
        event.put(DREADNOUGHT.get(), Dreadnought.attributes().build());
        event.put(DREADNOUGHT_ENGINE.get(), DreadnoughtEngine.attributes().build());
        event.put(RUST_MITE.get(), RustMite.attributes().build());
        event.put(SCRAP_GOLEM.get(), ScrapGolem.attributes().build());
        event.put(MAGNET_CROW.get(), MagnetCrow.attributes().build());
        event.put(SCRAP_COLOSSUS.get(), ScrapColossus.attributes().build());
        event.put(TINKER.get(), Tinker.attributes().build());
        event.put(CLOCKWORK_GUARD.get(), ClockworkGuard.attributes().build());
        event.put(SKY_TRADER.get(), SkyTrader.attributes().build());
        event.put(SCAVENGER.get(), Scavenger.attributes().build());
        event.put(STOKER.get(), Stoker.attributes().build());
        event.put(DIVER.get(), Diver.attributes().build());
        event.put(WIND_MONK.get(), WindMonk.attributes().build());
        event.put(WELDER.get(), Welder.attributes().build());
    }

    // Land creatures spawn on solid ground at any light level (the Clockwork Realm sits in a
    // permanent sunset). Eels spawn in water. Which creatures spawn where is set by each biome's
    // spawners; bosses are only summoned or placed by their dungeons.
    private static void spawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(SCALD_EEL.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ScaldEel::checkSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(DIVER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Diver::checkSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        for (EntityType<? extends RealmFolk> type : new EntityType[]{TINKER.get(), CLOCKWORK_GUARD.get(), SKY_TRADER.get(), SCAVENGER.get()}) {
            event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    RealmFolk::checkSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
        // Flyers spawn in open air high enough to be among the Skyworks islands.
        for (EntityType<? extends Monster> type : new EntityType[]{KITE_RAY.get(), PROPELLER_DRONE.get(), MAGNET_CROW.get()}) {
            event.register(type, SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                    FlyingMachineMob::checkSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
        for (EntityType<? extends Monster> type : new EntityType[]{GEAR_SPIDER.get(), ROGUE_AUTOMATON.get(), SPRING_HOUND.get(),
                BOILER_GOLEM.get(), VALVE_IMP.get(), SKY_SALVAGER.get(), RUST_MITE.get(), SCRAP_GOLEM.get(), STOKER.get(), WIND_MONK.get(), WELDER.get()}) {
            event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }
}
