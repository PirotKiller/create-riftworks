package me.pirot.riftworks.entity;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import me.pirot.riftworks.nature.RiftNature;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * The Clockwork Realm's friendly mechanic. It trades in gears and brass, and mends a damaged item held
 * out to it for a brass ingot. Clockwork Guards come to its aid.
 */
public class Tinker extends Trader {
    private static final TagKey<Item> BRASS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/brass"));
    /** Durability mended for one ingot. */
    private static final int MEND = 250;

    public Tinker(EntityType<? extends Tinker> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return folkAttributes(24, 0.25);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("trade", once("trade"), "repair", once("repair"));
    }

    @Override
    protected void stock(ServerLevel level, MerchantOffers offers) {
        offers.add(offer(Items.COPPER_INGOT, 8, AllItems.BRASS_INGOT, 3, 12));
        offers.add(offer(RiftNature.COGBLOOM, 5, AllBlocks.COGWHEEL, 4, 12));
        offers.add(offer(AllItems.BRASS_INGOT, 6, RiftEntities.PRECISION_GEAR, 1, 8));
        offers.add(offer(RiftEntities.PRECISION_GEAR, 2, AllItems.ELECTRON_TUBE, 3, 8));
        offers.add(offer(RiftEntities.PRECISION_GEAR, 3, AllItems.PRECISION_MECHANISM, 1, 4));
        offers.add(offer(RiftEntities.PRECISION_GEAR, 6, Items.CLOCK, 1, new ItemStack(RiftEntities.MAINSPRING_KEY.get()), 1));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !held.isDamaged() || !isAlive() || player.isSecondaryUseActive()) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel server) {
            boolean paid = player.hasInfiniteMaterials()
                    || player.getInventory().clearOrCountMatchingItems(stack -> stack.is(BRASS), 1, player.inventoryMenu.getCraftSlots()) > 0;
            if (paid) {
                held.setDamageValue(Math.max(0, held.getDamageValue() - MEND));
                getLookControl().setLookAt(player);
                triggerAnim(ACTION, "repair");
                playSound(SoundEvents.SMITHING_TABLE_USE, 0.8f, 1.2f);
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.1, getZ(), 10, 0.3, 0.3, 0.3, 0.1);
            } else {
                player.displayClientMessage(Component.translatable("entity." + Riftworks.MODID + ".tinker.needs_brass"), true);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker) ClockworkGuard.call(this, attacker);
        return hurt;
    }
}
