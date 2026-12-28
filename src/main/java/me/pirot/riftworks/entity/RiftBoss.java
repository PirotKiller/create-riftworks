package me.pirot.riftworks.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * What every realm boss shares:
 * <ul>
 *   <li>a boss bar with its health;</li>
 *   <li>a dormant state for bosses placed by their dungeon: it stands still with its bar hidden
 *       until a player (not in creative or spectator) comes within {@link #WAKE_RANGE}, or
 *       something hurts it;</li>
 *   <li>on death, it breaks every one of its dungeon's seal blocks nearby, opening the vault;</li>
 *   <li>it never despawns and takes no fall damage.</li>
 * </ul>
 */
public abstract class RiftBoss extends MachineMob {
    private static final double WAKE_RANGE = 12;
    private static final int SEAL_REACH = 28;

    protected final ServerBossEvent bar;
    private boolean dormant;

    protected RiftBoss(EntityType<? extends Monster> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        bar = new ServerBossEvent(getDisplayName(), color, BossEvent.BossBarOverlay.NOTCHED_10);
        setPersistenceRequired();
    }

    /** The block that seals this boss's treasure vault. */
    protected abstract Block seal();

    /** The one-shot animation it plays when it wakes. */
    protected abstract String wakeAnimation();

    public boolean isDormant() {
        return dormant;
    }

    public void setDormant(boolean dormant) {
        this.dormant = dormant;
        setNoAi(dormant);
        bar.setVisible(!dormant);
    }

    /** Wakes it if dormant. Its parts (like the Dreadnought's engines) call this when hit. */
    public void wakeUp() {
        if (!dormant) return;
        setDormant(false);
        triggerAnim(ACTION, wakeAnimation());
        playSound(SoundEvents.END_PORTAL_SPAWN, 1.5f, 0.6f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (dormant) {
            if (tickCount % 10 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), WAKE_RANGE,
                    EntitySelector.NO_CREATIVE_OR_SPECTATOR) != null) {
                wakeUp();
            }
        } else {
            bar.setProgress(getHealth() / getMaxHealth());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (dormant && !level().isClientSide && !isInvulnerableTo(source)) wakeUp();
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel server)) return;
        Block seal = seal();
        boolean opened = false;
        for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-SEAL_REACH, -10, -SEAL_REACH),
                blockPosition().offset(SEAL_REACH, 14, SEAL_REACH))) {
            if (server.getBlockState(pos).is(seal)) {
                server.destroyBlock(pos, false);
                opened = true;
            }
        }
        if (opened) server.playSound(null, blockPosition(), SoundEvents.IRON_DOOR_OPEN, SoundSource.HOSTILE, 2.0f, 0.5f);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Dormant", dormant);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setDormant(tag.getBoolean("Dormant"));
        if (hasCustomName()) bar.setName(getDisplayName());
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
