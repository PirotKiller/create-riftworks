package me.pirot.riftworks;

import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

final class RiftTravel {
    private static final String RETURN = Riftworks.MODID + ":return";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SEARCH_RADIUS = 5;
    private static final int BUILD_ATTEMPTS = 4;
    private static final int BUILD_SHIFT = 8;

    static DimensionTransition destination(ServerLevel source, Entity entity, BlockPos pos, Realm realm) {
        if (Realm.contains(source.dimension())) return goBack(source, entity);

        ServerLevel target = source.getServer().getLevel(realm.dimension);
        if (target == null) return null;

        boolean ceiling = target.dimensionType().hasCeiling();
        BlockPos center = arrivalColumn(target, realm, pos.getX(), pos.getZ(), ceiling);
        Optional<BlockPos> exit = findPortal(target, center, ceiling);
        // If the realm side is blocked here, try a few columns further along.
        for (int attempt = 0; attempt < BUILD_ATTEMPTS && exit.isEmpty(); attempt++) {
            BlockPos column = attempt == 0 ? center
                    : arrivalColumn(target, realm, pos.getX() + attempt * BUILD_SHIFT, pos.getZ(), ceiling);
            BlockPos platform = ceiling ? pocket(target, column) : column;
            if (canBuild(target, platform)) exit = Optional.of(build(target, platform, realm));
        }
        if (exit.isEmpty()) {
            tell(entity, "blocked");
            // Without this the entity retries every tick while it stands in the portal.
            entity.setPortalCooldown();
            return null;
        }

        BlockPos home = homePoint(source, pos, entity);
        CompoundTag point = new CompoundTag();
        point.putString("dimension", source.dimension().location().toString());
        point.putInt("x", home.getX());
        point.putInt("y", home.getY());
        point.putInt("z", home.getZ());
        entity.getPersistentData().put(RETURN, point);
        return transition(target, entity, exit.get());
    }

    private static BlockPos arrivalColumn(ServerLevel target, Realm realm, int x, int z, boolean ceiling) {
        BlockPos column = new BlockPos(x, 0, z);
        int surface = ceiling ? realm.fallbackY : groundY(target, column);
        if (surface <= target.getMinBuildHeight()) surface = realm.fallbackY;
        int y = Math.clamp(surface, target.getMinBuildHeight() + 1, target.getMaxBuildHeight() - 6);
        return new BlockPos(x, y, z);
    }

    // Where to put the entity when it comes back. Never fails: as a last resort it is the
    // portal's own bottom cell, and goBack searches around it if that isn't safe to stand in.
    private static BlockPos homePoint(ServerLevel level, BlockPos portal, Entity entity) {
        Optional<BlockPos> beside = beside(level, portal);
        if (beside.isPresent()) return beside.get();
        BlockPos bottom = lowestCell(level, portal);
        tell(entity, "no_landing");
        return nearestSafe(level, bottom).orElse(bottom);
    }

    private static DimensionTransition goBack(ServerLevel source, Entity entity) {
        CompoundTag point = entity.getPersistentData().getCompound(RETURN);
        ResourceLocation id = ResourceLocation.tryParse(point.getString("dimension"));
        if (id != null) {
            ServerLevel home = source.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
            BlockPos pos = new BlockPos(point.getInt("x"), point.getInt("y"), point.getInt("z"));
            if (home != null && !Realm.contains(home.dimension())) {
                if (safe(home, pos)) return transition(home, entity, pos);
                Optional<BlockPos> nearby = nearestSafe(home, pos);
                if (nearby.isPresent()) {
                    tell(entity, "return_moved");
                    return transition(home, entity, nearby.get());
                }
            }
        }
        tell(entity, "no_return");
        ServerLevel overworld = source.getServer().overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        return transition(overworld, entity, spawn.atY(surfaceY(overworld, spawn, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES)));
    }

    private static BlockPos lowestCell(ServerLevel level, BlockPos portal) {
        Axis plane = level.getBlockState(portal).getValue(RealmPortalBlock.AXIS);
        return PortalPlane.flood(level, portal, plane, false).stream()
                .min(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingDouble(portal::distSqr))
                .orElse(portal);
    }

