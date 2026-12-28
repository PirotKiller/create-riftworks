package me.pirot.riftworks.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Map;

/** Patches up damaged Scrap Golems in the middle of a fight, and burns anyone it reaches with its torch. Best dealt with first. */
public class Welder extends MachineMob {
    private static final double HELP_RANGE = 16;
    private static final double TORCH_REACH = 3;
    private static final int WELD_INTERVAL = 15;
    private static final float WELD_AMOUNT = 3;

    public Welder(EntityType<? extends Welder> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("weld", once("weld"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new WeldGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) target.igniteForSeconds(2);
        return hit;
    }

    @Override
    public float getVoicePitch() {
        return 1.1f;
    }

    /** Runs to the most battered golem nearby and works on it until it's whole. */
    private final class WeldGoal extends Goal {
        @Nullable
        private ScrapGolem patient;
        private int timer;

        private WeldGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            // Goals are only asked every other tick, so a plain tick count could be missed for ever.
            if (random.nextInt(reducedTickDelay(10)) != 0) return false;
            patient = level().getEntitiesOfClass(ScrapGolem.class, getBoundingBox().inflate(HELP_RANGE), Welder::needsWork).stream()
                    .min(Comparator.comparingDouble(golem -> golem.getHealth() / golem.getMaxHealth())).orElse(null);
            return patient != null;
        }

        @Override
        public boolean canContinueToUse() {
            return patient != null && needsWork(patient) && distanceTo(patient) < HELP_RANGE * 1.5;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (patient == null) return;
            getLookControl().setLookAt(patient);
            if (distanceTo(patient) > TORCH_REACH) {
                if (tickCount % 5 == 0) getNavigation().moveTo(patient, 1.2);
                return;
            }
            getNavigation().stop();
            if (++timer % WELD_INTERVAL != 0) return;
            patient.heal(WELD_AMOUNT);
            triggerAnim(ACTION, "weld");
            playSound(SoundEvents.LAVA_EXTINGUISH, 0.4f, 1.8f);
            ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, patient.getX(), patient.getY() + 1.2, patient.getZ(), 14, 0.5, 0.6, 0.5, 0.2);
        }

        @Override
        public void stop() {
            patient = null;
            timer = 0;
            getNavigation().stop();
        }
    }

    private static boolean needsWork(ScrapGolem golem) {
        return golem.isAlive() && golem.getHealth() < golem.getMaxHealth();
    }
}
