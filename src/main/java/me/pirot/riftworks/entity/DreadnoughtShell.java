package me.pirot.riftworks.entity;

import me.pirot.riftworks.RiftEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A cannon shell fired by the Dreadnought. It bursts on impact, hurting and knocking back nearby
 * creatures (the Dreadnought and its engines included) but never breaking blocks. Like a Ghast's
 * fireball, a player can hit it to send it back. It is drawn as a heavy core item.
 */
public class DreadnoughtShell extends Fireball {
    private static final float BURST = 1.8f;

    public DreadnoughtShell(EntityType<? extends DreadnoughtShell> type, Level level) {
        super(type, level);
    }

    public DreadnoughtShell(Level level, LivingEntity owner, Vec3 movement) {
        super(RiftEntities.DREADNOUGHT_SHELL.get(), owner, movement, level);
        setItem(new ItemStack(Items.HEAVY_CORE));
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            level().explode(this, getX(), getY(), getZ(), BURST, false, Level.ExplosionInteraction.NONE);
            discard();
        }
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.LARGE_SMOKE;
    }
}
