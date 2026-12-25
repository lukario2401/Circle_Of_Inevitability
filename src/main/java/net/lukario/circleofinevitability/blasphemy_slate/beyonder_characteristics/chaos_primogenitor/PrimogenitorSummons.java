package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Hatchery;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Evil Summoning (key 5, Sequence 5): something that should have stayed where it was comes for 45 seconds. A menu asks which.
 * Rules and numbers: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 *
 * A sixth kind is one entry in KINDS (its picture: textures/gui/chaos_primogenitor/summon_ID.png, its looks: PrimogenitorFxHigher). For
 * mobs: call(caster, kind, target, sl).
 */
final class PrimogenitorSummons implements PrimogenitorPart {

    static final int SUMMON_TICKS = 900;
    /** How many at once: from Sequence 5, 4 and 2. A pair is one. */
    static final int ONE = 1, TWO = 2, THREE = 3;
    static final double AIM = 32;
    private static final double AWAY = 3;

    // the devil and the demons
    static final float DEVIL = 10, DEMON = 14;
    static final int DEVIL_BURNS = 4;
    // the wraith: half of what it takes heals its master
    static final float WRAITH = 7, WRAITH_HEALS = 0.5f;
    // the evil spirit
    static final int POSSESSES = 160, ASIDE = 3;
    private static final double SEEKS = 16;
    static final String POSSESSED = "chaos_primogenitor_possessed";
    // the star spawn
    static final int LIFTS_EVERY = 60, LIFTED = 24, FALLS_WITHIN = 40;
    static final double LIFTS_REACH = 12;
    static final float FALLS = 10;
    private static final double UP = 0.42, DOWN = -1.4;

    private static final int STRIKES_EVERY = 20, SHOWN_EVERY = 40, SHOWN = 50;
    private static final double GLIDE = 0.45, ARM = 2, STRAYS = 40;
    private static final int MENU_RADIUS = 66;

    // =========================
    // The kinds
    // =========================

    @FunctionalInterface interface Does { void on(Evil one, LivingEntity target, LivingEntity lord, ServerLevel sl); }
    @FunctionalInterface interface Beats { void on(Evil one, LivingEntity lord, ServerLevel sl); }

    /** How it gets about: on its feet, through walls after whom it fights, or as its beats say. */
    enum Gait { WALKS, DRIFTS, OWN }

    /** strikes: what a blow of it does (once a second). beats: every tick, whatever else it does (null: nothing). */
    record Kind(String id, String name, int from, int count, float health, Gait gait, Does strikes, @Nullable Beats beats, String text) {}

    /** To add one: one entry here. */
    static final List<Kind> KINDS = List.of(
            new Kind("devil", "Devil", ChaosPrimogenitor.BANSHEE, 1, 80, Gait.WALKS, (one, target, lord, sl) -> {
                if (one.blow(target, lord, sl, DEVIL)) target.igniteForSeconds(DEVIL_BURNS);
            }, null, "80 health. It strikes for 10 and what it strikes burns. Fire heals it."),
            new Kind("evil_spirit", "Evil Spirit", ChaosPrimogenitor.BANSHEE, 1, 20, Gait.OWN, (one, target, lord, sl) -> {}, PrimogenitorSummons::haunt,
                    "It has no body. It slips into the enemy you look at, which fights for you for 8 seconds, and then into the next. In a player or something great it only turns every third blow aside."),
            new Kind("wraith", "Wraith", ChaosPrimogenitor.BANSHEE, 1, 40, Gait.DRIFTS, PrimogenitorSummons::drain, null,
                    "40 health. It goes through walls and takes 7 that no armour stops. Half of it heals you."),
            new Kind("star_spawn", "Star Spawn", ChaosPrimogenitor.BANSHEE, 1, 60, Gait.WALKS, (one, target, lord, sl) -> {}, PrimogenitorSummons::liftSomebody,
                    "60 health, from the cosmos. Every 3 seconds it lifts an enemy up and lets it fall."),
            new Kind("demons", "Pair of Demons", ChaosPrimogenitor.MADAME, 2, 100, Gait.WALKS, (one, target, lord, sl) -> one.blow(target, lord, sl, DEMON), null,
                    "Two of them, 100 health each. They strike for 14."));

