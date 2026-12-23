package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.HeldActions;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.ProjectileTempo;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.ConjuredWeapon;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.InVain;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Key 7 of the Second Law Pathway, Time (Sequence 2, Time Giant): it can be hurried, slowed and broken, never stopped or turned back.
 *
 * The River's Pace is a circle on the ground in which the enemies' time runs otherwise:
 *   FASTER   what is under way in them and what they hold up runs PACE_TIMES as fast. Their bodies do not
 *   SLOWER   they, their shots and falling things go at a third of their speed (status/Tempo, combat/ProjectileTempo)
 *   BROKEN   each one's speed jumps every second and what it times slips: it stumbles, misses, and its casts come late
 * It lies there as a combat/Zone, so whoever can end a field can end it.
 *
 * Cut the Moment takes away a beginning (the caster's next casts), a process (Cases.finish and the like) or an
 * outcome (status/InVain).
 */
final class SecondLawTime implements SecondLawPart {

    static final int PACE_COST = 22000, CUT_COST = 30000;

    enum Pace { FASTER, SLOWER, BROKEN }

    enum Cut { NO_BEGINNING, NO_PROCESS, NO_OUTCOME }

    // The River's Pace
    static final double PACE_RADIUS = 24;
    static final int PACE_TICKS = 300;
    /** Faster: so many times as fast, and so what is passed over besides each second that goes by (ticks). */
    static final int PACE_TIMES = 3;
    private static final int EXTRA = (PACE_TIMES - 1) * 20;
    /** Of the Rot gained in one second only this much counts as Rot under way; a sudden blow of it is not hurried. */
    static final float FASTER_ROT_MOST = 4f;
    /** What has no clock to read (absorption hearts, conjured armour and weapons, enclosures) loses this share of itself each second instead. */
    static final float FASTER_WEAR = 0.1f;
    static final float FIRE_DAMAGE = 1f;
    /** Slower. A boss is only slowed half as much. */
    static final double SLOW = 1.0 / 3, SLOW_BOSS = 2.0 / 3;
    /** Falling blocks, dropped things and lit TNT sink no faster than this (blocks a tick). */
    static final double SINKS = 0.13;
    /** Broken: its speed is somewhere between these, another one each second. */
    static final double BROKEN_LEAST = 1.0 / 3, BROKEN_MOST = 2;
    /** Each second it may slip: whatever it was winding up, drawing or blocking with breaks off, and for so long it can do nothing. */
    static final float BROKEN_SLIPS = 0.4f, BROKEN_MISSES = 0.35f;
    static final int SLIP_TICKS = 8, CAST_LATE = 20;
    private static final int BEAT = 4;

    // Cut the Moment
    static final double CUT_RANGE = 32;
    static final int CUT_THINGS = 3, CUT_LASTS = 1200;
    /** No beginning: for so long after such a cast no hold and no silence takes, so nothing breaks it off (ticks). */
    static final int UNBROKEN_TICKS = 60;

    private static final String PACE = "second_law_pace", CUT_TIMER = "second_law_no_beginning";
    private static final int RGB = 0xBFD8DC;

    private static final class River {
        final LivingEntity caster;
        final ServerLevel sl;
        final Vec3 at;
        final Pace pace;
        final double radius;
        /** Whoever it touches now. */
        final Set<LivingEntity> inside = new HashSet<>();
        /** Broken: the speed of each this second. */
        final Map<UUID, Double> speeds = new HashMap<>();
        /** Faster: the Rot each has gained since the last second. */
        final Map<UUID, Float> gained = new HashMap<>();
        int beats;

        River(LivingEntity caster, ServerLevel sl, Pace pace, double radius) {
            this.caster = caster;
            this.sl = sl;
            this.at = caster.position();
            this.pace = pace;
            this.radius = radius;
        }

        boolean covers(Entity one) {
            return one.level() == sl && one.getBoundingBox().getCenter().distanceToSqr(at) <= radius * radius;
        }
    }

    /** Casts that need no beginning. 'asked': when one of them asked, so that the same cast is not counted twice. */
    private static final class Beginning {
        int left = CUT_THINGS;
        final long until;
        long asked = -1, unbroken = -1;
        float spirituality;

        Beginning(long until) {
            this.until = until;
        }
    }

    private static final Map<UUID, River> RIVERS = new HashMap<>();
    private static final Map<UUID, Beginning> BEGINNINGS = new HashMap<>();
    /** Whom each player looked at as they opened the menu. */
    private static final Map<UUID, LivingEntity> AIMED = new HashMap<>();
    /** Rot is being hurried right now: what that adds is not hurried again. */
    private static boolean hurrying;

    @Override public void setUp() {
        ProjectileTempo.addRule(shot -> isSlowedShot(shot) ? SLOW : 1);
        Cases.addPace(c -> isIn(c.victim, Pace.FASTER) ? PACE_TIMES : 1);
        HeldActions.addRule(one -> RIVERS.isEmpty() || !isIn(one, Pace.BROKEN) ? 0 : one.getRandom().nextInt(CAST_LATE + 1));
        Rot.addListener(new Rot.Listener() {
            @Override public void gained(LivingEntity target, @Nullable LivingEntity source, float amount, float now) {
                if (hurrying) return;
                River river = riverOver(target, Pace.FASTER);
                if (river != null) river.gained.merge(target.getUUID(), amount, Float::sum);
            }
        });
        Root.addImmunity((one, restriction) -> isUnbroken(one));
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            if (caster instanceof LivingEntity living) hasCast(living);
        });
    }

    // =========================
    // The River's Pace
    // =========================

    private static final AbilityMenu PACES = AbilityMenu.create("second_law_pace").title("How does time run?").iconSize(40).ring(70)
            .option(SecondLawFx.WHEEL + "pace_faster", "Faster", 0, 0, (p, level) -> choose(p, level, Pace.FASTER))
            .description(p -> "Sickness, Rot, burning, shields, buffs and summons of your enemies run three times as fast. Their bodies do not.")
            .option(SecondLawFx.WHEEL + "pace_slower", "Slower", 0, 0, (p, level) -> choose(p, level, Pace.SLOWER))
            .description(p -> "Enemies, their shots and falling things move at a third of their speed. Your side does not notice.")
            .option(SecondLawFx.WHEEL + "pace_broken", "Broken", 0, 0, (p, level) -> choose(p, level, Pace.BROKEN))
            .description(p -> "Each enemy's speed jumps between a third and double every second, and nothing it times comes out right.");

    static AbilityWheel.Result theRiversPace(ServerPlayer player, ServerLevel sl) {
        PACES.open(player);
        return AbilityWheel.Result.FREE;                            // paid when it is chosen
    }

    private static void choose(ServerPlayer player, ServerLevel sl, Pace pace) {
        if (!mayChoose(player) || !Spells.paySpirituality(player, PACE_COST)) return;
        flow(player, sl, pace);
        Spells.tell(player, Component.literal(switch (pace) {
            case FASTER -> "Time hurries here.";
            case SLOWER -> "Time drags here.";
            case BROKEN -> "Time breaks here.";
        }));
    }

    private static boolean mayChoose(ServerPlayer player) {
        return player.isAlive() && SecondLaw.isSecondLaw(player, SecondLaw.TIME_GIANT);
    }

    /** Time runs at this pace round the spot where the caster stands. For free: mobs use it too. An older one of theirs ends. */
    static void flow(LivingEntity caster, ServerLevel sl, Pace pace) {
        flow(caster, sl, pace, PACE_RADIUS);
    }

    static void flow(LivingEntity caster, ServerLevel sl, Pace pace, double radius) {
        Zone.close(caster, PACE);
        River river = new River(caster, sl, pace, radius);
        RIVERS.put(caster.getUUID(), river);
        Zone.at(river.at, radius).lasts(PACE_TICKS).every(BEAT).affects(one -> false)
                .onPulse(left -> beat(river)).onEnd(() -> dries(river)).open(caster, sl, PACE);
        SecondLawFxHighest.pace(sl, caster, river.at, radius, PACE_TICKS, pace);
    }

    /** The pace this caster has given to time now, or null. */
    static @Nullable Pace paceOf(LivingEntity caster) {
        River river = RIVERS.get(caster.getUUID());
        return river == null ? null : river.pace;
    }

    private static void beat(River river) {
        Set<LivingEntity> now = new HashSet<>(Spells.enemiesAround(river.caster, river.sl, river.at, river.radius));
        now.removeIf(one -> !river.inside.contains(one) && Zone.escapes(river.caster, one));
        if (river.pace != Pace.FASTER) now.removeIf(one -> SecondLaw.isSecondLaw(one, SecondLaw.GOD_OF_DECAY));     // nothing slows a God of Decay
        for (LivingEntity one : river.inside) if (!now.contains(one)) lets(one);
        river.inside.clear();
        river.inside.addAll(now);
        boolean second = river.beats++ % (20 / BEAT) == 0;
        for (LivingEntity one : now) switch (river.pace) {
            case SLOWER -> Tempo.apply(one, PACE, Spells.isBoss(one) ? SLOW_BOSS : SLOW, BEAT * 3);
            case BROKEN -> breaks(river, one, second);
            case FASTER -> { if (second && river.beats > 1) hurries(river.caster, one, river.gained.getOrDefault(one.getUUID(), 0f)); }
        }
        if (second) river.gained.clear();
        if (second && river.beats > 1 && river.pace == Pace.FASTER) {
            Predicate<LivingEntity> enemy = owner -> Spells.isEnemy(river.caster, owner);
            Zone.ageNear(river.sl, river.at, river.radius, enemy, EXTRA);
            Dome.ageNear(river.sl, river.at, river.radius, enemy, EXTRA);
            Wall.ageNear(river.sl, river.at, river.radius, enemy, EXTRA);
            Enclosure.wearNear(river.sl, river.at, river.radius, enemy, FASTER_WEAR);
        }
    }

    /** It is over, however it ended. */
    private static void dries(River river) {
        river.inside.forEach(SecondLawTime::lets);
        RIVERS.remove(river.caster.getUUID(), river);
        SecondLawFxHighest.fieldEnds(river.sl, river.caster, "pace");
    }

    private static void lets(LivingEntity one) {
        Tempo.remove(one, PACE);
        Falter.remove(one, PACE);
    }

    private static @Nullable River riverOver(LivingEntity one, Pace pace) {
        for (River river : RIVERS.values()) if (river.pace == pace && river.inside.contains(one)) return river;
        return null;
    }

    /** Whether this one's time runs at that pace, by whoever's doing. */
    static boolean isIn(LivingEntity one, Pace pace) {
        return !RIVERS.isEmpty() && riverOver(one, pace) != null;
    }

    // ---------- Faster

    /** Two more seconds of everything that was under way in it. */
    private static void hurries(LivingEntity caster, LivingEntity one, float rotGained) {
        hurrying = true;
        try {
            Rot.addExactly(one, caster, Math.min(rotGained, FASTER_ROT_MOST) * (PACE_TIMES - 1));
            if (one.isAlive() && Rot.of(one) >= Rot.FULL) Spells.strikeThrough(caster, one, one.getMaxHealth() * (PACE_TIMES - 1)
                    * (Spells.isGreat(one) || SequenceGap.sequenceOf(one) < SequenceGap.NO_PATHWAY ? Rot.ENDED_LOSS_GREAT : Rot.ENDED_LOSS));
            if (one.isAlive()) SecondLawRotting.pass(one, PACE_TIMES - 1);
        } finally {
            hurrying = false;
        }
        if (one.isAlive() && one.getRemainingFireTicks() > 0 && !one.fireImmune()) burns(one, Math.min(EXTRA, one.getRemainingFireTicks()));
        if (!one.isAlive()) return;
        buffsRunOut(one, EXTRA);
        if (one.getAbsorptionAmount() > 0) one.setAbsorptionAmount(Math.max(0, one.getAbsorptionAmount() - Math.max(1, one.getAbsorptionAmount() * FASTER_WEAR)));
        ConjuredArmor.wear(one, FASTER_WEAR);
        ConjuredWeapon.wear(one, FASTER_WEAR);
        if (Construct.isBuilt(one)) Construct.age(one, EXTRA);
        else if (Marionette.isSummoned(one)) Marionette.ageSummon(one, EXTRA);
    }

    /** So many ticks of its burning, at once. */
    private static void burns(LivingEntity one, int ticks) {
        one.setRemainingFireTicks(one.getRemainingFireTicks() - ticks);
        one.invulnerableTime = 0;
        one.hurt(one.damageSources().onFire(), FIRE_DAMAGE * ticks / 20f);
    }

    /**
     * Its good effects have so much less left. The clock of each is only put forward: taking one off and putting it on
     * again (combat/Weathering) would fill its absorption hearts and let Rot shorten it anew each second.
     */
    private static void buffsRunOut(LivingEntity one, int ticks) {
        for (MobEffectInstance effect : List.copyOf(one.getActiveEffects())) {
            Holder<MobEffect> kind = effect.getEffect();
            if (effect.isInfiniteDuration() || !kind.value().isBeneficial()) continue;
            if (effect.getDuration() <= ticks) {
                one.removeEffect(kind);
                continue;
            }
            MobEffectInstance older = new MobEffectInstance(kind, effect.getDuration() - ticks, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon());
            one.getActiveEffectsMap().put(kind, older);
            if (one instanceof ServerPlayer player) player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), older, false));
        }
    }

    // ---------- Slower

    private static boolean isSlowedShot(Projectile shot) {
        for (River river : RIVERS.values())
            if (river.pace == Pace.SLOWER && river.covers(shot) && shot.getOwner() instanceof LivingEntity shooter && Spells.isEnemy(river.caster, shooter)) return true;
        return false;
    }

    /** What falls sinks. Creatures do by their Tempo. */
    private static void sink(River river) {
        AABB box = AABB.ofSize(river.at, river.radius * 2, river.radius * 2, river.radius * 2);
        for (Entity one : river.sl.getEntities((Entity) null, box, one -> one instanceof FallingBlockEntity || one instanceof ItemEntity || one instanceof PrimedTnt)) {
            Vec3 going = one.getDeltaMovement();
            if (going.y >= -SINKS || one.onGround() || !river.covers(one)) continue;
            one.setDeltaMovement(going.x, -SINKS, going.z);
            one.hurtMarked = true;
        }
    }

    // ---------- Broken

    private static void breaks(River river, LivingEntity one, boolean second) {
        if (second) {
            double jump = BROKEN_LEAST + one.getRandom().nextDouble() * (BROKEN_MOST - BROKEN_LEAST);
            river.speeds.put(one.getUUID(), Spells.isBoss(one) ? (1 + jump) / 2 : jump);
            if (river.beats > 1 && one.getRandom().nextFloat() < BROKEN_SLIPS) slips(one);
        }
        Tempo.apply(one, PACE, river.speeds.computeIfAbsent(one.getUUID(), id -> 1.0), BEAT * 3);
        Falter.apply(one, PACE, BROKEN_MISSES, BEAT * 3);
    }

    /** The bow is let go of, the shield falls, the words come out of order. */
    static void slips(LivingEntity one) {
        one.stopUsingItem();
        Silence.apply(one, Math.max(1, Spells.holdLength(one, SLIP_TICKS)));
    }

    // =========================
    // Cut the Moment
    // =========================

    private static final AbilityMenu CUTS = AbilityMenu.create("second_law_cut").title("What is missing?").iconSize(40).ring(70)
            .option(SecondLawFx.WHEEL + "no_beginning", "No beginning", 0, 0, (p, level) -> choose(p, level, Cut.NO_BEGINNING))
            .description(p -> "Your next " + CUT_THINGS + " abilities need no wind-up and cannot be interrupted.")
            .option(SecondLawFx.WHEEL + "no_process", "No process", 0, 0, (p, level) -> choose(p, level, Cut.NO_PROCESS))
            .description(p -> "Whatever is under way in the enemy you look at is over now: the whole course of a disease, Rot Away, burning, poison or Dying lands in one moment.")
            .lockedWhen(p -> !AIMED.containsKey(p.getUUID()))
            .option(SecondLawFx.WHEEL + "no_outcome", "No outcome", 0, 0, (p, level) -> choose(p, level, Cut.NO_OUTCOME))
            .description(p -> "The next " + CUT_THINGS + " things the enemy you look at does begin, happen, and lead to nothing. It still pays for them.")
            .lockedWhen(p -> !AIMED.containsKey(p.getUUID()));

    static AbilityWheel.Result cutTheMoment(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, CUT_RANGE);
        if (target == null) AIMED.remove(player.getUUID());
        else AIMED.put(player.getUUID(), target);
        CUTS.open(player);
        return AbilityWheel.Result.FREE;                            // paid when it is chosen
    }

    /** From the menu: false, and nothing is paid, if there is nothing to cut. */
    static boolean choose(ServerPlayer player, ServerLevel sl, Cut cut) {
        LivingEntity target = AIMED.remove(player.getUUID());
        if (!mayChoose(player)) return false;
        if (cut != Cut.NO_BEGINNING && (target == null || !target.isAlive() || target.level() != sl || Spells.distanceToBody(target, player.getEyePosition()) > CUT_RANGE + 8)) {
            SecondLaw.refuse(player, "It is out of your reach.");
            return false;
        }
        if (cut == Cut.NO_PROCESS && SoulCore.getSpirituality(player) >= Spells.costFor(player, CUT_COST) && !noProcess(player, target, sl)) {
            SecondLaw.refuse(player, "Nothing is under way in it.");
            return false;
        }
        if (!Spells.paySpirituality(player, CUT_COST)) return false;
        if (cut == Cut.NO_BEGINNING) noBeginning(player, sl);
        else if (cut == Cut.NO_OUTCOME) noOutcome(player, target, sl);
        return true;
    }

    // ---------- No beginning

    /** The caster's next casts need no wind-up and cannot be broken off (mobs use it too). */
    static void noBeginning(LivingEntity caster, ServerLevel sl) {
        Beginning beginning = new Beginning(sl.getGameTime() + CUT_LASTS);
        if (caster instanceof Player player) beginning.spirituality = SoulCore.getSpirituality(player);
        BEGINNINGS.put(caster.getUUID(), beginning);
        SecondLawFxHighest.cut(sl, caster, caster, Cut.NO_BEGINNING);
        show(caster, beginning);
    }

    /** The next cast of this caster has no beginning: asked by whatever has a wind-up. True once for each of the three it bought. */
    static boolean skipsBeginning(LivingEntity caster) {
        Beginning beginning = beginningOf(caster);
        if (beginning == null) return false;
        beginning.asked = caster.level().getGameTime();
        uses(caster, beginning);
        return true;
    }

    /** How many of its casts still need no beginning. */
    static int beginningsLeft(LivingEntity caster) {
        Beginning beginning = beginningOf(caster);
        return beginning == null ? 0 : beginning.left;
    }

    private static @Nullable Beginning beginningOf(LivingEntity caster) {
        Beginning beginning = BEGINNINGS.isEmpty() ? null : BEGINNINGS.get(caster.getUUID());
        return beginning == null || beginning.left <= 0 || beginning.until <= caster.level().getGameTime() ? null : beginning;
    }

    /** A cast went off that nobody asked about: it is one of the three all the same, if it was paid for. */
    private static void hasCast(LivingEntity caster) {
        Beginning beginning = beginningOf(caster);
        if (beginning == null || beginning.asked == caster.level().getGameTime()) return;
        if (caster instanceof Player player && SoulCore.getSpirituality(player) >= beginning.spirituality - 0.5f) return;
        uses(caster, beginning);
    }

    private static void uses(LivingEntity caster, Beginning beginning) {
        beginning.left--;
        beginning.unbroken = caster.level().getGameTime() + UNBROKEN_TICKS;
        show(caster, beginning);
    }

    private static boolean isUnbroken(LivingEntity one) {
        Beginning beginning = BEGINNINGS.isEmpty() ? null : BEGINNINGS.get(one.getUUID());
        return beginning != null && beginning.unbroken >= one.level().getGameTime();
    }

    private static void show(LivingEntity caster, Beginning beginning) {
        if (!(caster instanceof Player player)) return;
        int ticks = (int) (beginning.until - player.level().getGameTime());
        if (beginning.left > 0 && ticks > 0) HudTimer.show(player, CUT_TIMER, "No beginning x" + beginning.left, ticks, RGB);
        else HudTimer.hide(player, CUT_TIMER);
    }

    // ---------- No process

    /** All that was under way in it lands now, and is over. False: nothing was. */
    static boolean noProcess(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        float harm = burning(target) + venom(target);
        boolean any = harm > 0;
        if (any) {
            target.clearFire();
            target.removeEffect(MobEffects.POISON);
            target.removeEffect(MobEffects.WITHER);
            Spells.strike(caster, target, harm);
        }
        for (Case c : List.copyOf(Cases.of(target))) {
            any = true;
            if (target.isAlive()) Cases.finish(c);
        }
        if (target.isAlive()) any |= SecondLawRotting.finishNow(target);
        if (target.isAlive()) any |= SecondLawDoom.finishDying(target);
        if (any) SecondLawFxHighest.cut(sl, caster, target, Cut.NO_PROCESS);
        return any;
    }

    private static float burning(LivingEntity target) {
        return target.fireImmune() ? 0 : Math.max(0, target.getRemainingFireTicks()) / 20f * FIRE_DAMAGE;
    }

    /** What its poison and its wither would still have done: a point every 25 and every 40 ticks, twice as often with each level. */
    private static float venom(LivingEntity target) {
        return venom(target.getEffect(MobEffects.POISON), 25) + venom(target.getEffect(MobEffects.WITHER), 40);
    }

    private static float venom(@Nullable MobEffectInstance effect, int every) {
        return effect == null || effect.isInfiniteDuration() ? 0 : (float) (effect.getDuration() / Math.max(1, every >> effect.getAmplifier()));
    }

    // ---------- No outcome

    /** The next three things it does come to nothing. */
    static void noOutcome(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        SecondLawFxHighest.cut(sl, caster, target, Cut.NO_OUTCOME);
        InVain.next(target, CUT_THINGS, CUT_LASTS, one -> { if (one.level() instanceof ServerLevel here) SecondLawFxHighest.noOutcome(here, one); });
    }

    // =========================
    // Moments
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        Beginning beginning = BEGINNINGS.isEmpty() ? null : BEGINNINGS.get(player.getUUID());
        if (beginning != null) beginning.spirituality = SoulCore.getSpirituality(player);
    }

    @Override public void serverTick(long time) {
        for (River river : List.copyOf(RIVERS.values())) if (river.pace == Pace.SLOWER) sink(river);
        if (time % 100 == 0 && !BEGINNINGS.isEmpty()) BEGINNINGS.values().removeIf(beginning -> beginning.until + UNBROKEN_TICKS + CUT_LASTS < time);
    }

    @Override public void clearState(Player player) {
        Zone.close(player, PACE);
        AIMED.remove(player.getUUID());
        if (BEGINNINGS.remove(player.getUUID()) != null) HudTimer.hide(player, CUT_TIMER);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
        AIMED.values().removeIf(target -> target == player);
        for (River river : RIVERS.values()) if (river.inside.remove(player)) lets(player);
    }

    @Override public void stops() {
        for (River river : List.copyOf(RIVERS.values())) dries(river);
        RIVERS.clear();
        BEGINNINGS.clear();
        AIMED.clear();
    }
}
