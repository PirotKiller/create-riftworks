package me.pirot.riftworks.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * A rusty mechanical crow with a magnet in its beak. It dives at players, and its magnet can
 * yank the tool or weapon out of their hand and fling it a few blocks away (it lands on the
 * ground; the crow doesn't keep it). After a dive it flaps off for a moment before coming back.
 */
public class MagnetCrow extends FlyingMachineMob {
    private static final float SNATCH_CHANCE = 0.3f;
    private static final int RETREAT_TICKS = 50;

    private int retreating;

    public MagnetCrow(EntityType<? extends MagnetCrow> type, Level level) {
        super(type, level);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.FLYING_SPEED, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("snatch", once("snatch"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, player -> retreating > 0, 10, 1.2, 1.4, player -> true));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (retreating > 0) retreating--;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !level().isClientSide) {
            retreating = RETREAT_TICKS;
            if (target instanceof Player player && random.nextFloat() < SNATCH_CHANCE) snatch(player);
        }
        return hit;
    }

    /** Pulls the held tool or weapon out of the player's hand and flings it away. */
    private void snatch(Player player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() || !held.isDamageableItem() || player.getAbilities().instabuild) return;
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ItemEntity flung = new ItemEntity(level(), player.getX(), player.getEyeY() - 0.3, player.getZ(), held);
        Vec3 away = player.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.35);
        flung.setDeltaMovement(away.x, 0.35, away.z);
        flung.setPickUpDelay(20);
        level().addFreshEntity(flung);
        triggerAnim(ACTION, "snatch");
        playSound(SoundEvents.CHAIN_HIT, 1.0f, 1.5f);
        player.displayClientMessage(Component.translatable("entity.create_riftworks.magnet_crow.snatched", held.getHoverName()), true);
    }

    @Override
    public float getVoicePitch() {
        return 1.5f;
    }
}
