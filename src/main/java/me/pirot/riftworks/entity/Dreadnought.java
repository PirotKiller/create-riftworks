package me.pirot.riftworks.entity;

import me.pirot.riftworks.RiftEntities;
import me.pirot.riftworks.Riftworks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.EnumSet;
import java.util.Map;

/**
 * The Skyworks' boss: a derelict airship. It circles high above its target, fires three-shell
 * broadsides, drops bombs on anyone underneath, and launches Propeller Drone swarms.
 *
 * Four {@link DreadnoughtEngine}s hang off its hull. While any engine runs, the hull takes only a
 * quarter of the damage; players destroy the engines first (bows, or its own shells hit back).
 * With all four gone it is crippled: it sinks to fight at ground level, slower, and takes full
 * damage. Its sky dock places it dormant above the deck.
 */
public class Dreadnought extends RiftBoss {
    private static final ResourceLocation CRIPPLED = Riftworks.id("dreadnought_crippled");
    static final int ENGINES = 4;
    /** Engine mounts: x to the ship's right, y up, z forward. */
    private static final double[][] ENGINE_MOUNTS = {{2.8, 0.6, 1.6}, {-2.8, 0.6, 1.6}, {2.8, 0.6, -1.6}, {-2.8, 0.6, -1.6}};
    private static final float SHIELDED = 0.25f;
    private static final int BROADSIDE_WINDUP = 12;
    private static final int MAX_DRONES_NEARBY = 6;

    private int enginesLeft = ENGINES;
    private boolean enginesSpawned;
    private Vec3 home;
    private int broadsideCooldown = 60;
    private int broadsideWindup;
    private int bombCooldown = 100;
    private int launchCooldown = 300;
    private int hintCooldown;

