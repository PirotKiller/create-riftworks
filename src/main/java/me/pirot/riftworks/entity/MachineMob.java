package me.pirot.riftworks.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Shared base for every realm's hostile creatures: mechanical sounds, and spawning at any light level. */
public abstract class MachineMob extends Monster implements Machine {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected MachineMob(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    protected static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay(name);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    /**
     * Vanilla monsters rate positions by darkness, and natural spawning rejects any spot rated
     * below zero, so in the realm's permanent bright sunset nothing would ever spawn. Machines
     * don't care about light: every spot is equally good.
     */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0.0f;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) triggerAnim(ACTION, "attack");
        return hit;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHAIN_STEP, 0.35f, getVoicePitch());
    }
}
