package me.pirot.riftworks.worldtest;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllItems;
import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.entity.Diver;
import me.pirot.riftworks.entity.Trader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Checks that the villager-sized mobs behave as intended, on a real server. Run with {@code gradlew runMobTest}. */
public final class MobTests {
    private static final String ARENA = "arena";
    private static final String NAMESPACE = "riftworks_worldtest";

    private MobTests() {}

    /** A survival player standing in the room. It never moves by itself, but it can be hurt. */
    private static ServerPlayer player(GameTestHelper t, double x, double y, double z) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "tester"), false);
        ServerPlayer player = new ServerPlayer(t.getLevel().getServer(), t.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        // Nobody is on the other end, so everything sent is dropped.
        player.connection = new ServerGamePacketListenerImpl(t.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), player, cookie) {
            @Override
            public void send(Packet<?> packet) {}

            @Override
            public void send(Packet<?> packet, @Nullable PacketSendListener listener) {}
        };
        t.getLevel().addNewPlayer(player);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 at = t.absoluteVec(new Vec3(x, y, z));
        player.moveTo(at.x, at.y, at.z);
        return player;
    }

    private static void leave(GameTestHelper t, ServerPlayer player) {
        t.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        t.succeed();
    }

    /** Waits until a condition holds, then ends the test. Fails if it never does. */
    private static void until(GameTestHelper t, ServerPlayer player, String what, java.util.function.BooleanSupplier done) {
        boolean[] over = {false};
        t.onEachTick(() -> {
            if (over[0] || !done.getAsBoolean()) return;
            over[0] = true;
            if (player == null) t.succeed();
            else leave(t, player);
        });
        t.runAtTickTime(395, () -> {
            if (!over[0]) t.fail("never happened: " + what);
        });
    }

    private static <E extends Mob> E mob(GameTestHelper t, EntityType<E> type, int x, int z) {
        E mob = t.spawn(type, x, 2, z);
        mob.setPersistenceRequired();
        return mob;
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "tinker_mends")
    public static void tinkerMends(GameTestHelper t) {
        var tinker = mob(t, RiftEntities.TINKER.get(), 8, 8);
        ServerPlayer player = player(t, 9.5, 2, 8.5);
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.setDamageValue(600);
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        player.interactOn(tinker, InteractionHand.MAIN_HAND);
        t.assertValueEqual(pick.getDamageValue(), 600, "damage without brass");
        player.getInventory().add(AllItems.BRASS_INGOT.asStack(2));
        player.interactOn(tinker, InteractionHand.MAIN_HAND);
        t.assertValueEqual(pick.getDamageValue(), 350, "damage after mending");
        t.assertValueEqual(player.getInventory().countItem(AllItems.BRASS_INGOT.get()), 1, "brass left");
        leave(t, player);
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "traders")
    public static void tradersTradeAndRemember(GameTestHelper t) {
        ServerPlayer player = player(t, 9.5, 2, 8.5);
        for (EntityType<? extends Trader> type : java.util.List.of(RiftEntities.TINKER.get(), RiftEntities.SKY_TRADER.get())) {
            Trader trader = mob(t, type, 8, 8);
            player.interactOn(trader, InteractionHand.MAIN_HAND);
            t.assertTrue(player.containerMenu instanceof MerchantMenu, type + " opened no trading screen");
            t.assertTrue(trader.getOffers().size() >= 5, type + " sells only " + trader.getOffers().size() + " things");
            MerchantOffer first = trader.getOffers().getFirst();
            trader.notifyTrade(first);
            player.closeContainer();
            t.assertTrue(trader.getTradingPlayer() == null, type + " still thinks it is trading");
            trader.restrictTo(trader.blockPosition(), 9);
            CompoundTag saved = trader.saveWithoutId(new CompoundTag());
            Trader again = type.create(t.getLevel());
            again.load(saved);
            t.assertValueEqual(again.getOffers().size(), trader.getOffers().size(), "offers after reloading");
            t.assertValueEqual(again.getOffers().getFirst().getUses(), 1, "uses after reloading");
            t.assertValueEqual(again.getRestrictCenter(), trader.getRestrictCenter(), "home after reloading");
            t.assertFalse(trader instanceof Enemy, type + " counts as hostile");
            trader.discard();
        }
        leave(t, player);
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "guard_player")
    public static void guardOnlyFightsBack(GameTestHelper t) {
        var tinker = mob(t, RiftEntities.TINKER.get(), 4, 4);
        var guard = mob(t, RiftEntities.CLOCKWORK_GUARD.get(), 12, 12);
        ServerPlayer player = player(t, 8.5, 2, 8.5);
        t.runAtTickTime(120, () -> {
            t.assertTrue(guard.getTarget() == null, "guard went for a player who did nothing");
            t.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of a player who did nothing");
            tinker.hurt(t.getLevel().damageSources().playerAttack(player), 1);
            t.assertTrue(guard.getTarget() == player, "guard ignored an attack on the tinker");
        });
        until(t, player, "guard hits the attacker", () -> player.getHealth() < player.getMaxHealth());
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "guard_monster")
    public static void guardFightsMonsters(GameTestHelper t) {
        mob(t, RiftEntities.CLOCKWORK_GUARD.get(), 4, 8);
        var spider = mob(t, RiftEntities.GEAR_SPIDER.get(), 11, 8);
        until(t, null, "guard kills a gear spider", () -> !spider.isAlive());
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "scavenger_barter")
    public static void scavengerBarters(GameTestHelper t) {
        var scavenger = mob(t, RiftEntities.SCAVENGER.get(), 8, 8);
        ServerPlayer player = player(t, 9.5, 2, 8.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(RiftEntities.SCRAP_SALVAGE.get(), 3));
        player.interactOn(scavenger, InteractionHand.MAIN_HAND);
        player.interactOn(scavenger, InteractionHand.MAIN_HAND); // busy, so this one must not be taken
        t.assertValueEqual(player.getMainHandItem().getCount(), 2, "scrap left");
        until(t, player, "scavenger gives something back", () -> !t.getEntities(EntityType.ITEM).isEmpty()
                || player.getInventory().items.stream().filter(s -> !s.isEmpty()).count() > 1);
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "scavenger_chest")
    public static void scavengerGuardsItsChest(GameTestHelper t) {
        BlockPos chest = new BlockPos(8, 2, 8);
        t.setBlock(chest, Blocks.CHEST);
        var owner = mob(t, RiftEntities.SCAVENGER.get(), 6, 8);
        owner.restrictTo(owner.blockPosition(), 9);
        var wanderer = mob(t, RiftEntities.SCAVENGER.get(), 10, 10);
        ServerPlayer player = player(t, 8.5, 2, 6.5);
        t.runAtTickTime(60, () -> {
            t.assertTrue(owner.getTarget() == null, "scavenger was hostile before anything was taken");
            BlockPos at = t.absolutePos(chest);
            player.gameMode.useItemOn(player, t.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(at.getCenter(), Direction.UP, at, false));
            t.assertTrue(owner.getTarget() == player, "scavenger didn't mind its chest being opened");
            t.assertTrue(wanderer.getTarget() == null, "a wanderer claimed a chest that isn't its own");
        });
        until(t, player, "scavenger hits the thief", () -> player.getHealth() < player.getMaxHealth());
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "stoker")
    public static void stokerBurnsPlayers(GameTestHelper t) {
        t.setBlock(new BlockPos(3, 1, 8), Blocks.MAGMA_BLOCK);
        var stoker = mob(t, RiftEntities.STOKER.get(), 4, 8);
        double cold = stoker.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        ServerPlayer player = player(t, 11.5, 2, 8.5);
        boolean[] stoked = {false};
        until(t, player, "stoked stoker burns the player", () -> {
            stoked[0] |= stoker.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) > cold * 1.3;
            return stoked[0] && player.getHealth() < player.getMaxHealth() && player.getRemainingFireTicks() > 0;
        });
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "diver")
    public static void diverDragsSwimmersDown(GameTestHelper t) {
        for (int x = 2; x <= 14; x++) for (int z = 2; z <= 14; z++) for (int y = 1; y <= 8; y++) {
            boolean wall = x == 2 || z == 2 || x == 14 || z == 14;
            t.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.WATER);
        }
        Diver diver = mob(t, RiftEntities.DIVER.get(), 5, 5);
        ServerPlayer player = player(t, 9.5, 7, 9.5);
        double[] lowest = {99};
        t.onEachTick(() -> {
            if (!player.isRemoved()) player.doTick(); // normally driven by the connection; notices the water
        });
        until(t, player, "diver grabs a swimmer near the surface and pulls down", () -> {
            lowest[0] = Math.min(lowest[0], player.getDeltaMovement().y);
            return diver.isGripping() && lowest[0] <= -0.2 && player.getHealth() < player.getMaxHealth() && diver.getAirSupply() > 0;
        });
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "monk")
    public static void monkDefendsItsShrine(GameTestHelper t) {
        var monk = mob(t, RiftEntities.WIND_MONK.get(), 2, 2);
        monk.restrictTo(t.absolutePos(new BlockPos(2, 2, 2)), 4);
        ServerPlayer player = player(t, 15.5, 2, 15.5);
        double[] push = {0};
        t.runAtTickTime(100, () -> {
            t.assertTrue(monk.getTarget() == null, "monk went for a player who kept away");
            Vec3 near = t.absoluteVec(new Vec3(8.5, 2, 2.5));
            player.moveTo(near.x, near.y, near.z);
        });
        until(t, player, "monk blows the intruder away", () -> {
            push[0] = Math.max(push[0], player.getDeltaMovement().horizontalDistance());
            return push[0] > 1 && player.getHealth() < player.getMaxHealth();
        });
    }

    @GameTest(templateNamespace = NAMESPACE, template = ARENA, timeoutTicks = 400, batch = "welder")
    public static void welderMendsGolems(GameTestHelper t) {
        mob(t, RiftEntities.WELDER.get(), 4, 8);
        LivingEntity golem = mob(t, RiftEntities.SCRAP_GOLEM.get(), 11, 8);
        golem.setHealth(12);
        until(t, null, "welder mends the golem", () -> golem.getHealth() >= 24);
    }
}
