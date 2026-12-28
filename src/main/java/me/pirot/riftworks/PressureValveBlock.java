package me.pirot.riftworks;

import me.pirot.riftworks.entity.Overpressure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A valve in the Overpressure's Boiler Hall. Turning it vents steam and bleeds pressure from the
 * Overpressure nearby, which also defuses a blast it is winding up. It then needs 20 seconds to
 * reset, so players have to move between the hall's valves.
 */
public final class PressureValveBlock extends Block {
    public static final BooleanProperty VENTED = BooleanProperty.create("vented");
    private static final int RESET_TICKS = 400;
    private static final double REACH = 32;

    public PressureValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(VENTED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VENTED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (state.getValue(VENTED)) {
            player.displayClientMessage(Component.translatable("block.create_riftworks.pressure_valve.resetting"), true);
            return InteractionResult.CONSUME;
        }
        level.setBlock(pos, state.setValue(VENTED, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, this, RESET_TICKS);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.2f, 0.7f);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 30, 0.3, 0.6, 0.3, 0.05);
        }
        for (Overpressure boss : level.getEntitiesOfClass(Overpressure.class, new AABB(pos).inflate(REACH))) {
            boss.bleed();
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(VENTED)) level.setBlock(pos, state.setValue(VENTED, false), Block.UPDATE_ALL);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(VENTED) && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0, 0.06, 0);
        }
    }
}
