package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.GiantForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6, Mythical Form: one shape for every Sequence from 4 on. The body is a status/GiantForm (it ends on death, logout and a change of
 * dimension), the lighter blows a status/ConjuredArmor, so players and Beyonder mobs wear the same.
 *
 *   4  the Unfinished Mother    flies, and every 4 seconds a seed falls on the nearest enemy
 *   3  the Divine Mother        the same, and what hits them feeds their little god twice as well (PrimogenitorConception asks current(...))
 *   2  the Supreme              friends near take less, the ground breaks under their steps, no blow takes more than a tenth (PrimogenitorDivinity)
 *   1  the Valley God           an oak: they stand still. Roots strike, friends in the shade heal, fruit falls and is a child
 *   0  the Chaos Primogenitor   floats, whatever strikes them is born (PrimogenitorSin.bear), and it turns over in its sleep
 *
 * The numbers stand in SHAPES: a change is one line there. The oak's body is only the foot of its trunk, so that its eyes are near enough to
 * the ground to cast from, and the view from behind stands far enough away to see all of it. Looks: PrimogenitorFxForms.
 */
final class PrimogenitorForms implements PrimogenitorPart {

    // =========================
    // The shapes
    // =========================

    /**
     * One shape. ticks 0: until it is ended. cut: the share of all damage that is taken off. height: how tall the body is that is struck and looks
     * around (blocks). camera: how much farther away the view from behind is (times the size of the body). fly: how fast (0.05 is the game's own; 0: not at all).
     */
    record Shape(String name, int ticks, float cut, double height, double camera, float fly) {}

    /** By Sequence, 0 first. */
    static final Shape[] SHAPES = {
            new Shape("the Chaos Primogenitor", 0, 0, 12, 0, 0.03f),
            new Shape("the Valley God", 0, 0, 9, 4, 0),
            new Shape("the Supreme", 1200, 0, 12, 0, 0),
            new Shape("the Divine Mother", 900, 0.40f, 8, 0, 0.05f),
            new Shape("the Unfinished Mother", 600, 0.40f, 8, 0, 0.05f),
    };
    /** What current says when it wears none. */
    static final int NONE = -1;

    /** A mob keeps it this long, whatever its shape. */
    static final int MOB_TICKS = 400;

    /** Sequences 4 and 3: how often a seed falls, and how far. */
    static final int SEED_EVERY = 80;
    static final double SEED_REACH = 24;

    /** Sequence 2: whom the raised arms cover, how much less they take, and the most one blow takes of the whole health. */
    static final double COVERS = 24;
    static final float COVERED_CUT = 0.40f, SUPREME_MOST = 0.10f;
    /** A step is so many blocks long, never quicker than so many ticks, and breaks the ground this far for so much. */
    static final double STRIDE = 3.5, STEP_REACH = 5;
    static final int STEP_EVERY = 8;
    static final float STEP_DAMAGE = 20;

    /** Sequence 1: the roots. */
    static final int ROOTS_EVERY = 40, ROOTS_AT_ONCE = 3;
    static final double ROOTS_REACH = 48;
    static final float ROOTS_DAMAGE = 30;
    /** The shade: this far, this much health a second. */
    static final double SHADE = 16;
    static final float SHADE_HEALS = 2;
    /** The fruit: how often, and how far from the trunk it falls. */
    static final int FRUIT_EVERY = 100;
    private static final double FRUIT_NEAR = 4, FRUIT_FAR = 10;
    /** An oak needs ground under it, no farther down than this. */
    private static final int GROUND_WITHIN = 4;

    /** Sequence 0: it turns over in its sleep. */
    static final int TURNS_EVERY = 200;
    static final double TURNS_REACH = 32;
    static final float TURN_TAKES = 0.05f, TURN_TAKES_BOSS = 0.02f;
    /** Whoever was near does not know them again for so long, unless this close. */
    static final int FORGETS = 60;
    private static final double REMEMBERS_WITHIN = 3;

    /** For each time its own size on top: so much more reach and step (blocks). The eyes of a giant are far from the ground. */
    private static final double REACH_PER_SIZE = 1.7, STEP_PER_SIZE = 0.6, SAFE_FALL = 100;
    private static final float NORMAL_FLIGHT = 0.05f, NORMAL_WALK = 0.1f;
    /** Flight that lasts until the form is ended is given an hour at a time. */
    private static final int LONG_FLIGHT = 72000, LONG_FLIGHT_RENEW = 1200, FLIGHT_MORE = 20;