    public Dreadnought(EntityType<? extends Dreadnought> type, Level level) {
        super(type, level, BossEvent.BossBarColor.WHITE);
        xpReward = 150;
        moveControl = new FlyingMoveControl(this, 10, true);
        setNoGravity(true);
        updateBarName();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400)
                .add(Attributes.FLYING_SPEED, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.ARMOR, 12)
                .add(Attributes.ARMOR_TOUGHNESS, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    public Map<String, RawAnimation> actions() {
        return Map.of("broadside", once("broadside"), "bomb", once("bomb"), "launch", once("launch"), "crippled", once("crippled"));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new CruiseGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected Block seal() {
        return Riftworks.DREADNOUGHT_SEAL.get();
    }

    @Override
    protected String wakeAnimation() {
        return "launch";
    }

    boolean isCrippled() {
        return enginesSpawned && enginesLeft == 0;
    }

    /** Where engine {@code slot} hangs, following the ship's heading. */
    Vec3 engineMount(int slot) {
        double yaw = Math.toRadians(yBodyRot);
        Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        double[] m = ENGINE_MOUNTS[slot];
        return position().add(right.scale(m[0])).add(0, m[1], 0).add(forward.scale(m[2]));
    }

    private void spawnEngines(ServerLevel server) {
        enginesSpawned = true;
        for (int slot = 0; slot < ENGINES; slot++) {
            DreadnoughtEngine engine = RiftEntities.DREADNOUGHT_ENGINE.get().create(server);
            if (engine == null) continue;
            Vec3 at = engineMount(slot);
            engine.moveTo(at.x, at.y, at.z, yBodyRot, 0);
            engine.link(this, slot);
            server.addFreshEntity(engine);
        }
    }

    /** Called by an engine when it is destroyed. */
    void engineDestroyed() {
        if (!isAlive() || enginesLeft == 0) return;
        enginesLeft--;
        updateBarName();
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0f, 0.8f);
        if (enginesLeft == 0) {
            triggerAnim(ACTION, "crippled");
            tellNearby(Component.translatable("entity.create_riftworks.dreadnought.crippled"));
            applyCrippled();
        } else {
            tellNearby(Component.translatable("entity.create_riftworks.dreadnought.engine_down", enginesLeft));
        }
    }

    private void applyCrippled() {
        bar.setColor(BossEvent.BossBarColor.RED);
        AttributeInstance speed = getAttribute(Attributes.FLYING_SPEED);
        if (speed != null && !speed.hasModifier(CRIPPLED)) {
            speed.addPermanentModifier(new AttributeModifier(CRIPPLED, -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private void updateBarName() {
        bar.setName(Component.translatable("entity.create_riftworks.dreadnought.bar", getDisplayName(), enginesLeft));
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        updateBarName();
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (home == null) home = position();
            if (!enginesSpawned) spawnEngines(server);
            if (hintCooldown > 0) hintCooldown--;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!isDormant() && enginesLeft > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= SHIELDED;
            if (hintCooldown == 0 && source.getEntity() instanceof Player player) {
                hintCooldown = 200;
                player.displayClientMessage(Component.translatable("entity.create_riftworks.dreadnought.shielded"), true);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target == null) return;
        if (broadsideWindup > 0) {
            if (--broadsideWindup == 0) broadside(target);
        } else if (--broadsideCooldown <= 0 && hasLineOfSight(target)) {
            broadsideWindup = BROADSIDE_WINDUP;
            broadsideCooldown = isCrippled() ? 45 : 70;
            triggerAnim(ACTION, "broadside");
        }
        if (--bombCooldown <= 0 && target.getY() < getY() - 2
                && target.position().subtract(position()).horizontalDistance() < 7) {
            bombCooldown = 100;
            triggerAnim(ACTION, "bomb");
            bombs();
        }
        if (--launchCooldown <= 0) {
            launchCooldown = 400;
            triggerAnim(ACTION, "launch");
            launchDrones();
        }
    }

    /** Three shells at the target, slightly fanned out, fired from just outside the hull. */
    private void broadside(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 centre = position().add(0, getBbHeight() * 0.4, 0);
        Vec3 aim = target.getEyePosition().subtract(centre).normalize();
        Vec3 side = new Vec3(-aim.z, 0, aim.x).normalize();
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 1.6f);
        for (int i = -1; i <= 1; i++) {
            Vec3 dir = aim.add(side.scale(i * 0.08)).normalize();
            Vec3 from = centre.add(dir.scale(3.6)).add(side.scale(i * 0.8));
            DreadnoughtShell shell = new DreadnoughtShell(server, this, dir);
            shell.moveTo(from.x, from.y, from.z, 0, 0);
            server.addFreshEntity(shell);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, from.x, from.y, from.z, 6, 0.2, 0.2, 0.2, 0.02);
        }
    }

    private void bombs() {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i < 3; i++) {
            Vec3 from = position().add((random.nextDouble() - 0.5) * 4, -0.6, (random.nextDouble() - 0.5) * 4);
            DreadnoughtShell shell = new DreadnoughtShell(server, this, new Vec3((random.nextDouble() - 0.5) * 0.1, -1, (random.nextDouble() - 0.5) * 0.1));
            shell.moveTo(from.x, from.y, from.z, 0, 0);
            server.addFreshEntity(shell);
        }
        playSound(SoundEvents.DISPENSER_LAUNCH, 1.5f, 0.6f);
    }

    private void launchDrones() {
        if (!(level() instanceof ServerLevel server)) return;
        int nearby = server.getEntitiesOfClass(PropellerDrone.class, getBoundingBox().inflate(24)).size();
        int count = Math.min(3, MAX_DRONES_NEARBY - nearby);
        for (int i = 0; i < count; i++) {
            PropellerDrone drone = RiftEntities.PROPELLER_DRONE.get().create(server);
            if (drone == null) continue;
            drone.moveTo(getX() + (random.nextDouble() - 0.5) * 3, getY() - 1, getZ() + (random.nextDouble() - 0.5) * 3, random.nextFloat() * 360, 0);
            drone.setTarget(getTarget());
            server.addFreshEntity(drone);
        }
        if (count > 0) playSound(SoundEvents.PISTON_EXTEND, 1.5f, 1.4f);
    }

    private void tellNearby(Component message) {
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(48))) {
            player.displayClientMessage(message, true);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1.5, getZ(), 3, 2, 1, 2, 0);
            for (DreadnoughtEngine engine : server.getEntitiesOfClass(DreadnoughtEngine.class, getBoundingBox().inflate(8))) {
                if (engine.isLinkedTo(this)) engine.discard();
            }
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("EnginesLeft", enginesLeft);
        tag.putBoolean("EnginesSpawned", enginesSpawned);
        if (home != null) {
            tag.putDouble("HomeX", home.x);
            tag.putDouble("HomeY", home.y);
            tag.putDouble("HomeZ", home.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("EnginesLeft")) enginesLeft = tag.getInt("EnginesLeft");
        enginesSpawned = tag.getBoolean("EnginesSpawned");
        if (tag.contains("HomeX")) home = new Vec3(tag.getDouble("HomeX"), tag.getDouble("HomeY"), tag.getDouble("HomeZ"));
        if (isCrippled()) applyCrippled();
        updateBarName();
    }

    @Override
    public float getVoicePitch() {
        return 0.5f;
    }

    /**
     * Circles its target from high above (low and close once crippled), or drifts around its
     * home point when it has no target.
     */
    private final class CruiseGoal extends Goal {
        CruiseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isDormant();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            boolean crippled = isCrippled();
            Vec3 anchor = target != null ? target.position() : home != null ? home : position();
            double radius = target == null ? 10 : crippled ? 5 : 14;
            double height = target == null ? 0 : crippled ? 1 : 9;
            double angle = tickCount * (crippled ? 0.03 : 0.015);
            getMoveControl().setWantedPosition(anchor.x + Math.cos(angle) * radius, anchor.y + height,
                    anchor.z + Math.sin(angle) * radius, 1.0);
            if (target != null) getLookControl().setLookAt(target, 10, 10);
        }
    }
}
