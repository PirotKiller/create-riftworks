package me.pirot.riftworks.entity;

import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * The Steam Depths' boss: a living boiler. Its pressure, shown on a second boss bar, climbs all
 * fight long. At 100% it winds up for two seconds and blows: a steam blast that hits everything
 * close by, after which its pressure drops back. Turning a Pressure Valve in its hall bleeds off
 * pressure, and doing it during the wind-up defuses the blast. Between blasts it fights in melee
 * and fires steam jets along a line. Below half health it strains: pressure climbs faster, it
 * moves faster, and it calls in Valve Imps.
 */
public class Overpressure extends RiftBoss {
    private static final ResourceLocation STRAIN = Riftworks.id("overpressure_strain");
    private static final float MAX_PRESSURE = 100;
    private static final float START_PRESSURE = 20;
    private static final float BLEED = 30;
    private static final double BLAST_RADIUS = 8;
    private static final int BLAST_WINDUP = 40;
    private static final double JET_RANGE = 12;
    private static final double JET_WIDTH = 1.5;
    private static final int JET_WINDUP = 15;
    private static final int MAX_IMPS_NEARBY = 4;

    private final ServerBossEvent pressureBar = new ServerBossEvent(
            Component.translatable("entity.create_riftworks.overpressure.pressure"),
            BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_10);
    private float pressure = START_PRESSURE;
    private boolean strained;
    private int blastWindup;
    private int jetWindup;
    private int jetCooldown = 80;
    private int summonCooldown = 200;