    private static final String ARMOR = "chaos_primogenitor_form", COVER = "chaos_primogenitor_supreme", TIMER = "chaos_primogenitor_form";
    /** On a player, so that a crash leaves neither the flight nor the roots of a form behind. */
    private static final String FLIES = "chaos_primogenitor_form_flies", ROOTED = "chaos_primogenitor_form_rooted";
    private static final Identifier FALL = Physique.id("chaos_primogenitor_form_fall"), STILL = Physique.id("chaos_primogenitor_form_still"), VIEW = Physique.id("chaos_primogenitor_form_view");

    // =========================
    // What the fruit of the oak is
    // =========================

    /** One that can fall: its creature, and the health and damage the child is made after (it has three quarters of it when it is grown). */
    record Fruit(EntityType<? extends Mob> type, double health, double damage) {}

    /** To add a fruit: one line. It needs a creature that can strike, and no more than 150 health (that would be a boss, and three Thornlings). */
    static final List<Fruit> FRUIT = List.of(new Fruit(EntityTypes.WOLF, 100, 16), new Fruit(EntityTypes.SPIDER, 120, 16), new Fruit(EntityTypes.POLAR_BEAR, 150, 24), new Fruit(EntityTypes.PANDA, 150, 20));

    // =========================
    // Who wears what
    // =========================

    private static final class Worn {
        final LivingEntity who;
        final int shape;
        int age, stepped;
        Vec3 foot;

        Worn(LivingEntity who, int shape) {
            this.who = who;
            this.shape = shape;
            this.foot = who.position();
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    /** Which form they wear now: 4 to 0, or -1. */
    static int current(@Nullable LivingEntity one) {
        Worn worn = one == null || WORN.isEmpty() ? null : WORN.get(one.getUUID());
        return worn == null ? NONE : worn.shape;
    }

    static boolean isIn(@Nullable LivingEntity one) { return current(one) != NONE; }

    /** The form of its own Sequence. */
    static int own(LivingEntity one) { return Math.min(ChaosPrimogenitor.MADAME, ChaosPrimogenitor.sequenceOf(one)); }

    // =========================
    // Taking and ending it
    // =========================

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (isIn(player)) {
            end(player);
            return AbilityWheel.Result.FREE;
        }
        String why = lacks(player, sl, own(player));
        if (!why.isEmpty()) return ChaosPrimogenitor.refuse(player, why);
        if (!take(player, sl)) return ChaosPrimogenitor.refuse(player, "You cannot change now.");
        Spells.tell(player, Component.literal(switch (current(player)) {
            case ChaosPrimogenitor.PRIMOGENITOR -> "You sleep, and everything is dreamt by you.";
            case ChaosPrimogenitor.VALLEY_GOD -> "You take root. Look from behind to see all of yourself.";
            case ChaosPrimogenitor.SUPREME -> "You raise your arms, and hold up the sky.";
            case ChaosPrimogenitor.MOTHER -> "You are whole.";
            default -> "One half of you is not there yet.";
        } + " Pick it again to be yourself."));
        return AbilityWheel.Result.DONE;
    }

    /** Why it cannot stand here in that shape, or "". */
    private static String lacks(LivingEntity who, ServerLevel sl, int shape) {
        if (shape != ChaosPrimogenitor.VALLEY_GOD) return "";
        for (int down = 0; down <= GROUND_WITHIN; down++) {
            BlockPos pos = BlockPos.containing(who.getX(), who.getY() - 0.1 - down, who.getZ());
            if (!sl.getBlockState(pos).getCollisionShape(sl, pos).isEmpty()) return "";
        }
        return "There is no ground for your roots here.";
    }

    /** The form of its own Sequence, without paying: for as long as that lasts, a mob for MOB_TICKS. False: it wears one already, or cannot now. */
    static boolean take(LivingEntity who, ServerLevel sl) {
        int shape = own(who);
        return take(who, sl, shape, who instanceof Player ? SHAPES[shape].ticks : MOB_TICKS);
    }

