package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.DirectedCaster;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * How the other bodies of a Second Law Beyonder are made and how they fight (which there are, and when they end: SecondLawBodies).
 * One is a servant of its owner (status/Marionette: it fights whom they fight and follows them otherwise), wears their face
 * (combat/Likeness) and is a Second Law Beyonder of their Sequence, so all this Pathway's casts for a LivingEntity work for it.
 * What it infects falls ill with its owner's Strain, and what it casts costs its owner nothing: it is paced instead.
 */
final class SecondLawAvatars {

    /** An Avatar casts at what it fights within this far, and rests at least this long after any cast (ticks). */
    static final double CAST_RANGE = 24;
    static final int CAST_PAUSE = 60, CAST_PAUSE_MORE = 60;
    /** It gives blood for a cast only above this share of its health. */
    private static final float BLOOD_ABOVE = 0.5f;
    /** An Outbreak is worth it from this many cases, a Patient Zero on something with this much health. */
    private static final int RIPE_CASES = 2;
    private static final float WORTH_ZERO = 60;
    /** How long the Decline of an Avatar lasts, and only while no other body of theirs has one open (ticks). */
    static final int DECLINE_TICKS = 200;
    private static final double WALK_SPEED = 0.35;
    /** Out of a fight a full Avatar mends 1 health this often (ticks). */
    private static final int MENDS_EVERY = 80;
    /** Longer than any game: these do not run out by themselves. */
    private static final int FOREVER = 1_000_000_000;

    /** One thing an Avatar can do by itself. 'rest': how long before this same Avatar does it again (ticks). */
    private record Move(String name, int sequence, int weight, int rest, When when, Cast cast) {}

    @FunctionalInterface interface When { boolean ok(Body body, LivingEntity target, ServerLevel sl); }
    @FunctionalInterface interface Cast { boolean cast(Body body, LivingEntity target, ServerLevel sl); }

    /**
     * What it uses by itself, from keys 1, 4 and 6. To add one, add a line: name, the Sequence it needs, how likely it is, its rest,
     * when it makes sense, the cast (true when it went off). It already faces its target. Never the Left Hand, never Ragnarok.
     */
    private static final List<Move> MOVES = List.of(
            new Move("spit", 9, 4, 60, (body, target, sl) -> body.distanceTo(target) <= SecondLawPatient.SPIT_RANGE,
                    (body, target, sl) -> SecondLawPatient.spitAt(body, sl)),
            new Move("taint", 9, 2, 300, (body, target, sl) -> body.distanceTo(target) <= 6 && SecondLawPatient.coatedHits(body) == 0,
                    (body, target, sl) -> { SecondLawPatient.coat(body, sl); return true; }),
            new Move("open_an_ulcer", 9, 3, 240, (body, target, sl) -> body.getHealth() > body.getMaxHealth() * BLOOD_ABOVE
                    && body.distanceTo(target) <= SecondLawPatient.ULCER_RADIUS + SecondLawPatient.wider(body)
                    && sparesAll(body, sl, SecondLawPatient.ULCER_RADIUS + SecondLawPatient.wider(body)),
                    (body, target, sl) -> SecondLawPatient.burst(body, sl)),
            new Move("release", 6, 3, 400, (body, target, sl) -> Cases.of(target, SecondLawBodies.mindOf(body)) == null, SecondLawAvatars::release),
            new Move("outbreak", 6, 3, 600, SecondLawAvatars::isRipe, (body, target, sl) -> SecondLawDisease.breakOut(body, sl) > 0),
            new Move("patient_zero", 6, 1, 2400, (body, target, sl) -> target.getMaxHealth() >= WORTH_ZERO
                    && Cases.all(SecondLawBodies.mindOf(body)).stream().noneMatch(Case::isPatientZero),
                    (body, target, sl) -> SecondLawDisease.makeZero(body, target, sl)),
            new Move("sure_hit", 4, 3, 300, (body, target, sl) -> true,
                    (body, target, sl) -> { SecondLawDoom.sureHit(body, target, sl); return true; }),
            new Move("certain_death", 4, 1, 1200, (body, target, sl) -> true,
                    (body, target, sl) -> { SecondLawDoom.certainDeath(body, sl, body.getLookAngle()); return true; }),
            new Move("decline", 4, 1, 1200, (body, target, sl) -> !SecondLawBodies.anyDeclines(body),
                    (body, target, sl) -> SecondLawDecline.open(body, sl, DECLINE_TICKS)),
            new Move("withering_palm", 3, 2, 400, (body, target, sl) -> body.distanceTo(target) <= 5 && !SecondLawDoom.isPalmOut(body),
                    (body, target, sl) -> { SecondLawDoom.holdPalm(body, sl); return true; }),
            new Move("grave_dirt", 3, 3, 300, (body, target, sl) -> SecondLawDoom.hasGround(body, sl),
                    (body, target, sl) -> { SecondLawDoom.graveDirt(body, sl, body.getLookAngle()); return true; }));

    private SecondLawAvatars() {}

    /** By itself it never makes animals, villagers and the like ill, unless its owner's Strain spares nobody. */
    private static boolean sparesAll(Body body, ServerLevel sl, double radius) {
        LivingEntity mind = SecondLawBodies.mindOf(body);
        if (!Strain.of(mind).sparesHarmless) return true;
        return Spells.livingAround(body, sl, body.position(), radius).stream()
                .noneMatch(one -> Likeness.bodyOf(one) == null && !Spells.isFriend(mind, one) && Cases.isHarmless(one, mind));
    }