    static @Nullable Kind kind(String id) {
        for (Kind kind : KINDS) if (kind.id.equals(id)) return kind;
        return null;
    }

    @Override public void setUp() {
        Marionette.noStrings(POSSESSED);
        BodyKind.addRule(one -> one instanceof Evil evil && evil.kind.gait != Gait.WALKS ? BodyKind.SPIRIT : null);
        Spells.addEvilCheck(one -> one instanceof Evil);
    }

    // =========================
    // Calling one
    // =========================

    /** Asks which. It is paid when one is chosen. */
    static AbilityWheel.Result evilSummoning(ServerPlayer player, ServerLevel sl) {
        if (Beyonder.isCastingUnbound(player)) {
            List<Kind> can = KINDS.stream().filter(kind -> Beyonder.hasSequence(player, kind.from)).toList();
            call(player, can.get(player.getRandom().nextInt(can.size())), Spells.aimEnemy(player, sl, AIM), sl);
            return AbilityWheel.Result.DONE;
        }
        AbilityMenu menu = AbilityMenu.create("chaos_primogenitor_summoning").title("What do you call?").ring(MENU_RADIUS);
        for (Kind kind : KINDS)
            menu.option(PrimogenitorFx.SMALL + "summon_" + kind.id, kind.name, 0, 0, (who, level) -> {
                if (who.isAlive() && isPaid(who)) call(who, kind, Spells.aimEnemy(who, level, AIM), level);
            }).lockedWhen(who -> !Beyonder.hasSequence(who, kind.from))
                    .details(who -> Beyonder.hasSequence(who, kind.from) ? "" : "Sequence " + kind.from).description(who -> kind.text);
        menu.open(player);
        return AbilityWheel.Result.FREE;
    }

    /** Takes what this entry of the wheel costs, in spirituality and in Life, or says what is missing. */
    private static boolean isPaid(ServerPlayer player) {
        int life = PrimogenitorLife.price(player, "evil_summoning");
        String why = PrimogenitorLife.lacks(player, life);
        if (!why.isEmpty()) {
            ChaosPrimogenitor.refuse(player, why);
            return false;
        }
        if (!Spells.paySpirituality(player, ChaosPrimogenitor.BANSHEE_KEY.entry("evil_summoning").cost())) return false;
        PrimogenitorLife.pay(player, life);
        return true;
    }

    /** How many calls can be answered at once. */
    static int room(LivingEntity caster) {
        int sequence = ChaosPrimogenitor.sequenceOf(caster);
        return sequence <= ChaosPrimogenitor.SUPREME ? THREE : sequence <= ChaosPrimogenitor.MADAME ? TWO : ONE;
    }

    /** It comes, for anyone, and goes for 'target' first (null: whom its master fights). With one too many the first one goes back. What came. */
    static List<Mob> call(LivingEntity caster, Kind kind, @Nullable LivingEntity target, ServerLevel sl) {
        Set<UUID> calls = new LinkedHashSet<>();
        for (Mob one : of(caster)) if (one instanceof Evil evil && !evil.isTwin) calls.add(evil.call);
        int over = calls.size() - room(caster) + 1;
        for (UUID call : calls) if (over-- > 0) for (Mob one : of(caster)) if (one instanceof Evil evil && evil.call.equals(call)) evil.discard();
        UUID call = UUID.randomUUID();
        List<Mob> came = new ArrayList<>();
        for (int i = 0; i < kind.count; i++) {
            Vec3 side = Spells.rightOf(caster).scale((i - (kind.count - 1) / 2.0) * 2);
            Vec3 at = Spells.freeSpotNear(caster, sl, caster.position().add(side), Spells.flatLook(caster), AWAY);
            Evil one = stand(kind, caster, call, false, at == null ? caster.position() : Spells.groundAt(caster, sl, at), SUMMON_TICKS, sl);
            if (one == null) continue;
            one.prey = target;
            came.add(one);
        }
        if (target != null) caster.setLastHurtMob(target);                              // it fights what its master fights
        return came;
    }

