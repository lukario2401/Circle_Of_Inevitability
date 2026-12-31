package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityMenu;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Tempo;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Mythical Forms of the Second Law Pathway (key 5, from Sequence 4): one shape for every step. The body is a
 * status/GiantForm (size, reach, step; it ends on death, logout and a change of dimension), the armour a
 * status/ConjuredArmor, so players and Beyonder mobs wear the same.
 *
 *   SWOLLEN, HAND   blows do half, and each one that lands bursts a sore that infects everyone near
 *   TIME_GIANT      whoever comes near moves and strikes slower, down to a third, and shots hang in the air
 *   GOD_OF_DECAY    whoever strikes it rots, and its blows do less
 *
 * After it the body is weak for a while, except at Sequence 0.
 */
final class SecondLawForms implements SecondLawPart {

    static final int FORM_COST = 12000;

    /** SWOLLEN 4, HAND 3 (swollen, with the hand grown), TIME_GIANT 2, GOD_OF_DECAY 1. At Sequence 0 any of them. */
    enum Shape {
        SWOLLEN(SecondLaw.DOOMED_ONE, SWOLLEN_TICKS), HAND(SecondLaw.LEFT_HAND, HAND_TICKS),
        TIME_GIANT(SecondLaw.TIME_GIANT, TIME_TICKS), GOD_OF_DECAY(SecondLaw.GOD_OF_DECAY, 0);

        final int sequence, ticks;

        Shape(int sequence, int ticks) {
            this.sequence = sequence;
            this.ticks = ticks;
        }

        boolean isSwollen() {
            return this == SWOLLEN || this == HAND;
        }
    }

    /** How long each lasts (ticks). The God of Decay, and any shape at Sequence 0, stays until it is ended; a mob's ends by itself. */
    static final int SWOLLEN_TICKS = 600, HAND_TICKS = 900, TIME_TICKS = 1200, MOB_TICKS = 1200;

    /** Twice the size of the body; the giants are this many blocks tall. */
    static final double SWOLLEN_SIZE = 2, TIME_HEIGHT = 8, GOD_HEIGHT = 12;
    /** For each time its own size on top: so much more reach and step (blocks). The eyes of a giant are far from the ground. */
    private static final double REACH_PER_SIZE = 1.7, STEP_PER_SIZE = 0.6;
    private static final double SAFE_FALL = 12;

    static final float SWOLLEN_CUT = 0.5f, GOD_CUT = 0.4f;
    static final double SORE_RADIUS = 5;
    static final float AGES_ROT = 5f;

    /** The Time Giant: full speed at this distance, SLOWEST of it at a touch. Shots hang within the same reach, for HANG_TICKS at most. */
    static final double TIME_REACH = 16;
    static final double SLOWEST = 1.0 / 3;
    static final int HANG_TICKS = 100;
    private static final int HANG_MOST = 64, SLOW_EVERY = 4;
    /** Slower in steps this fine, so that the clients are not told every tick. */
    private static final double SLOW_STEPS = 24;
    /** What a hung shot still moves, so that it keeps pointing where it flew (blocks a tick). */
    private static final double HANG_CREEP = 0.004;

    /** Afterwards, except at Sequence 0. */
    static final int WEAK_TICKS = 200;

    private static final String ARMOR = "second_law_form", TIMER = "second_law_form", TEMPO = "second_law_time_giant", HUNG_TAG = "coi_second_law_hung";
    private static final Identifier FALL_ID = Physique.id("second_law_form_fall");
    private static final int RGB = 0x8FA3E0;                 // the timer: the bruise blue, light enough to read

    /** Who wears what. 'struck', 'by': the last blow that was answered, so that one blow is one answer. */
    private static final class Worn {
        final LivingEntity who;
        final Shape shape;
        long struck = -1;
        @Nullable LivingEntity by;

        Worn(LivingEntity who, Shape shape) {
            this.who = who;
            this.shape = shape;
        }
    }

