package net.lukario.circleofinevitability.mount;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.BodyKind;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A vehicle with seats that an ability calls: whoever called it drives, others get in with a right-click, it climbs what is in its way and
 * runs over whoever stands there. A carriage, a sled, a howdah on a beast. It has no body of its own: the look is a model the ability puts on it.
 *
 * One line in mount/Mounts.java for a new make (its box and its seats belong to the entity type):
 *
 *   public static final Coach.Make SLED = coach("bone_sled", new Coach.Drive(0.45, 1.2, 0, 10), 1.6F, 1.8F, 60, new Vec3(0, 0.8, 0.5), new Vec3(0, 0.8, -0.5));
 *
 * Then, in the ability (on the server):
 *
 *   Coach sled = Coach.call(caster, sl, Mounts.SLED);            // under them, and they sit in it. null: no room, or they cannot ride now
 *   sled.guests(one -> Spells.isFriend(caster, one))             // who may get in (default: only who called it)
 *       .runsOver(0.25, one -> Spells.isEnemy(caster, one), one -> Spells.strike(caster, one, 14))     // from this speed on, each at most once a second
 *       .looks(20, (coach, speed) -> MyFx.sled(coach, sl, 30, speed))      // every 20 ticks: draw it. speed in blocks a tick
 *       .waits(300)                                              // stands empty for so long, then it is gone (default 200)
 *       .onEnd(coach -> MyFx.gone(sl, coach.position()));        // however it ends
 *   sled.drivesOff()                                             // now
 *
 * Whoever sits in the first seat drives, with the movement keys. Seats fill in the order of the list, and when the driver gets out the next
 * one has the reins. A mob in the first seat drives it at whoever it is fighting. It takes damage like a creature (never from those who may
 * ride it) and nobody in it takes a fall. It ends when it is destroyed, stood empty too long, or its owner died or left the world. Not saved.
 * Mounts with a body, for one rider: RidingMount. The guide: docs/MOUNTS.md
 */
public final class Coach extends PathfinderMob {

    /** How it drives. speed: the movement speed attribute (the fastest horse has 0.34). step: goes over that much without climbing. climbs: blocks a tick up a wall, 0 for not at all. turns: degrees a tick. */
    public record Drive(double speed, double step, double climbs, float turns) {}

    /** One make of it, registered in Mounts. */
    public record Make(Identifier id, Drive drive, double health, int seats, RegistryObject<EntityType<Coach>> type) {}

    private static final int AGAIN = 20;
    private static final double FLOATS = 0.15;
    private static boolean wired;

    private final Drive drive;
    private final int seats;

    private @Nullable LivingEntity owner;
    private Predicate<LivingEntity> guests = one -> false, runsInto = one -> false;
    private Consumer<LivingEntity> hits = one -> {};
    private Consumer<Coach> onEnd = coach -> {};
    private @Nullable BiConsumer<Coach, Double> look;
    private double fast = 0.25, speed;
    private int lookEvery = 20, waits = 200, empty;
    private boolean ended;
    private @Nullable Vec3 last;
    private final Map<UUID, Integer> struck = new HashMap<>();

    Coach(EntityType<Coach> type, Level level, Drive drive, int seats) {
        super(type, level);
        this.drive = drive;
        this.seats = seats;
        this.xpReward = 0;
    }

    // =========================
    // Calling it
    // =========================

    /** It stands where they are, or as near as there is room, and they sit in the first seat. For a player or a mob. Null: neither. */
    public static @Nullable Coach call(LivingEntity driver, ServerLevel sl, Make make) {
        if (!driver.isAlive() || driver.isSpectator() || driver.isPassenger()) return null;
        wire();
        Coach coach = make.type().get().create(sl, EntitySpawnReason.TRIGGERED);
        if (coach == null) return null;
        coach.snapTo(driver.position(), driver.getYRot(), 0);
        Vec3 spot = Teleport.fits(coach, sl, driver.position()) ? driver.position() : Teleport.standNear(coach, sl, driver.position(), 5);
        if (spot == null) return null;
        coach.snapTo(spot, driver.getYRot(), 0);
        coach.setYBodyRot(driver.getYRot());
        coach.setYHeadRot(driver.getYRot());
        coach.owner = driver;
        if (!sl.addFreshEntity(coach)) return null;
        if (!driver.startRiding(coach)) {
            coach.discard();
            return null;
        }
        BeyonderMobs.clear(coach);
        coach.positionRider(driver);
        return coach;
    }

    /** Once: it is on the side of whoever may ride it, and it is no living thing. */
    private static void wire() {
        if (wired) return;
        wired = true;
        Spells.addAllyCheck((one, other) -> other instanceof Coach coach && coach.mayRide(one));
        BodyKind.addRule(one -> one instanceof Coach ? BodyKind.CONSTRUCT : null);
    }