    /** The same once more, beside it, for so long: not one of those that are counted (Proliferate). Null: it is none of these, or it could not stand. */
    static @Nullable Mob twin(Mob summon, LivingEntity caster, int ticks, ServerLevel sl) {
        if (!(summon instanceof Evil evil)) return null;
        Vec3 at = Spells.freeSpotNear(summon, sl, summon.position(), Spells.rightOf(summon), 1.5);
        return stand(evil.kind, caster, evil.call, true, at == null ? summon.position() : at, ticks, sl);
    }

    private static @Nullable Evil stand(Kind kind, LivingEntity caster, UUID call, boolean isTwin, Vec3 at, int ticks, ServerLevel sl) {
        Evil one = new Evil(sl, kind, caster, call, isTwin);
        one.snapTo(at.x, at.y, at.z, caster.getYRot(), 0);
        one.setYHeadRot(caster.getYRot());
        if (!sl.addFreshEntity(one)) return null;
        if (!Marionette.summon(one, caster, ticks)) {
            one.discard();
            return null;
        }
        BeyonderMobs.clear(one);
        PrimogenitorFxHigher.summoned(caster, sl, at, kind.id);
        one.show(sl);
        return one;
    }

    /** Every summoned evil that serves them now, the first one first. */
    static List<Mob> of(LivingEntity caster) {
        return Marionette.of(caster).stream().filter(one -> one instanceof Evil).toList();
    }

    /** Which kind it is ("devil"...), or "" when it is none of them. */
    static String kindOf(Entity one) { return one instanceof Evil evil ? evil.kind.id : ""; }

    // =========================
    // One of them
    // =========================

    /** Its body is never seen, only the look over it. It fights as a summon does (status/Marionette chooses whom). */
    static final class Evil extends PathfinderMob implements NeutralMob {
        final Kind kind;
        final UUID call;
        final boolean isTwin;
        private final LivingEntity master;
        private int nextStrike = STRIKES_EVERY / 2;

        // the evil spirit
        private @Nullable LivingEntity prey, host, last;
        private int hostLeft, blows;

        Evil(ServerLevel sl, Kind kind, LivingEntity master, UUID call, boolean isTwin) {
            super(EntityTypes.PIGLIN_BRUTE, sl);                                        // as big as a person, and never seen
            this.kind = kind;
            this.master = master;
            this.call = call;
            this.isTwin = isTwin;
            xpReward = 0;
            set(Attributes.MAX_HEALTH, kind.health * ChaosPrimogenitor.growth(master, kind.from));
            set(Attributes.ARMOR, 0);
            set(Attributes.FOLLOW_RANGE, 32);
            setHealth(getMaxHealth());
            setSilent(true);
            setInvisible(true);
            if (kind.gait == Gait.WALKS) return;
            setNoAi(true);
            setNoGravity(true);
            noPhysics = true;
        }

        private void set(net.minecraft.core.Holder<Attribute> what, double value) {
            AttributeInstance instance = getAttribute(what);
            if (instance != null) instance.setBaseValue(value);
        }

        @Override protected void registerGoals() {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
            goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        }

        @Override public void tick() {
            super.tick();
            if (!(level() instanceof ServerLevel sl) || !isAlive() || isRemoved()) return;
            LivingEntity lord = lord(sl);
            if (lord == null) return;                                                   // Marionette lets go of it
            if (tickCount % SHOWN_EVERY == 0) show(sl);
            if (kind.beats != null) kind.beats.on(this, lord, sl);
            if (kind.gait == Gait.DRIFTS && !isRemoved()) drift(lord, sl);
        }

        private void show(ServerLevel sl) {
            HiddenBody.hide(this, SHOWN + 10);
            if (host == null) PrimogenitorFxHigher.summonBody(this, sl, kind.id, SHOWN);
        }