    public Overpressure(EntityType<? extends Overpressure> type, Level level) {
        super(type, level, BossEvent.BossBarColor.BLUE);
        xpReward = 120;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 360)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 12)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.ARMOR_TOUGHNESS, 4)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("jet", once("jet"), "blast", once("blast"), "bleed", once("bleed"), "strain", once("strain"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected Block seal() {
        return Riftworks.OVERPRESSURE_SEAL.get();
    }

    @Override
    protected String wakeAnimation() {
        return "strain";
    }

    @Override
    public void setDormant(boolean dormant) {
        super.setDormant(dormant);
        pressureBar.setVisible(!dormant);
    }

    /** A Pressure Valve nearby was turned. Returns whether it did anything. */
    public boolean bleed() {
        if (isDormant() || !isAlive()) return false;
        pressure = Math.max(0, pressure - BLEED);
        triggerAnim(ACTION, "bleed");
        playSound(SoundEvents.FIRE_EXTINGUISH, 2.0f, 0.5f);
        if (blastWindup > 0) {
            blastWindup = 0; // defused
            tellNearby("defused");
        }
        updatePressureBar();
        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!strained && getHealth() < getMaxHealth() / 2) startStrain();
        if (blastWindup == 0) pressure = Math.min(MAX_PRESSURE, pressure + (strained ? 0.28f : 0.18f));
        updatePressureBar();
        if (pressure >= MAX_PRESSURE * 0.75f && tickCount % 5 == 0 && level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight(), getZ(), 3, 0.6, 0.2, 0.6, 0.02);
        }

        // A wound-up attack lands when its timer runs out; the boss stands still meanwhile.
        if (blastWindup > 0) {
            getNavigation().stop();
            if (--blastWindup == 0) blast();
            return;
        }
        if (pressure >= MAX_PRESSURE) {
            blastWindup = BLAST_WINDUP;
            triggerAnim(ACTION, "blast");
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 2.0f, 0.6f);
            tellNearby("about_to_blow");
            return;
        }
        LivingEntity target = getTarget();
        if (jetWindup > 0) {
            getNavigation().stop();
            if (target != null) getLookControl().setLookAt(target);
            if (--jetWindup == 0) jet(target);
            return;
        }
        if (target == null) return;
        jetCooldown--;
        summonCooldown--;
        if (jetCooldown <= 0 && distanceToSqr(target) < JET_RANGE * JET_RANGE && hasLineOfSight(target)) {
            jetWindup = JET_WINDUP;
            jetCooldown = strained ? 80 : 120;
            triggerAnim(ACTION, "jet");
        } else if (strained && summonCooldown <= 0) {
            summonCooldown = 500;
            summonImps();
        }
    }

    private void blast() {
        pressure = START_PRESSURE;
        if (!(level() instanceof ServerLevel server)) return;
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0f, 0.7f);
        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.5, getZ(), 160, 4, 2, 4, 0.15);
        float damage = strained ? 20 : 16;
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BLAST_RADIUS),
                e -> e != this && !(e instanceof MachineMob) && e.isAlive())) {
            double distance = victim.distanceTo(this);
            if (distance > BLAST_RADIUS) continue;
            // Full damage up close, half at the edge.
            victim.hurt(damageSources().mobAttack(this), damage * (float) (1 - 0.5 * distance / BLAST_RADIUS));
            Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.5);
            victim.push(away.x, 0.7, away.z);
            victim.hurtMarked = true;
        }
    }

    private void jet(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 start = getEyePosition();
        Vec3 aim = target != null ? target.getEyePosition() : start.add(getLookAngle());
        Vec3 dir = aim.subtract(start).normalize();
        Vec3 end = start.add(dir.scale(JET_RANGE));
        playSound(SoundEvents.FIRE_EXTINGUISH, 2.0f, 1.2f);
        for (double t = 0; t <= JET_RANGE; t += 0.5) {
            Vec3 p = start.add(dir.scale(t));
            server.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.01);
        }
        float damage = strained ? 9 : 7;
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().expandTowards(dir.scale(JET_RANGE)).inflate(JET_WIDTH),
                e -> e != this && !(e instanceof MachineMob) && e.isAlive())) {
            if (distanceToSegment(victim.getBoundingBox().getCenter(), start, end) > JET_WIDTH) continue;
            victim.hurt(damageSources().mobAttack(this), damage);
            victim.push(dir.x, 0.2, dir.z);
            victim.hurtMarked = true;
        }
    }

    private static double distanceToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    private void summonImps() {
        if (!(level() instanceof ServerLevel server)) return;
        int nearby = server.getEntitiesOfClass(ValveImp.class, getBoundingBox().inflate(16)).size();
        int count = Math.min(2, MAX_IMPS_NEARBY - nearby);
        if (count <= 0) return;
        playSound(SoundEvents.PISTON_EXTEND, 1.5f, 0.6f);
        for (int i = 0; i < count; i++) {
            ValveImp imp = RiftEntities.VALVE_IMP.get().create(server);
            if (imp == null) continue;
            double angle = random.nextDouble() * Math.PI * 2;
            imp.moveTo(getX() + Math.cos(angle) * 3, getY(), getZ() + Math.sin(angle) * 3, random.nextFloat() * 360, 0);
            imp.setTarget(getTarget());
            server.addFreshEntity(imp);
            server.sendParticles(ParticleTypes.CLOUD, imp.getX(), imp.getY() + 0.4, imp.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
        }
    }

    private void startStrain() {
        strained = true;
        triggerAnim(ACTION, "strain");
        playSound(SoundEvents.IRON_GOLEM_DAMAGE, 2.0f, 0.4f);
        summonCooldown = 20;
        applyStrain();
    }

    private void applyStrain() {
        bar.setColor(BossEvent.BossBarColor.RED);
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(STRAIN)) {
            speed.addPermanentModifier(new AttributeModifier(STRAIN, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private void updatePressureBar() {
        pressureBar.setProgress(pressure / MAX_PRESSURE);
        pressureBar.setColor(pressure >= MAX_PRESSURE * 0.8f ? BossEvent.BossBarColor.RED
                : pressure >= MAX_PRESSURE * 0.5f ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.WHITE);
    }

    private void tellNearby(String key) {
        Component message = Component.translatable("entity.create_riftworks.overpressure." + key);
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(32))) {
            player.displayClientMessage(message, true);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        pressureBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        pressureBar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Pressure", pressure);
        tag.putBoolean("Strained", strained);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Pressure")) pressure = tag.getFloat("Pressure");
        strained = tag.getBoolean("Strained");
        if (strained) applyStrain();
        updatePressureBar();
    }

    @Override
    public float getVoicePitch() {
        return 0.5f;
    }
}
