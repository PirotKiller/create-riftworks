package me.pirot.riftworks.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Dropped by the Dreadnought. A fast blade; right-click to fire one of the ship's cannon shells. */
public final class BroadsideCutlass extends BossWeapon {
    public BroadsideCutlass(Properties properties) {
        super(BOSS_TIER, 3, -2.0f, 1, properties);
    }

    @Override
    protected int usePower(ServerLevel level, Player user, ItemStack stack) {
        WeaponPowers.cannon(level, user, 1);
        return 80;
    }

    /** A thread of cannon smoke from the barrel on the blade, and a blue glint off the pommel gem. */
    @Override
    protected void ambient(Level level, Vec3 hand, Vec3 tip, RandomSource random) {
        if (random.nextInt(8) == 0) level.addParticle(ParticleTypes.SMOKE, tip.x, tip.y, tip.z, 0, 0.02, 0);
        if (random.nextInt(12) == 0) level.addParticle(dust(0x61EBFF, 0.5f), hand.x, hand.y, hand.z, 0, 0.01, 0);
    }
}