    // Nearest spot within SEARCH_RADIUS (Manhattan distance) where an entity can stand.
    private static Optional<BlockPos> nearestSafe(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.withinManhattan(center, SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS)) {
            if (safe(level, pos)) return Optional.of(pos.immutable());
        }
        return Optional.empty();
    }

    private static void tell(Entity entity, String key) {
        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable(Riftworks.MODID + ".travel." + key), true);
        }
    }

    // Level.getHeight reports an unloaded column as empty. Load it before deciding this is void.
    private static int surfaceY(ServerLevel level, BlockPos column, Heightmap.Types type) {
        return level.getChunkAt(column).getHeight(type, column.getX() & 15, column.getZ() & 15) + 1;
    }

    /** Like surfaceY, but looking down through trees and plants, so arrivals stand on the ground and not in a treetop. */
    private static int groundY(ServerLevel level, BlockPos column) {
        BlockPos.MutableBlockPos pos = column.mutable().setY(surfaceY(level, column, Heightmap.Types.WORLD_SURFACE));
        while (pos.getY() > level.getMinBuildHeight()) {
            BlockState below = level.getBlockState(pos.below());
            boolean growth = below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS) || !below.blocksMotion() && below.getFluidState().isEmpty();
            if (!growth) break;
            pos.move(Direction.DOWN);
        }
        return pos.getY();
    }

    private static DimensionTransition transition(ServerLevel level, Entity entity, BlockPos feet) {
        return new DimensionTransition(level, Vec3.atBottomCenterOf(feet), Vec3.ZERO, entity.getYRot(), entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    private static boolean safe(ServerLevel level, BlockPos feet) {
        if (!level.isInWorldBounds(feet) || !level.getWorldBorder().isWithinBounds(feet)
                || !level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())) return false;
        BlockPos floor = feet.below();
        BlockState support = level.getBlockState(floor);
        return support.isFaceSturdy(level, floor, Direction.UP) && !support.is(Blocks.MAGMA_BLOCK)
                && !support.is(Blocks.CAMPFIRE) && !support.is(Blocks.SOUL_CAMPFIRE);
    }

    private static Optional<BlockPos> beside(ServerLevel level, BlockPos portal) {
        Axis plane = level.getBlockState(portal).getValue(RealmPortalBlock.AXIS);
        Direction normal = plane == Axis.X ? Direction.SOUTH : Direction.EAST;
        // Irregular frames can have several bottom cells at different heights.
        return PortalPlane.flood(level, portal, plane, false).stream()
                .filter(cell -> !level.getBlockState(cell.below()).is(Riftworks.PORTAL.get()))
                .sorted(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingDouble(portal::distSqr))
                .flatMap(cell -> Stream.of(cell.relative(normal), cell.relative(normal.getOpposite())))
                .flatMap(side -> Stream.of(side, side.below()))
                .filter(feet -> safe(level, feet)).findFirst();
    }

    private static Optional<BlockPos> findPortal(ServerLevel level, BlockPos center, boolean ceiling) {
        // A previous visit may have selected a pocket far above or below the fallback.
        int bottom = ceiling ? level.getMinBuildHeight() : center.getY() - 16;
        int top = ceiling ? level.getMaxBuildHeight() - 1 : center.getY() + 16;
        BlockPos closest = null;
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - 12, bottom, center.getZ() - 12,
                center.getX() + 12, top, center.getZ() + 12)) {
            if (level.getBlockState(pos).is(Riftworks.PORTAL.get())
                    && (closest == null || pos.distSqr(center) < closest.distSqr(center))) {
                closest = pos.immutable();
            }
        }
        return closest == null ? Optional.empty() : beside(level, closest);
    }

    private static BlockPos pocket(ServerLevel level, BlockPos center) {
        int min = level.getChunkSource().getGenerator().getSeaLevel() + 1;
        int max = level.getMaxBuildHeight() - 7;
        for (int dy = 0; dy <= Math.max(max - center.getY(), center.getY() - min); dy++) {
            if (center.getY() + dy <= max && clearPocket(level, center.above(dy))) return center.above(dy);
            if (dy > 0 && center.getY() - dy >= min && clearPocket(level, center.below(dy))) return center.below(dy);
        }
        return center;
    }

    private static boolean clearPocket(ServerLevel level, BlockPos base) {
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-2, 1, -2), base.offset(3, 5, 2))) {
            if (!level.isEmptyBlock(pos)) return false;
        }
        return canBuild(level, base);
    }

    private static boolean canBuild(ServerLevel level, BlockPos base) {
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-2, 0, -2), base.offset(3, 5, 2))) {
            BlockState block = level.getBlockState(pos);
            if (!level.getWorldBorder().isWithinBounds(pos) || block.hasBlockEntity()
                    || block.getDestroySpeed(level, pos) < 0 || block.is(Riftworks.FRAMES)) return false;
        }
        return true;
    }

    private static BlockPos build(ServerLevel level, BlockPos base, Realm realm) {
        BlockState brass = AllBlocks.BRASS_CASING.get().defaultBlockState();
        BlockState frame = Riftworks.FRAME.get().defaultBlockState();
        BlockState portal = RealmPortalBlock.state(Axis.X, realm);
        for (int x = -2; x <= 3; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setBlock(base.offset(x, 0, z), brass, FLAGS);
                for (int y = 1; y <= 5; y++) {
                    BlockState state = Blocks.AIR.defaultBlockState();
                    if (z == 0 && x >= -1 && x <= 2) {
                        state = x == -1 || x == 2 || y == 1 || y == 5 ? frame : portal;
                    }
                    level.setBlock(base.offset(x, y, z), state, FLAGS);
                }
            }
        }
        return base.offset(0, 1, 2);
    }
}
