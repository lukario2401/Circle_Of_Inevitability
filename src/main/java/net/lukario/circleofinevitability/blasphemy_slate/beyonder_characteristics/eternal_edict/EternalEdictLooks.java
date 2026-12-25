package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The looks of the Eternal Edict Pathway for whoever is of its kind but not of its abilities (The Fate Spindle, its Uniqueness).
 * Each is the pathway's own look, unchanged and without its sound: the borrower has a sound of its own. All of them are server side
 * and want what they are handed to be there (no nulls); none of them hurts or changes anyone.
 */
public final class EternalEdictLooks {

    /** The three women, as Turning.Lady.ordinal() and FateSpindleFx have them. */
    public static final int GATHERER = 0, WEAVER = 1, JUDGE = 2;

    // =========================
    // Its colours, particles and lines
    // =========================
    public static final int SILVER = EternalEdictFx.SILVER, RIVER = EternalEdictFx.RIVER, DARK = EternalEdictFx.DARK, LINEN = EternalEdictFx.LINEN,
            CUT = EternalEdictFx.CUT, GOLD = EternalEdictFx.GOLD;
    public static final ParticleFx GLINT = EternalEdictFx.GLINT, DROP = EternalEdictFx.DROP, NOTES = EternalEdictFx.NOTES, SNIPPET = EternalEdictFx.SNIPPET,
            CUT_SNIPPET = EternalEdictFx.CUT_SNIPPET, SCRAP = EternalEdictFxHigher.SCRAP;
    /** THREAD: hair-thin, stands at once. DRAWN: draws itself. SHINE: a light that runs along one. CUTTING: a thin red crescent. The other two are the Judge's: black, and the silver that follows it. */
    public static final SlashFx THREAD = EternalEdictFx.THREAD, DRAWN = EternalEdictFx.DRAWN, SHINE = EternalEdictFx.SHINE, CUTTING = EternalEdictFx.CUTTING,
            BLACK_CUT = EternalEdictFxHigher.BLACK_CUT, SILVER_CUT = EternalEdictFxHigher.SILVER_CUT;

    private EternalEdictLooks() {}

    // =========================
    // Models
    // =========================

    /** One of the pathway's models that is made of light ("ripple", "word_seal_ground"...): its pivot is for you to give. */
    public static ModelFx shining(String name) {
        return EternalEdictFx.shining(name);
    }

    /** A pale shape of someone, for a moment. */
    public static ModelFx pale(Entity who, int ticks) {
        return EternalEdictFxHigher.pale(who, ticks);
    }

    /** One of the three women standing still, see-through at her edges; frames 0 to 4 are a round of her movement. */
    public static ModelFx woman(int lady) {
        ModelFx her = lady == GATHERER ? EternalEdictFxHigher.GATHERER : lady == WEAVER ? EternalEdictFxHigher.WEAVER : EternalEdictFxHigher.JUDGE;
        return her.noAura().seeThrough();
    }

    /** The lips before a mouth, frames 0 (open) to 6 (sewn shut), to be worn on the head. */
    public static void sewnLips(ServerLevel sl, LivingEntity who, ModelFx.Pose[] poses, int[] at, int ticks, int fades, String tag) {
        float k = EternalEdictFx.tall(who);
        ModelFx lips = EternalEdictFx.SEWN_LIPS.scale(0.27f * k).lifetime(ticks).fade(3, fades).tag(tag).during(0, 0, ModelFx.pose().forward(0.27f * k));
        for (int i = 0; i < poses.length; i++) lips = lips.key(at[i], poses[i]);
        ParticleShapes.modelOnHead(sl, lips, who, -0.305 * k, 0, 0, 0);
    }

    /** A white cloth over someone's eyes, its ends streaming. */
    public static void cloth(ServerLevel sl, LivingEntity who, int ticks, int fadeIn, String tag) {
        ParticleShapes.modelOnHead(sl, EternalEdictFx.cloth(who, ticks).fade(fadeIn, 0).tag(tag), who, 0, 0, 0, 0);
    }

    /** That cloth slips off and falls. (Take away the one that is worn first: clearModels with its tag.) */
    public static void clothFalls(ServerLevel sl, LivingEntity who) {
        ParticleShapes.modelOnHead(sl, EternalEdictFx.cloth(who, 14).fade(0, 9).tag("").key(14, ModelFx.pose().frame(1).up(-0.4f).forward(0.25f).pitch(40), ModelFx.Ease.IN), who, 0, 0, 0, 0);
    }

    /** What the viewer wears on the head, for the viewer alone and in first person too: put it ahead with pose().forward(...). */
    public static void beforeEyes(ServerPlayer viewer, ModelFx model) {
        EternalEdictFx.beforeEyes(viewer, model);
    }

    /** A straight line only one player sees. */
    public static void lineFor(ServerPlayer viewer, SlashFx line, Vec3 from, Vec3 to) {
        EternalEdictFx.lineFor(viewer, line, from, to);
    }

    // =========================
    // Threads and sight
    // =========================

    /** A thread between two creatures that follows both for 'ticks'. */
    public static void thread(ServerLevel sl, LivingEntity from, LivingEntity to, int color, int ticks) {
        EternalEdictFx.thread(sl, from, to, color, ticks);
    }

    /** The strands the holder has of this creature hang over its head, for the holder alone, for about 2 seconds. */
    public static void strands(ServerPlayer holder, LivingEntity target, int count, int max) {
        EternalEdictFx.strands(holder, target, count, max);
    }

    public static void threadGathered(ServerLevel sl, LivingEntity holder, LivingEntity target, int now) {
        EternalEdictFx.quietly(() -> EternalEdictFx.threadGathered(sl, holder, target, now));
    }

