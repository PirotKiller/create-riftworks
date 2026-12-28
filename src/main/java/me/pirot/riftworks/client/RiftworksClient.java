package me.pirot.riftworks.client;

import me.pirot.riftworks.RiftEntities;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only setup. Only loaded on the client (see Riftworks). */
public final class RiftworksClient {
    private RiftworksClient() {}

    public static void init(IEventBus bus) {
        bus.addListener(RiftworksClient::renderers);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(RiftEntities.GEAR_SPIDER.get(), c -> new MachineRenderer<>(c, "gear_spider", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.ROGUE_AUTOMATON.get(), c -> new MachineRenderer<>(c, "rogue_automaton", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.SPRING_HOUND.get(), c -> new MachineRenderer<>(c, "spring_hound", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.GOVERNOR.get(), c -> new MachineRenderer<>(c, "governor", 1.0f, 1.6f));
        event.registerEntityRenderer(RiftEntities.BOILER_GOLEM.get(), c -> new MachineRenderer<>(c, "boiler_golem", 1.0f, 0.7f));
        event.registerEntityRenderer(RiftEntities.SCALD_EEL.get(), c -> new MachineRenderer<>(c, "scald_eel", 1.0f, 0.3f));
        event.registerEntityRenderer(RiftEntities.VALVE_IMP.get(), c -> new MachineRenderer<>(c, "valve_imp", 1.0f, 0.35f));
        event.registerEntityRenderer(RiftEntities.OVERPRESSURE.get(), c -> new MachineRenderer<>(c, "overpressure", 1.0f, 1.8f));
        event.registerEntityRenderer(RiftEntities.KITE_RAY.get(), c -> new MachineRenderer<>(c, "kite_ray", 1.0f, 0.6f));
        event.registerEntityRenderer(RiftEntities.PROPELLER_DRONE.get(), c -> new MachineRenderer<>(c, "propeller_drone", 1.0f, 0.3f));
        event.registerEntityRenderer(RiftEntities.SKY_SALVAGER.get(), c -> new MachineRenderer<>(c, "sky_salvager", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.DREADNOUGHT.get(), c -> new MachineRenderer<>(c, "dreadnought", 1.0f, 2.5f));
        event.registerEntityRenderer(RiftEntities.DREADNOUGHT_ENGINE.get(), c -> new MachineRenderer<>(c, "dreadnought_engine", 1.0f, 0.0f));
        event.registerEntityRenderer(RiftEntities.DREADNOUGHT_SHELL.get(), c -> new ThrownItemRenderer<>(c, 2.5f, false));
        event.registerEntityRenderer(RiftEntities.RUST_MITE.get(), c -> new MachineRenderer<>(c, "rust_mite", 1.0f, 0.3f));
        event.registerEntityRenderer(RiftEntities.SCRAP_GOLEM.get(), c -> new MachineRenderer<>(c, "scrap_golem", 1.0f, 0.8f));
        event.registerEntityRenderer(RiftEntities.MAGNET_CROW.get(), c -> new MachineRenderer<>(c, "magnet_crow", 1.0f, 0.3f));
        event.registerEntityRenderer(RiftEntities.SCRAP_COLOSSUS.get(), c -> new MachineRenderer<>(c, "scrap_colossus", 1.0f, 2.0f));
        event.registerEntityRenderer(RiftEntities.TINKER.get(), c -> new MachineRenderer<>(c, "tinker", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.CLOCKWORK_GUARD.get(), c -> new MachineRenderer<>(c, "clockwork_guard", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.SKY_TRADER.get(), c -> new MachineRenderer<>(c, "sky_trader", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.SCAVENGER.get(), c -> new MachineRenderer<>(c, "scavenger", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.STOKER.get(), c -> new MachineRenderer<>(c, "stoker", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.DIVER.get(), c -> new MachineRenderer<>(c, "diver", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.WIND_MONK.get(), c -> new MachineRenderer<>(c, "wind_monk", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.WELDER.get(), c -> new MachineRenderer<>(c, "welder", 1.0f, 0.5f));
        event.registerEntityRenderer(RiftEntities.HOT_COAL.get(), c -> new ThrownItemRenderer<>(c, 0.8f, true));
        event.registerEntityRenderer(RiftEntities.SCRAP_CHUNK.get(), c -> new ThrownItemRenderer<>(c, 2.0f, false));
    }
}
