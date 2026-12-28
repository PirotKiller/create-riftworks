package me.pirot.riftworks.world;

import me.pirot.riftworks.Riftworks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers the one structure type and one piece type every Riftworks structure uses. Which
 * structure it is comes from the "kind" field in its worldgen/structure JSON (see {@link RiftKind}),
 * and where it generates comes from the worldgen/structure_set JSON that lists it.
 */
public final class RiftStructures {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Riftworks.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Riftworks.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<RiftStructure>> TYPE =
            TYPES.register("rift_structure", () -> () -> RiftStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register("rift_piece", () -> (StructurePieceType.ContextlessType) RiftPiece::new);

    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, Riftworks.MODID);
    static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<SpacedPlacement>> SPACED =
            PLACEMENTS.register("spaced", () -> () -> SpacedPlacement.CODEC);

    private RiftStructures() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        PLACEMENTS.register(bus);
    }
}