    /** This form (4 to 0) for so many ticks; 0: until it is ended. */
    static boolean take(LivingEntity who, ServerLevel sl, int shape, int ticks) {
        if (!who.isAlive() || isIn(who) || !lacks(who, sl, shape).isEmpty()) return false;
        Shape form = SHAPES[shape];
        double size = size(who, form.height);
        GiantForm.of(size).reach(REACH_PER_SIZE * (size - 1)).stepHeight(STEP_PER_SIZE * (size - 1)).lasts(ticks).hidesBody()
                .onEnd((one, why) -> ended(one, shape)).grow(who);
        if (!GiantForm.isGiant(who)) return false;
        WORN.put(who.getUUID(), new Worn(who, shape));
        Physique.keep(who, Attributes.SAFE_FALL_DISTANCE, FALL, SAFE_FALL, Operation.ADD_VALUE, true);
        Physique.keep(who, Attributes.CAMERA_DISTANCE, VIEW, form.camera, Operation.ADD_VALUE, form.camera > 0);
        if (form.cut > 0) ConjuredArmor.of(ARMOR).cut(form.cut).wear(who);
        if (shape == ChaosPrimogenitor.VALLEY_GOD) takeRoot(who);
        if (who instanceof ServerPlayer player) {
            if (form.fly > 0) fly(player, form.fly, ticks);
            if (ticks > 0) HudTimer.show(player, TIMER, "Mythical Form", ticks, PrimogenitorFx.LIGHT);
        }
        PrimogenitorFxForms.becomes(who, sl, shape);
        return true;
    }

    /** How many times its own size it is then. A creature that is wider than tall stays narrow enough to move. */
    private static double size(LivingEntity who, double height) {
        EntityDimensions body = who.getDimensions(Pose.STANDING);
        double grown = GiantForm.scale(who);
        return Math.max(1, Math.min(height / (body.height() / grown), height / 2 / (body.width() / grown)));
    }

    static void end(LivingEntity who) {
        if (isIn(who)) GiantForm.end(who);
    }

    private static void ended(LivingEntity who, int shape) {
        if (WORN.remove(who.getUUID()) == null) return;
        ConjuredArmor.takeOff(who, ARMOR);
        Physique.remove(who, Attributes.SAFE_FALL_DISTANCE, FALL);
        Physique.remove(who, Attributes.CAMERA_DISTANCE, VIEW);
        if (shape == ChaosPrimogenitor.VALLEY_GOD) upRoot(who);
        if (who instanceof ServerPlayer player) {
            HudTimer.hide(player, TIMER);
            if (SHAPES[shape].fly > 0) land(player);
        }
        if (who.level() instanceof ServerLevel sl) PrimogenitorFxForms.formEnds(who, sl, shape);
    }

    /** The hover text of the wheel: which form is theirs at this Sequence. */
    static String description(@Nullable ServerPlayer player) {
        int shape = player == null ? ChaosPrimogenitor.MADAME : own(player);
        Shape form = SHAPES[shape];
        String seeds = "you fly, take " + percent(form.cut) + " less damage, and every " + SEED_EVERY / 20 + " seconds a seed falls on the nearest enemy, for free";
        return "Become " + form.name + (form.ticks > 0 ? " for " + form.ticks / 20 + " seconds" : " until you end it") + ": " + switch (shape) {
            case ChaosPrimogenitor.PRIMOGENITOR -> "asleep in a shell of stars, you float, and whatever strikes you is born instead. Every " + TURNS_EVERY / 20 + " seconds you turn over: every enemy within "
                    + (int) TURNS_REACH + " blocks loses " + percent(TURN_TAKES) + " of its health (bosses " + percent(TURN_TAKES_BOSS) + ") and forgets what it was doing.";
            case ChaosPrimogenitor.VALLEY_GOD -> "an oak of 40 blocks. You stand still. Every " + ROOTS_EVERY / 20 + " seconds roots strike " + ROOTS_AT_ONCE + " enemies within " + (int) ROOTS_REACH + " blocks for "
                    + strength(player, ROOTS_DAMAGE, shape) + ", friends in your shade heal, and every " + FRUIT_EVERY / 20 + " seconds a fruit falls and is a child.";
            case ChaosPrimogenitor.SUPREME -> "16 blocks of pale stone. Friends within " + (int) COVERS + " blocks take " + percent(COVERED_CUT) + " less damage, no blow takes more than " + percent(SUPREME_MOST)
                    + " of your health, and the ground breaks under your steps for " + strength(player, STEP_DAMAGE, shape) + ".";
            case ChaosPrimogenitor.MOTHER -> seeds + ". Whatever hits you feeds your little god twice as well.";
            default -> seeds + ".";
        } + " Pick it again to end it.";
    }