    /** Who may get in besides whoever called it. They cannot harm it either. */
    public Coach guests(Predicate<LivingEntity> who) { this.guests = who; return this; }

    /** From this speed on (blocks a tick) 'hits' is told of each one of those in the way. */
    public Coach runsOver(double fast, Predicate<LivingEntity> whom, Consumer<LivingEntity> hits) {
        this.fast = fast;
        this.runsInto = whom;
        this.hits = hits;
        return this;
    }

    /** Draws it, now and every so many ticks, with how fast it is (blocks a tick). */
    public Coach looks(int every, BiConsumer<Coach, Double> look) {
        this.lookEvery = Math.max(1, every);
        this.look = look;
        look.accept(this, speed);
        return this;
    }

    public Coach waits(int ticks) { this.waits = Math.max(1, ticks); return this; }
    public Coach onEnd(Consumer<Coach> action) { this.onEnd = action; return this; }

    public @Nullable LivingEntity owner() { return owner; }

    /** Blocks a tick, over the ground, in the last tick. */
    public double speed() { return speed; }

    /** Everybody gets out and it is gone. */
    public void drivesOff() {
        ejectPassengers();
        discard();
    }

    // =========================
    // Seats
    // =========================

    private boolean mayRide(LivingEntity one) { return one == owner || guests.test(one); }

    @Override
    protected boolean canAddPassenger(Entity passenger) { return getPassengers().size() < seats; }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.isPassenger() || player.isSecondaryUseActive() || getPassengers().size() >= seats) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        return mayRide(player) && player.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public @Nullable Player getControllingPassenger() { return getFirstPassenger() instanceof Player player ? player : null; }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        for (int side : new int[]{90, -90, 180}) {
            Vec3 beside = position().add(getCollisionHorizontalEscapeVector(getBbWidth(), passenger.getBbWidth(), getYRot() + side));
            Vec3 safe = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), BlockPos.containing(beside), true);
            if (safe != null) return safe;
        }
        return position();
    }

    // =========================
    // Driving
    // =========================

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 selfInput) { return new Vec3(rider.xxa * 0.2, 0, rider.zza < 0 ? rider.zza * 0.4 : rider.zza); }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setRot(Mth.approachDegrees(getYRot(), rider.getYRot(), drive.turns), 0);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected float getRiddenSpeed(Player rider) { return (float) getAttributeValue(Attributes.MOVEMENT_SPEED); }

    /** Up whatever is in the way, and over water. */
    @Override
    public void travel(Vec3 input) {
        super.travel(input);
        if (drive.climbs <= 0 || !canSimulateMovement() || !isVehicle()) return;
        double up = horizontalCollision && input.z > 0 ? drive.climbs : isInWater() ? Math.min(drive.climbs, FLOATS) : 0;
        if (up > 0) setDeltaMovement(getDeltaMovement().x, Math.max(getDeltaMovement().y, up), getDeltaMovement().z);
    }

    @Override
    protected void customServerAiStep(ServerLevel sl) {
        super.customServerAiStep(sl);
        LivingEntity after = getFirstPassenger() instanceof Mob driver ? driver.getTarget() : null;
        if (after != null) getMoveControl().setWantedPosition(after.getX(), after.getY(), after.getZ(), 1);
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) { return false; }

    // =========================
    // Upkeep
    // =========================

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
        Vec3 now = position(), way = last == null ? Vec3.ZERO : now.subtract(last);
        speed = way.horizontalDistance();
        last = now;
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != sl) {
            drivesOff();
            return;
        }
        empty = isVehicle() ? 0 : empty + 1;
        if (empty > waits) {
            drivesOff();
            return;
        }
        if (speed >= fast) runOver(sl, way);
        if (look != null && tickCount % lookEvery == 0) look.accept(this, speed);
    }

    private void runOver(ServerLevel sl, Vec3 way) {
        struck.values().removeIf(when -> tickCount - when >= AGAIN);
        AABB path = getBoundingBox().expandTowards(way.multiply(-1, 0, -1)).expandTowards(way.normalize().multiply(1.5, 0, 1.5)).inflate(0.3);
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, path, one -> one != this && one.isAlive() && one.getRootVehicle() != this))
            if (!struck.containsKey(one.getUUID()) && runsInto.test(one)) {
                struck.put(one.getUUID(), tickCount);
                hits.accept(one);
            }
    }

    @Override
    public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity by && (mayRide(by) || by.getRootVehicle() == this)) return false;
        return super.hurtServer(sl, source, amount);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (ended || level().isClientSide()) return;
        ended = true;
        onEnd.accept(this);
    }

    @Override public boolean removeWhenFarAway(double distanceSquared) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() {}
    @Override public boolean shouldBeSaved() { return false; }
}
