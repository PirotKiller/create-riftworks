package me.pirot.riftworks.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * One of the four propeller engines hanging off the Dreadnought's hull. It has no mind of its own:
 * every tick it moves to its mount on the ship. Destroying all four strips the ship's shielding
 * and cripples it. Hitting an engine wakes a dormant Dreadnought.
 */
public class DreadnoughtEngine extends MachineMob {
    private static final int ORPHAN_TICKS = 100;

    private UUID owner;
    private int slot;
    private int orphaned;

    public DreadnoughtEngine(EntityType<? extends DreadnoughtEngine> type, Level level) {
        super(type, level);
        xpReward = 10;
        setNoGravity(true);
        setNoAi(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    void link(Dreadnought ship, int slot) {
        owner = ship.getUUID();
        this.slot = slot;
        setPersistenceRequired();
    }

    boolean isLinkedTo(Dreadnought ship) {
        return ship.getUUID().equals(owner);
    }

    private Dreadnought ship() {
        if (owner == null || !(level() instanceof ServerLevel server)) return null;
        Entity entity = server.getEntity(owner);
        return entity instanceof Dreadnought ship && ship.isAlive() ? ship : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Dreadnought ship = ship();
        if (ship == null) {
            // The ship is gone (or not loaded); an engine can't fly on its own.
            if (++orphaned > ORPHAN_TICKS) discard();
            return;
        }
        orphaned = 0;
        Vec3 mount = ship.engineMount(slot);
        moveTo(mount.x, mount.y, mount.z, ship.yBodyRot, 0);
        setYHeadRot(ship.yBodyRot);
        setYBodyRot(ship.yBodyRot);
        setDeltaMovement(ship.getDeltaMovement());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Dreadnought ship = ship();
        if (ship != null && ship.isDormant() && !level().isClientSide) ship.wakeUp();
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        Dreadnought ship = ship();
        if (ship != null) ship.engineDestroyed();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Ship", owner);
        tag.putInt("Slot", slot);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Ship")) owner = tag.getUUID("Ship");
        slot = tag.getInt("Slot");
    }

    @Override
    public float getVoicePitch() {
        return 1.3f;
    }
}
