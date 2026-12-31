package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.GiantForm;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6, Mythical Form: one shape for every Sequence from 4 on. The body is a status/GiantForm (it ends on death, logout and a change of
 * dimension) and the lighter blows a status/ConjuredArmor, so players and Beyonder mobs wear the same.
 *
 *   4  Sea Monster             solid ground is water: sneak to dive, fly through it, and bite whatever you pass. The food bar is empty after it
 *   3  Hydra                   every second one of the heads strikes by itself
 *   2  Angel of Devouring      flies, everything near is drawn in, and no shot arrives
 *   1  Chaos Gastric Juices    swords, arrows and fists sink in and are digested; abilities still hurt
 *   0  Tail Devourer           a ring that eats itself: every 10 seconds it closes, and everyone near is a part of the meal
 *
 * The numbers stand in SHAPES: a change is one line there. Looks: TailDevourerFxHigher.form...
 */
final class TailDevourerForms implements TailDevourerPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int FORM_COST = 12000;

    // =========================
    // The shapes
    // =========================

    /** One shape. ticks 0: until it is ended. cut: the share of all damage that is taken off. size: how many times the body. reach: blocks more. flies: they fly. */
    record Shape(String name, int ticks, float cut, double size, double reach, boolean flies) {}

    /** By Sequence, 0 first. */
    static final Shape[] SHAPES = {
            new Shape("the Tail Devourer", 0, 0.40f, 1.6, 2, false),
            new Shape("Chaos Gastric Juices", 0, 0.25f, 1, 0, false),
            new Shape("the Angel of Devouring", 1200, 0.35f, 1.5, 2, true),
            new Shape("the Hydra", 900, 0.35f, 2, 3, false),
            new Shape("the Sea Monster", 600, 0.50f, 1, 0, false),
    };
    /** What shapeOf says when it wears none. */
    static final int NONE = -1;

    /** A mob keeps it this long, whatever its shape. */
    static final int MOB_TICKS = 400;

    /** Sequence 4: how near it passes, how often one is bitten, and what it feeds. Enemies are seen from inside the ground this far. */
    static final double PASSES = 2.5, FEELS = 24;
    static final float PASS_BITE = 12;
    static final int PASS_EVERY = 20;
    private static final int LOOKS_EVERY = 5, FELT_SHOWN = 15;

    /** Sequence 3: one head strikes so often, this far, this much of what it does in Nine Strikes. */
    static final int HEAD_EVERY = 20;
    static final double HEAD_REACH = 24;
    static final float HEAD_STRENGTH = 0.5f;

    /** Sequence 2: who is drawn in, how fast (blocks a tick), and how near a shot comes before it is gone. */
    static final double DRAWS = 12, SHOTS_END = 4;
    private static final double DRAW_SPEED = 0.35, CLOSE = 2.5;

    /** Sequence 1: what sinks in feeds a point, once for so many ticks. */
    static final int DIGESTS_EVERY = 20;

    /** Sequence 0: how often the ring closes, how far, what it eats of itself, gives back, and takes from others (shares of the whole health). */
    static final int RING_EVERY = 200;
    static final double RING = 32;
    static final float RING_EATS = 0.05f, RING_GIVES = 0.20f, RING_TAKES = 0.05f, RING_TAKES_BOSS = 0.02f;

    private static final double STEP = 0.6, SAFE_FALL = 100;
    /** Flight is given with the form and a moment more. */
    private static final int FLIGHT_MORE = 20;

    private static final String ARMOR = "tail_devourer_form", TIMER = "tail_devourer_form", FLIES = "tail_devourer_form_flies";
    private static final Identifier FALL_ID = Physique.id("tail_devourer_form_fall");

    /** Who wears what: the shape is the Sequence it belongs to. */
    private static final class Worn {
        final LivingEntity who;
        final int shape;
        int age, slot;
        long fed = Long.MIN_VALUE / 2;
        /** Sequence 4: until which age each one has been bitten enough. */
        final Map<UUID, Integer> passed = new HashMap<>();

        Worn(LivingEntity who, int shape) {
            this.who = who;
            this.shape = shape;
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    // =========================
    // Asking about it
    // =========================

    static boolean isIn(@Nullable Entity who) {
        return shapeOf(who) != NONE;
    }

    /** The shape it wears now, by the Sequence it belongs to (4 to 0), or NONE. */
    static int shapeOf(@Nullable Entity who) {
        Worn worn = who == null || WORN.isEmpty() ? null : WORN.get(who.getUUID());
        return worn == null ? NONE : worn.shape;
    }

    /** The shape of its own Sequence. */
    static int ownShape(LivingEntity who) {
        return Math.min(TailDevourer.SEA_MONSTER, TailDevourer.sequenceOf(who));
    }

    // =========================
    // Taking and ending it
    // =========================

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (isIn(player)) {
            end(player);
            return AbilityWheel.Result.FREE;
        }
        if (!take(player, sl)) return TailDevourer.refuse(player, "You cannot change now.");
        Spells.tell(player, Component.literal(switch (shapeOf(player)) {
            case TailDevourer.TAIL_DEVOURER -> "You have found your own tail.";
            case TailDevourer.JUICES -> "You have no shape, and everything else will have none either.";
            case TailDevourer.ANGEL -> "Everything near you falls toward your mouth.";
            case TailDevourer.HYDRA -> "All of your heads look up.";
            default -> "The ground is water. Sneak to dive.";
        } + " Pick it again to be yourself."));
        return AbilityWheel.Result.DONE;
    }

    /** The shape of its own Sequence, without paying: for as long as that lasts, a mob for MOB_TICKS. False: it wears one already, or is dead. */
    static boolean take(LivingEntity who, ServerLevel sl) {
        return take(who, sl, ownShape(who), who instanceof Player ? SHAPES[ownShape(who)].ticks : MOB_TICKS);
    }

    /** This shape (4 to 0) for so many ticks; 0: until it is ended. */
    static boolean take(LivingEntity who, ServerLevel sl, int shape, int ticks) {
        if (!who.isAlive() || isIn(who)) return false;
        Shape form = SHAPES[shape];
        GiantForm body = GiantForm.of(form.size).lasts(ticks).hidesBody().onEnd((one, why) -> ended(one, why, shape));
        if (form.reach > 0) body.reach(form.reach).stepHeight(STEP);
        body.grow(who);
        if (!GiantForm.isGiant(who)) return false;
        WORN.put(who.getUUID(), new Worn(who, shape));
        ConjuredArmor.of(ARMOR).cut(form.cut).wear(who);
        if (who instanceof ServerPlayer player) {
            if (form.flies) fly(player, ticks);
            if (ticks > 0) HudTimer.show(player, TIMER, "Mythical Form", ticks, TailDevourerFx.WINE & 0xFFFFFF);
        }
        TailDevourerFxHigher.formBegins(who, sl, shape);
        return true;
    }

    static void end(LivingEntity who) {
        if (isIn(who)) GiantForm.end(who);
    }

    private static void ended(LivingEntity who, GiantForm.Ending why, int shape) {
        if (WORN.remove(who.getUUID()) == null) return;
        ConjuredArmor.takeOff(who, ARMOR);
        if (who instanceof ServerPlayer player) {
            HudTimer.hide(player, TIMER);
            if (SHAPES[shape].flies) land(player);
            if (shape == TailDevourer.SEA_MONSTER) {
                TailDevourerSeaMonster.stopSwimming(player);
                boolean itsTime = why == GiantForm.Ending.TIME || why == GiantForm.Ending.ENDED;
                if (itsTime && player.isAlive()) TailDevourerHunger.pay(player, player.getFoodData().getFoodLevel());      // all it had: the bar is empty
            }
        }
        if (who.level() instanceof ServerLevel sl) TailDevourerFxHigher.formEnds(who, sl, shape);
    }

    /** The hover text: what it is at their Sequence. */
    static String description(@Nullable ServerPlayer player) {
        int shape = player == null ? TailDevourer.SEA_MONSTER : ownShape(player);
        Shape form = SHAPES[shape];
        String lasts = form.ticks > 0 ? " for " + form.ticks / 20 + " seconds" : " until you end it";
        return "Become " + form.name + lasts + ": " + switch (shape) {
            case TailDevourer.TAIL_DEVOURER -> "every " + RING_EVERY / 20 + " seconds you bite your own tail. It eats " + percent(RING_EATS) + " of your health, gives back " + percent(RING_GIVES)
                    + ", and takes " + percent(RING_TAKES) + " from every enemy within " + (int) RING + " blocks (bosses lose " + percent(RING_TAKES_BOSS) + ").";
            case TailDevourer.JUICES -> "swords, arrows and fists sink into you and are digested. Abilities still hurt.";
            case TailDevourer.ANGEL -> "you fly, everything within " + (int) DRAWS + " blocks is drawn to you, and shots never arrive.";
            case TailDevourer.HYDRA -> "every second one of your heads strikes an enemy within " + (int) HEAD_REACH + " blocks by itself, half as hard as in Nine Strikes.";
            default -> "you swim through solid ground (sneak to dive) and bite whatever you pass. Your food bar is empty afterwards.";
        } + " You take " + percent(form.cut) + " less damage. Pick it again to end it.";
    }

    private static String percent(float share) {
        return Math.round(share * 100) + "%";
    }

    // =========================
    // The air
    // =========================

    private static void fly(ServerPlayer player, int ticks) {
        Flight.grant(player, ticks + FLIGHT_MORE);
        Physique.keep(player, Attributes.SAFE_FALL_DISTANCE, FALL_ID, SAFE_FALL, AttributeModifier.Operation.ADD_VALUE, true);
        player.getPersistentData().putBoolean(FLIES, true);
    }

    private static void land(ServerPlayer player) {
        player.getPersistentData().remove(FLIES);
        Flight.end(player);
        Physique.remove(player, Attributes.SAFE_FALL_DISTANCE, FALL_ID);
    }

    // =========================
    // While it lasts
    // =========================

    @Override public void serverTick(long time) {
        if (WORN.isEmpty()) return;
        for (Worn worn : List.copyOf(WORN.values())) {
            LivingEntity who = worn.who;
            if (!GiantForm.isGiant(who)) ended(who, GiantForm.Ending.LEFT, worn.shape);            // it ended without a word: unloaded
            else if (who.isRemoved() || who instanceof Player && !TailDevourer.isTailDevourer(who, worn.shape) && !net.lukario.circleofinevitability.status.LentForm.is(who)) GiantForm.end(who);
            else if (who.level() instanceof ServerLevel sl) beat(worn, sl);
        }
    }

    private static void beat(Worn worn, ServerLevel sl) {
        worn.age++;
        LivingEntity who = worn.who;
        TailDevourerFxHigher.formBeats(who, sl, worn.shape, worn.age);
        switch (worn.shape) {
            case TailDevourer.SEA_MONSTER -> {
                if (who instanceof ServerPlayer player) TailDevourerSeaMonster.swim(player, sl);
                if (worn.age % LOOKS_EVERY == 0) passes(worn, sl);
            }
            case TailDevourer.HYDRA -> {
                if (worn.age % HEAD_EVERY == 0) headStrikes(worn, sl);
            }
            case TailDevourer.ANGEL -> drawIn(who, sl);
            case TailDevourer.TAIL_DEVOURER -> {
                if (worn.age % RING_EVERY == 0) ringCloses(who, sl);
            }
            default -> {}
        }
    }

    /** Whoever this one would bite: a mob its enemies, a player everything that is not a friend. */
    private static List<LivingEntity> prey(LivingEntity who, ServerLevel sl, double radius) {
        Vec3 at = who.getBoundingBox().getCenter();
        return who instanceof Mob mob ? MobSpells.enemiesAround(mob, sl, at, radius) : Spells.enemiesAround(who, sl, at, radius);
    }

    /** Only those who mean harm: what goes off by itself leaves the sheep alone. */
    static List<LivingEntity> foes(LivingEntity who, ServerLevel sl, double radius) {
        if (!(who instanceof Player player)) return prey(who, sl, radius);
        List<LivingEntity> all = Spells.foesAround(player, sl, who.position(), radius);
        all.removeIf(one -> !Spells.isEnemy(player, one));                  // friends, marionettes, whoever hides
        return all;
    }

    // =========================
    // 4: Sea Monster
    // =========================

    /** Everything it touches on its way is bitten, once a second each. From inside the ground they feel who walks above. */
    private static void passes(Worn worn, ServerLevel sl) {
        LivingEntity who = worn.who;
        if (who instanceof ServerPlayer player && TailDevourerSeaMonster.isInGround(player))
            for (LivingEntity one : foes(player, sl, FEELS)) EntitySight.show(player, one, FELT_SHOWN);
        for (LivingEntity one : prey(who, sl, PASSES)) {
            if (worn.age < worn.passed.getOrDefault(one.getUUID(), 0)) continue;
            worn.passed.put(one.getUUID(), worn.age + PASS_EVERY);
            passBite(who, one, sl);
        }
    }

    static void passBite(LivingEntity who, LivingEntity one, ServerLevel sl) {
        TailDevourerFx.bite(who, one, sl);
        Spells.strike(who, one, PASS_BITE * TailDevourer.might(who, TailDevourer.SEA_MONSTER));
        TailDevourerHunger.feed(who, 1);
        TailDevourerGlutton.bitten(who, one, sl);
    }

    // =========================
    // 3: Hydra
    // =========================

    /** The next head in the row that is there strikes the nearest enemy it can see. */
    private static void headStrikes(Worn worn, ServerLevel sl) {
        LivingEntity who = worn.who;
        if (Root.has(who, RootRestriction.ATTACK)) return;
        List<LivingEntity> near = new ArrayList<>(foes(who, sl, TailDevourer.reach(who, HEAD_REACH)));
        near.removeIf(one -> !who.hasLineOfSight(one));
        LivingEntity nearest = Spells.nearest(near, who);
        if (nearest == null) return;
        for (int tried = 0; tried < 9; tried++) {
            int slot = worn.slot++ % 9;
            if (TailDevourerHydra.strikeWith(who, nearest, sl, slot, HEAD_STRENGTH)) return;
        }
    }

    // =========================
    // 2: Angel of Devouring
    // =========================

    static void drawIn(LivingEntity who, ServerLevel sl) {
        Vec3 mouth = who.getBoundingBox().getCenter();
        for (LivingEntity one : foes(who, sl, DRAWS)) if (one.distanceTo(who) > CLOSE + who.getBbWidth() / 2) Spells.pull(one, mouth, DRAW_SPEED, 0);
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, who.getBoundingBox().inflate(DRAWS))) {
            Vec3 way = mouth.subtract(item.position());
            if (way.lengthSqr() > 1) item.setDeltaMovement(way.normalize().scale(DRAW_SPEED));
        }
        for (Projectile shot : Spells.hostileShotsAround(who, sl, mouth, SHOTS_END + who.getBbWidth() / 2)) {
            TailDevourerFxHigher.swallowed(who, sl, shot.position(), TailDevourerFx.WINE);
            Maw.takeOut(shot);
        }
    }

    // =========================
    // 0: Tail Devourer
    // =========================

    /** One turn of the ring: it eats a piece of itself, is whole again, and everyone near was part of the meal. */
    static void ringCloses(LivingEntity who, ServerLevel sl) {
        TailDevourerFxHigher.ringCloses(who, sl, RING);
        float whole = who.getMaxHealth();
        who.setHealth(Math.max(Math.min(1, who.getHealth()), who.getHealth() - whole * RING_EATS));
        for (LivingEntity one : foes(who, sl, RING)) Spells.strikeTrue(who, one, one.getMaxHealth() * (Spells.isBoss(one) ? RING_TAKES_BOSS : RING_TAKES));
        Healing.apply(who, who, whole * RING_GIVES);
    }

    // =========================
    // Moments
    // =========================

    @Override public boolean attacked(LivingAttackEvent event) {
        int shape = shapeOf(event.getEntity());
        if (shape == NONE) return false;
        DamageSource source = event.getSource();
        if (source.is(DamageTypes.IN_WALL)) return true;                    // a body that grew into the ceiling
        if (shape == TailDevourer.ANGEL) return source.is(DamageTypeTags.IS_PROJECTILE);
        return shape == TailDevourer.JUICES && sinksIn(event.getEntity(), source);
    }

    /** Sequence 1: whatever no power stands behind goes in and is food. */
    private static boolean sinksIn(LivingEntity who, DamageSource source) {
        if (Spells.isSpellHit(who) || !Spells.isMelee(source, who) && !source.is(DamageTypeTags.IS_PROJECTILE)) return false;
        Worn worn = WORN.get(who.getUUID());
        if (!(who.level() instanceof ServerLevel sl) || worn == null || sl.getGameTime() - worn.fed < DIGESTS_EVERY) return true;
        worn.fed = sl.getGameTime();
        Vec3 from = source.getSourcePosition();
        TailDevourerFxHigher.swallowed(who, sl, from == null ? who.position() : from, TailDevourerFx.WINE);
        TailDevourerHunger.feed(who, 1);
        return true;
    }

    /** After a crash the flight that belonged to a form is still saved with them: it goes. */
    @Override public void clearState(Player player) {
        end(player);
        if (player instanceof ServerPlayer one && one.getPersistentData().contains(FLIES)) land(one);
    }

    @Override public void leaves(ServerPlayer player) {
        end(player);
    }

    @Override public void stops() {
        for (Worn worn : List.copyOf(WORN.values())) end(worn.who);
        WORN.clear();
    }
}