        /** Its master as they are now. */
        private @Nullable LivingEntity lord(ServerLevel sl) {
            if (master.isAlive() && !master.isRemoved()) return master.level() == sl ? master : null;
            return sl.getEntity(master.getUUID()) instanceof LivingEntity again && again.isAlive() ? again : null;
        }

        /** Through walls to whom it fights, and a blow once a second. */
        private void drift(LivingEntity lord, ServerLevel sl) {
            LivingEntity foe = getTarget();
            boolean fights = foe != null && foe.isAlive() && foe.level() == sl && foe.distanceToSqr(lord) <= STRAYS * STRAYS && Spells.isEnemy(lord, foe);
            glide(fights ? beside(foe) : lord.position().subtract(Spells.flatLook(lord).scale(1.6)).add(Spells.rightOf(lord).scale(1.4)));
            Spells.faceNow(this, (fights ? foe : lord).getEyePosition());
            if (!fights || tickCount < nextStrike || Spells.distanceToBody(foe, position().add(0, 1, 0)) > ARM) return;
            nextStrike = tickCount + STRIKES_EVERY;
            kind.strikes.on(this, foe, lord, sl);
        }

        private Vec3 beside(LivingEntity one) {
            Vec3 way = position().subtract(one.position()).multiply(1, 0, 1);
            if (way.lengthSqr() < 0.01) way = Spells.rightOf(one);
            return one.position().add(way.normalize().scale(one.getBbWidth() / 2 + 0.9));
        }

        private void glide(Vec3 to) {
            Vec3 way = to.subtract(position());
            double far = way.length();
            setPos(far <= GLIDE || far > STRAYS * 1.5 ? to : position().add(way.scale(GLIDE / far)));
            setDeltaMovement(Vec3.ZERO);
            fallDistance = 0;
        }

        /** One that walks strikes here (MeleeAttackGoal, once a second). */
        @Override public boolean doHurtTarget(ServerLevel sl, Entity target) {
            LivingEntity lord = lord(sl);
            if (lord == null || !(target instanceof LivingEntity one) || !Spells.isEnemy(lord, one)) return false;
            kind.strikes.on(this, one, lord, sl);
            return true;
        }

        /** A blow of its own, which armour stops as any other. What it takes from the living is Life for its master. True: it landed. */
        private boolean blow(LivingEntity target, LivingEntity lord, ServerLevel sl, float damage) {
            float before = target.getHealth(), share = !(lord instanceof Player) && target instanceof Player ? BeyonderMobRules.DAMAGE_TO_PLAYERS : 1;
            PrimogenitorFxHigher.summonStrikes(this, target, sl, kind.id);
            target.invulnerableTime = 0;
            boolean landed = target.hurtServer(sl, sl.damageSources().mobAttack(this), damage * ChaosPrimogenitor.might(lord, kind.from) * share);
            PrimogenitorLife.taken(lord, target, before - target.getHealth());
            return landed;
        }

        /** Fire is food for a devil. What has no body feels no weapon, only magic and abilities, and nothing at all while it sits in somebody. */
        @Override public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(sl, source, amount);
            if (kind.id.equals("devil") && source.is(DamageTypeTags.IS_FIRE)) {
                heal(amount);
                return false;
            }
            if (kind.gait == Gait.OWN && (host != null || source.isDirect() && !Spells.isSpellHit(this))) return false;
            return super.hurtServer(sl, source, amount);
        }

        /** Killed: it goes back, and leaves nothing. */
        @Override public void die(DamageSource source) {
            Marionette.forget(this);
            discard();
        }

        @Override public void remove(RemovalReason reason) {
            if (!isRemoved() && level() instanceof ServerLevel sl) {
                leaveHost();
                if (reason.shouldDestroy()) PrimogenitorFxHigher.summonLeaves(sl, position(), kind.id);
            }
            super.remove(reason);
        }

        /** It is out of whom it sat in, who is its own master again. */
        private void leaveHost() {
            LivingEntity one = host;
            if (one == null) return;
            host = null;
            last = one;
            HAUNTED.remove(one.getUUID(), this);
            if (one instanceof Mob mob && mob.isAlive() && !mob.isRemoved() && POSSESSED.equals(Marionette.groupOf(mob)) && Marionette.isMarionetteOf(mob, master)) Marionette.release(mob);
        }

