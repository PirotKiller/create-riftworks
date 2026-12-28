package me.pirot.riftworks.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Dropped by the Overpressure. Right-click to fire a steam jet through every foe in a 10-block line. */
public final class SteamLance extends BossWeapon {
    public SteamLance(Properties properties) {
        super(BOSS_TIER, 2, -2.4f, 1, properties);
    }

    @Override
    protected int usePower(ServerLevel level, Player user, ItemStack stack) {
        WeaponPowers.steamJet(level, user, 10, 7);
        return 30;
    }

    /** Wisps of steam leak from the lance's nozzle. */
    @Override
    protected void ambient(Level level, Vec3 hand, Vec3 tip, RandomSource random) {
        if (random.nextInt(4) != 0) return;
        level.addParticle(ParticleTypes.WHITE_SMOKE, tip.x, tip.y, tip.z,
                (random.nextDouble() - 0.5) * 0.01, 0.025, (random.nextDouble() - 0.5) * 0.01);
    }
}
