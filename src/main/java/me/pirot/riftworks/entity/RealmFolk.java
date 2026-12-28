package me.pirot.riftworks.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Shared base for the people of the realms: machines that leave players alone. They aren't monsters,
 * so they stay on Peaceful and the boss weapons' powers pass them by. Those a structure is home to
 * keep near it and never despawn.
 */
public abstract class RealmFolk extends PathfinderMob implements Machine {
    /** Wanderers of one kind are never closer together than this. */
    private static final int ELBOW_ROOM = 64;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected RealmFolk(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    protected static AttributeSupplier.Builder folkAttributes(double health, double speed) {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    protected static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay(name);
    }

    /** Lone wanderers: any light, solid ground, and none of the same kind around. */
    public static boolean checkSpawn(EntityType<? extends RealmFolk> type, LevelAccessor level, MobSpawnType reason,
                                     BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), type)) return false;
        if (reason != MobSpawnType.NATURAL) return true;
        return random.nextInt(4) == 0 && level.getEntitiesOfClass(RealmFolk.class,
                new AABB(pos).inflate(ELBOW_ROOM), folk -> folk.getType() == type).isEmpty();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) triggerAnim(ACTION, "attack");
        return hit;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        Homes.save(this, tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Homes.load(this, tag);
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
        playSound(SoundEvents.CHAIN_STEP, 0.25f, getVoicePitch());
    }

    @Override
    public float getVoicePitch() {
        return 1.3f + (random.nextFloat() - 0.5f) * 0.1f;
    }
}
