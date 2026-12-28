package me.pirot.riftworks.entity;

import me.pirot.riftworks.Riftworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * Picks over the Rust Wastes. Hand it junk (tag create_riftworks:junk) and it gives back something from
 * its own pile. It leaves players be unless they hit it, or open or break the chests of the wreck it lives in.
 */
public class Scavenger extends RealmFolk {
    private static final TagKey<Item> JUNK = TagKey.create(Registries.ITEM, Riftworks.id("junk"));
    private static final ResourceKey<LootTable> PILE = ResourceKey.create(Registries.LOOT_TABLE, Riftworks.id("gameplay/scavenger_barter"));
    private static final int THINKING_TICKS = 30;
    /** Chests within this many blocks of its home are its own. */
    private static final int CLAIM = 8;

    private int thinking;
    @Nullable
    private Player customer;

    public Scavenger(EntityType<? extends Scavenger> type, Level level) {
        super(type, level);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attributes() {
        return folkAttributes(24, 0.3).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.ARMOR, 3);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("barter", once("barter"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.9));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(JUNK) || !isAlive()) return super.mobInteract(player, hand);
        if (!level().isClientSide) {
            if (thinking > 0 || getTarget() != null) return InteractionResult.CONSUME; // busy, or cross with someone
            held.consume(1, player);
            thinking = THINKING_TICKS;
            customer = player;
            triggerAnim(ACTION, "barter");
            playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1, 0.8f);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (thinking == 0) return;
        getNavigation().stop();
        if (customer != null) getLookControl().setLookAt(customer);
        if (--thinking > 0) return;
        ServerLevel server = (ServerLevel) level();
        LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.THIS_ENTITY, this)
                .create(LootContextParamSets.PIGLIN_BARTER);
        Vec3 towards = customer != null && distanceTo(customer) < 10 ? customer.position() : position().add(getLookAngle());
        for (ItemStack stack : server.getServer().reloadableRegistries().getLootTable(PILE).getRandomItems(params)) {
            BehaviorUtils.throwItem(this, stack, towards.add(0, 1, 0));
        }
        playSound(SoundEvents.ITEM_PICKUP, 0.6f, 0.7f);
        customer = null;
    }

    public static void onChestOpened(PlayerInteractEvent.RightClickBlock event) {
        if (!event.isCanceled()) robbed(event.getEntity(), event.getLevel(), event.getPos());
    }

    public static void onChestBroken(BlockEvent.BreakEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof Level level) robbed(event.getPlayer(), level, event.getPos());
    }

    private static void robbed(Player player, Level level, BlockPos pos) {
        if (level.isClientSide || player.isCreative() || player.isSpectator()
                || !(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity)) return;
        for (Scavenger scavenger : level.getEntitiesOfClass(Scavenger.class, new AABB(pos).inflate(24))) {
            if (!scavenger.hasRestriction() || !scavenger.getRestrictCenter().closerThan(pos, CLAIM)) continue;
            scavenger.setTarget(player);
            scavenger.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1, 1.4f);
        }
    }
}
