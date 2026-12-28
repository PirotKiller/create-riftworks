package me.pirot.riftworks.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * An empty brass diving suit that trudges along the lake beds. It rises on a jet of bubbles under a
 * swimmer, and once it has hold of them it sinks and takes them down with it. A solid hit makes it let go.
 */
public class Diver extends MachineMob {
    private static final int GRIP_TICKS = 50;
    private static final int GRIP_COOLDOWN = 100;
    private static final float LET_GO_DAMAGE = 4;
    private static final double JET_REACH = 6;

    private int grip;
    private int gripCooldown;

    public Diver(EntityType<? extends Diver> type, Level level) {
        super(type, level);
        xpReward = 10;
        setPathfindingMalus(PathType.WATER, 0);
        setPathfindingMalus(PathType.WATER_BORDER, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 28)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    public static boolean checkSpawn(EntityType<Diver> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getFluidState(pos).is(FluidTags.WATER)
                && level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("grab", once("grab"));
    }

    @Override
    protected void registerGoals() {
        // No floating: it is far too heavy.
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && grip == 0 && gripCooldown == 0 && target.isInWater()) {
            grip = GRIP_TICKS;
            triggerAnim(ACTION, "grab");
            playSound(SoundEvents.CHAIN_PLACE, 1, 0.6f);
        }
        return hit;
    }

    public boolean isGripping() {
        return grip > 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (gripCooldown > 0) gripCooldown--;
        LivingEntity target = getTarget();
        if (grip > 0) {
            grip--;
            if (target == null || !target.isInWater() || distanceTo(target) > 4) grip = 0;
            else dragDown(target);
            if (grip == 0) gripCooldown = GRIP_COOLDOWN;
        } else if (target != null && isInWater() && target.isInWater() && target.getY() > getY() + 0.8) {
            rise(target);
        }
    }

    private void dragDown(LivingEntity target) {
        Vec3 pull = position().subtract(target.position()).multiply(0.15, 0, 0.15);
        target.setDeltaMovement(pull.x, -0.25, pull.z);
        target.hurtMarked = true;
        setDeltaMovement(getDeltaMovement().multiply(1, 0, 1).add(0, -0.25, 0));
        bubbles(2);
    }

    /** Jets up under a swimmer. */
    private void rise(LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        if (to.horizontalDistance() > JET_REACH) return;
        Vec3 aside = to.multiply(1, 0, 1).normalize().scale(Math.min(0.12, to.horizontalDistance() * 0.1));
        setDeltaMovement(aside.x, Math.min(0.3, getDeltaMovement().y + 0.08), aside.z);
        bubbles(4);
    }

    private void bubbles(int count) {
        ((ServerLevel) level()).sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.3, getZ(), count, 0.2, 0.1, 0.2, 0.05);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && amount >= LET_GO_DAMAGE && grip > 0) {
            grip = 0;
            gripCooldown = GRIP_COOLDOWN;
        }
        return hurt;
    }

    // Breathing underwater comes from the minecraft:can_breathe_under_water entity tag.

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this); // the default rejects any spot with liquid in it
    }

    @Override
    public float getVoicePitch() {
        return 0.7f;
    }
}
