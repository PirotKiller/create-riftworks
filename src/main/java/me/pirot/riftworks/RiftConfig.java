package me.pirot.riftworks;

import net.neoforged.neoforge.common.ModConfigSpec;

final class RiftConfig {
    static final ModConfigSpec.IntValue REQUIRED_SPEED;
    static final ModConfigSpec.DoubleValue STRESS_IMPACT;
    static final ModConfigSpec.IntValue MAX_SIZE;
    static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.translation("create_riftworks.configuration.riftDrive").push("riftDrive");
        REQUIRED_SPEED = builder.comment("Minimum speed in RPM, in either direction.")
                .translation("create_riftworks.configuration.requiredSpeed").defineInRange("requiredSpeed", 64, 1, 256);
        STRESS_IMPACT = builder.comment("Stress units per RPM.")
                .translation("create_riftworks.configuration.stressImpact").defineInRange("stressImpact", 16.0, 0.0, 65536.0);
        builder.pop();
        builder.translation("create_riftworks.configuration.portal").push("portal");
        MAX_SIZE = builder.comment("Maximum portal area is this number squared.")
                .translation("create_riftworks.configuration.maxSize").defineInRange("maxSize", 21, 1, 128);
        builder.pop();
        SPEC = builder.build();
    }
}
