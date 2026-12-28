package me.pirot.riftworks.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

/**
 * One structure's shape. A design is built block by block from its origin and a seed, and must
 * give the same result every time, because each chunk the structure touches builds it again and
 * keeps only its own part (see {@link Builder}).
 */
interface StructureDesign {
    /** Every block the design can place must be inside this box, or chunks outside it cut it off. */
    BoundingBox bounds(BlockPos origin, long seed);

    void build(Builder b);

    /**
     * Where to build it: the origin, near the given column, or null to skip this one. The origin's y
     * is the first air block above the ground the design stands on, unless the design says otherwise.
     */
    @Nullable
    BlockPos site(Structure.GenerationContext context, int x, int z);
}
