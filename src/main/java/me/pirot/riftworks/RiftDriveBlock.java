package me.pirot.riftworks;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class RiftDriveBlock extends HorizontalAxisKineticBlock implements IBE<RiftDriveBlockEntity> {
    public RiftDriveBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<RiftDriveBlockEntity> getBlockEntityClass() {
        return RiftDriveBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends RiftDriveBlockEntity> getBlockEntityType() {
        return Riftworks.DRIVE_ENTITY.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof RiftCylinderItem)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, drive -> {
                ItemStack replacement = player.getAbilities().instabuild ? stack.copyWithCount(1) : stack.split(1);
                ItemStack old = drive.swap(replacement);
                if (stack.isEmpty()) player.setItemInHand(hand, old);
                else if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);
            });
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            withBlockEntityDo(level, pos, drive -> player.setItemInHand(InteractionHand.MAIN_HAND, drive.swap(ItemStack.EMPTY)));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this)) {
            // A Create contraption lifts the drive with UPDATE_MOVE_BY_PISTON after taking its block
            // entity (cylinder included) along, and suppresses shape updates, so the portal would
            // otherwise stay open without power. Only a normal break drops the cylinder.
            if (!moving) withBlockEntityDo(level, pos, drive -> popResource(level, pos, drive.swap(ItemStack.EMPTY)));
            PortalPlane.collapse(level, pos);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
