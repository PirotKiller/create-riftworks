package me.pirot.riftworks;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class RiftDriveBlockEntity extends KineticBlockEntity {
    private ItemStack cylinder = ItemStack.EMPTY;
    private boolean open;

    public RiftDriveBlockEntity(BlockPos pos, BlockState state) {
        super(Riftworks.DRIVE_ENTITY.get(), pos, state);
        setLazyTickRate(10);
    }

    ItemStack swap(ItemStack replacement) {
        ItemStack old = cylinder;
        cylinder = replacement;
        refresh(true);
        return old;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        refresh(false);
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        refresh(false);
    }

    private void refresh(boolean cylinderChanged) {
        if (level == null || level.isClientSide || isRemoved()) return;
        Axis plane = PortalPlane.perpendicular(getBlockState().getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS));
        boolean active = cylinder.getItem() instanceof RiftCylinderItem item
                && Math.abs(getSpeed()) >= RiftConfig.REQUIRED_SPEED.get() && !isOverStressed()
                && PortalPlane.activate(level, worldPosition, plane, item.realm);
        if (open != active) {
            if (!active) PortalPlane.collapse(level, worldPosition);
            open = active;
            level.playSound(null, worldPosition, open ? SoundEvents.PORTAL_TRIGGER : SoundEvents.END_PORTAL_FRAME_FILL,
                    SoundSource.BLOCKS, 0.6f, open ? 1.3f : 0.6f);
        } else if (!cylinderChanged) {
            return;
        }
        setChanged();
        sendData();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean("open", open);
        tag.put("cylinder", cylinder.saveOptional(registries));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        open = tag.getBoolean("open");
        cylinder = ItemStack.parseOptional(registries, tag.getCompound("cylinder"));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        String key = "create_riftworks.goggles.";
        tooltip.add(cylinder.getItem() instanceof RiftCylinderItem item
                ? Component.translatable(key + "tuned", Component.translatable(item.realm.displayKey))
                : Component.translatable(key + "empty"));
        tooltip.add(Component.translatable(key + (open ? "open" : "closed")));
        tooltip.add(Component.translatable(key + "speed", RiftConfig.REQUIRED_SPEED.get()));
        return true;
    }
}
