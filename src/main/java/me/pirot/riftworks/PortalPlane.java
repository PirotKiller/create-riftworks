package me.pirot.riftworks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

final class PortalPlane {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Direction[] XY = {Direction.UP, Direction.DOWN, Direction.WEST, Direction.EAST};
    private static final Direction[] ZY = {Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH};

    static Axis perpendicular(Axis axis) {
        return axis == Axis.X ? Axis.Z : Axis.X;
    }

    static boolean activate(Level level, BlockPos drive, Axis plane, Realm realm) {
        if (!level.getBlockState(drive).is(Riftworks.FRAMES)) return false;
        Set<BlockPos> cells = flood(level, drive.above(), plane, true);
        if (cells.isEmpty()) return false;
        BlockState portal = RealmPortalBlock.state(plane, realm);
        for (BlockPos pos : cells) {
            if (level.getBlockState(pos) != portal) level.setBlock(pos, portal, FLAGS);
        }
        return true;
    }

    static void collapse(Level level, BlockPos drive) {
        BlockPos start = drive.above();
        BlockState state = level.getBlockState(start);
        if (!state.is(Riftworks.PORTAL.get())) return;
        for (BlockPos pos : flood(level, start, state.getValue(RealmPortalBlock.AXIS), false)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
        }
    }

    // Validate the whole boundary before changing any block. Cleanup traverses only
    // portal cells, even if the size limit has since been reduced.
    static Set<BlockPos> flood(Level level, BlockPos start, Axis plane, boolean validate) {
        int limit = RiftConfig.MAX_SIZE.get();
        Set<BlockPos> cells = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.remove();
            if (cells.contains(pos)) continue;
            if (!level.isInWorldBounds(pos)) {
                if (validate) return Set.of();
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(Riftworks.FRAMES)) continue;
            if (state.is(Riftworks.PORTAL.get())) {
                if (state.getValue(RealmPortalBlock.AXIS) != plane) {
                    if (validate) return Set.of();
                    continue;
                }
            } else if (!validate) {
                continue;
            } else if (!state.isAir()) {
                return Set.of();
            }
            cells.add(pos);
            if (validate && cells.size() > limit * limit) return Set.of();
            for (Direction dir : plane == Axis.X ? XY : ZY) queue.add(pos.relative(dir));
        }
        return cells;
    }
}
