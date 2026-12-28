package me.pirot.riftworks.entity;

import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * The Rust Wastes' boss: a towering heap of rusted machinery held together by magnetism.
 *
 * Every 12 seconds it rips the nearest #create_riftworks:colossus_scrap block (the Scrap Heaps
 * around its pit) out of the ground and bolts it on as plating: extra absorption hearts, up to a
 * cap. Players weaken it by breaking the heaps first. It smashes in melee, hurls chunks of scrap at
 * range, and calls Rust Mites out of the scrap. Below half health it also magnetizes, dragging
 * everyone close by toward it.
 */
public class ScrapColossus extends RiftBoss {
    private static final ResourceLocation FRENZY = Riftworks.id("colossus_frenzy");
    private static final TagKey<Block> SCRAP = TagKey.create(Registries.BLOCK, Riftworks.id("colossus_scrap"));
    private static final int SCRAP_REACH = 16;
    private static final float PLATING_PER_SCRAP = 20;
    private static final float MAX_PLATING = 80;
    private static final int REBUILD_INTERVAL = 240;
    private static final int THROW_WINDUP = 15;
    private static final int MAGNETIZE_WINDUP = 20;
    private static final double MAGNET_RANGE = 14;
    private static final int MAX_MITES_NEARBY = 6;

    private boolean frenzied;
    private boolean warnedNoScrap;
    private int rebuildCooldown = 100;
    private int throwCooldown = 80;
    private int throwWindup;
    private int magnetCooldown = 200;
    private int magnetWindup;
    private int miteCooldown = 300;

