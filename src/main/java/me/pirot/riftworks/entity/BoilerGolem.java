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
 * A walking boiler from the Steam Depths. Slow and heavily armoured. When something hits it up
 * close, it vents scalding steam that burns and shoves back everything around it, so fighting it
 * in melee costs health; bows, or hitting and backing off, work better.
 */
public class BoilerGolem extends MachineMob {
    private static final double VENT_RADIUS = 3.0;
    private static final float VENT_DAMAGE = 4;
    private static final int VENT_COOLDOWN = 40;

    private int ventCooldown;

    public BoilerGolem(EntityType<? extends BoilerGolem> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("vent", once("vent"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (ventCooldown > 0) ventCooldown--;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && ventCooldown == 0 && isAlive() && source.getDirectEntity() instanceof LivingEntity attacker
                && attacker.distanceToSqr(this) <= VENT_RADIUS * VENT_RADIUS) {
            vent();
        }
        return hurt;
    }

    private void vent() {
        if (!(level() instanceof ServerLevel server)) return;
        ventCooldown = VENT_COOLDOWN;
        triggerAnim(ACTION, "vent");
        playSound(SoundEvents.FIRE_EXTINGUISH, 1.5f, 0.6f);
        server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.2, getZ(), 40, 1.2, 0.6, 1.2, 0.08);
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(VENT_RADIUS),
                e -> e != this && !(e instanceof MachineMob) && e.isAlive())) {
            victim.hurt(damageSources().mobAttack(this), VENT_DAMAGE);
            Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.8);
            victim.push(away.x, 0.3, away.z);
            victim.hurtMarked = true;
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.7f;
    }
}
