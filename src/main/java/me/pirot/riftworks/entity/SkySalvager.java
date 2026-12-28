package me.pirot.riftworks.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * A scavenger of the floating islands, wearing a folding glider. It throws a grappling hook to
 * yank a distant player toward it, then fights them up close. The glider slows its falls, so it
 * never takes fall damage.
 */
public class SkySalvager extends MachineMob {
    private static final double HOOK_MIN = 4;
    private static final double HOOK_MAX = 14;
    private static final int HOOK_WINDUP = 10;
    private static final int HOOK_COOLDOWN = 120;
    private static final double GLIDE_FALL_SPEED = -0.15;

    private int hookCooldown = 60;
    private int hookWindup;

    public SkySalvager(EntityType<? extends SkySalvager> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("hook", once("hook"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (hookWindup > 0) {
            getNavigation().stop();
            if (target != null) getLookControl().setLookAt(target);
            if (--hookWindup == 0 && target != null) hook(target);
            return;
        }
        if (hookCooldown > 0) hookCooldown--;
        if (target == null || hookCooldown > 0) return;
        double distance = distanceTo(target);
        if (distance >= HOOK_MIN && distance <= HOOK_MAX && hasLineOfSight(target)) {
            hookWindup = HOOK_WINDUP;
            hookCooldown = HOOK_COOLDOWN;
            triggerAnim(ACTION, "hook");
        }
    }

    /** Yanks the target most of the way here, with a little lift so it clears the ground. */
    private void hook(LivingEntity target) {
        if (!(level() instanceof ServerLevel server) || !hasLineOfSight(target)) return;
        Vec3 from = target.position();
        Vec3 toHere = position().subtract(from);
        Vec3 pull = toHere.multiply(1, 0, 1).normalize().scale(Math.min(1.8, 0.25 * toHere.horizontalDistance()));
        target.setDeltaMovement(pull.x, 0.45, pull.z);
        target.hurtMarked = true;
        playSound(SoundEvents.CHAIN_PLACE, 1.2f, 0.8f);
        Vec3 step = getEyePosition().subtract(target.getEyePosition());
        for (double t = 0; t <= 1; t += 0.08) {
            Vec3 p = target.getEyePosition().add(step.scale(t));
            server.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // The glider: falls are slow and harmless.
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < GLIDE_FALL_SPEED) setDeltaMovement(motion.x, GLIDE_FALL_SPEED, motion.z);
        resetFallDistance();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public float getVoicePitch() {
        return 1.2f;
    }
}
