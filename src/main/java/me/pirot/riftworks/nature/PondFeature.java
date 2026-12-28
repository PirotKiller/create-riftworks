package me.pirot.riftworks.nature;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;

import java.util.HashSet;
import java.util.Set;

/**
 * A small pond level with the ground, lined with the configured block, made only where the land holds
 * the water in on every side. (Vanilla's lake feature reaches so far with water in it that it can ask
 * for a chunk that isn't there yet and crash the game. This one stays within 7 blocks.)
 */
public final class PondFeature extends Feature<BlockStateConfiguration> {
    PondFeature(Codec<BlockStateConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos middle = context.origin().below();
        if (middle.getY() < level.getMinBuildHeight() + 8) return false;

        double radius = 3 + random.nextDouble() * 2.2;
        double stretch = 0.75 + random.nextDouble() * 0.5;
        double phase = random.nextDouble() * Math.PI * 2;
        Set<BlockPos> water = new HashSet<>();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                double angle = Math.atan2(z, x);
                double shore = radius * (1 + 0.15 * Math.sin(3 * angle + phase));
                double d = Math.hypot(x * stretch, z / stretch) / shore;
                if (d >= 1) continue;
                int depth = d < 0.55 ? 3 : d < 0.8 ? 2 : 1;
                for (int down = 0; down < depth; down++) water.add(middle.offset(x, -down, z));
            }
        }
        for (BlockPos pos : water) {
            if (!level.getBlockState(pos).getFluidState().isEmpty() || !holds(level, water, pos.below())) return false;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (!holds(level, water, pos.relative(side))) return false;
            }
            // Banks up to two blocks high are dug away; a pond doesn't go under anything taller.
            if (pos.getY() == middle.getY() && level.getBlockState(pos.above(3)).blocksMotion()) return false;
        }

        BlockState bed = context.config().state;
        for (BlockPos pos : water) {
            line(level, water, pos.below(), bed);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (pos.getY() < middle.getY()) line(level, water, pos.relative(side), bed);
            }
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
            if (pos.getY() < middle.getY()) continue;
            for (int up = 1; up <= 2; up++) {
                if (!level.getBlockState(pos.above(up)).isAir()) level.setBlock(pos.above(up), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return true;
    }

    private static boolean holds(WorldGenLevel level, Set<BlockPos> water, BlockPos pos) {
        return water.contains(pos) || level.getBlockState(pos).isSolidRender(level, pos);
    }

    private static void line(WorldGenLevel level, Set<BlockPos> water, BlockPos pos, BlockState bed) {
        if (!water.contains(pos)) level.setBlock(pos, bed, 2);
    }
}