    public ScrapColossus(EntityType<? extends ScrapColossus> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
        xpReward = 150;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 380)
                .add(Attributes.MAX_ABSORPTION, MAX_PLATING)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 16)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.ARMOR_TOUGHNESS, 4)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.STEP_HEIGHT, 1.5);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("rebuild", once("rebuild"), "throw", once("throw"), "magnetize", once("magnetize"), "summon", once("summon"));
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
        return Riftworks.COLOSSUS_SEAL.get();
    }

    @Override
    protected String wakeAnimation() {
        return "rebuild";
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!frenzied && getHealth() < getMaxHealth() / 2) startFrenzy();

        if (throwWindup > 0) {
            getNavigation().stop();
            if (--throwWindup == 0 && getTarget() != null) throwScrap(getTarget());
            return;
        }
        if (magnetWindup > 0) {
            getNavigation().stop();
            if (--magnetWindup == 0) magnetize();
            return;
        }
        if (--rebuildCooldown <= 0) {
            rebuildCooldown = REBUILD_INTERVAL;
            if (getAbsorptionAmount() < MAX_PLATING) rebuild();
        }

        LivingEntity target = getTarget();
        if (target == null) return;
        throwCooldown--;
        magnetCooldown--;
        miteCooldown--;
        if (frenzied && magnetCooldown <= 0 && distanceTo(target) <= MAGNET_RANGE) {
            magnetCooldown = 300;
            magnetWindup = MAGNETIZE_WINDUP;
            triggerAnim(ACTION, "magnetize");
            playSound(SoundEvents.BEACON_POWER_SELECT, 2.0f, 0.5f);
        } else if (throwCooldown <= 0 && distanceTo(target) > 6 && hasLineOfSight(target)) {
            throwCooldown = frenzied ? 60 : 90;
            throwWindup = THROW_WINDUP;
            triggerAnim(ACTION, "throw");
        } else if (miteCooldown <= 0) {
            miteCooldown = frenzied ? 250 : 400;
            summonMites();
        }
    }

    /** Rips the nearest scrap block out of the ground and bolts it on as plating. */
    private void rebuild() {
        if (!(level() instanceof ServerLevel server)) return;
        BlockPos found = null;
        double best = Double.MAX_VALUE;
        BlockPos centre = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-SCRAP_REACH, -6, -SCRAP_REACH),
                centre.offset(SCRAP_REACH, 6, SCRAP_REACH))) {
            if (server.getBlockState(pos).is(SCRAP)) {
                double d = pos.distSqr(centre);
                if (d < best) {
                    best = d;
                    found = pos.immutable();
                }
            }
        }
        if (found == null) {
            if (!warnedNoScrap) {
                warnedNoScrap = true;
                tellNearby(Component.translatable("entity.create_riftworks.scrap_colossus.no_scrap"));
            }
            return;
        }
        BlockState scrap = server.getBlockState(found);
        server.removeBlock(found, false);
        // A trail of debris from the heap to the Colossus.
        Vec3 from = Vec3.atCenterOf(found);
        Vec3 to = position().add(0, getBbHeight() * 0.6, 0);
        for (double t = 0; t <= 1; t += 0.1) {
            Vec3 p = from.add(to.subtract(from).scale(t));
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, scrap), p.x, p.y, p.z, 4, 0.2, 0.2, 0.2, 0.05);
        }
        setAbsorptionAmount(Math.min(MAX_PLATING, getAbsorptionAmount() + PLATING_PER_SCRAP));
        triggerAnim(ACTION, "rebuild");
        playSound(SoundEvents.ANVIL_USE, 2.0f, 0.5f);
        tellNearby(Component.translatable("entity.create_riftworks.scrap_colossus.rebuilt"));
    }

    private void throwScrap(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = position().add(0, getBbHeight() * 0.8, 0);
        Vec3 aim = target.getEyePosition().subtract(from).normalize();
        Vec3 start = from.add(aim.scale(2.5));
        ScrapChunk chunk = new ScrapChunk(server, this, aim);
        chunk.moveTo(start.x, start.y, start.z, 0, 0);
        server.addFreshEntity(chunk);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 2.0f, 0.6f);
    }

    /** Drags everyone close by toward it. */
    private void magnetize() {
        if (!(level() instanceof ServerLevel server)) return;
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(MAGNET_RANGE),
                e -> e != this && !(e instanceof MachineMob) && e.isAlive())) {
            Vec3 toMe = position().subtract(victim.position());
            Vec3 pull = toMe.multiply(1, 0, 1).normalize().scale(Math.min(1.6, 0.2 * toMe.horizontalDistance()));
            victim.setDeltaMovement(pull.x, 0.35, pull.z);
            victim.hurtMarked = true;
        }
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + getBbHeight() * 0.5, getZ(), 60, 3, 2, 3, 0.2);
        playSound(SoundEvents.CHAIN_PLACE, 2.0f, 0.5f);
    }

    private void summonMites() {
        if (!(level() instanceof ServerLevel server)) return;
        int nearby = server.getEntitiesOfClass(RustMite.class, getBoundingBox().inflate(16)).size();
        int count = Math.min(3, MAX_MITES_NEARBY - nearby);
        if (count <= 0) return;
        triggerAnim(ACTION, "summon");
        playSound(SoundEvents.SILVERFISH_AMBIENT, 1.5f, 0.6f);
        for (int i = 0; i < count; i++) {
            RustMite mite = RiftEntities.RUST_MITE.get().create(server);
            if (mite == null) continue;
            double angle = random.nextDouble() * Math.PI * 2;
            mite.moveTo(getX() + Math.cos(angle) * 3, getY(), getZ() + Math.sin(angle) * 3, random.nextFloat() * 360, 0);
            mite.setTarget(getTarget());
            server.addFreshEntity(mite);
            server.sendParticles(ParticleTypes.SMOKE, mite.getX(), mite.getY() + 0.2, mite.getZ(), 6, 0.2, 0.1, 0.2, 0.02);
        }
    }

    private void startFrenzy() {
        frenzied = true;
        magnetCooldown = 40;
        playSound(SoundEvents.IRON_GOLEM_DAMAGE, 2.0f, 0.4f);
        tellNearby(Component.translatable("entity.create_riftworks.scrap_colossus.frenzy"));
        applyFrenzy();
    }

    private void applyFrenzy() {
        bar.setColor(BossEvent.BossBarColor.RED);
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(FRENZY)) {
            speed.addPermanentModifier(new AttributeModifier(FRENZY, 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private void tellNearby(Component message) {
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(32))) {
            player.displayClientMessage(message, true);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Frenzied", frenzied);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        frenzied = tag.getBoolean("Frenzied");
        if (frenzied) applyFrenzy();
    }

    @Override
    public float getVoicePitch() {
        return 0.5f;
    }
}