    private static String percent(float share) { return Math.round(share * 100) + "%"; }

    private static int strength(@Nullable ServerPlayer player, float damage, int sequence) {
        return Math.round(damage * (player == null ? 1 : ChaosPrimogenitor.might(player, sequence)));
    }

    // =========================
    // In the air, and in the ground
    // =========================

    private static void fly(ServerPlayer player, float speed, int ticks) {
        player.getPersistentData().putBoolean(FLIES, true);
        Flight.grant(player, ticks > 0 ? ticks + FLIGHT_MORE : LONG_FLIGHT);
        flySpeed(player, speed);
    }

    private static void land(ServerPlayer player) {
        player.getPersistentData().remove(FLIES);
        Flight.end(player);
        flySpeed(player, NORMAL_FLIGHT);
    }

    private static void flySpeed(Player player, float speed) {
        if (player.getAbilities().getFlyingSpeed() == speed) return;
        player.getAbilities().setFlyingSpeed(speed);
        player.onUpdateAbilities();
    }

    /** It stands still, whatever pushes. It is no root (root/Root): nothing sets it free but itself, and it can do everything else. */
    private static void takeRoot(LivingEntity who) {
        still(who, Attributes.MOVEMENT_SPEED, -1, true);
        still(who, Attributes.JUMP_STRENGTH, -1, true);
        still(who, Attributes.KNOCKBACK_RESISTANCE, 1, true);
        if (!(who instanceof ServerPlayer player)) return;
        player.getPersistentData().putBoolean(ROOTED, true);
        walkSpeed(player, 0);
    }

    private static void upRoot(LivingEntity who) {
        still(who, Attributes.MOVEMENT_SPEED, 0, false);
        still(who, Attributes.JUMP_STRENGTH, 0, false);
        still(who, Attributes.KNOCKBACK_RESISTANCE, 0, false);
        if (!(who instanceof ServerPlayer player)) return;
        player.getPersistentData().remove(ROOTED);
        walkSpeed(player, NORMAL_WALK);
    }

    private static void still(LivingEntity who, Holder<Attribute> attribute, double amount, boolean on) {
        Physique.keep(who, attribute, STILL, amount, amount < 0 ? Operation.ADD_MULTIPLIED_TOTAL : Operation.ADD_VALUE, on);
    }

    /** What the game measures their speed against for the width of the view: without this an oak would look through a telescope. */
    private static void walkSpeed(Player player, float speed) {
        if (player.getAbilities().getWalkingSpeed() == speed) return;
        player.getAbilities().setWalkingSpeed(speed);
        player.onUpdateAbilities();
    }

    /** No wings carry an oak, and no water. */
    private static void stand(LivingEntity who) {
        if (who instanceof Player player && player.getAbilities().flying) {
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
        }
        Vec3 way = who.getDeltaMovement();
        if (way.horizontalDistanceSqr() < 0.0001) return;
        who.setDeltaMovement(0, Math.min(way.y, 0), 0);
        who.hurtMarked = true;
    }

    // =========================
    // While it lasts
    // =========================

    @Override public void setUp() {
        Spells.addMoveImmunity(one -> current(one) == ChaosPrimogenitor.VALLEY_GOD);
    }

    @Override public void serverTick(long time) {
        if (WORN.isEmpty()) return;
        for (Worn worn : List.copyOf(WORN.values())) {
            LivingEntity who = worn.who;
            if (!GiantForm.isGiant(who)) ended(who, worn.shape);                    // it ended without a word: unloaded
            else if (who.isRemoved() || who instanceof Player && !ChaosPrimogenitor.isPrimogenitor(who, worn.shape) && !net.lukario.circleofinevitability.status.LentForm.is(who)) GiantForm.end(who);
            else if (who.level() instanceof ServerLevel sl) beat(worn, sl);
        }
    }

