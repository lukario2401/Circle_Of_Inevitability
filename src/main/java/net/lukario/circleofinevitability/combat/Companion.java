package net.lukario.circleofinevitability.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * What every summoned companion needs (a shadow soldier, a Fallen courtier, the Death servant, the Door watcher):
 * an owner that is saved and found again, leaving once the owner is gone, rising out of the ground, picking whom to
 * fight for its owner, following its owner, and counting as its owner's ally.
 *
 *   owner = Companion.loadOwner(in, "SoldierOwner");                       // in readAdditionalSaveData
 *   Companion.saveOwner(out, "SoldierOwner", owner);                       // in addAdditionalSaveData
 *   ServerPlayer master = Companion.ownerOnline(this, owner);             // anywhere on the server (null if offline)
 *   if (Companion.shouldLeave(this, master, 100)) unmake();                // gone, dead or in another world after 5 s
 *
 *   Companion.place(level, soldier, at, Companion.yawToward(at, owner));  // stands it there, turned to its owner, in the world
 *   Companion.groundBreaks(level, at);                                     // the ground it climbs out of bursts
 *   Companion.holdWhileRising(this);                                       // in aiStep: no moving while it climbs out
 *   Companion.smokeOff(this, 4, .5);                                       // in aiStep on the client: its smoke
 *
 *   targetSelector.addGoal(2, new Companion.PickTarget(this, 10, this::rising, this::pick));
 *   goalSelector.addGoal(5, new Companion.FollowOwner(this, this::ownerPlayer, () -> getTarget() == null, () -> 6, () -> 1.2));
 *   LivingEntity foe = Companion.loyalTarget(this, master).worth(e -> ...).foughtWithin(32)
 *           .scan(getBoundingBox().inflate(16), this).pick();                 // whom to fight for its owner
 *
 *   static { Companion.countAsAllies(ShadowSoldier.class, ShadowSoldier::loyal, ShadowSoldier::owner); }
 */
public final class Companion {

    private Companion() {}

    // =========================
    // Its owner
    // =========================

    /** Saves the owner's id under 'key' (an empty string when there is none). */
    public static void saveOwner(ValueOutput out, String key, @Nullable UUID owner) {
        out.putString(key, owner == null ? "" : owner.toString());
    }

