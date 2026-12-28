package me.pirot.riftworks.entity;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import me.pirot.riftworks.nature.RiftNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/** Keeps shop in the Skyworks' windmills: cloth, propellers, and a map to the nearest Sky Dock. Its canopy breaks its falls. */
public class SkyTrader extends Trader {
    private static final TagKey<Structure> CHARTED = TagKey.create(Registries.STRUCTURE, Riftworks.id("on_sky_trader_maps"));
    private static final int CHART_RADIUS = 100;

    public SkyTrader(EntityType<? extends SkyTrader> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return folkAttributes(20, 0.27);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("trade", once("trade"));
    }

    @Override
    protected void stock(ServerLevel level, MerchantOffers offers) {
        offers.add(offer(Items.FEATHER, 8, RiftEntities.AETHER_CLOTH, 1, 8));
        offers.add(offer(RiftNature.CLOUDBELL, 6, RiftEntities.AETHER_CLOTH, 1, 8));
        offers.add(offer(RiftEntities.AETHER_CLOTH, 2, AllItems.PROPELLER, 1, 8));
        offers.add(offer(RiftEntities.AETHER_CLOTH, 1, Items.FIREWORK_ROCKET, 4, 12));
        offers.add(offer(RiftEntities.AETHER_CLOTH, 3, AllBlocks.WINDMILL_BEARING, 1, 2));
        ItemStack map = chart(level);
        if (!map.isEmpty()) offers.add(offer(RiftEntities.AETHER_CLOTH, 5, Items.COMPASS, 1, map, 1));
    }

    /** A map to the nearest Sky Dock, or nothing if there is none in reach. */
    private ItemStack chart(ServerLevel level) {
        BlockPos dock = level.findNearestMapStructure(CHARTED, blockPosition(), CHART_RADIUS, false);
        if (dock == null) return ItemStack.EMPTY;
        ItemStack map = MapItem.create(level, dock.getX(), dock.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, dock, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item." + Riftworks.MODID + ".sky_dock_map"));
        return map;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < -0.15) setDeltaMovement(motion.x, -0.15, motion.z);
        resetFallDistance();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