    private static void beat(Worn worn, ServerLevel sl) {
        LivingEntity who = worn.who;
        int age = ++worn.age;
        PrimogenitorFxForms.form(who, sl, worn.shape, age);
        if (who instanceof ServerPlayer player && SHAPES[worn.shape].fly > 0 && SHAPES[worn.shape].ticks == 0 && Flight.ticksLeft(player) < LONG_FLIGHT_RENEW) Flight.grant(player, LONG_FLIGHT);
        switch (worn.shape) {
            case ChaosPrimogenitor.MADAME, ChaosPrimogenitor.MOTHER -> {
                if (age % SEED_EVERY == 0) dropSeed(who, sl);
            }
            case ChaosPrimogenitor.SUPREME -> {
                if (age % 20 == 1) cover(who, sl);
                walk(worn, sl);
            }
            case ChaosPrimogenitor.VALLEY_GOD -> {
                stand(who);
                if (age % 20 == 0) shade(who, sl);
                if (age % ROOTS_EVERY == 0) rootsStrike(who, sl);
                if (age % FRUIT_EVERY == 0) fruitFalls(who, sl);
            }
            default -> {
                if (age % TURNS_EVERY == 0) turnOver(who, sl);
            }
        }
    }

    /** Only those who mean harm, the nearest first: what goes off by itself leaves the sheep alone. */
    static List<LivingEntity> foes(LivingEntity who, ServerLevel sl, Vec3 at, double radius) {
        List<LivingEntity> all = who instanceof Player player ? Spells.foesAround(player, sl, at, radius) : who instanceof Mob mob ? MobSpells.enemiesAround(mob, sl, at, radius) : List.of();
        return all.stream().filter(one -> !(who instanceof Player) || Spells.isEnemy(who, one)).sorted(Comparator.comparingDouble(one -> one.distanceToSqr(at))).toList();
    }

    private static List<LivingEntity> friends(LivingEntity who, ServerLevel sl, double radius) {
        List<LivingEntity> all = who instanceof Mob mob ? MobSpells.friendsAround(mob, sl, who.position(), radius) : Spells.alliesAround(who, sl, who.position(), radius);
        return all.stream().filter(one -> one != who && one.isAlive()).toList();
    }

    // =========================
    // 4 and 3: the Mothers
    // =========================

    /** A seed for the nearest enemy that can carry one. Whom it fell on, or null. */
    static @Nullable LivingEntity dropSeed(LivingEntity who, ServerLevel sl) {
        for (LivingEntity one : foes(who, sl, who.position(), SEED_REACH)) {
            if (PrimogenitorSeeds.plant(who, one) == null) continue;
            PrimogenitorFxForms.seedFalls(who, one, sl);
            return one;
        }
        return null;
    }

    // =========================
    // 2: the Supreme
    // =========================

    /** Under the raised arms. */
    static void cover(LivingEntity who, ServerLevel sl) {
        for (LivingEntity one : friends(who, sl, COVERS)) ConjuredArmor.of(COVER).cut(COVERED_CUT).lasts(30).wear(one);
    }

    private static void walk(Worn worn, ServerLevel sl) {
        LivingEntity who = worn.who;
        if (!who.onGround() || worn.age - worn.stepped < STEP_EVERY || who.position().subtract(worn.foot).horizontalDistance() < STRIDE) return;
        worn.foot = who.position();
        worn.stepped = worn.age;
        step(who, sl);
    }

    /** One step: the ground breaks around it. */
    static void step(LivingEntity who, ServerLevel sl) {
        PrimogenitorFx.spreading(sl, PrimogenitorFx.ROUND_SMOKE.color(PrimogenitorFx.tint(200, PrimogenitorFx.DUST)).width(1).lifetime(14), who.position(), 1, STEP_REACH);
        PrimogenitorFx.play(sl, who.position(), "supreme_step", 1.2f, 1);
        for (LivingEntity one : foes(who, sl, who.position(), STEP_REACH)) ChaosPrimogenitor.strike(who, one, STEP_DAMAGE * ChaosPrimogenitor.might(who, ChaosPrimogenitor.SUPREME));
    }

    // =========================
    // 1: the Valley God
    // =========================

    static void rootsStrike(LivingEntity who, ServerLevel sl) {
        List<LivingEntity> foes = foes(who, sl, who.position(), ROOTS_REACH);
        for (LivingEntity one : foes.subList(0, Math.min(ROOTS_AT_ONCE, foes.size()))) {
            PrimogenitorFx.claws(sl, PrimogenitorFx.floor(sl, one.position()), one.position().subtract(who.position()), Math.clamp(one.getBbHeight() * 1.3f, 1.5f, 6), 24, 0);
            ChaosPrimogenitor.strike(who, one, ROOTS_DAMAGE * ChaosPrimogenitor.might(who, ChaosPrimogenitor.VALLEY_GOD));
        }
    }

