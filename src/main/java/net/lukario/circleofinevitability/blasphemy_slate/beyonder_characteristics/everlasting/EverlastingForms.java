package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.item.armor.TentacleCombat;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.ConjuredArmor;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Glide;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 6, the Mythical Form: one shape for every Sequence from 4 on. The body is a status/GiantForm (it ends on death, logout and a change of
 * dimension), the lighter blows a status/ConjuredArmor, so players and Beyonder mobs wear the same.
 *
 *   4  The Unfinished Thought   a cracked marble thinker whose voice leaks out. One Raving a second, corruption at the end
 *   3  The Envoy                robes of sealed letters: flies slowly, and glides fast while sprinting in the air
 *   2  The Attendant            a black robe: flies, and a tentacle seizes the nearest enemy every 2 seconds
 *   1  Voice of the Heart       no form at all: nobody sees it, mobs notice it only up close or when it strikes. Flies
 *   0  Everlasting              a towering empty robe, heard everywhere near. Flies
 *
 * In every shape its voice sinks into the enemies that hear it, once a second. The looks (what the body is covered with, too) are
 * EverlastingFxHigher.form...; the numbers stand in the table SHAPES: a change is one line there.
 */
final class EverlastingForms implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int FORM_COST = 12000;

    // =========================
    // The shapes
    // =========================

    /**
     * One shape. ticks 0: until it is ended. cut: the share of all damage that is taken off. range, resonance: who hears the voice that leaks out,
     * and how deep it sinks each second. fly: how fast it flies (0.05 is the game's own; 0: not at all). hides: the player's body is not drawn.
     */
    record Shape(String name, int ticks, float cut, double range, float resonance, float fly, double size, boolean hides) {}

    /** By Sequence, 0 first. */
    static final Shape[] SHAPES = {
            new Shape("Everlasting", 0, 0.40f, 32, 10, 0.05f, 1.6, true),
            new Shape("the Voice of the Heart", 0, 0.40f, 12, 5, 0.05f, 1, false),
            new Shape("the Attendant", 1200, 0.35f, 12, 5, 0.04f, 1, true),
            new Shape("the Envoy", 900, 0.30f, 12, 5, 0.025f, 1, false),
            new Shape("the Unfinished Thought", 600, 0.25f, 12, 5, 0, 1, true),
    };
    /** What shapeOf says when it wears none. */
    static final int NONE = -1;

    /** A mob keeps it this long, whatever its shape. */
    static final int MOB_TICKS = 400;

    /** Sequence 4: the price. */
    static final int RAVINGS_A_SECOND = 1, CORRUPTION = 8;

    /** Sequence 3: the pages carry it (blocks a tick). A glide is renewed while they sprint, so it ends just after they stop. */
    static final double GLIDE_SPEED = 1.0, GLIDE_SINK = 0.04;
    private static final int GLIDE_TICKS = 8, GLIDE_RENEW = 3;

    /** Sequence 2: the tentacles. */
    static final int TENTACLE_EVERY = 40, TENTACLE_HOLD = 20;
    static final double TENTACLE_RANGE = 10;
    static final float TENTACLE_DAMAGE = 15;
    private static final int REMEMBERS_BLOWS = 400;

    /** Sequence 1: a mob notices it this close, or for this long after it was struck. */
    static final double NOTICED = 4;
    static final int NOTICED_TICKS = 200;
    private static final double LOSES = 48;
    private static final int WHISPERS_EVERY = 40;

    /** Sequence 0: how much further a towering body reaches and steps (blocks). */
    private static final double REACH = 1.5, STEP = 0.6;

    private static final int BEAT = 10, SHOWN_AT_ONCE = 8;
    private static final float NORMAL_FLIGHT = 0.05f;
    /** Flight that lasts until the form is ended is given an hour at a time. */
    private static final int LONG_FLIGHT = 72000, LONG_FLIGHT_RENEW = 1200;
    private static final double SAFE_FALL = 100;

    private static final String ARMOR = "everlasting_form", TIMER = "everlasting_form", FLIES = "everlasting_form_flies";
    private static final Identifier FALL_ID = Physique.id("everlasting_form_fall");

    /** Who wears what: the shape is the Sequence it belongs to. */
    private record Worn(LivingEntity who, int shape) {}

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    // =========================
    // Asking about it
    // =========================

    static boolean isIn(Entity who) {
        return shapeOf(who) != NONE;
    }

    /** The shape it wears now, by the Sequence it belongs to (4 to 0), or NONE. */
    static int shapeOf(@Nullable Entity who) {
        Worn worn = who == null || WORN.isEmpty() ? null : WORN.get(who.getUUID());
        return worn == null ? NONE : worn.shape;
    }

    /** The shape of its own Sequence. */
    static int ownShape(LivingEntity who) {
        return Math.min(Everlasting.PHILOSOPHER, Everlasting.sequenceOf(who));
    }

    /** The share of all damage this shape (4 to 0) takes off. */
    static float cut(int shape) {
        return SHAPES[shape].cut;
    }

    // =========================
    // Taking and ending it
    // =========================

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (isIn(player)) {
            end(player);
            return AbilityWheel.Result.FREE;
        }
        if (!take(player, sl)) return Everlasting.refuse(player, "You cannot change now.");
        Spells.tell(player, Component.literal(switch (shapeOf(player)) {
            case Everlasting.EVERLASTING -> "What is left of you is what everybody hears.";
            case Everlasting.VOICE -> "There is nobody here. There is only a voice.";
            case Everlasting.ATTENDANT -> "The robe is empty, and it moves.";
            case Everlasting.MESSENGER -> "You are what the letter says.";
            default -> "You turn to stone, and go on thinking.";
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
        GiantForm body = GiantForm.of(form.size).lasts(ticks).onEnd((one, why) -> ended(one, why, shape));
        if (form.size > 1) body.reach(REACH).stepHeight(STEP);
        if (form.hides) body.hidesBody();
        body.grow(who);
        if (!GiantForm.isGiant(who)) return false;
        WORN.put(who.getUUID(), new Worn(who, shape));
        ConjuredArmor.of(ARMOR).cut(form.cut).wear(who);
        if (who instanceof ServerPlayer player) {
            if (form.fly > 0) fly(player, form.fly, ticks);
            if (ticks > 0) HudTimer.show(player, TIMER, "Mythical Form", ticks, EverlastingFx.LILAC & 0xFFFFFF);
        }
        if (shape == Everlasting.VOICE) vanish(who);
        EverlastingFxHigher.formTaken(sl, who, shape);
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
            if (SHAPES[shape].fly > 0) land(player);
        }
        if (shape == Everlasting.VOICE) appear(who);
        if (who.level() instanceof ServerLevel sl) EverlastingFxHigher.formEnds(sl, who, shape);
        boolean itsTime = why == GiantForm.Ending.TIME || why == GiantForm.Ending.ENDED;
        if (shape == Everlasting.PHILOSOPHER && itsTime && who.isAlive()) SoulCore.setCorruption(who, SoulCore.getCorruption(who) + CORRUPTION);
    }

    /** The hover text: what it is at their Sequence. */
    static String description(@Nullable ServerPlayer player) {
        int shape = player == null ? Everlasting.PHILOSOPHER : ownShape(player);
        Shape form = SHAPES[shape];
        int hears = (int) (player == null ? form.range : Voice.reach(player, form.range));
        String lasts = form.ticks > 0 ? " for " + form.ticks / 20 + " seconds" : " until you end it";
        return switch (shape) {
            case Everlasting.EVERLASTING -> "Become Everlasting" + lasts + ": a towering empty robe, " + form.size + " times your size, that flies. Your voice sinks into every enemy within " + hears + " blocks.";
            case Everlasting.VOICE -> "Have no form at all" + lasts + ": you fly, nobody sees you, and mobs notice you only within " + (int) NOTICED + " blocks or when you strike them. Your voice sinks into enemies within " + hears + " blocks.";
            case Everlasting.ATTENDANT -> "Become the Attendant" + lasts + ": you fly, and every 2 seconds a tentacle seizes the nearest enemy within " + (int) TENTACLE_RANGE + " blocks for a second. Your voice sinks into enemies within " + hears + " blocks.";
            case Everlasting.MESSENGER -> "Become the Envoy" + lasts + ": you fly slowly on wings of pages, and fast where you look while you sprint in the air. Your voice sinks into enemies within " + hears + " blocks.";
            default -> "Become the Unfinished Thought" + lasts + ": a thinker of cracked marble whose voice sinks into every enemy within " + hears + " blocks. One Raving a second, and it leaves " + CORRUPTION + " corruption.";
        } + " You take " + Math.round(form.cut * 100) + "% less damage. Pick it again to end it.";
    }

    // =========================
    // The air
    // =========================

    private static void fly(ServerPlayer player, float speed, int ticks) {
        Flight.grant(player, ticks > 0 ? ticks : LONG_FLIGHT);
        flySpeed(player, speed);
        Physique.keep(player, Attributes.SAFE_FALL_DISTANCE, FALL_ID, SAFE_FALL, AttributeModifier.Operation.ADD_VALUE, true);
        player.getPersistentData().putBoolean(FLIES, true);
    }

    private static void land(ServerPlayer player) {
        player.getPersistentData().remove(FLIES);
        Glide.end(player);
        Flight.end(player);
        flySpeed(player, NORMAL_FLIGHT);
        Physique.remove(player, Attributes.SAFE_FALL_DISTANCE, FALL_ID);
    }

    private static void flySpeed(Player player, float speed) {
        if (player.getAbilities().getFlyingSpeed() == speed) return;
        player.getAbilities().setFlyingSpeed(speed);
        player.onUpdateAbilities();
    }

    /** The Envoy: whoever sprints in the air is carried where they look. */
    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        if (shapeOf(player) != Everlasting.MESSENGER || !player.isSprinting() || player.onGround() || player.isInWater() || Root.has(player, RootRestriction.MOVE)) return;
        if (Glide.ticksLeft(player) < GLIDE_RENEW) Glide.start(player, GLIDE_TICKS, GLIDE_SPEED, GLIDE_SINK);
    }

    // =========================
    // While it lasts
    // =========================

    @Override public void serverTick(long time) {
        if (WORN.isEmpty() || time % BEAT != 0) return;
        for (Worn worn : List.copyOf(WORN.values())) {
            LivingEntity who = worn.who;
            if (!GiantForm.isGiant(who)) ended(who, GiantForm.Ending.LEFT, worn.shape);            // it ended without a word: unloaded
            else if (who.isRemoved() || who instanceof Player && !Everlasting.isEverlasting(who, worn.shape) && !net.lukario.circleofinevitability.status.LentForm.is(who)) GiantForm.end(who);
            else if (who.level() instanceof ServerLevel sl) beat(who, sl, worn.shape, time);
        }
    }

    /** Twice a second. */
    static void beat(LivingEntity who, ServerLevel sl, int shape, long time) {
        if (shape == Everlasting.VOICE) {
            vanish(who);
            if (time % WHISPERS_EVERY == 0) EverlastingFxHigher.formWhispers(sl, who);
        } else {
            EverlastingFxHigher.formLives(sl, who, shape);
        }
        if (who instanceof ServerPlayer player && SHAPES[shape].fly > 0 && SHAPES[shape].ticks == 0 && Flight.ticksLeft(player) < LONG_FLIGHT_RENEW) Flight.grant(player, LONG_FLIGHT);
        if (time % 20 == 0) {
            leak(who, sl, shape);
            if (shape == Everlasting.PHILOSOPHER) EverlastingRavings.add(who, RAVINGS_A_SECOND);
        }
        if (shape == Everlasting.ATTENDANT && time % TENTACLE_EVERY == 0) seize(who, sl);
    }

    /** Its voice sinks into every enemy that hears it. */
    static void leak(LivingEntity who, ServerLevel sl, int shape) {
        Shape form = SHAPES[shape];
        List<LivingEntity> hearing = Voice.enemiesHearing(who, sl, form.range);
        Resonance.addAll(who, hearing, form.resonance);
        for (LivingEntity one : hearing.subList(0, Math.min(SHOWN_AT_ONCE, hearing.size()))) EverlastingFxHigher.formReaches(sl, who, one, shape);
    }

    /** Sequence 2: a tentacle takes hold of the nearest enemy it can see. Whom it took, or null. */
    static @Nullable LivingEntity seize(LivingEntity who, ServerLevel sl) {
        if (Root.has(who, RootRestriction.ATTACK)) return null;
        List<LivingEntity> near = Spells.enemiesAround(who, sl, who.position(), TENTACLE_RANGE);
        near.removeIf(one -> !isFoe(who, one) || !who.hasLineOfSight(one));
        LivingEntity nearest = Spells.nearest(near, who);
        if (nearest == null) return null;
        int ticks = Everlasting.hold(who, nearest, TENTACLE_HOLD);
        EverlastingFxHigher.formSeizes(sl, who, nearest, ticks);
        Spells.strike(who, nearest, TENTACLE_DAMAGE * Everlasting.might(who, nearest, Everlasting.ATTENDANT));
        Root.apply(nearest, ticks, RootRestriction.MOVEMENT);
        return nearest;
    }

    /** The tentacles leave alone who did nothing: sheep, villagers, a wolf that is calm. */
    private static boolean isFoe(LivingEntity who, LivingEntity one) {
        return !(who instanceof Player) || one instanceof Player || TentacleCombat.hostile(who, one) || Provoked.within(one, who, REMEMBERS_BLOWS);
    }

    // =========================
    // Sequence 1: nobody there
    // =========================

    /** Not drawn, and forgotten by whatever is not close. Something that drags the hidden out (status/Exposed) shows it all the same. */
    private static void vanish(LivingEntity who) {
        if (Exposed.isExposed(who)) {
            HiddenBody.show(who);
            return;
        }
        HiddenBody.hide(who, BEAT + 5);
        MobEffectInstance unseen = who.getEffect(MobEffects.INVISIBILITY);
        if (unseen == null || unseen.getDuration() <= BEAT + 5) who.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, BEAT + 5, 0, false, false));
        for (Mob mob : LoseTrack.chasing(who, LOSES)) if (!notices(mob, who)) LoseTrack.forget(mob, who);
    }

    private static void appear(LivingEntity who) {
        HiddenBody.show(who);
        MobEffectInstance unseen = who.getEffect(MobEffects.INVISIBILITY);
        if (unseen != null && unseen.getDuration() <= BEAT + 5) who.removeEffect(MobEffects.INVISIBILITY);
    }

    /** A mob takes note of a voice without a body only this close, or when it was struck. */
    static boolean notices(LivingEntity mob, LivingEntity who) {
        return mob.distanceToSqr(who) <= NOTICED * NOTICED || Provoked.within(mob, who, NOTICED_TICKS) || Taunt.targetOf(mob) == who || Exposed.isExposed(who);
    }

    @Override public void hurt(LivingHurtEvent event) {
        if (!WORN.isEmpty() && event.getSource().getEntity() instanceof LivingEntity striker && striker != event.getEntity() && isIn(striker)) Provoked.by(event.getEntity(), striker);
    }

    // =========================
    // Moments
    // =========================

    /** A body that grew into the ceiling does not smother there. */
    @Override public boolean attacked(LivingAttackEvent event) {
        return event.getSource().is(DamageTypes.IN_WALL) && shapeOf(event.getEntity()) == Everlasting.EVERLASTING;
    }

    /** Sequence 0: the spirit remains. Asked here and not in the passives, because a body of thought (EverlastingPhilosophy) dies first. */
    @Override public boolean dying(LivingDeathEvent event) {
        return EverlastingPassives.remains(event);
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

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class FormEvents {
        private FormEvents() {}

        @SubscribeEvent
        public static boolean onEverlastingFormTargeted(LivingChangeTargetEvent event) {
            LivingEntity wanted = event.getNewTarget();
            return wanted != null && !WORN.isEmpty() && !wanted.level().isClientSide() && shapeOf(wanted) == Everlasting.VOICE && !notices(event.getEntity(), wanted);
        }
    }
}
