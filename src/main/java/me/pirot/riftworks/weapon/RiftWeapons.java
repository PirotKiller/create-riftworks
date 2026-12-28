package me.pirot.riftworks.weapon;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The boss weapons (each boss drops its own) and the Riftbreaker made from all four bosses' trophies. */
public final class RiftWeapons {
    public static DeferredItem<GovernorHammer> GOVERNOR_HAMMER;
    public static DeferredItem<SteamLance> STEAM_LANCE;
    public static DeferredItem<BroadsideCutlass> BROADSIDE_CUTLASS;
    public static DeferredItem<MagnetMaul> MAGNET_MAUL;
    public static DeferredItem<Riftbreaker> RIFTBREAKER;

    private RiftWeapons() {}

    public static void register(DeferredRegister.Items items) {
        GOVERNOR_HAMMER = items.register("governor_hammer", () -> new GovernorHammer(epic()));
        STEAM_LANCE = items.register("steam_lance", () -> new SteamLance(epic()));
        BROADSIDE_CUTLASS = items.register("broadside_cutlass", () -> new BroadsideCutlass(epic()));
        MAGNET_MAUL = items.register("magnet_maul", () -> new MagnetMaul(epic()));
        RIFTBREAKER = items.register("riftbreaker", () -> new Riftbreaker(epic().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)));
        NeoForge.EVENT_BUS.addListener(RiftWeapons::onAttack);
    }

    private static Item.Properties epic() {
        return new Item.Properties().rarity(Rarity.EPIC);
    }

    /**
     * Charged-hit powers. This runs before the hit lands, while the attack is still known to be
     * fully charged (by the time the item's own hit hook runs, the charge meter has been reset).
     */
    private static void onAttack(AttackEntityEvent event) {
        Player user = event.getEntity();
        if (!(user.level() instanceof ServerLevel level) || !(event.getTarget() instanceof LivingEntity target)) return;
        if (!(user.getMainHandItem().getItem() instanceof BossWeapon weapon)) return;
        if (user.getAttackStrengthScale(0.5f) < 0.9f) return;
        weapon.onChargedHit(level, user, target);
    }
}
