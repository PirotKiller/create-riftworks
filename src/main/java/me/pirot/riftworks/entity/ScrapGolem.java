package me.pirot.riftworks.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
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
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * A lumbering heap of salvaged machinery. Sometimes a killing blow doesn't take: it collapses,
 * then drags itself back together at half health. It can only do that once.
 */
public class ScrapGolem extends MachineMob {
    private static final float REASSEMBLE_CHANCE = 0.4f;
    private static final int REASSEMBLE_TICKS = 30;

    private boolean reassembled;
    private int reassembling;

    public ScrapGolem(EntityType<? extends ScrapGolem> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("reassemble", once("reassemble"));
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
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide) return super.hurt(source, amount);
        // Pulling itself back together: nothing gets through until it's done.
        if (reassembling > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        boolean lethal = amount >= getHealth() + getAbsorptionAmount();
        if (lethal && !reassembled && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && random.nextFloat() < REASSEMBLE_CHANCE) {
            reassemble();
            return false;
        }
        return super.hurt(source, amount);
    }

    private void reassemble() {
        reassembled = true;
        reassembling = REASSEMBLE_TICKS;
        setHealth(getMaxHealth() / 2);
        getNavigation().stop();
        triggerAnim(ACTION, "reassemble");
        playSound(SoundEvents.ANVIL_PLACE, 1.0f, 0.6f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 1.2, getZ(), 20, 0.6, 0.8, 0.6, 0.1);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (reassembling > 0) {
            reassembling--;
            getNavigation().stop();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Reassembled", reassembled);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        reassembled = tag.getBoolean("Reassembled");
    }

    @Override
    public float getVoicePitch() {
        return 0.8f;
    }
}
