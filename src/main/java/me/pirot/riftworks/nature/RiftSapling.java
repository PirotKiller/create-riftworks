package me.pirot.riftworks.nature;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/** A sapling (or fungus) that grows on the realms' own ground. */
public final class RiftSapling extends SaplingBlock {
    public RiftSapling(TreeGrower grower, Properties properties) {
        super(grower, properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(RiftNature.SOIL) || super.mayPlaceOn(state, level, pos);
    }
}