    public static void threadsSpent(ServerLevel sl, LivingEntity holder, LivingEntity target, int used) {
        EternalEdictFx.quietly(() -> EternalEdictFx.threadsSpent(sl, holder, target, used));
    }

    public static void pry(ServerLevel sl, LivingEntity caster, double radius) {
        EternalEdictFx.quietly(() -> EternalEdictFx.pry(sl, caster, radius));
    }

    /** A thread twitches at the side of the viewer's sight where 'from' is. */
    public static void premonition(ServerPlayer viewer, Vec3 from) {
        EternalEdictFx.quietly(() -> EternalEdictFx.premonition(viewer, from));
    }

    /** A blow slides along a thread past them. */
    public static void turnedAside(ServerLevel sl, LivingEntity who, LivingEntity attacker) {
        EternalEdictFx.quietly(() -> EternalEdictFx.turnedAside(sl, who, attacker, null));
    }

    public static void meeting(ServerLevel sl, LivingEntity traveller, Vec3 from, Vec3 to) {
        EternalEdictFx.quietly(() -> EternalEdictFxHigher.meeting(sl, traveller, from, to));
    }

    // =========================
    // Weaving
    // =========================

    public static void woven(ServerLevel sl, LivingEntity weaver, LivingEntity target, boolean good) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.woven(sl, weaver, target, good));
    }

    public static void cameTrue(ServerLevel sl, LivingEntity target, boolean good) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.cameTrue(sl, target, good));
    }

    /** The hole in the sky is this high over the ground, its lower side a little lower. */
    public static final double SKY_HOLE_AT = 16.4;

    /** A piece of the sky comes down on this place after 'ticks'. */
    public static void skyFalls(ServerLevel sl, Vec3 ground, int ticks) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.skyFalls(sl, ground, ticks));
    }

    // =========================
    // Death and return
    // =========================

    public static void falseDeath(ServerLevel sl, LivingEntity who, Vec3 body) {
        EternalEdictFx.quietly(() -> EternalEdictFxHigher.falseDeath(sl, who, body));
    }

    public static void deathArranged(ServerLevel sl, LivingEntity who, Vec3 died, Vec3 stands) {
        EternalEdictFx.quietly(() -> EternalEdictFxHigher.deathArranged(sl, who, died, stands));
    }

    public static void intoTheRiver(ServerLevel sl, LivingEntity who, Vec3 feet, int ticks) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.intoTheRiver(sl, who, feet, ticks));
    }

    public static void outOfTheRiver(ServerLevel sl, LivingEntity who, Vec3 feet) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.outOfTheRiver(sl, who, feet));
    }

    // =========================
    // Music, words, fates
    // =========================

    /** A wave of notes (movement 0, 1 or 2). */
    public static void movement(ServerLevel sl, LivingEntity player, int movement, double radius) {
        EternalEdictFx.quietly(() -> EternalEdictFx.movement(sl, player, movement, radius));
    }

    public static void crescendo(ServerLevel sl, LivingEntity player, double radius) {
        EternalEdictFx.quietly(() -> EternalEdictFx.crescendo(sl, player, radius, false));
    }

    /** Seven strings shoot out of the ground round a creature and sound. */
    public static void stringsUnder(ServerLevel sl, LivingEntity enemy) {
        EternalEdictFx.stringsUnder(sl, enemy);
    }

    /** Letters flow from the speaker's lips and close round the target, about 9 ticks later. */
    public static void word(ServerLevel sl, LivingEntity speaker, LivingEntity target) {
        EternalEdictFx.quietly(() -> EternalEdictFx.word(sl, speaker, target));
    }

    public static void threeFates(ServerLevel sl, LivingEntity who) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.threeFates(sl, who));
    }

    /** One card is taken and hangs from their hip for 'ticks', or until fateLaidDown. */
    public static void fateTaken(ServerLevel sl, LivingEntity who, int ticks) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.fateTaken(sl, who, ticks));
    }

    /** The cards are gone, those that hung open and the one at the hip. */
    public static void fateLaidDown(ServerLevel sl, LivingEntity who) {
        ParticleShapes.clearModels(sl, who, EternalEdictFxHighest.FATES_TAG);
        ParticleShapes.clearModels(sl, who, EternalEdictFxHighest.CARD_TAG);
    }

    // =========================
    // Judgement
    // =========================

    /** The judge's knife falls over the victim and cuts (5 ticks). */
    public static void judged(ServerLevel sl, LivingEntity who, LivingEntity victim) {
        EternalEdictFx.quietly(() -> EternalEdictFxHigher.judged(sl, who, victim));
    }

    /** An end is named: an hourglass of thread hangs over the creature and runs out. What: "death", "sleep", "exile", "service" or "forgiveness". */
    public static void endNamed(ServerLevel sl, LivingEntity who, LivingEntity target, String what, int ticks) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.edictSpoken(sl, who, target, what, ticks));
    }

    public static void endComes(ServerLevel sl, LivingEntity target, String what) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.edictComes(sl, target, what));
    }

    public static void endUndone(ServerLevel sl, LivingEntity target) {
        EternalEdictFx.quietly(() -> EternalEdictFxHighest.edictUndone(sl, target));
    }

    /** A ring that runs out over the ground like one on dark water. */
    public static void ripple(ServerLevel sl, Vec3 ground, double radius, int color, int ticks, int delay) {
        ParticleShapes.model(sl, EternalEdictFx.RIPPLE.color(color).scale((float) radius * 2).delay(delay).lifetime(ticks).key(0, ModelFx.pose().scale(0.04f))
                .key(ticks, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).during(ticks / 3, ticks, ModelFx.pose().alpha(0f), ModelFx.Ease.IN), ground.add(0, 0.08, 0), SpellFx.wobble(180f, 1f), 0, 0);
    }
}
