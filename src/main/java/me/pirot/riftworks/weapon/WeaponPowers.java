package me.pirot.riftworks.weapon;

import me.pirot.riftworks.entity.DreadnoughtShell;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The boss powers the weapons borrow. Every power only affects hostile mobs ({@link Enemy}):
 * never the wielder, other players or pets, so they are safe to use in multiplayer.
 */
public final class WeaponPowers {
    private WeaponPowers() {}

    static boolean isFoe(Entity entity, Player user) {
        return entity != user && entity instanceof Enemy && entity instanceof LivingEntity living && living.isAlive();
    }

    /** The Governor's slam: hurts and throws back every foe near {@code centre} (the struck mob itself excepted). */
    static void shockwave(ServerLevel level, Player user, LivingEntity centre, double radius, float damage) {
        level.playSound(null, centre.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 0.7f);
        level.sendParticles(ParticleTypes.EXPLOSION, centre.getX(), centre.getY() + 0.3, centre.getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CRIT, centre.getX(), centre.getY() + 0.2, centre.getZ(), 30, radius / 2, 0.1, radius / 2, 0.2);
        for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, centre.getBoundingBox().inflate(radius),
                e -> e != centre && isFoe(e, user))) {
            foe.hurt(level.damageSources().playerAttack(user), damage);
            Vec3 away = foe.position().subtract(centre.position()).multiply(1, 0, 1).normalize().scale(0.9);
            foe.push(away.x, 0.45, away.z);
            foe.hurtMarked = true;
        }
    }

    /** The Overpressure's steam jet: hurts and pushes every foe along a line from the wielder's eyes. */
    static void steamJet(ServerLevel level, Player user, double range, float damage) {
        Vec3 start = user.getEyePosition();
        Vec3 dir = user.getLookAngle();
        Vec3 end = start.add(dir.scale(range));
        level.playSound(null, user.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.2f, 1.3f);
        for (double t = 0.8; t <= range; t += 0.5) {
            Vec3 p = start.add(dir.scale(t));
            level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0.01);
        }
        for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class,
                user.getBoundingBox().expandTowards(dir.scale(range)).inflate(1.2), e -> isFoe(e, user))) {
            if (distanceToSegment(foe.getBoundingBox().getCenter(), start, end) > 1.2) continue;
            foe.hurt(level.damageSources().playerAttack(user), damage);
            foe.push(dir.x * 0.8, 0.2, dir.z * 0.8);
            foe.hurtMarked = true;
        }
    }

    /** The Dreadnought's cannon: one shell straight ahead, or a fanned broadside of several. */
    static void cannon(ServerLevel level, Player user, int shells) {
        Vec3 aim = user.getLookAngle();
        Vec3 side = new Vec3(-aim.z, 0, aim.x).normalize();
        level.playSound(null, user.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.7f);
        for (int i = 0; i < shells; i++) {
            double offset = shells == 1 ? 0 : i - (shells - 1) / 2.0;
            Vec3 dir = aim.add(side.scale(offset * 0.08)).normalize();
            Vec3 from = user.getEyePosition().add(dir.scale(1.5)).add(side.scale(offset * 0.6));
            DreadnoughtShell shell = new DreadnoughtShell(level, user, dir);
            shell.moveTo(from.x, from.y - 0.2, from.z, 0, 0);
            level.addFreshEntity(shell);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y, from.z, 4, 0.1, 0.1, 0.1, 0.02);
        }
    }

    /** The Scrap Colossus's magnet: drags every foe within {@code radius} of {@code centre} toward it. */
    static void magnetize(ServerLevel level, Player user, Entity centre, double radius) {
        level.playSound(null, centre.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.2f, 0.6f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, centre.getX(), centre.getY() + 1, centre.getZ(), 30, radius / 3, 0.6, radius / 3, 0.2);
        for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, centre.getBoundingBox().inflate(radius),
                e -> e != centre && isFoe(e, user))) {
            Vec3 toward = centre.position().subtract(foe.position());
            Vec3 pull = toward.multiply(1, 0, 1).normalize().scale(Math.min(1.4, 0.22 * toward.horizontalDistance()));
            foe.setDeltaMovement(pull.x, 0.3, pull.z);
            foe.hurtMarked = true;
        }
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }
}
