package me.pirot.riftworks;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

public enum Realm implements StringRepresentable {
    CLOCKWORK_REALM("clockwork_realm", "clockwork", 0xffb132, 80),
    STEAM_DEPTHS("steam_depths", "steam", 0xe3e8ea, 56),
    SKYWORKS("skyworks", "sky", 0x61ebff, 96),
    RUST_WASTES("rust_wastes", "rust", 0xe66335, 72);

    public final String id;
    public final String cylinderId;
    public final String displayKey;
    public final ResourceKey<Level> dimension;
    public final int particleColor;
    public final int fallbackY;

    Realm(String id, String prefix, int color, int y) {
        this.id = id;
        cylinderId = prefix + "_cylinder";
        displayKey = "realm." + Riftworks.MODID + "." + id;
        dimension = ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.fromNamespaceAndPath(Riftworks.MODID, id));
        particleColor = color;
        fallbackY = y;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public static boolean contains(ResourceKey<Level> dimension) {
        for (Realm realm : values()) {
            if (realm.dimension.equals(dimension)) return true;
        }
        return false;
    }
}
