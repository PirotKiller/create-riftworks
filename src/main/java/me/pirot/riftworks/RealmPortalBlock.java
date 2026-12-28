package me.pirot.riftworks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

public final class RealmPortalBlock extends Block implements Portal {
    public static final EnumProperty<Realm> REALM = EnumProperty.create("realm", Realm.class);
    public static final EnumProperty<Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape XY = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape ZY = box(6, 0, 0, 10, 16, 16);

    public RealmPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(REALM, Realm.CLOCKWORK_REALM).setValue(AXIS, Axis.X));
    }

    static BlockState state(Axis plane, Realm realm) {
        return Riftworks.PORTAL.get().defaultBlockState().setValue(AXIS, plane).setValue(REALM, realm);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(REALM, AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Axis.X ? XY : ZY;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (direction.getAxis() != PortalPlane.perpendicular(state.getValue(AXIS))
                && !neighbor.is(this) && !neighbor.is(Riftworks.FRAMES)) {
            return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.canUsePortal(false)) entity.setAsInsidePortal(this, pos);
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        if (!(entity instanceof Player player)) return 0;
        return player.getAbilities().invulnerable || player.isInvulnerable() ? 1 : 80;
    }

    @Override
    public Transition getLocalTransition() {
        return Transition.CONFUSION;
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        BlockState portal = level.getBlockState(pos);
        if (!portal.is(this)) return null;
        return RiftTravel.destination(level, entity, pos, portal.getValue(REALM));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(160) == 0) {
            level.playLocalSound(pos, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.15f, 1.3f, false);
        }
        int rgb = state.getValue(REALM).particleColor;
        Vector3f color = new Vector3f(rgb >> 16, (rgb >> 8) & 255, rgb & 255).div(255f);
        boolean xy = state.getValue(AXIS) == Axis.X;
        double drift = (random.nextDouble() - 0.5) * 0.25;
        level.addParticle(new DustParticleOptions(color, 0.9f),
                pos.getX() + (xy ? random.nextDouble() : 0.5), pos.getY() + random.nextDouble(),
                pos.getZ() + (xy ? 0.5 : random.nextDouble()), xy ? 0 : drift, 0.04, xy ? drift : 0);
    }
}
