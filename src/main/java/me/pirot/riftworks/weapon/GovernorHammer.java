package me.pirot.riftworks.weapon;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Dropped by the Governor. A heavy, slow hammer: fully charged hits send a shockwave through the
 * foes around the target. Right-click to overspeed (Speed II and Haste II for 6 seconds).
 */
public final class GovernorHammer extends BossWeapon {
    public GovernorHammer(Properties properties) {
        super(BOSS_TIER, 5, -3.2f, 2, properties);
    }

    @Override
    protected void onChargedHit(ServerLevel level, Player user, LivingEntity target) {
        WeaponPowers.shockwave(level, user, target, 3.5, 6);
    }

    @Override
    protected int usePower(ServerLevel level, Player user, ItemStack stack) {
        user.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1));
        user.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 120, 1));
        level.playSound(null, user.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.0f, 1.6f);
        return 600;
    }

    /** Embers rise off the furnace core in the hammer's head. */
    @Override
    protected void ambient(Level level, Vec3 hand, Vec3 tip, RandomSource random) {
        if (random.nextInt(3) != 0) return;
        level.addParticle(dust(random.nextBoolean() ? 0xFF8A3C : 0xD6A536, 0.6f),
                tip.x + (random.nextDouble() - 0.5) * 0.25, tip.y + (random.nextDouble() - 0.5) * 0.25, tip.z + (random.nextDouble() - 0.5) * 0.25,
                0, 0.02, 0);
    }
}
