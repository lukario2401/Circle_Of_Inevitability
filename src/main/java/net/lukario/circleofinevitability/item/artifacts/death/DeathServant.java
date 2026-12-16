package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Death servant of the Death Uniqueness (the soul lantern). It comes while its owner carries the lantern and goes
 * when they stop (DeathServants summons it). It flies, passing through walls like a spirit, and fights for its owner
 * by itself: it cuts with its scythe (STRIKE), shoots soul bolts from afar (VOLLEY), hangs between its owner and
 * whatever comes for them to take the blow (GUARD), and between those it casts the abilities in ServantAbilities.
 *
 * Awake (lantern in the off hand): full strength, every ability. Sealed (lantern anywhere else): power() 0.5, half the
 * health, slower, rarer casts, cooldowns half again as long, no requiresAwake abilities, and it guards less often.
 * Its price (see DeathServants): when it falls its owner feels it (damage, weakness, darkness) and it cannot return
 * for a while; every cast tires its owner (hunger), and an ULTIMATE takes a tenth of their life. Daylight weakens it.
 */
public class DeathServant extends PathfinderMob {
    // ---- numbers (awake; sealed scales by power())
    public static final double MAX_HEALTH = 80, ARMOR = 8;
    public static final float MELEE_DAMAGE = 10f, BOLT_DAMAGE = 7f;
    public static final double MELEE_REACH = 2.6, BOLT_RANGE = 28, LEASH = 24, BLINK = 40, TARGET_RANGE = 20;
    public static final int MELEE_COOLDOWN = 20, BOLT_COOLDOWN = 25, GUARD_COOLDOWN = 30;
    /** Ticks between two of its casts (awake; sealed x SEALED_CAST_GAP), and how often it looks for one. */
    public static final int CAST_GAP = 20, CAST_CHECK = 5;
    public static final float SEALED_CAST_GAP = 1.75f;
    /** Every ability's own cooldown is multiplied by this (it casts far more often than a Beyonder would). */
    public static final float ABILITY_COOLDOWN = .7f;
    /** What each cast tires its owner (food exhaustion; 4 = one hunger point), an ULTIMATE more. */
    public static final float CAST_HUNGER = .5f, ULTIMATE_HUNGER = 4f;
    // ---- corruption (the lantern's Flame, 0..100) makes it stronger; each grows evenly up to these at 100
    /** Extra might (damage, health, armour; reach and time stay capped): +75% at 100 Flame. */
    public static final float CORRUPTION_MIGHT = .75f;
    /** Shorter gap between casts and shorter ability cooldowns: 40% less at 100 Flame. */
    public static final float CORRUPTION_HASTE = .4f;
    public static final float GUARD_SHARE = .5f, SEALED_GUARD_SHARE = .8f;
    public static final float SEALED_COOLDOWN = 1.5f, SUNLIGHT = .75f;
    public static final float ULTIMATE_LIFE = .1f;

    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(DeathServant.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(DeathServant.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CASTING = SynchedEntityData.defineId(DeathServant.class, EntityDataSerializers.INT);

    private @Nullable UUID ownerId;
    private final Map<String, Long> readyAt = new HashMap<>();
    private long nextCastAt;
    private double flame;                                  // its owner's corruption (0..100), read once a second
    private float statsFor = -1;                           // the power its health and armour were last set for
    private int meleeCooldown, boltCooldown, guardCooldown;
    private @Nullable LivingEntity threat;
    private boolean sunlit, leaving;

    public DeathServant(EntityType<? extends DeathServant> type, Level level) {
        super(type, level);
        xpReward = 0;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, MAX_HEALTH).add(Attributes.ARMOR, ARMOR)
                .add(Attributes.ATTACK_DAMAGE, MELEE_DAMAGE).add(Attributes.MOVEMENT_SPEED, .3)
                .add(Attributes.FLYING_SPEED, .6).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, .8);
    }

    // =========================
    // The contract the lantern and the abilities use
    // =========================

