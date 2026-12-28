package me.pirot.riftworks.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Keeps the peace around a Tinker's home: it fights hostile creatures that come near, and any player
 * who hurts it, another guard or a Tinker. Otherwise it leaves players alone. Mends itself when idle.
 */
public class ClockworkGuard extends RealmFolk {
    private static final double CALL_RANGE = 24;

    public ClockworkGuard(EntityType<? extends ClockworkGuard> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attributes() {
        return folkAttributes(36, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    /** Brings the guards nearby to someone's defence. */
    static void call(LivingEntity victim, LivingEntity attacker) {
        if (attacker instanceof ClockworkGuard || attacker instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        for (ClockworkGuard guard : victim.level().getEntitiesOfClass(ClockworkGuard.class, victim.getBoundingBox().inflate(CALL_RANGE))) {
            guard.setTarget(attacker);
        }
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.9));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        // A boss is more than a guard's job.
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                mob -> mob instanceof Enemy && !(mob instanceof RiftBoss)));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getTarget() == null && getHealth() < getMaxHealth() && tickCount % 40 == 0) heal(1);
    }

    @Override
    public float getVoicePitch() {
        return 0.95f;
    }
}
