package me.pirot.riftworks.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * Tends a Wind Shrine and lets nobody near it. Players who keep their distance are ignored; those who
 * come close are driven off with gusts of wind and a staff. It gives up the chase soon after they leave.
 */
public class WindMonk extends MachineMob {
    private static final int HOME_RADIUS = 10;
    /** How close to its home a player may come. */
    private static final int TRESPASS = 11;
    private static final int CHASE = 20;
    private static final double GUST_RANGE = 9;
    private static final int GUST_WINDUP = 8;
    private static final int GUST_COOLDOWN = 70;

    private int gustWindup;
    private int gustCooldown = 20;

    public WindMonk(EntityType<? extends WindMonk> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ARMOR, 2)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("gust", once("gust"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false,
                player -> fromHome(player) <= TRESPASS));
    }

    private double fromHome(LivingEntity entity) {
        return hasRestriction() ? Math.sqrt(entity.distanceToSqr(getRestrictCenter().getBottomCenter())) : distanceTo(entity);
    }

    /** One that wasn't given a shrine guards the spot where it appeared. */
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group) {
        if (!hasRestriction()) restrictTo(blockPosition(), HOME_RADIUS);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && fromHome(target) > CHASE) {
            setTarget(null);
            target = null;
        }
        if (gustCooldown > 0) gustCooldown--;
        if (gustWindup > 0) {
            getNavigation().stop();
            if (target != null) getLookControl().setLookAt(target);
            if (--gustWindup == 0 && target != null) gust(target);
        } else if (target != null && gustCooldown == 0 && distanceTo(target) <= GUST_RANGE && hasLineOfSight(target)) {
            gustWindup = GUST_WINDUP;
            gustCooldown = GUST_COOLDOWN;
            triggerAnim(ACTION, "gust");
        }
    }

    private void gust(LivingEntity target) {
        if (distanceTo(target) > GUST_RANGE + 2) return;
        target.hurt(damageSources().mobAttack(this), 2);
        Vec3 away = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        double push = 1.3 * (1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        target.setDeltaMovement(away.x * push, 0.4, away.z * push);
        target.hurtMarked = true;
        playSound(SoundEvents.BREEZE_SHOOT, 1, 1);
        ServerLevel server = (ServerLevel) level();
        for (int i = 1; i <= 4; i++) {
            Vec3 at = getEyePosition().add(away.scale(i * 1.5));
            server.sendParticles(ParticleTypes.GUST, at.x, at.y - 0.3, at.z, 1, 0, 0, 0, 0);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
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
    public float getVoicePitch() {
        return 1.5f;
    }
}
