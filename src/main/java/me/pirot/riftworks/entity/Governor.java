package me.pirot.riftworks.entity;

import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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
 * The Clockwork Realm's boss: a huge centrifugal governor. It fights in melee, slams the ground
 * to throw nearby players back, and winds out gear spiders to help it. Below half health it
 * "overspeeds": it moves faster and attacks and summons more often. Its sanctum places it dormant
 * on the dais, and its death breaks the Governor Seals on the vault (see RiftBoss).
 */
public class Governor extends RiftBoss {
    private static final ResourceLocation OVERSPEED = Riftworks.id("governor_overspeed");
    private static final double SLAM_RANGE_SQR = 6 * 6;
    private static final int SLAM_WINDUP = 18;
    private static final int SUMMON_WINDUP = 25;
    private static final int MAX_SPIDERS_NEARBY = 6;

    private boolean overspeed;
    private int slamCooldown = 100;
    private int summonCooldown = 200;
    private int slamWindup;
    private int summonWindup;

    public Governor(EntityType<? extends Governor> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
        xpReward = 100;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.ARMOR, 12)
                .add(Attributes.ARMOR_TOUGHNESS, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("slam", once("slam"), "summon", once("summon"), "overspeed", once("overspeed"));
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
        return Riftworks.GOVERNOR_SEAL.get();
    }

    @Override
    protected String wakeAnimation() {
        return "overspeed";
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!overspeed && getHealth() < getMaxHealth() / 2) startOverspeed();

        // An attack that has been wound up lands when its timer runs out.
        if (slamWindup > 0) {
            getNavigation().stop();
            if (--slamWindup == 0) slam();
            return;
        }
        if (summonWindup > 0) {
            getNavigation().stop();
            if (--summonWindup == 0) summon();
            return;
        }

        LivingEntity target = getTarget();
        if (target == null) return;
        slamCooldown--;
        summonCooldown--;
        if (slamCooldown <= 0 && distanceToSqr(target) < SLAM_RANGE_SQR) {
            slamWindup = SLAM_WINDUP;
            slamCooldown = overspeed ? 100 : 160;
            triggerAnim(ACTION, "slam");
        } else if (summonCooldown <= 0) {
            summonWindup = SUMMON_WINDUP;
            summonCooldown = overspeed ? 300 : 440;
            triggerAnim(ACTION, "summon");
        }
    }

    private void slam() {
        if (!(level() instanceof ServerLevel server)) return;
        playSound(SoundEvents.ANVIL_LAND, 2.0f, 0.6f);
        server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 2, 1, 0.2, 1, 0);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()),
                getX(), getY() + 0.1, getZ(), 80, 2.5, 0.1, 2.5, 0.2);
        float damage = overspeed ? 14 : 10;
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5, 2, 5),
                e -> e != this && !(e instanceof MachineMob) && e.isAlive())) {
            victim.hurt(damageSources().mobAttack(this), damage);
            Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.2);
            victim.push(away.x, 0.6, away.z);
            victim.hurtMarked = true;
        }
    }

    private void summon() {
        if (!(level() instanceof ServerLevel server)) return;
        int nearby = server.getEntitiesOfClass(GearSpider.class, getBoundingBox().inflate(16)).size();
        int count = Math.min(overspeed ? 3 : 2, MAX_SPIDERS_NEARBY - nearby);
        if (count <= 0) return;
        playSound(SoundEvents.PISTON_EXTEND, 1.5f, 0.7f);
        for (int i = 0; i < count; i++) {
            GearSpider spider = RiftEntities.GEAR_SPIDER.get().create(server);
            if (spider == null) continue;
            double angle = random.nextDouble() * Math.PI * 2;
            spider.moveTo(getX() + Math.cos(angle) * 3, getY(), getZ() + Math.sin(angle) * 3,
                    random.nextFloat() * 360, 0);
            spider.setTarget(getTarget());
            server.addFreshEntity(spider);
            server.sendParticles(ParticleTypes.CLOUD, spider.getX(), spider.getY() + 0.3, spider.getZ(), 6, 0.3, 0.2, 0.3, 0.02);
        }
    }

    private void startOverspeed() {
        overspeed = true;
        summonCooldown = 20;
        triggerAnim(ACTION, "overspeed");
        playSound(SoundEvents.IRON_GOLEM_DAMAGE, 2.0f, 0.5f);
        applyOverspeed();
    }

    private void applyOverspeed() {
        bar.setColor(BossEvent.BossBarColor.RED);
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(OVERSPEED)) {
            speed.addPermanentModifier(new AttributeModifier(OVERSPEED, 0.4, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Overspeed", overspeed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        overspeed = tag.getBoolean("Overspeed");
        if (overspeed) applyOverspeed();
    }

    @Override
    public float getVoicePitch() {
        return 0.6f;
    }
}
