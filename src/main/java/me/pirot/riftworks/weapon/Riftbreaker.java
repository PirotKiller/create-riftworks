package me.pirot.riftworks.weapon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

/**
 * The four bosses' powers in one blade, assembled from their trophies on Create's Mechanical
 * Crafters:
 * <ul>
 *   <li>Colossus and Governor: a fully charged hit magnetically drags the foes around the target in,
 *       then sends a shockwave through them;</li>
 *   <li>Overpressure: right-click fires a 12-block steam jet;</li>
 *   <li>Dreadnought: sneak and right-click fires a three-shell broadside (its own 5-second timer).</li>
 * </ul>
 */
public final class Riftbreaker extends BossWeapon {
    private static final Tier RIFTBREAKER_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4000, 9f, 4f, 20,
            () -> Ingredient.of(Items.NETHERITE_INGOT));
    private static final String NEXT_BROADSIDE = "NextBroadside";
    private static final int BROADSIDE_COOLDOWN = 100;

    public Riftbreaker(Properties properties) {
        super(RIFTBREAKER_TIER, 8, -2.4f, 3, properties);
    }

    @Override
    protected void onChargedHit(ServerLevel level, Player user, LivingEntity target) {
        WeaponPowers.magnetize(level, user, target, 6);
        WeaponPowers.shockwave(level, user, target, 4, 8);
    }

    @Override
    protected int usePower(ServerLevel level, Player user, ItemStack stack) {
        if (!user.isShiftKeyDown()) {
            WeaponPowers.steamJet(level, user, 12, 9);
            return 25;
        }
        long now = level.getGameTime();
        long ready = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLong(NEXT_BROADSIDE);
        if (now < ready) {
            user.displayClientMessage(Component.translatable("item.create_riftworks.riftbreaker.reloading",
                    (ready - now + 19) / 20), true);
            return 0;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong(NEXT_BROADSIDE, now + BROADSIDE_COOLDOWN));
        WeaponPowers.cannon(level, user, 3);
        return 10;
    }

    /** The four realms' colours swirl off the blade, with rift sparkle drawn in toward it. */
    private static final int[] REALM_COLOURS = {0xD6A536, 0xE3E8EA, 0x61EBFF, 0xB0603A};

    @Override
    protected void ambient(Level level, Vec3 hand, Vec3 tip, RandomSource random) {
        Vec3 along = tip.subtract(hand);
        if (random.nextInt(2) == 0) {
            Vec3 p = hand.add(along.scale(random.nextDouble()));
            level.addParticle(dust(REALM_COLOURS[random.nextInt(REALM_COLOURS.length)], 0.55f), p.x, p.y, p.z, 0, 0.015, 0);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, tip.x, tip.y, tip.z,
                    (random.nextDouble() - 0.5) * 0.05, 0.02, (random.nextDouble() - 0.5) * 0.05);
        }
    }
}