    static void shade(LivingEntity who, ServerLevel sl) {
        for (LivingEntity one : friends(who, sl, SHADE)) if (one.getHealth() < one.getMaxHealth()) Support.heal(who, one, SHADE_HEALS);
    }

    /** A fruit comes down and is a child, if there is room for one more. */
    static @Nullable Mob fruitFalls(LivingEntity who, ServerLevel sl) {
        if (PrimogenitorChildren.taken(who) >= PrimogenitorChildren.room(who)) return null;
        Fruit fruit = FRUIT.get(who.getRandom().nextInt(FRUIT.size()));
        Mob model = fruit.type.create(sl, EntitySpawnReason.MOB_SUMMONED);              // never put into the world: the child takes after it
        if (model == null) return null;
        shape(model, Attributes.MAX_HEALTH, fruit.health);
        shape(model, Attributes.ATTACK_DAMAGE, fruit.damage);
        Vec3 way = Vec3.directionFromRotation(0, who.getRandom().nextFloat() * 360);
        Vec3 spot = Spells.freeSpotNear(model, sl, who.position(), way, FRUIT_NEAR + who.getRandom().nextDouble() * (FRUIT_FAR - FRUIT_NEAR));
        return PrimogenitorChildren.born(who, model, sl, spot == null ? who.position() : spot);
    }

    private static void shape(Mob model, Holder<Attribute> attribute, double value) {
        if (model.getAttribute(attribute) != null) model.getAttribute(attribute).setBaseValue(value);
    }

    // =========================
    // 0: the Chaos Primogenitor
    // =========================

    /** It turns over in its sleep. */
    static void turnOver(LivingEntity who, ServerLevel sl) {
        PrimogenitorFx.spreading(sl, PrimogenitorFx.ROUND_LIGHT.color(PrimogenitorFx.tint(220, PrimogenitorFx.LIGHT)).width(1.4f).lifetime(24), who.position(), 6, TURNS_REACH);
        for (LivingEntity one : foes(who, sl, who.position(), TURNS_REACH)) {
            float before = one.getHealth();
            Spells.strikeTrue(who, one, one.getMaxHealth() * (Spells.isBoss(one) ? TURN_TAKES_BOSS : TURN_TAKES));
            PrimogenitorLife.taken(who, one, before - one.getHealth());
            if (one.isAlive()) forget(one, who, sl);
        }
    }

    /** What it was doing: a drawn bow, a power that was wound up, and whom it was after. */
    private static void forget(LivingEntity one, LivingEntity who, ServerLevel sl) {
        Intentions.breakOff(one, sl, 0);
        if (!(one instanceof Mob mob)) return;
        LoseTrack.forget(mob, who);
        LoseTrack.ignore(mob, who, FORGETS, REMEMBERS_WITHIN);
        mob.setTarget(null);
        mob.getNavigation().stop();
    }

    // =========================
    // Moments
    // =========================

    @Override public boolean attacked(LivingAttackEvent event) {
        LivingEntity who = event.getEntity();
        int shape = current(who);
        if (shape == NONE) return false;
        if (event.getSource().is(DamageTypes.IN_WALL)) return true;                    // a body that grew into the ceiling
        return shape == ChaosPrimogenitor.PRIMOGENITOR && who.level() instanceof ServerLevel sl && PrimogenitorSin.bear(who, event, sl);
    }

    /** After a crash the flight and the stillness that belonged to a form are still saved with them: they go. */
    @Override public void clearState(Player player) {
        end(player);
        if (!(player instanceof ServerPlayer one)) return;
        if (one.getPersistentData().contains(FLIES)) land(one);
        if (one.getPersistentData().contains(ROOTED)) {
            upRoot(one);
            one.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(NORMAL_WALK);      // the game sets it from the saved walking speed as they join
        }
    }

    @Override public void leaves(ServerPlayer player) { end(player); }

    @Override public void stops() {
        for (Worn worn : List.copyOf(WORN.values())) end(worn.who);
        WORN.clear();
    }
}
