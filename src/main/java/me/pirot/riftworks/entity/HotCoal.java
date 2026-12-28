package me.pirot.riftworks.entity;

import me.pirot.riftworks.RiftEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A glowing coal thrown by a Stoker. Burns who it hits, but never sets the world on fire. */
public class HotCoal extends ThrowableItemProjectile {
    private static final float DAMAGE = 4;

    public HotCoal(EntityType<? extends HotCoal> type, Level level) {
        super(type, level);
    }

    HotCoal(Level level, LivingEntity thrower) {
        super(RiftEntities.HOT_COAL.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.MAGMA_CREAM;
    }

    /** Passes over other machines, so stokers don't start fights among themselves. */
    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof MachineMob);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (result.getEntity().hurt(damageSources().thrown(this, getOwner()), DAMAGE)) result.getEntity().igniteForSeconds(3);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 5, 0.1, 0.1, 0.1, 0);
            discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) level().addParticle(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.1, getZ(), 0, 0, 0);
    }
}
