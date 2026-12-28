package me.pirot.riftworks.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A small, quick brass imp with a valve wheel on its back. It darts in, hits, and runs. Sometimes
 * it steals an item from the player's backpack (never the held item or armour) and keeps running;
 * it won't despawn while it carries loot, and drops it when killed.
 */
public class ValveImp extends MachineMob {
    private static final float STEAL_CHANCE = 0.35f;
    private static final int FLEE_TICKS = 80;

    private ItemStack stolen = ItemStack.EMPTY;
    private int fleeing;

    public ValveImp(EntityType<? extends ValveImp> type, Level level) {
        super(type, level);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.38)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("steal", once("steal"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        // After a hit it runs, and keeps running while it holds something it stole.
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, player -> isRunning(), 16, 1.2, 1.5, player -> true));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private boolean isRunning() {
        return fleeing > 0 || !stolen.isEmpty();
    }

    @Override
    public void tick() {
        super.tick();
        if (fleeing > 0) fleeing--;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && !level().isClientSide) {
            fleeing = FLEE_TICKS;
            if (stolen.isEmpty() && target instanceof Player player && random.nextFloat() < STEAL_CHANCE) steal(player);
        }
        return hit;
    }

    private void steal(Player player) {
        if (player.getAbilities().instabuild) return;
        Inventory inventory = player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < inventory.items.size(); slot++) {
            if (slot != inventory.selected && !inventory.items.get(slot).isEmpty()) slots.add(slot);
        }
        if (slots.isEmpty()) return;
        int slot = slots.get(random.nextInt(slots.size()));
        stolen = inventory.removeItemNoUpdate(slot);
        setPersistenceRequired();
        triggerAnim(ACTION, "steal");
        playSound(SoundEvents.ITEM_PICKUP, 1.0f, 1.6f);
        player.displayClientMessage(Component.translatable("entity.create_riftworks.valve_imp.stole", stolen.getHoverName()), true);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!stolen.isEmpty()) {
            spawnAtLocation(stolen);
            stolen = ItemStack.EMPTY;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!stolen.isEmpty()) tag.put("Stolen", stolen.save(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        stolen = ItemStack.parseOptional(registryAccess(), tag.getCompound("Stolen"));
    }

    @Override
    public float getVoicePitch() {
        return 1.8f;
    }
}
