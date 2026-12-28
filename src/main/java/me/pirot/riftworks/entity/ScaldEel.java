package me.pirot.riftworks.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A copper eel that lives in the Steam Depths' boiling lakes. It only hunts players who are in
 * the water, darts in to bite, and can't live long out of it.
 */
public class ScaldEel extends MachineMob {
    private static final int DRY_GRACE = 60;
    private int dryTicks;

    public ScaldEel(EntityType<? extends ScaldEel> type, Level level) {
        super(type, level);
        xpReward = 5;
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        setPathfindingMalus(PathType.WATER, 0);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 1.2)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    /** Spawns only in water, deep enough to swim in. */
    public static boolean checkSpawn(EntityType<ScaldEel> type, LevelAccessor level, MobSpawnType reason,
                                     BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && level.getFluidState(pos).is(FluidTags.WATER)
                && level.getFluidState(pos.above()).is(FluidTags.WATER);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 10));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> target.isInWater()));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance() && isInWater()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
        } else {
            super.travel(input);
        }
    }

    @Override
    public void aiStep() {
        if (!isInWater() && onGround() && verticalCollision) {
            // Flopping on land.
            setDeltaMovement(getDeltaMovement().add((random.nextFloat() * 2 - 1) * 0.05, 0.4, (random.nextFloat() * 2 - 1) * 0.05));
            setOnGround(false);
            hasImpulse = true;
        }
        super.aiStep();
        if (!level().isClientSide) {
            if (isInWaterOrBubble()) {
                dryTicks = 0;
            } else if (++dryTicks > DRY_GRACE && tickCount % 20 == 0) {
                hurt(damageSources().dryOut(), 2);
            }
        }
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
        return 1.4f;
    }
}
