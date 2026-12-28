package me.pirot.riftworks.world;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** Every structure design in the mod. Add a design here and a structure JSON for it, listed in one of the structure_set JSONs. */
public enum RiftKind implements StringRepresentable {
    // The Clockwork Realm
    FALLEN_GEAR("fallen_gear", new FallenGear()),
    STEAM_VENT("steam_vent", new SteamVent()),
    AUTOMATON_WORKSHOP("automaton_workshop", new AutomatonWorkshop()),
    CLOCK_TOWER("clock_tower", new ClockTower()),
    BROKEN_DRIVELINE("broken_driveline", new BrokenDriveline()),
    GOVERNOR_SANCTUM("governor_sanctum", new GovernorSanctum()),
    // The Steam Depths
    PUMP_HOUSE("pump_house", new PumpHouse()),
    GEYSER_TERRACE("geyser_terrace", new GeyserTerrace()),
    BOILER_HALL("boiler_hall", new BoilerHall()),
    // The Skyworks
    WINDMILL("windmill", new Windmill()),
    WIND_SHRINE("wind_shrine", new WindShrine()),
    SKY_DOCK("sky_dock", new SkyDock()),
    // The Rust Wastes
    SMOKESTACKS("smokestacks", new Smokestacks()),
    CRANE_WRECK("crane_wreck", new CraneWreck()),
    SCRAPYARD_PIT("scrapyard_pit", new ScrapyardPit());

    public static final Codec<RiftKind> CODEC = StringRepresentable.fromEnum(RiftKind::values);

    private final String id;
    final StructureDesign design;

    RiftKind(String id, StructureDesign design) {
        this.id = id;
        this.design = design;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    static RiftKind byName(String name) {
        for (RiftKind kind : values()) {
            if (kind.id.equals(name)) return kind;
        }
        return FALLEN_GEAR;
    }
}