    public @Nullable Player owner() {
        return ownerId == null ? null : level().getPlayerByUUID(ownerId);
    }

    public @Nullable UUID ownerId() { return ownerId; }

    void setOwner(Player owner) { ownerId = owner.getUUID(); }

    /** The lantern is in its owner's off hand (synced, so the client draws it awake too). */
    public boolean awake() { return entityData.get(AWAKE); }

    /**
     * DeathLantern.power(owner) (1 awake, .5 sealed, 0 without) times might() (more with corruption). Scale damage and
     * radius by it; cap reach and time at 1 (Math.min(1f, power)) as the casts do.
     */
    public float power() {
        if (level().isClientSide()) return awake() ? 1f : .5f;
        Player owner = owner();
        return owner == null ? 0f : DeathLantern.power(owner) * might();
    }

    /** Its owner's corruption, 0..1 (read once a second; 0 on the client). */
    public float corruption() {
        return (float) Math.clamp(flame / 100.0, 0, 1);
    }

    /** For tests: its owner's corruption, as if read from the lantern. */
    void setFlame(double flame) { this.flame = flame; }

    /** How much corruption strengthens it: 1 at no Flame, 1 + CORRUPTION_MIGHT at 100. */
    public float might() {
        return 1f + CORRUPTION_MIGHT * corruption();
    }

    /** How much corruption hastens it: 1 at no Flame, 1 - CORRUPTION_HASTE at 100 (multiplies gaps and cooldowns). */
    public float haste() {
        return 1f - CORRUPTION_HASTE * corruption();
    }

    /** Plays the scythe swing (seen by everyone near). */
    public void swingVisual() {
        swing(InteractionHand.MAIN_HAND);
    }

    /** Raises both arms for a moment, as when it casts (seen by everyone near). */
    public void castVisual(int ticks) {
        entityData.set(CASTING, Math.max(0, ticks));
    }

    public int castingTicks() { return entityData.get(CASTING); }

    public ServantMode mode() {
        int i = entityData.get(MODE);
        ServantMode[] all = ServantMode.values();
        return i >= 0 && i < all.length ? all[i] : ServantMode.FOLLOW;
    }

    /** For tests: what it is doing (normally chosen twice a second). */
    void setMode(ServantMode mode) { entityData.set(MODE, mode.ordinal()); }

    /** The enemy it watches over its owner against while it guards (null otherwise). */
    public @Nullable LivingEntity threat() { return threat; }

    /** How strong its own blows are right now: power, and weaker in daylight. */
    public float strength() {
        return power() * (sunlit ? SUNLIGHT : 1f);
    }

