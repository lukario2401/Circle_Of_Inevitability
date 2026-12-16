package net.lukario.circleofinevitability.item.artifacts.door;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * The Watcher of Someone Is Watching (DoorWatcher): something from beyond the starry sky, seen as a door of starlight
 * hanging in the air with a great eye in its doorway, smaller eyes in the dark behind it, star-worm tendrils trailing
 * under its threshold and Worms of Star circling it. It drifts after its bearer, always turned to them, its eye
 * following them; its doors stand ajar while it watches, swing wide when it acts, and shut when it leaves.
 *
 * It does nothing by itself: DoorWatcher decides when it comes, what it does and when it goes. A Watcher nobody
 * claims (one loaded from disk, or left over) closes its door at once. It passes through walls, never falls, is not
 * hurt by the world (fire, walls, falls, drowning), only by blows; DoorWatcher counts those to banish it.
 */
public class DoorWatcherEntity extends PathfinderMob {
    public static final double MAX_HEALTH = 60;
    /** How open its doors stand (0..100): watching, acting, and the ticks it takes to close and go. */
    public static final int WATCHING_OPEN = 45, ACTING_OPEN = 100, CLOSE_TICKS = 20;

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(DoorWatcherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OPEN = SynchedEntityData.defineId(DoorWatcherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(DoorWatcherEntity.class, EntityDataSerializers.INT);

    private @Nullable UUID ownerId;
    private Vec3 anchor = Vec3.ZERO;
    private int closing = -1;
    /** Client: how open the doors are drawn now and last tick (eased toward OPEN). */
    private float open, openO;

    public DoorWatcherEntity(EntityType<? extends DoorWatcherEntity> type, Level level) {
        super(type, level);
        xpReward = 0;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, MAX_HEALTH).add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, -1);
        builder.define(OPEN, 0);
        builder.define(ACT, 0);
    }

    // =========================
    // What DoorWatcher tells it
    // =========================

    /** It watches 'owner', from 'at'. */
    void claim(Player owner, Vec3 at) {
        ownerId = owner.getUUID();
        anchor = at;
        entityData.set(OWNER, owner.getId());
        entityData.set(OPEN, WATCHING_OPEN);
    }

    public @Nullable UUID ownerId() { return ownerId; }

    /** The entity id of whoever it watches (synced, so the client turns its eye to them), or -1. */
    public int watchedId() { return entityData.get(OWNER); }

    /** The client looks up whoever it watches. */
    public @Nullable Entity watched() {
        int id = watchedId();
        return id < 0 ? null : level().getEntity(id);
    }

    /** Drifts to a new spot. */
    void floatTo(Vec3 at) { anchor = at; }

    /** Closes its door and opens it again at 'at' (when its bearer got too far). */
    void blinkTo(Vec3 at) {
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.5, getZ(), 30, .4, 1, .4, .05);
        teleportTo(at.x, at.y, at.z);
        anchor = at;
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.5, at.z, 30, .4, 1, .4, .05);
    }

    /** Swings its doors wide for 'ticks' (seen by everyone near): it is acting. */
    void showAct(int ticks) { entityData.set(ACT, Math.max(entityData.get(ACT), ticks)); }

    /** Ticks it still shows an act (client and server). */
    public int acting() { return entityData.get(ACT); }

    /** Shuts its doors and goes, over CLOSE_TICKS. */
    void closeDoor() {
        if (closing < 0) closing = CLOSE_TICKS;
        entityData.set(OPEN, 0);
    }

    public boolean closingDoor() { return closing >= 0; }

    /** Every tick while it watches: it keeps 'owner' in view (DoorWatcher.onWatcherPlayerTick). */
    void watch(Player owner) {
        if (owner.getId() != watchedId()) entityData.set(OWNER, owner.getId());
    }

    /** Client: how open its doors are drawn (0..1). */
    public float openness(float partialTick) {
        return Mth.lerp(partialTick, openO, open) / 100f;
    }

    // =========================
    // Life
    // =========================

    @Override
    public void tick() {
        noPhysics = true;
        super.tick();
        noPhysics = false;
        setNoGravity(true);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        int act = entityData.get(ACT);
        if (level().isClientSide()) {
            openO = open;
            float target = act > 0 ? ACTING_OPEN : entityData.get(OPEN);
            open += (target - open) * (target > open ? .12f : .2f);
            if (random.nextInt(3) == 0)
                level().addParticle(ParticleTypes.END_ROD, getRandomX(.8), getY() + random.nextDouble() * 3, getRandomZ(.8), 0, -.01, 0);
            if (open > 30 && random.nextInt(2) == 0)
                level().addParticle(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.4 + random.nextDouble() * 1.2, getZ(),
                        (random.nextDouble() - .5) * .2, 0, (random.nextDouble() - .5) * .2);
            return;
        }
        if (act > 0) entityData.set(ACT, act - 1);
        if (closing >= 0) {
            if (--closing <= 0) {
                if (level() instanceof ServerLevel sl)
                    sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.5, getZ(), 40, .3, 1, .3, .06);
                discard();
            }
            return;
        }
        if (!DoorWatcher.claims(this)) {                     // nobody's (an old one from disk, or left over): it goes
            closeDoor();
            return;
        }
        if (tickCount == 1 && anchor == Vec3.ZERO) anchor = position();
        // it drifts toward its spot, bobbing, and keeps turned to whoever it watches
        Vec3 bob = new Vec3(0, Mth.sin(tickCount * .05f) * .15, 0);
        Vec3 to = anchor.add(bob).subtract(position());
        double step = Math.min(.35, to.length() * .08);
        if (to.lengthSqr() > 1e-4) setPos(position().add(to.normalize().scale(step)));
        setDeltaMovement(Vec3.ZERO);
        Entity watched = watched();
        if (watched != null) {
            Vec3 look = watched.getEyePosition().subtract(getEyePosition());
            float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90f;
            float pitch = (float) -(Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG);
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            setXRot(pitch);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide()) DoorWatcher.died(this);
        super.die(source);
        if (!level().isClientSide()) discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        // the world cannot hurt it: walls, falls, water, fire, the void it hangs over
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypes.IN_FIRE) || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.LAVA) || source.is(DamageTypes.CRAMMING) || source.is(DamageTypes.CACTUS)) return false;
        if (closing >= 0) return false;
        if (source.getEntity() == null && source.getDirectEntity() == null) return false;   // only blows and spells banish it
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && isAlive()) DoorWatcher.struck(this, source, damage);
        return hurt;
    }

    @Override
    public void checkDespawn() {
        // it comes and goes with its bearer's attention, never despawned the usual way
    }

    @Override
    protected boolean shouldDropLoot(ServerLevel level) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_RESONATE;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEACON_DEACTIVATE;
    }

    @Override
    public float getVoicePitch() {
        return .4f + random.nextFloat() * .1f;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("WatcherOwner", ownerId == null ? "" : ownerId.toString());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        try {
            String id = in.getStringOr("WatcherOwner", "");
            ownerId = id.isEmpty() ? null : UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            ownerId = null;
        }
    }
}
