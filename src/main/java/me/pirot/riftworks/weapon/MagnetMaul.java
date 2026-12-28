package me.pirot.riftworks.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Dropped by the Scrap Colossus. A heavy maul; right-click to magnetize, dragging foes within 10 blocks to you. */
public final class MagnetMaul extends BossWeapon {
    public MagnetMaul(Properties properties) {
        super(BOSS_TIER, 4, -3.0f, 1, properties);
    }

    @Override
    protected int usePower(ServerLevel level, Player user, ItemStack stack) {
        WeaponPowers.magnetize(level, user, user, 10);
        return 160;
    }

    /** The magnet head crackles with sparks. */
    @Override
    protected void ambient(Level level, Vec3 hand, Vec3 tip, RandomSource random) {
        if (random.nextInt(4) != 0) return;
        level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                tip.x + (random.nextDouble() - 0.5) * 0.3, tip.y + (random.nextDouble() - 0.5) * 0.3, tip.z + (random.nextDouble() - 0.5) * 0.3,
                (random.nextDouble() - 0.5) * 0.05, (random.nextDouble() - 0.5) * 0.05, (random.nextDouble() - 0.5) * 0.05);
    }
}
