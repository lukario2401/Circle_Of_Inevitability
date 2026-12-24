package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.Casts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import org.jspecify.annotations.Nullable;

/**
 * One of the Great Old Ones a Messenger of God can carry a letter for, and whose thought an Attendant can borrow. The list, with
 * what each of them does, is GreatOldOnes; who carries and who thinks is EverlastingLetters.
 */
final class GreatOldOne {

    /** A letter that has just been opened: who brought it, to whom, and who sent it. */
    record Letter(LivingEntity caster, LivingEntity target, ServerLevel sl, GreatOldOne sender) {
        /** What every blow of the letter is multiplied by. */
        float might() { return mightOn(target); }
        float mightOn(LivingEntity who) { return Everlasting.might(caster, who, Everlasting.MESSENGER); }
        /** How long it holds this one: shorter on bosses and players. */
        int holds(int ticks) { return Everlasting.hold(caster, target, ticks); }
        /** Shows that it works on the target for this long (0: a pulse). */
        void shows(int ticks) { EverlastingFxHighest.letterWorks(sl, target, sender, ticks); }
    }

    /** Somebody thinks with one facet of this mind until then. */
    record Thought(LivingEntity who, GreatOldOne of, long since, long until) {
        ServerLevel sl() { return (ServerLevel) who.level(); }
        long left() { return until - who.level().getGameTime(); }
        float growth() { return Everlasting.growth(who, Everlasting.ATTENDANT); }
        float mightOn(LivingEntity target) { return Everlasting.might(who, target, Everlasting.ATTENDANT); }
        void shows(@Nullable LivingEntity on) { EverlastingFxHighest.aspectActs(sl(), who, on == null ? who : on, of); }
    }

    @FunctionalInterface interface Opens { void run(Letter letter); }
    @FunctionalInterface interface Thinks { void run(Thought thought); }
    @FunctionalInterface interface Harm { void run(Thought thought, LivingDamageEvent event); }
    @FunctionalInterface interface Speaks { void run(Thought thought, ServerPlayer who, Casts.Cast cast); }

    private final String id, name;
    private final int rgb;

    // the letter
    private String letterBrief = "", letter = "";
    Opens opens = letter -> {};

    // the thought
    private String thoughtBrief = "", thought = "";
    Thinks begins = thought -> {}, everySecond = thought -> {}, ends = thought -> {};
    @Nullable Harm suffers, harms;
    @Nullable Speaks speaks;
    float evades;
    boolean steady;
    double carries = 1;

    GreatOldOne(String id, String name, int rgb) {
        this.id = id;
        this.name = name;
        this.rgb = rgb;
    }

    // =========================
    // The chain
    // =========================

    /** What the letter does: in a few words for the list, in full for the mouse, and in truth. */
    GreatOldOne letter(String brief, String text, Opens opens) {
        letterBrief = brief;
        letter = text;
        this.opens = opens;
        return this;
    }

    /** What the borrowed thought does, in words. What it really does is said by the lines after it. */
    GreatOldOne thought(String brief, String text) {
        thoughtBrief = brief;
        thought = text;
        return this;
    }

    GreatOldOne begins(Thinks act) { begins = act; return this; }
    /** From the first moment on. */
    GreatOldOne everySecond(Thinks act) { everySecond = act; return this; }
    /** Once, however it ended. */
    GreatOldOne ends(Thinks act) { ends = act; return this; }
    /** Who thinks it is harmed, after armour. */
    GreatOldOne suffers(Harm act) { suffers = act; return this; }
    /** Who thinks it has harmed somebody, after armour. */
    GreatOldOne harms(Harm act) { harms = act; return this; }
    /** So much of what would hit them did not. */
    GreatOldOne evades(float chance) { evades = chance; return this; }
    /** Nothing interrupts them: no silence, stun, sleep, ice or fear. */
    GreatOldOne steady() { steady = true; return this; }
    /** They have cast something themselves (a player). */
    GreatOldOne speaks(Speaks act) { speaks = act; return this; }
    /** Their voice gives this many times the Resonance. */
    GreatOldOne carries(double times) { carries = times; return this; }

    // =========================
    // What it says of itself
    // =========================

    String id() { return id; }
    String name() { return name; }
    /** 0xRRGGBB. */
    int rgb() { return rgb; }
    String letterBrief() { return letterBrief; }
    String letter() { return letter; }
    String thoughtBrief() { return thoughtBrief; }
    String thought() { return thought; }
    /** Its sigil under textures/gui. */
    String icon() { return EverlastingFx.SMALL + "sigil_" + id; }

    @Override public String toString() { return id; }
}
