package me.pirot.riftworks.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small plant that grows on the realms' own ground. */
public final class RiftPlant extends BushBlock {
    public static final MapCodec<RiftPlant> CODEC = simpleCodec(RiftPlant::new);
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 12, 13);

    public RiftPlant(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<RiftPlant> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(level, pos);
        return SHAPE.move(offset.x, offset.y, offset.z);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(RiftNature.SOIL) || super.mayPlaceOn(state, level, pos);
    }
}
