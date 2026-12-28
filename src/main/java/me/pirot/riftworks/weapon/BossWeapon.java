package me.pirot.riftworks.weapon;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.SimpleTier;

import java.util.List;

/**
 * A weapon dropped by a realm boss. It fights like a netherite-grade sword (repaired with netherite
 * ingots) and has a right-click power with a cooldown; some also do something on fully charged
 * hits ({@link #onChargedHit}). Its tooltip lists its powers from the lang keys
 * {@code <item key>.power1} and {@code .power2}.
 */
public abstract class BossWeapon extends SwordItem {
    static final Tier BOSS_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2500, 9f, 4f, 15,
            () -> Ingredient.of(Items.NETHERITE_INGOT));

    private final int powerLines;

    protected BossWeapon(Tier tier, int damage, float speed, int powerLines, Properties properties) {
        super(tier, properties.attributes(createAttributes(tier, damage, speed)).fireResistant());
        this.powerLines = powerLines;
    }

    /** The right-click power, run on the server. Returns the cooldown in ticks, or 0 if nothing happened. */
    protected abstract int usePower(ServerLevel level, Player user, ItemStack stack);

    /** Called (on the server) when the wielder lands a fully charged hit. */
    protected void onChargedHit(ServerLevel level, Player user, LivingEntity target) {}

    /**
     * Called on the client every tick while the weapon is held in the main hand, to give off
     * particles. {@code hand} is roughly where the wielder grips it; {@code tip} is about where its
     * head or point is (both work in first and third person).
     */
    protected void ambient(Level level, Vec3 hand, Vec3 tip, RandomSource random) {}

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        super.inventoryTick(stack, level, holder, slot, selected);
        if (!level.isClientSide || !selected || !(holder instanceof Player player)) return;
        double yaw = Math.toRadians(player.getYRot());
        Vec3 look = player.getLookAngle();
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        if (player.getMainArm() == HumanoidArm.LEFT) right = right.reverse();
        Vec3 hand = player.getEyePosition().add(0, -0.45, 0).add(look.scale(0.45)).add(right.scale(0.38));
        Vec3 tip = hand.add(look.scale(0.55)).add(0, 0.35, 0);
        ambient(level, hand, tip, level.getRandom());
    }

    /** A small coloured dust mote, for ambient effects. */
    static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), size);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (user.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level instanceof ServerLevel server) {
            int cooldown = usePower(server, user, stack);
            if (cooldown <= 0) return InteractionResultHolder.fail(stack);
            user.getCooldowns().addCooldown(this, cooldown);
            stack.hurtAndBreak(1, user, LivingEntity.getSlotForHand(hand));
        }
        user.swing(hand, true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (int i = 1; i <= powerLines; i++) {
            tooltip.add(Component.translatable(getDescriptionId() + ".power" + i).withStyle(ChatFormatting.GOLD));
        }
    }
}
