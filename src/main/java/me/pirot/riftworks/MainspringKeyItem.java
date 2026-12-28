package me.pirot.riftworks;

import me.pirot.riftworks.entity.Governor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Used on the ground in the Clockwork Realm, it winds up and wakes the Governor. Consumed on use. */
public final class MainspringKeyItem extends Item {
    private static final double ONE_GOVERNOR_RADIUS = 64;

    public MainspringKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        if (level.dimension() != Realm.CLOCKWORK_REALM.dimension) return refuse(player, "wrong_realm");
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        if (!level.getEntitiesOfClass(Governor.class, new AABB(at).inflate(ONE_GOVERNOR_RADIUS)).isEmpty()) {
            return refuse(player, "already_awake");
        }
        Governor governor = RiftEntities.GOVERNOR.get().create(level);
        if (governor == null) return InteractionResult.FAIL;
        governor.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player == null ? 0 : player.getYRot() + 180, 0);
        if (!level.noCollision(governor)) return refuse(player, "no_room");
        level.addFreshEntity(governor);
        level.playSound(null, at, SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1.0f, 0.7f);
        context.getItemInHand().consume(1, player);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult refuse(Player player, String reason) {
        if (player != null) {
            player.displayClientMessage(Component.translatable("item.create_riftworks.mainspring_key." + reason), true);
        }
        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.create_riftworks.mainspring_key.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
