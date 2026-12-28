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
 * A chunk of rusted scrap hurled by the Scrap Colossus. It bursts on impact without breaking
 * blocks, and like the Dreadnought's shells a player can hit it back. Drawn as a weathered copper
 * block item.
 */
public class ScrapChunk extends Fireball {
    private static final float BURST = 1.4f;

    public ScrapChunk(EntityType<? extends ScrapChunk> type, Level level) {
        super(type, level);
    }

    public ScrapChunk(Level level, LivingEntity owner, Vec3 movement) {
        super(RiftEntities.SCRAP_CHUNK.get(), owner, movement, level);
        setItem(new ItemStack(Items.WEATHERED_CUT_COPPER));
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
        return ParticleTypes.SMOKE;
    }
}
