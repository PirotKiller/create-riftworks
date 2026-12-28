package me.pirot.riftworks.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Mob;

/** Remembers the place a mob keeps to (its vanilla "restriction"), which the game itself doesn't save. */
final class Homes {
    private Homes() {}

    static void save(Mob mob, CompoundTag tag) {
        if (!mob.hasRestriction()) return;
        tag.put("Home", NbtUtils.writeBlockPos(mob.getRestrictCenter()));
        tag.putInt("HomeRadius", (int) mob.getRestrictRadius());
    }

    static void load(Mob mob, CompoundTag tag) {
        NbtUtils.readBlockPos(tag, "Home").ifPresent(home -> mob.restrictTo(home, tag.getInt("HomeRadius")));
    }
}