    /** A breath round its target, as small as the first one its owner learned. The harmless are left alone. */
    private static boolean release(Body body, LivingEntity target, ServerLevel sl) {
        SecondLawFxHigher.release(sl, body, target.position(), SecondLawDisease.RELEASE_RADIUS);
        Cases.infect(target, body, true);
        Cases.infectAround(body, sl, target.position(), SecondLawDisease.RELEASE_RADIUS, false);
        return true;
    }

    /** Enough cases near that nobody has noticed yet, and its owner has not told them to sleep. */
    private static boolean isRipe(Body body, LivingEntity target, ServerLevel sl) {
        var near = Cases.near(SecondLawBodies.mindOf(body), sl, body.position(), SecondLawDisease.OUTBREAK_REACH);
        return near.stream().noneMatch(Case::isAsleep) && near.stream().filter(c -> c.stage() == Case.Stage.INCUBATION).count() >= RIPE_CASES;
    }

    // =========================
    // Making one
    // =========================

    /** A body of theirs, standing here with this much health. Null if it could not stand here. */
    static @Nullable Body stand(ServerPlayer owner, ServerLevel sl, Vec3 feet, float health, boolean full) {
        Body body = new Body(sl, owner.getUUID(), full);
        body.snapTo(feet.x, feet.y, feet.z, owner.getYRot(), 0);
        body.setYHeadRot(owner.getYRot());
        body.setCustomName(owner.getName());                                    // before make: it keeps this name
        if (!sl.addFreshEntity(body)) return null;
        BeyonderMobs.make(body, SecondLaw.PATHWAY, SecondLaw.sequenceOf(owner));
        if (!Marionette.summon(body, owner, FOREVER)) {
            body.discard();
            return null;
        }
        set(body, Attributes.MAX_HEALTH, health);
        set(body, Attributes.ATTACK_DAMAGE, owner.getAttributeValue(Attributes.ATTACK_DAMAGE));
        set(body, Attributes.ARMOR, owner.getAttributeValue(Attributes.ARMOR));
        set(body, Attributes.ARMOR_TOUGHNESS, owner.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        set(body, Attributes.MOVEMENT_SPEED, WALK_SPEED);
        body.setHealth(body.getMaxHealth());
        body.setSilent(true);
        body.setInvisible(true);
        if (Likeness.wear(body, owner) == null) {
            body.discard();
            return null;
        }
        return body;
    }

    /** Exactly this, whatever its kind and its Sequence would have made of it. */
    private static void set(LivingEntity body, Holder<Attribute> what, double value) {
        AttributeInstance instance = body.getAttribute(what);
        if (instance == null) return;
        instance.removeModifiers();
        instance.setBaseValue(value);
    }

    // =========================
    // One of them
    // =========================

    /** The body everyone sees as its owner. A DirectedCaster: the common brain of Beyonder mobs leaves its casting alone. */
    static final class Body extends PathfinderMob implements NeutralMob, DirectedCaster {
        final UUID owner;
        /** An Avatar of Sequence 4, not the copy of Sequence 5. */
        final boolean full;
        private int pause = CAST_PAUSE;
        private final long[] ready = new long[MOVES.size()];
        private boolean ended;

        Body(ServerLevel sl, UUID owner, boolean full) {
            super(EntityTypes.PIGLIN_BRUTE, sl);                                // as big as a person, alive, and never seen
            this.owner = owner;
            this.full = full;
            xpReward = 0;
        }

        /** Whose body it is, while they are in the game. */
        @Nullable ServerPlayer mind() {
            var server = ServerLifecycleHooks.getCurrentServer();
            return server == null ? null : server.getPlayerList().getPlayer(owner);
        }

        @Override protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
            goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
            goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        }

        @Override protected void customServerAiStep(ServerLevel sl) {
            super.customServerAiStep(sl);
            if (!full) return;
            if (pause > 0) pause--;
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive()) {
                if (tickCount % MENDS_EVERY == 0) heal(1);
            } else if (pause == 0 && tickCount % 10 == 0) think(target, sl);
        }

        /** One cast it can make at its target now, picked by weight. True if it went off. */
        boolean think(LivingEntity target, ServerLevel sl) {
            if (distanceTo(target) > CAST_RANGE || !hasLineOfSight(target) || Root.has(this, RootRestriction.ABILITIES) || AbilityLock.isLocked(this)) return false;
            long now = sl.getGameTime();
            List<Move> open = MOVES.stream().filter(move -> SecondLaw.sequenceOf(this) <= move.sequence
                    && ready[MOVES.indexOf(move)] <= now && move.when.ok(this, target, sl)).toList();
            int pick = Weighted.index(open, Move::weight, getRandom()::nextInt);
            if (pick < 0) return false;
            Move move = open.get(pick);
            Spells.faceNow(this, target.getBoundingBox().getCenter());
            if (!move.cast.cast(this, target, sl)) return false;
            ready[MOVES.indexOf(move)] = now + move.rest;
            pause = CAST_PAUSE + getRandom().nextInt(CAST_PAUSE_MORE);
            return true;
        }

        /** Killed: it falls apart. It was only a part of someone: no drops, and no death to anyone who counts them. */
        @Override public void die(DamageSource source) {
            if (ended) return;
            ended = true;
            SecondLawBodies.fell(this);
        }

        @Override public boolean shouldBeSaved() { return false; }
        @Override public void onAbilityCast(MobAbility ability) {}

        // it holds no grudges: whom it fights is its owner's business (Marionette)
        @Override public long getPersistentAngerEndTime() { return NO_ANGER_END_TIME; }
        @Override public void setPersistentAngerEndTime(long time) {}
        @Override public @Nullable EntityReference<LivingEntity> getPersistentAngerTarget() { return null; }
        @Override public void setPersistentAngerTarget(@Nullable EntityReference<LivingEntity> target) {}
        @Override public void startPersistentAngerTimer() {}
    }
}
