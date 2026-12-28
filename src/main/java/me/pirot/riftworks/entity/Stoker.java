package me.pirot.riftworks.entity;

import me.pirot.riftworks.RiftBlocks;
import me.pirot.riftworks.Riftworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/** Lobs hot coals from its furnace. Near fire, magma or a steam vent it is stoked: it moves faster and throws two at a time. */
public class Stoker extends MachineMob implements RangedAttackMob {
    private static final AttributeModifier STOKED = new AttributeModifier(Riftworks.id("stoked"), 0.45, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    private static final int WARMTH = 4;
    /** Ticks from starting the throw to letting go. */
    private static final int WINDUP = 5;

    private int windup;

    public Stoker(EntityType<? extends Stoker> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 22)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("throw", once("throw"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 35, 60, 12));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        windup = WINDUP;
        triggerAnim(ACTION, "throw");
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (windup > 0 && --windup == 0 && getTarget() != null) {
            toss(getTarget(), 0);
            if (stoked()) toss(getTarget(), 1.6);
        }
        if (tickCount % 20 == 0) warmUp();
    }

    private boolean stoked() {
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(STOKED.id());
    }

    private void warmUp() {
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        BlockPos feet = blockPosition();
        boolean warm = BlockPos.betweenClosedStream(feet.offset(-WARMTH, -1, -WARMTH), feet.offset(WARMTH, 2, WARMTH))
                .anyMatch(pos -> hot(level().getBlockState(pos)));
        if (warm) {
            speed.addOrUpdateTransientModifier(STOKED);
            ((ServerLevel) level()).sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.4, getZ(), 4, 0.25, 0.3, 0.25, 0.01);
        } else {
            speed.removeModifier(STOKED.id());
        }
    }

    private static boolean hot(BlockState state) {
        return state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES) || state.is(Blocks.LAVA)
                || state.is(Blocks.MAGMA_BLOCK) || state.is(RiftBlocks.STEAM_VENT.get());
    }

    /** @param aside how far to one side of the target to aim */
    private void toss(LivingEntity target, double aside) {
        HotCoal coal = new HotCoal(level(), this);
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat > 0.1) {
            dx += -dz / flat * aside;
            dz += (target.getX() - getX()) / flat * aside;
        }
        coal.shoot(dx, target.getY(0.33) - coal.getY() + flat * 0.2, dz, 1.1f, 4);
        level().addFreshEntity(coal);
        playSound(SoundEvents.BLAZE_SHOOT, 0.6f, 1.3f);
    }

    @Override
    public float getVoicePitch() {
        return 0.9f;
    }
}
