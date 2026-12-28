package me.pirot.riftworks.entity;

import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Someone to trade with. Uses the villager trading screen, but always sells the same things and restocks by itself. */
public abstract class Trader extends RealmFolk implements Merchant {
    private static final int RESTOCK_TICKS = 12000;
    private static final double EARSHOT = 8;

    @Nullable
    private Player customer;
    @Nullable
    private MerchantOffers offers;
    /** Game time when used-up trades come back, or 0 if nothing has been sold since the last time. */
    private long restockAt;

    protected Trader(EntityType<? extends Trader> type, Level level) {
        super(type, level);
    }

    /** Fills in what it sells. Called once, on the server, the first time anyone asks. */
    protected abstract void stock(ServerLevel level, MerchantOffers offers);

    protected static MerchantOffer offer(ItemLike cost, int count, ItemLike result, int amount, int uses) {
        return new MerchantOffer(new ItemCost(cost, count), new ItemStack(result, amount), uses, 2, 0);
    }

    protected static MerchantOffer offer(ItemLike cost, int count, ItemLike extra, int extraCount, ItemStack result, int uses) {
        return new MerchantOffer(new ItemCost(cost, count), Optional.of(new ItemCost(extra, extraCount)), result, uses, 2, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.3));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.9));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive() || customer != null || player.isSecondaryUseActive()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide) {
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (customer != null) {
            // Stands still and looks at whoever it's dealing with, until they walk off.
            getNavigation().stop();
            getLookControl().setLookAt(customer);
            if (!customer.isAlive() || distanceTo(customer) > EARSHOT) setTradingPlayer(null);
        } else if (restockAt > 0 && level().getGameTime() >= restockAt) {
            restockAt = 0;
            if (offers != null) offers.forEach(MerchantOffer::resetUses);
        }
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        setTradingPlayer(null);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("RestockAt", restockAt);
        if (offers != null && !offers.isEmpty()) {
            tag.put("Offers", MerchantOffers.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), offers).getOrThrow());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        restockAt = tag.getLong("RestockAt");
        if (tag.contains("Offers")) {
            offers = MerchantOffers.CODEC.parse(registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("Offers"))
                    .resultOrPartial(Util.prefix("Failed to load a trader's offers: ", com.mojang.logging.LogUtils.getLogger()::warn)).orElse(null);
        }
    }

    // ---- Merchant

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        customer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return customer;
    }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) {
            offers = new MerchantOffers();
            if (level() instanceof ServerLevel server) stock(server, offers);
        }
        return offers;
    }

    @Override
    public void overrideOffers(@Nullable MerchantOffers offers) {}

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        if (restockAt == 0) restockAt = level().getGameTime() + RESTOCK_TICKS;
        if (level() instanceof ServerLevel server) ExperienceOrb.award(server, position().add(0, 0.5, 0), 2 + random.nextInt(3));
        triggerAnim(ACTION, "trade");
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {}

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {}

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.NOTE_BLOCK_BELL.value();
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }
}