    /** Ticks left before it may use this ability again (0 = ready). */
    public int cooldownLeft(ServantAbility ability) {
        return (int) Math.max(0, readyAt.getOrDefault(ability.id(), 0L) - level().getGameTime());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AWAKE, true);
        builder.define(MODE, ServantMode.FOLLOW.ordinal());
        builder.define(CASTING, 0);
    }

    // =========================
    // Life
    // =========================

    @Override
    public void tick() {
        // a spirit: it flies through walls (like a vex) and never falls
        noPhysics = true;
        super.tick();
        noPhysics = false;
        setNoGravity(true);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        int casting = entityData.get(CASTING);
        if (level().isClientSide()) {
            boolean lit = awake();
            if (random.nextInt(lit ? 2 : 5) == 0)
                level().addParticle(lit ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMOKE,
                        getRandomX(.4), getY() + random.nextDouble() * .5, getRandomZ(.4), 0, -.02, 0);
            if (casting > 0 && random.nextInt(2) == 0)
                level().addParticle(ParticleTypes.SOUL, getRandomX(.8), getY() + getBbHeight() * .8, getRandomZ(.8), 0, .05, 0);
            return;
        }
        if (casting > 0) entityData.set(CASTING, casting - 1);
        if (level() instanceof ServerLevel sl) think(sl);
    }

    private void think(ServerLevel sl) {
        Player owner = owner();
        if (owner == null || !owner.isAlive() || owner.isSpectator() || owner.level() != level()
                || DeathLantern.state(owner) == DeathLantern.State.NONE) {
            leave();
            return;
        }
        if (!DeathServants.claim(owner, this)) {          // a second one (an old one loaded from disk): only one may serve
            discard();
            return;
        }
        boolean awakeNow = DeathLantern.state(owner) == DeathLantern.State.AWAKE;
        if (tickCount % 20 == 1 && owner instanceof net.minecraft.server.level.ServerPlayer sp)
            flame = DeathLantern.UNIQUENESS.corruption(sp);
        if (awakeNow != awake()) entityData.set(AWAKE, awakeNow);
        if (Math.abs(power() - statsFor) > .02f) applyStats();
        if (tickCount % 20 == 0) sunlit = Spells.inDaylight(sl, blockPosition());
        if (meleeCooldown > 0) meleeCooldown--;
        if (boltCooldown > 0) boltCooldown--;
        if (guardCooldown > 0) guardCooldown--;

        // too far behind: it steps out of the dark beside its owner
        if (distanceToSqr(owner) > BLINK * BLINK) {
            Vec3 at = shoulder(owner);
            teleportTo(at.x, at.y, at.z);
            setDeltaMovement(Vec3.ZERO);
            sl.sendParticles(ParticleTypes.SOUL, at.x, at.y + 1, at.z, 12, .3, .5, .3, .02);
        }
        if (tickCount % 10 == 0) {
            retarget(sl, owner);
            entityData.set(MODE, chooseMode(sl, owner, getTarget()).ordinal());
        }
        LivingEntity target = getTarget();
        switch (mode()) {
            case FOLLOW -> follow(owner);
            case STRIKE -> strike(sl, owner, target);
            case VOLLEY -> volley(sl, owner, target);
            case GUARD -> guard(owner);
        }
        if (tickCount % CAST_CHECK == 0) tryCast(sl, owner, target);
    }

    /** Health and armour follow power(): full while awake, less sealed, more with corruption. */
    private void applyStats() {
        statsFor = power();
        float p = Math.max(.25f, statsFor);
        float ratio = getMaxHealth() > 0 ? getHealth() / getMaxHealth() : 1f;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(MAX_HEALTH * p);
        getAttribute(Attributes.ARMOR).setBaseValue(ARMOR * p);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(MELEE_DAMAGE * p);
        setHealth(Math.max(1f, getMaxHealth() * ratio));
    }

    /** It goes quietly back into the lantern (the owner put it away, left, or changed worlds). No price paid. */
    public void leave() {
        if (leaving) return;
        leaving = true;
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + getBbHeight() / 2, getZ(), 16, .3, getBbHeight() / 3, .3, .03);
            Spells.sound(sl, position(), SoundEvents.SOUL_ESCAPE.value(), .8f, 1.2f);
        }
        DeathServants.release(this);
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel sl && !leaving) {
            leaving = true;
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + getBbHeight() / 2, getZ(), 30, .4, getBbHeight() / 3, .4, .05);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + getBbHeight() / 2, getZ(), 20, .3, getBbHeight() / 3, .3, .02);
            Spells.sound(sl, position(), SoundEvents.SOUL_ESCAPE.value(), 1.2f, .6f);
            DeathServants.fallen(this, owner(), awake());
            discard();
        }
    }

    @Override
    public void checkDespawn() {
        // It comes and goes with the lantern, never despawned the usual way (not even in Peaceful).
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
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        // a spirit does not fall, drown or choke in the walls it passes through
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.FLY_INTO_WALL)) return false;
        Player owner = owner();
        if (owner != null && source.getEntity() instanceof LivingEntity from
                && (from == owner || Spells.isFriend(owner, from))) return false;
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && owner != null && source.getEntity() instanceof LivingEntity from && from != this
                && Spells.isEnemy(owner, from) && getTarget() == null) setTarget(from);
        return hurt;
    }

    // =========================
    // Choosing whom to fight and how
    // =========================

    private boolean fit(Player owner, @Nullable LivingEntity target) {
        return target != null && target != this && target != owner && target.isAlive() && target.level() == level()
                && target.distanceToSqr(owner) < 32 * 32 && Spells.isEnemy(owner, target);
    }

    /** Whoever its owner fights, whoever hurts its owner, else the nearest hostile creature around its owner. */
    private void retarget(ServerLevel sl, Player owner) {
        LivingEntity current = getTarget();
        LivingEntity fought = owner.getLastHurtMob();
        LivingEntity attacker = owner.getLastHurtByMob();
        LivingEntity pick = fit(owner, fought) ? fought : fit(owner, attacker) ? attacker : fit(owner, current) ? current : null;
        if (pick == null)
            pick = sl.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(TARGET_RANGE),
                            m -> m instanceof Enemy && fit(owner, m) && !(m instanceof DeathServant))
                    .stream().min(Comparator.comparingDouble(owner::distanceToSqr)).orElse(null);
        setTarget(pick);
    }

    /** Twice a second: guard if its owner is in danger, else fight in close or from afar, else follow. */
    private ServantMode chooseMode(ServerLevel sl, Player owner, @Nullable LivingEntity target) {
        threat = null;
        List<LivingEntity> near = new ArrayList<>();
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(7),
                m -> m.getTarget() == owner && fit(owner, m))) near.add(mob);
        boolean shots = !Spells.hostileShotsAround(owner, sl, owner.getBoundingBox().getCenter(), 6).isEmpty();
        boolean weak = owner.getHealth() < owner.getMaxHealth() * .5f;
        if (!near.isEmpty() && (weak || near.size() >= 2 || shots)) {
            threat = near.stream().min(Comparator.comparingDouble(owner::distanceToSqr)).orElse(null);
            return ServantMode.GUARD;
        }
        if (shots && owner.getLastHurtByMob() != null && fit(owner, owner.getLastHurtByMob())) {
            threat = owner.getLastHurtByMob();
            return ServantMode.GUARD;
        }
        if (target == null) return ServantMode.FOLLOW;
        double distance = distanceTo(target);
        boolean airborne = !target.onGround() && !target.isInWater() && target.getY() - groundBelow(target) > 3;
        boolean hurt = getHealth() < getMaxHealth() * .35f;
        boolean dangerous = target.getMaxHealth() >= 150;
        if (distance > 10 || airborne || hurt || dangerous && !awake()) return ServantMode.VOLLEY;
        return ServantMode.STRIKE;
    }

    private double groundBelow(LivingEntity entity) {
        int y = entity.getBlockY();
        for (int dy = 0; dy < 8; dy++)
            if (!level().getBlockState(entity.blockPosition().below(dy + 1)).isAir()) return y - dy;
        return y - 8;
    }

    // =========================
    // Flying
    // =========================

    private double flySpeed() {
        return (awake() ? .55 : .42) * (sunlit ? .8 : 1);
    }

    /** Steers toward 'point' (vex-style: it adds speed toward it and brakes as it arrives). */
    private void flyToward(Vec3 point, double speed) {
        Vec3 to = point.subtract(position());
        double length = to.length();
        if (length < .25) {
            setDeltaMovement(getDeltaMovement().scale(.6));
            return;
        }
        Vec3 velocity = getDeltaMovement().add(to.scale(.12 / length * Math.min(speed * 2, length)));
        double max = speed * (length < 3 ? Math.max(.15, length / 3) : 1);
        if (velocity.length() > max) velocity = velocity.normalize().scale(max);
        setDeltaMovement(velocity);
    }

    private void face(Vec3 at) {
        double dx = at.x - getX(), dz = at.z - getZ(), dy = at.y - getEyeY();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
        setXRot(pitch);
    }

    /** Just behind its owner's right shoulder, bobbing a little. */
    private Vec3 shoulder(Player owner) {
        Vec3 right = Spells.rightOf(owner), back = Spells.flatLook(owner).scale(-1);
        return owner.position().add(right.scale(1.3)).add(back.scale(.9)).add(0, .5 + Math.sin(tickCount * .08) * .15, 0);
    }

    private void follow(Player owner) {
        flyToward(shoulder(owner), flySpeed());
        Vec3 look = owner.getEyePosition().add(owner.getViewVector(1f).scale(8));
        face(look);
    }

    private void strike(ServerLevel sl, Player owner, @Nullable LivingEntity target) {
        if (target == null) return;
        Vec3 body = target.getBoundingBox().getCenter();
        Vec3 away = position().subtract(body);
        if (away.lengthSqr() < 1e-4) away = Spells.flatLook(owner).scale(-1);
        flyToward(body.add(away.normalize().scale(1.6)).add(0, -.6, 0), flySpeed() * 1.2);
        face(body);
        if (meleeCooldown <= 0 && Spells.distanceToBody(target, getBoundingBox().getCenter()) <= MELEE_REACH) {
            swingVisual();
            Spells.strike(this, target, MELEE_DAMAGE * strength());
            Vec3 push = target.position().subtract(position()).multiply(1, 0, 1);
            if (push.lengthSqr() > 1e-4) {
                Vec3 shove = push.normalize().scale(.4);
                target.push(shove.x, .15, shove.z);
            }
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, body.x, body.y, body.z, 1, 0, 0, 0, 0);
            sl.sendParticles(ParticleTypes.SOUL, body.x, body.y, body.z, 6, .3, .3, .3, .02);
            Spells.sound(sl, position(), SoundEvents.PLAYER_ATTACK_SWEEP, .9f, .6f);
            meleeCooldown = awake() ? MELEE_COOLDOWN : Math.round(MELEE_COOLDOWN * SEALED_COOLDOWN);
        }
    }

    private void volley(ServerLevel sl, Player owner, @Nullable LivingEntity target) {
        if (target == null) return;
        Vec3 feet = target.position();
        Vec3 away = position().subtract(feet).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-4) away = owner.position().subtract(feet).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-4) away = new Vec3(1, 0, 0);
        Vec3 spot = feet.add(away.normalize().scale(9)).add(0, 4, 0);
        if (spot.distanceToSqr(owner.position()) > LEASH * LEASH) spot = shoulder(owner).add(0, 1.5, 0);
        flyToward(spot, flySpeed());
        Vec3 body = target.getBoundingBox().getCenter();
        face(body);
        if (boltCooldown <= 0 && distanceToSqr(target) < BOLT_RANGE * BOLT_RANGE && hasLineOfSight(target)) {
            soulBolt(sl, owner, target);
            boltCooldown = awake() ? BOLT_COOLDOWN : Math.round(BOLT_COOLDOWN * SEALED_COOLDOWN);
        }
    }

    /** A bolt of soul fire from its outstretched hand: it strikes the first enemy on the line and withers it. */
    public void soulBolt(ServerLevel sl, Player owner, LivingEntity target) {
        swingVisual();
        Vec3 from = getEyePosition().add(getViewVector(1f).scale(.6));
        Vec3 to = target.getBoundingBox().getCenter();
        Vec3 step = to.subtract(from);
        double length = step.length();
        if (length < 1e-3) return;
        Vec3 unit = step.scale(1 / length);
        for (double d = 0; d < length; d += .5)
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, from.x + unit.x * d, from.y + unit.y * d, from.z + unit.z * d, 1, .02, .02, .02, 0);
        LivingEntity hit = Spells.firstEnemyOnLine(owner, sl, from, to.add(unit.scale(.5)), .3);
        if (hit == null || hit == this) hit = target;
        Spells.strike(this, hit, BOLT_DAMAGE * strength());
        if (awake()) hit.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0), this);
        Vec3 at = hit.getBoundingBox().getCenter();
        sl.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 6, .3, .3, .3, .03);
        Spells.sound(sl, from, SoundEvents.SOUL_ESCAPE.value(), 1f, 1.6f);
        Spells.sound(sl, at, SoundEvents.WITHER_AMBIENT, .3f, 1.8f);
    }

    private void guard(Player owner) {
        LivingEntity from = threat;
        Vec3 chest = owner.position().add(0, owner.getBbHeight() * .45, 0);
        Vec3 dir = from == null ? Spells.flatLook(owner) : from.position().subtract(owner.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1e-4) dir = Spells.flatLook(owner);
        flyToward(chest.add(dir.normalize().scale(1.4)).add(0, -.4, 0), flySpeed() * 1.4);
        face(from == null ? chest.add(dir.scale(5)) : from.getBoundingBox().getCenter());
        if (from != null && meleeCooldown <= 0 && Spells.distanceToBody(from, getBoundingBox().getCenter()) <= MELEE_REACH) {
            swingVisual();
            Spells.strike(this, from, MELEE_DAMAGE * strength() * .75f);
            meleeCooldown = awake() ? MELEE_COOLDOWN : Math.round(MELEE_COOLDOWN * SEALED_COOLDOWN);
        }
    }

    /**
     * Its owner is about to be hit (DeathServants, LivingAttackEvent): it may throw itself in front and take the blow
     * instead, for a share of the damage. Always while guarding; otherwise now and then (more often awake). Returns
     * true when it took the blow (the owner's hit is cancelled).
     */
    boolean intercept(ServerLevel sl, Player owner, DamageSource source, float amount) {
        if (guardCooldown > 0 || !isAlive() || leaving || distanceToSqr(owner) > 10 * 10) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Entity from = source.getEntity(), direct = source.getDirectEntity();
        if (from == null || from == this || from == owner) return false;
        if (from instanceof LivingEntity living && !Spells.isEnemy(owner, living)) return false;
        float chance = mode() == ServantMode.GUARD ? 1f : awake() ? .35f : .15f;
        if (random.nextFloat() >= chance) return false;
        Vec3 source3 = (direct != null ? direct : from).position();
        Vec3 dir = source3.subtract(owner.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 1e-4) dir = Spells.flatLook(owner);
        Vec3 spot = owner.position().add(dir.normalize().scale(1.2)).add(0, .3, 0);
        teleportTo(spot.x, spot.y, spot.z);
        setDeltaMovement(Vec3.ZERO);
        face(source3);
        if (direct instanceof Projectile shot) shot.discard();
        guardCooldown = awake() ? GUARD_COOLDOWN : Math.round(GUARD_COOLDOWN * 2f);
        swingVisual();
        Vec3 at = getBoundingBox().getCenter();
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 14, .4, .5, .4, .03);
        sl.sendParticles(ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, 8, .3, .4, .3, .1);
        Spells.sound(sl, at, SoundEvents.SOUL_ESCAPE.value(), 1f, .8f);
        Spells.sound(sl, at, SoundEvents.WITHER_AMBIENT, .25f, 1.6f);
        invulnerableTime = 0;
        hurtServer(sl, source, amount * (awake() ? GUARD_SHARE : SEALED_GUARD_SHARE));
        if (from instanceof LivingEntity living && isAlive() && getTarget() == null) setTarget(living);
        return true;
    }

    // =========================
    // Abilities
    // =========================

    private boolean suits(ServantAbility.Role role, Player owner, @Nullable LivingEntity target) {
        double distance = target == null ? Double.MAX_VALUE : distanceTo(target);
        return switch (role) {
            case MELEE -> target != null && distance <= 5;
            case RANGED -> target != null && distance >= 3 && distance <= 32;
            case CONTROL -> target != null && distance <= 24;
            case GUARD -> mode() == ServantMode.GUARD || owner.hurtTime > 0;
            case SUPPORT -> owner.getHealth() < owner.getMaxHealth() * .6f || getHealth() < getMaxHealth() * .5f;
            case ULTIMATE -> target != null && distance <= 32;
        };
    }

    private double weight(ServantAbility ability, Player owner) {
        double w = switch (ability.role()) {
            case GUARD -> mode() == ServantMode.GUARD ? 5 : 2;
            case SUPPORT -> owner.getHealth() < owner.getMaxHealth() * .35f ? 6 : 3;
            case ULTIMATE -> 1;
            default -> 3;
        };
        int sequence = ability.sequence();
        if (sequence >= 0) w += (9 - sequence) * (awake() ? .25 : .05);   // awake, it reaches for its deeper powers
        return w;
    }

    /**
     * Every CAST_CHECK ticks it may cast one ability. First its owner's favourites (ServantFavourites: it listens
     * only some of the time), else one picked at random among the ready ones that fit, weighted by role.
     */
    private void tryCast(ServerLevel sl, Player owner, @Nullable LivingEntity target) {
        long now = level().getGameTime();
        if (now < nextCastAt) return;
        java.util.Set<String> favourites = owner instanceof net.minecraft.server.level.ServerPlayer sp
                ? ServantFavourites.of(sp) : java.util.Set.of();
        List<ServantAbility> ready = new ArrayList<>(), favouritesReady = new ArrayList<>();
        for (ServantAbility ability : ServantAbilities.all()) {
            if (ability.requiresAwake() && !awake()) continue;
            if (readyAt.getOrDefault(ability.id(), 0L) > now) continue;
            boolean favourite = favourites.contains(ability.id());
            boolean suits = suits(ability.role(), owner, target);
            if (!suits && !favourite) continue;
            try {
                if (ability.canUse(this, owner, target)) {
                    if (suits) ready.add(ability);
                    if (favourite) favouritesReady.add(ability);
                }
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("Death servant ability {} failed in canUse", ability.id(), e);
                readyAt.put(ability.id(), now + 200);
            }
        }
        ServantAbility favourite = ServantFavourites.pick(random, awake(), corruption(), favouritesReady);
        if (favourite != null) {
            cast(sl, owner, target, favourite, now);
            return;
        }
        if (ready.isEmpty()) return;
        double total = 0;
        for (ServantAbility ability : ready) total += weight(ability, owner);
        double roll = random.nextDouble() * total;
        ServantAbility pick = ready.getLast();
        for (ServantAbility ability : ready) {
            roll -= weight(ability, owner);
            if (roll <= 0) {
                pick = ability;
                break;
            }
        }
        cast(sl, owner, target, pick, now);
    }

    /** Casts one ability now (also used by tests): pays its price, sets its cooldown. False when the price can't be paid. */
    public boolean cast(ServerLevel sl, Player owner, @Nullable LivingEntity target, ServantAbility ability, long now) {
        if (ability.role() == ServantAbility.Role.ULTIMATE && !owner.isCreative()) {
            // the deepest powers are paid in its owner's life
            if (!Spells.payBloodFraction(owner, ULTIMATE_LIFE, 6f)) {
                readyAt.put(ability.id(), now + 100);
                return false;
            }
            owner.causeFoodExhaustion(ULTIMATE_HUNGER);
        } else if (!owner.isCreative()) owner.causeFoodExhaustion(CAST_HUNGER);
        castVisual(20);
        swingVisual();
        try {
            ability.use(this, owner, target);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Death servant ability {} failed", ability.id(), e);
        }
        long cooldown = Math.max(20, Math.round(ability.cooldownTicks() * ABILITY_COOLDOWN * haste()));
        readyAt.put(ability.id(), now + (awake() ? cooldown : Math.round(cooldown * SEALED_COOLDOWN)));
        nextCastAt = now + Math.max(2, Math.round(CAST_GAP * haste() * (awake() ? 1f : SEALED_CAST_GAP)));
        return true;
    }

    // =========================
    // Sounds and saving
    // =========================

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.SOUL_ESCAPE.value();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return .5f + random.nextFloat() * .1f;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("ServantOwner", ownerId == null ? "" : ownerId.toString());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        try {
            String id = in.getStringOr("ServantOwner", "");
            ownerId = id.isEmpty() ? null : UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            ownerId = null;
        }
    }
}