    /** The owner's id saved under 'key', or null (none saved, or not an id). */
    public static @Nullable UUID loadOwner(ValueInput in, String key) {
        try {
            String id = in.getStringOr(key, "");
            return id.isEmpty() ? null : UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** The owner while they are online, in any world (null on the client, offline or no owner). */
    public static @Nullable ServerPlayer ownerOnline(Entity self, @Nullable UUID owner) {
        if (owner == null || !(self.level() instanceof ServerLevel level)) return null;
        return level.getServer().getPlayerList().getPlayer(owner);
    }

    /** The owner while they are in the companion's own world (null otherwise). */
    public static @Nullable Player ownerHere(Entity self, @Nullable UUID owner) {
        return owner == null ? null : self.level().getPlayerByUUID(owner);
    }

    /** The owner is there for it: alive and in its world. */
    public static boolean present(Entity self, @Nullable LivingEntity owner) {
        return owner != null && owner.isAlive() && owner.level() == self.level();
    }

    /** It has been out more than 'graceTicks' and its owner is not there for it (gone, dead, or in another world). */
    public static boolean shouldLeave(Entity self, @Nullable LivingEntity owner, int graceTicks) {
        return self.tickCount > graceTicks && !present(self, owner);
    }

    /** 'who' is the owner with id 'owner'. */
    public static boolean isOwner(@Nullable Entity who, @Nullable UUID owner) {
        return who != null && owner != null && owner.equals(who.getUUID());
    }

    /** A player that can be hunted: alive, and neither in creative nor a spectator. */
    public static boolean huntable(@Nullable Player player) {
        return player != null && player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    /** The nearest huntable player within 'range' (bounding box inflated) of 'self', or null. */
    public static @Nullable ServerPlayer nearestHuntable(Mob self, double range) {
        return self.level().getEntitiesOfClass(ServerPlayer.class, self.getBoundingBox().inflate(range), Companion::huntable)
                .stream().min(Comparator.comparingDouble(self::distanceToSqr)).orElse(null);
    }

    private static final java.util.List<Function<Entity, @Nullable UUID>> OWNERS = new java.util.ArrayList<>();

    /** Whose companion it is, if its kind was told to countAsAllies and it serves its owner now. Null: nobody's. */
    public static @Nullable UUID ownerOf(Entity entity) {
        for (Function<Entity, @Nullable UUID> rule : OWNERS) {
            UUID owner = rule.apply(entity);
            if (owner != null) return owner;
        }
        return null;
    }

    /** Each companion of this kind that 'serving' accepts counts as an ally of its owner: their spells pass it by. */
    public static <T extends Entity> void countAsAllies(Class<T> type, Predicate<T> serving, Function<T, @Nullable UUID> owner) {
        OWNERS.add(one -> type.isInstance(one) && serving.test(type.cast(one)) ? owner.apply(type.cast(one)) : null);
        Spells.addAllyCheck((caster, other) -> {
            if (!type.isInstance(other)) return false;
            T companion = type.cast(other);
            return serving.test(companion) && caster.getUUID().equals(owner.apply(companion));
        });
    }

    // =========================
    // Rising out of the ground
    // =========================

    /** How long a companion climbs out of the ground (no moving, no fighting meanwhile). */
    public static final int RISE_TICKS = 30;

    /** It still climbs out of the ground (out fewer than RISE_TICKS). */
    public static boolean rising(Entity self) {
        return self.tickCount < RISE_TICKS;
    }

    /** The yaw that faces from 'from' toward 'to' (level). */
    public static float yawToward(Vec3 from, Entity to) {
        return Spells.yawOf(new Vec3(to.getX() - from.x, 0, to.getZ() - from.z));
    }

    /** Puts a new mob at 'at', turned to 'yaw' (its head and body too), not yet in the world. */
    public static <T extends Mob> T stand(T mob, Vec3 at, float yaw) {
        mob.snapTo(at.x, at.y, at.z, yaw, 0);
        mob.setYHeadRot(mob.getYRot());
        mob.yBodyRot = mob.getYRot();
        return mob;
    }

    /** stand(mob, at, yaw), then adds it to the world. Returns it. */
    public static <T extends Mob> T place(ServerLevel level, T mob, Vec3 at, float yaw) {
        stand(mob, at, yaw);
        level.addFreshEntity(mob);
        return mob;
    }

    /** The ground under 'at' bursts as something climbs out of it (nothing over air). */
    public static void groundBreaks(ServerLevel level, Vec3 at) {
        BlockState ground = level.getBlockState(BlockPos.containing(at).below());
        if (!ground.isAir())
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + .1, at.z, 30, .4, .1, .4, .1);
    }

    /** In aiStep (server): while it rises it does not move sideways or up. */
    public static void holdWhileRising(Entity self) {
        if (rising(self)) self.setDeltaMovement(0, Math.min(0, self.getDeltaMovement().y), 0);
    }

    /**
     * In aiStep (client): thick smoke every tick while it rises, then a wisp one tick in 'every', up to 'heightShare'
     * of its height.
     */
    public static void smokeOff(Entity self, int every, double heightShare) {
        boolean rising = rising(self);
        var random = self.getRandom();
        if (random.nextInt(rising ? 1 : every) == 0)
            self.level().addParticle(rising ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE, self.getRandomX(.6),
                    self.getY() + random.nextDouble() * (rising ? .4 : self.getBbHeight() * heightShare), self.getRandomZ(.6), 0, .02, 0);
    }

    // =========================
    // Fighting for its owner
    // =========================

    /** Whom 'self' should fight for 'owner' (see LoyalTarget). */
    public static LoyalTarget loyalTarget(Mob self, LivingEntity owner) {
        return new LoyalTarget(self, owner);
    }

    /**
     * Whom a loyal companion fights, in this order: whoever its owner last struck, whoever last hurt its owner, its
     * current target (keepCurrent), else the nearest hostile mob (Enemy) in the scanned area. Each must pass 'worth'.
     */
    public static final class LoyalTarget {
        private final Mob self;
        private final LivingEntity owner;
        private Predicate<LivingEntity> worth = e -> true;
        private double foughtWithin = -1;
        private boolean keepCurrent;
        private @Nullable AABB area;
        private @Nullable Entity nearestTo;
        private Predicate<Mob> scanAlso = m -> true;

        private LoyalTarget(Mob self, LivingEntity owner) {
            this.self = self;
            this.owner = owner;
        }

        /** What is worth fighting at all (never asked about null). */
        public LoyalTarget worth(Predicate<LivingEntity> worth) {
            this.worth = worth;
            return this;
        }

        /** Whoever the owner struck counts only within 'blocks' of the companion. */
        public LoyalTarget foughtWithin(double blocks) {
            this.foughtWithin = blocks;
            return this;
        }

        /** Its current target, if still worth it, comes before the scan. */
        public LoyalTarget keepCurrent() {
            this.keepCurrent = true;
            return this;
        }

        /** Last: the hostile mob in 'area' nearest to 'nearestTo'. */
        public LoyalTarget scan(AABB area, Entity nearestTo) {
            this.area = area;
            this.nearestTo = nearestTo;
            return this;
        }

        /** One more rule only for the scan. */
        public LoyalTarget scanAlso(Predicate<Mob> also) {
            this.scanAlso = also;
            return this;
        }

        private boolean ok(@Nullable LivingEntity one) {
            return one != null && worth.test(one);
        }

        public @Nullable LivingEntity pick() {
            LivingEntity fought = owner.getLastHurtMob();
            if (ok(fought) && (foughtWithin < 0 || self.distanceToSqr(fought) < foughtWithin * foughtWithin)) return fought;
            LivingEntity attacker = owner.getLastHurtByMob();
            if (ok(attacker)) return attacker;
            LivingEntity current = self.getTarget();
            if (keepCurrent && ok(current)) return current;
            if (area == null || nearestTo == null) return null;
            Entity from = nearestTo;
            return self.level().getEntitiesOfClass(Mob.class, area, m -> m instanceof Enemy && ok(m) && scanAlso.test(m))
                    .stream().min(Comparator.comparingDouble(from::distanceToSqr)).orElse(null);
        }
    }

    /**
     * A target goal that, once every 'every' ticks unless 'paused', asks 'pick' whom to fight and switches to them
     * (nothing changes when 'pick' gives null or the current target).
     */
    public static class PickTarget extends TargetGoal {
        private final Mob self;
        private final int every;
        private final BooleanSupplier paused;
        private final Supplier<@Nullable LivingEntity> pick;

        public PickTarget(Mob self, int every, BooleanSupplier paused, Supplier<@Nullable LivingEntity> pick) {
            super(self, false, false);
            this.self = self;
            this.every = Math.max(1, every);
            this.paused = paused;
            this.pick = pick;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (paused.getAsBoolean() || self.tickCount % every != 0) return false;
            LivingEntity target = pick.get();
            if (target == null || target == self.getTarget()) return false;
            targetMob = target;
            return true;
        }

        @Override
        public void start() {
            self.setTarget(targetMob);
            super.start();
        }
    }

    /**
     * A goal that walks to its owner when 'when' holds and the owner, in the same world, is further than 'keepWithin'
     * blocks. It paths again once the last path is done (and every 'repathEvery' ticks if set), and can look at them.
     */
    public static class FollowOwner extends Goal {
        private final Mob self;
        private final Supplier<? extends @Nullable LivingEntity> owner;
        private final BooleanSupplier when;
        private final DoubleSupplier keepWithin, speed;
        private boolean look;
        private int repathEvery;

        public FollowOwner(Mob self, Supplier<? extends @Nullable LivingEntity> owner, BooleanSupplier when,
                           DoubleSupplier keepWithin, DoubleSupplier speed) {
            this.self = self;
            this.owner = owner;
            this.when = when;
            this.keepWithin = keepWithin;
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        /** It keeps looking at its owner while it follows. */
        public FollowOwner lookingAtOwner() {
            this.look = true;
            return this;
        }

        /** It also paths again every 'ticks' ticks, not only once a path is done (an owner on the move). */
        public FollowOwner repathEvery(int ticks) {
            this.repathEvery = ticks;
            return this;
        }

        @Override
        public boolean canUse() {
            if (!when.getAsBoolean()) return false;
            LivingEntity master = owner.get();
            double within = keepWithin.getAsDouble();
            return master != null && master.level() == self.level() && self.distanceToSqr(master) > within * within;
        }

        @Override
        public void tick() {
            LivingEntity master = owner.get();
            if (master == null) return;
            if (look) self.getLookControl().setLookAt(master, 30, 30);
            if (self.getNavigation().isDone() || (repathEvery > 0 && self.tickCount % repathEvery == 0))
                self.getNavigation().moveTo(master, speed.getAsDouble());
        }
    }
}