        @Override public boolean isPushable() { return kind.gait == Gait.WALKS && super.isPushable(); }
        @Override protected void pushEntities() { if (kind.gait == Gait.WALKS) super.pushEntities(); }
        @Override public boolean isPickable() { return host == null && super.isPickable(); }
        @Override public boolean canBeLeashed() { return false; }
        @Override public void checkDespawn() {}
        @Override public boolean shouldBeSaved() { return false; }

        // whom it fights is its master's business
        @Override public long getPersistentAngerEndTime() { return NO_ANGER_END_TIME; }
        @Override public void setPersistentAngerEndTime(long time) {}
        @Override public @Nullable EntityReference<LivingEntity> getPersistentAngerTarget() { return null; }
        @Override public void setPersistentAngerTarget(@Nullable EntityReference<LivingEntity> target) {}
        @Override public void startPersistentAngerTimer() {}
    }

    // =========================
    // Wraith
    // =========================

    private static void drain(Evil one, LivingEntity target, LivingEntity lord, ServerLevel sl) {
        PrimogenitorFxHigher.summonStrikes(one, target, sl, one.kind.id);
        float taken = PrimogenitorBanshee.pierce(lord, target, WRAITH * ChaosPrimogenitor.might(lord, one.kind.from));
        if (taken > 0) lord.heal(taken * WRAITH_HEALS);
    }

    // =========================
    // Evil Spirit
    // =========================

    /** Who has a spirit in them now. */
    private static final Map<UUID, Evil> HAUNTED = new HashMap<>();

    /** A tick of the spirit: it sits in somebody, or it is on its way into the next. */
    private static void haunt(Evil one, LivingEntity lord, ServerLevel sl) {
        if (one.host != null) {
            LivingEntity host = one.host;
            boolean obeys = !(host instanceof Mob) || !POSSESSED.equals(Marionette.groupOf(host)) || Marionette.isMarionetteOf(host, lord);
            if (--one.hostLeft <= 0 || !host.isAlive() || host.isRemoved() || host.level() != sl || !obeys) {
                one.leaveHost();
                one.show(sl);
            } else one.setPos(host.position());
            return;
        }
        if (!mayEnter(one, one.prey, lord, sl)) one.prey = one.tickCount % 5 == 0 ? nextFor(one, lord, sl) : null;
        LivingEntity prey = one.prey;
        one.glide(prey != null ? prey.position() : lord.position().add(Spells.rightOf(lord).scale(1.4)));
        Spells.faceNow(one, (prey != null ? prey : lord).getEyePosition());
        if (prey != null && Spells.distanceToBody(prey, one.position().add(0, 0.5, 0)) < 1) enter(one, prey, lord, sl);
    }

    private static boolean mayEnter(Evil one, @Nullable LivingEntity prey, LivingEntity lord, ServerLevel sl) {
        return prey != null && prey.isAlive() && !prey.isRemoved() && prey.level() == sl && prey.distanceToSqr(lord) <= STRAYS * STRAYS && !HAUNTED.containsKey(prey.getUUID())
                && !Hatchery.isEgg(prey) && !Marionette.isSummoned(prey) && Spells.isEnemy(lord, prey) && !(prey instanceof Player player && player.isCreative());
    }

    /** The nearest one it may enter, and the one it has just left only when there is nobody else. */
    private static @Nullable LivingEntity nextFor(Evil one, LivingEntity lord, ServerLevel sl) {
        LivingEntity fought = one.getTarget();
        if (fought != one.last && mayEnter(one, fought, lord, sl)) return fought;
        List<LivingEntity> near = lord instanceof Player player ? Spells.foesAround(player, sl, one.position(), SEEKS) : Spells.enemiesAround(lord, sl, one.position(), SEEKS);
        near.removeIf(other -> !mayEnter(one, other, lord, sl));
        List<LivingEntity> others = near.stream().filter(other -> other != one.last).toList();
        return Spells.nearest(others.isEmpty() ? near : others, one);
    }

    /** It is in: a creature fights for the spirit's master. A player, a boss and whoever stands above its master only strikes past now and then. */
    private static void enter(Evil one, LivingEntity prey, LivingEntity lord, ServerLevel sl) {
        one.prey = null;
        one.host = prey;
        one.hostLeft = POSSESSES;
        one.blows = 0;
        HAUNTED.put(prey.getUUID(), one);
        if (prey instanceof Mob mob && !Spells.isBoss(mob) && !SequenceGap.stronger(mob, lord))
            Marionette.controlInGroup(mob, lord, POSSESSES + 20, POSSESSED, THREE * 2);          // a little longer than it stays: it lets go by itself, and nobody drops dead
        if (prey instanceof Player player) Spells.tell(player, Component.literal("Something sits in you, and it holds your arm."));
        PrimogenitorFxHigher.possessed(prey, sl, POSSESSES);
    }

    /** Who sits in this one, or null. */
    static @Nullable Mob spiritIn(LivingEntity one) { return HAUNTED.get(one.getUUID()); }

    /** Every third blow of somebody it could not take goes past. */
    @Override public boolean attacked(LivingAttackEvent event) {
        if (HAUNTED.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity by) || by == event.getEntity()) return false;
        Evil one = HAUNTED.get(by.getUUID());
        if (one == null || POSSESSED.equals(Marionette.groupOf(by)) || ++one.blows % ASIDE != 0) return false;
        if (by.level() instanceof ServerLevel sl) PrimogenitorFxHigher.summonStrikes(one, by, sl, one.kind.id);
        return true;
    }

    // =========================
    // Star Spawn
    // =========================

    private static void liftSomebody(Evil one, LivingEntity lord, ServerLevel sl) {
        if (one.tickCount % LIFTS_EVERY != 0) return;
        LivingEntity foe = one.getTarget();
        if (foe == null || foe.distanceToSqr(one) > LIFTS_REACH * LIFTS_REACH || !Spells.isEnemy(lord, foe)) return;
        lift(one, foe, lord, sl);
    }

    /** Up it goes, and down again. What it takes on the ground is this, however low the ceiling was. Whoever cannot be moved, and a boss, feels half of it where it stands. */
    static void lift(Evil one, LivingEntity foe, LivingEntity lord, ServerLevel sl) {
        float damage = FALLS * ChaosPrimogenitor.might(lord, one.kind.from);
        PrimogenitorFxHigher.summonStrikes(one, foe, sl, one.kind.id);
        if (Spells.isBoss(foe) || Spells.cannotBeMoved(foe)) {
            ChaosPrimogenitor.strike(lord, foe, damage / 2);
            return;
        }
        PrimogenitorFxHigher.starLifts(foe, sl, LIFTED);
        FallGuard.protect(foe, LIFTED + FALLS_WITHIN);                                          // the fall is counted here, not by its height
        boolean[] landed = {false};
        Later.repeat(sl, 1, LIFTED + FALLS_WITHIN, tick -> {
            if (landed[0] || !foe.isAlive() || foe.isRemoved() || foe.level() != sl) return false;
            if (tick < LIFTED) moves(foe, UP);
            else if (tick == LIFTED || !foe.onGround() && !foe.isInWater() && tick % 4 == 0) moves(foe, DOWN);
            else if (foe.onGround() || foe.isInWater()) landed[0] = true;
            if (landed[0] && Spells.casterStillHere(lord, sl)) ChaosPrimogenitor.strike(lord, foe, damage);
            return !landed[0];
        });
    }

    private static void moves(LivingEntity foe, double up) {
        Vec3 now = foe.getDeltaMovement();
        foe.setDeltaMovement(now.x * 0.5, up, now.z * 0.5);
        foe.hurtMarked = true;
    }

    // =========================
    // Moments
    // =========================

    @Override public void leaves(ServerPlayer player) {
        for (Mob one : of(player)) one.discard();
    }

    @Override public void stops() { HAUNTED.clear(); }
}