    /** A shot in the air near a Time Giant. After 'until', or when no giant is near, it falls and is left alone. */
    private static final class Hung {
        final Projectile shot;
        final boolean floats;                                       // it had no gravity of its own
        final Vec3 creep;
        final long until;
        long fell;                                                  // when it was let go, or 0

        Hung(Projectile shot, long until) {
            this.shot = shot;
            this.floats = shot.getGravity() == 0;
            this.creep = shot.getDeltaMovement().normalize().scale(HANG_CREEP);
            this.until = until;
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();
    /** Whoever a Time Giant slows now. */
    private static final Map<UUID, LivingEntity> SLOWED = new HashMap<>();
    private static final Map<UUID, Hung> HUNG = new HashMap<>();

    // =========================
    // Wearing one
    // =========================

    /** The shape it wears now, or null. */
    static @Nullable Shape shapeOf(LivingEntity entity) {
        Worn worn = WORN.isEmpty() ? null : WORN.get(entity.getUUID());
        return worn == null ? null : worn.shape;
    }

    static boolean isHandGrown(LivingEntity entity) {
        return shapeOf(entity) == Shape.HAND;
    }

    /** The shape of its own Sequence. */
    static Shape ownShape(LivingEntity caster) {
        return switch (SecondLaw.sequenceOf(caster)) {
            case SecondLaw.SECOND_LAW, SecondLaw.GOD_OF_DECAY -> Shape.GOD_OF_DECAY;
            case SecondLaw.TIME_GIANT -> Shape.TIME_GIANT;
            case SecondLaw.LEFT_HAND -> Shape.HAND;
            default -> Shape.SWOLLEN;
        };
    }

    /** How long this caster keeps it (0: until it is ended). */
    static int ticksFor(LivingEntity caster, Shape shape) {
        int ticks = SecondLaw.sequenceOf(caster) == SecondLaw.SECOND_LAW ? 0 : shape.ticks;
        return ticks == 0 && !(caster instanceof Player) ? MOB_TICKS : ticks;
    }

    /** Puts a shape on, without paying (mobs use it too). Another one it wears gives way. False: it wears this one already. */
    static boolean start(LivingEntity caster, ServerLevel sl, Shape shape) {
        if (!caster.isAlive() || shapeOf(caster) == shape) return false;
        double size = size(caster, shape);
        int ticks = ticksFor(caster, shape);
        GiantForm.of(size).reach(REACH_PER_SIZE * Math.max(0, size - 1)).stepHeight(STEP_PER_SIZE * Math.max(0, size - 1)).lasts(ticks)
                .everySecond((giant, madness) -> { if (giant.level() instanceof ServerLevel level) SecondLawFxHigher.formBreathes(level, giant, shape); })
                .onEnd((giant, why) -> ended(giant, why, shape, sl))
                .grow(caster);                                      // ends the one it wore, so what follows is only this one's
        WORN.put(caster.getUUID(), new Worn(caster, shape));
        Physique.keep(caster, Attributes.SAFE_FALL_DISTANCE, FALL_ID, SAFE_FALL, AttributeModifier.Operation.ADD_VALUE, true);
        if (shape != Shape.TIME_GIANT) ConjuredArmor.of(ARMOR).cut(shape.isSwollen() ? SWOLLEN_CUT : GOD_CUT).wear(caster);
        if (caster instanceof Player player && ticks > 0) HudTimer.show(player, TIMER, "Mythical Form", ticks, RGB);
        SecondLawFxHigher.form(sl, caster, shape, ticks == 0 ? -1 : ticks);
        return true;
    }

    /** How many times its own size it becomes. */
    private static double size(LivingEntity caster, Shape shape) {
        if (shape.isSwollen()) return SWOLLEN_SIZE;
        double height = caster.getDimensions(Pose.STANDING).height();
        if (GiantForm.isGiant(caster)) height /= GiantForm.scale(caster);
        return (shape == Shape.TIME_GIANT ? TIME_HEIGHT : GOD_HEIGHT) / height;
    }

    static void end(LivingEntity caster) {
        if (shapeOf(caster) != null) GiantForm.end(caster);
    }

    private static void ended(LivingEntity caster, GiantForm.Ending why, Shape shape, ServerLevel sl) {
        WORN.remove(caster.getUUID());
        ConjuredArmor.takeOff(caster, ARMOR);
        Physique.remove(caster, Attributes.SAFE_FALL_DISTANCE, FALL_ID);
        SecondLawFxHigher.formEnd(sl, caster, shape);
        if (caster instanceof Player player) HudTimer.hide(player, TIMER);
        boolean tires = why == GiantForm.Ending.TIME || why == GiantForm.Ending.ENDED;
        if (!tires || !caster.isAlive() || SecondLaw.sequenceOf(caster) == SecondLaw.SECOND_LAW) return;
        caster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAK_TICKS, 0));
        caster.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, WEAK_TICKS, 0));
    }

    // =========================
    // The cast
    // =========================

    private static final AbilityMenu SHAPES = AbilityMenu.create("second_law_shapes").title("What are you?").iconSize(40).ring(70)
            .option(SecondLawFx.WHEEL + "form_swollen", "The swollen one", 0, 0, (p, level) -> choose((ServerPlayer) p, Shape.HAND))
            .description(p -> "Twice your size, with the Left Hand grown. Blows do half, and each one that lands infects everyone within " + (int) SORE_RADIUS + " blocks. Raising the hand costs half and lasts longer.")
            .lockedWhen(p -> shapeOf(p) == Shape.HAND)
            .option(SecondLawFx.WHEEL + "form_time", "The Time Giant", 0, 0, (p, level) -> choose((ServerPlayer) p, Shape.TIME_GIANT))
            .description(p -> (int) TIME_HEIGHT + " blocks tall. Enemies slow as they come near you, to a third of their speed at a touch, and their shots hang in the air.")
            .lockedWhen(p -> shapeOf(p) == Shape.TIME_GIANT)
            .option(SecondLawFx.WHEEL + "form_decay", "The God of Decay", 0, 0, (p, level) -> choose((ServerPlayer) p, Shape.GOD_OF_DECAY))
            .description(p -> (int) GOD_HEIGHT + " blocks tall. Whoever strikes you gains " + (int) AGES_ROT + " Rot, and you take " + Math.round(GOD_CUT * 100) + "% less damage.")
            .lockedWhen(p -> shapeOf(p) == Shape.GOD_OF_DECAY)
            .option(SecondLawFx.WHEEL + "mythical_form", "Yourself", 0, 0, (p, level) -> end(p))
            .description(p -> "Take your own shape again.")
            .lockedWhen(p -> shapeOf(p) == null);

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (SecondLaw.sequenceOf(player) == SecondLaw.SECOND_LAW) {
            SHAPES.open(player);
            return AbilityWheel.Result.FREE;                        // paid when it is chosen
        }
        if (shapeOf(player) != null) {
            end(player);
            return AbilityWheel.Result.FREE;
        }
        Shape shape = ownShape(player);
        start(player, sl, shape);
        told(player, shape);
        return AbilityWheel.Result.DONE;
    }

    /** From the menu of Sequence 0. Changing from one shape to another costs nothing. */
    static void choose(ServerPlayer player, Shape shape) {
        if (!(player.level() instanceof ServerLevel sl) || !player.isAlive() || shapeOf(player) == shape
                || !SecondLaw.isSecondLaw(player, SecondLaw.SECOND_LAW)) return;
        if (shapeOf(player) == null && !Spells.paySpirituality(player, FORM_COST)) return;
        start(player, sl, shape);
        told(player, shape);
    }

    private static void told(ServerPlayer player, Shape shape) {
        Spells.tell(player, Component.literal(switch (shape) {
            case SWOLLEN -> "Your body swells with everything that lives in it.";
            case HAND -> "Your body swells, and the hand grows with it.";
            case TIME_GIANT -> "Time gathers round you and slows.";
            case GOD_OF_DECAY -> "You are old, and you are in no hurry.";
        }));
    }

    // =========================
    // Blows
    // =========================

    /** A body that grew into the ceiling does not smother there. */
    @Override public boolean attacked(LivingAttackEvent event) {
        return event.getSource().is(DamageTypes.IN_WALL) && shapeOf(event.getEntity()) != null;
    }

    @Override public void damaged(LivingDamageEvent event) {
        Worn worn = WORN.isEmpty() || event.getAmount() <= 0 ? null : WORN.get(event.getEntity().getUUID());
        if (worn == null || worn.shape == Shape.TIME_GIANT || Cases.isStrainDamage(event.getSource())) return;
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity striker) || striker == victim || !(victim.level() instanceof ServerLevel sl)) return;
        if (worn.struck == sl.getGameTime() && worn.by == striker) return;
        worn.struck = sl.getGameTime();
        worn.by = striker;
        if (worn.shape.isSwollen()) {
            SecondLawFxHigher.formSore(sl, victim);
            Cases.infectAround(victim, sl, victim.position(), SORE_RADIUS, false);
        } else if (Spells.isEnemy(victim, striker)) {
            SecondLawFxHigher.formAges(sl, victim, striker);
            Rot.add(striker, victim, AGES_ROT);
        }
    }

    // =========================
    // The Time Giant
    // =========================

    /** What is left of the speed of someone this far from the giant's body: a third at a touch, all of it at TIME_REACH. */
    static double speedAt(double distance) {
        double near = SLOWEST + (1 - SLOWEST) * Math.clamp(distance / TIME_REACH, 0, 1);
        return Math.round(near * SLOW_STEPS) / SLOW_STEPS;
    }

    /** Between two bodies, not their middles. */
    private static double gap(AABB one, AABB other) {
        double x = Math.max(0, Math.max(one.minX - other.maxX, other.minX - one.maxX));
        double y = Math.max(0, Math.max(one.minY - other.maxY, other.minY - one.maxY));
        double z = Math.max(0, Math.max(one.minZ - other.maxZ, other.minZ - one.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** Everyone near any giant goes at the pace of the nearest; whoever got away has their own again. */
    static void slowAll() {
        Map<UUID, LivingEntity> now = new HashMap<>();
        Map<UUID, Double> speeds = new HashMap<>();
        for (Worn worn : WORN.values()) {
            LivingEntity giant = worn.who;
            if (worn.shape != Shape.TIME_GIANT || !(giant.level() instanceof ServerLevel sl)) continue;
            AABB body = giant.getBoundingBox();
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, body.inflate(TIME_REACH), other -> Spells.isEnemy(giant, other))) {
                double speed = speedAt(gap(body, one.getBoundingBox()));
                if (speed >= 1 || SecondLaw.isSecondLaw(one, SecondLaw.GOD_OF_DECAY)) continue;         // nothing slows a God of Decay
                now.put(one.getUUID(), one);
                speeds.merge(one.getUUID(), speed, Math::min);
            }
        }
        for (LivingEntity one : SLOWED.values()) if (now.get(one.getUUID()) != one) unslow(one);
        SLOWED.clear();
        SLOWED.putAll(now);
        for (LivingEntity one : now.values()) slow(one, speeds.get(one.getUUID()));
    }

    private static void slow(LivingEntity one, double speed) {
        Tempo.apply(one, TEMPO, speed, SLOW_EVERY * 2);
    }

    private static void unslow(LivingEntity one) {
        Tempo.remove(one, TEMPO);
    }

    /** Shots of the other side stop where they are when they come near, and fall at last. */
    static void hangShots() {
        for (Worn worn : WORN.values()) {
            if (worn.shape != Shape.TIME_GIANT || !(worn.who.level() instanceof ServerLevel sl)) continue;
            for (Projectile shot : Spells.hostileShotsAround(worn.who, sl, middle(worn.who), TIME_REACH)) {
                if (HUNG.size() >= HANG_MOST) break;
                if (HUNG.containsKey(shot.getUUID())) continue;
                HUNG.put(shot.getUUID(), new Hung(shot, sl.getGameTime() + HANG_TICKS));
                shot.getPersistentData().putBoolean(HUNG_TAG, shot.isNoGravity());
            }
        }
        for (Hung hung : List.copyOf(HUNG.values())) {
            Projectile shot = hung.shot;
            boolean lies = hung.fell > 0 && shot.level().getGameTime() > hung.fell + 5 && shot.getDeltaMovement().lengthSqr() < 1e-3;
            if (!shot.isAlive() || lies || hung.fell > 0 && !isNearGiant(shot)) {
                HUNG.remove(shot.getUUID());
                continue;
            }
            if (hung.fell > 0) continue;
            if (shot.level().getGameTime() >= hung.until || !isNearGiant(shot)) letFall(hung);
            else {
                shot.setNoGravity(true);
                shot.setDeltaMovement(hung.creep);
                shot.hurtMarked = true;
            }
        }
    }

    private static void letFall(Hung hung) {
        hung.fell = hung.shot.level().getGameTime();
        if (hung.floats) {                                          // a ball of fire has nowhere to fall: it goes out
            hung.shot.discard();
            return;
        }
        hung.shot.setNoGravity(false);
        hung.shot.setDeltaMovement(Vec3.ZERO);
        hung.shot.hurtMarked = true;
        hung.shot.getPersistentData().remove(HUNG_TAG);
    }

    private static boolean isNearGiant(Projectile shot) {
        for (Worn worn : WORN.values()) {
            if (worn.shape == Shape.TIME_GIANT && worn.who.level() == shot.level() && middle(worn.who).distanceToSqr(shot.position()) <= TIME_REACH * TIME_REACH) return true;
        }
        return false;
    }

    private static Vec3 middle(LivingEntity one) {
        return one.getBoundingBox().getCenter();
    }

    // =========================
    // Moments
    // =========================

    @Override public void serverTick(long time) {
        if (WORN.isEmpty() && SLOWED.isEmpty() && HUNG.isEmpty()) return;
        hangShots();
        if (time % SLOW_EVERY == 0) slowAll();
        if (time % 20 != 0) return;
        for (Worn worn : List.copyOf(WORN.values())) {
            LivingEntity who = worn.who;
            // a giant's form that ended without a word (unloaded), or a player who is no longer what they were
            if (!GiantForm.isGiant(who)) ended(who, GiantForm.Ending.LEFT, worn.shape, (ServerLevel) who.level());
            else if (who.isRemoved()) GiantForm.end(who);
            else if (who instanceof Player && !SecondLaw.isSecondLaw(who, worn.shape.sequence) && !net.lukario.circleofinevitability.status.LentForm.is(who)) end(who);
        }
    }

    @Override public void clearState(Player player) {
        end(player);
    }

    @Override public void leaves(ServerPlayer player) {
        end(player);
        LivingEntity slowed = SLOWED.remove(player.getUUID());
        if (slowed != null) unslow(slowed);
    }

    @Override public void stops() {
        SLOWED.values().forEach(SecondLawForms::unslow);
        SLOWED.clear();
        for (Hung hung : HUNG.values()) if (hung.fell == 0 && hung.shot.isAlive()) letFall(hung);
        HUNG.clear();
        for (Worn worn : List.copyOf(WORN.values())) end(worn.who);
        WORN.clear();
    }

    /** A shot whose chunk was put away while it hung has its weight again. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class HungShots {
        private HungShots() {}

        @SubscribeEvent
        public static void onSecondLawHungShot(EntityJoinLevelEvent event) {
            if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Projectile shot) || !shot.getPersistentData().contains(HUNG_TAG)) return;
            shot.setNoGravity(shot.getPersistentData().getBooleanOr(HUNG_TAG, false));
            shot.getPersistentData().remove(HUNG_TAG);
        }
    }
}
