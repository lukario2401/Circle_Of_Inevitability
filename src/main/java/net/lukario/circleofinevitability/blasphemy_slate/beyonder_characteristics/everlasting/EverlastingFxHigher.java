package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.lukario.circleofinevitability.status.Implanted;

/**
 * Looks and sounds of keys 5 and 6 and the Mythical Forms of the Everlasting Pathway: living Secrets, the philosophical world, the doctrines.
 * See EverlastingFx for the colours and the style. /everlastingfxhigher shows them (EverlastingFxHigherPreview).
 */
public final class EverlastingFxHigher {

    private EverlastingFxHigher() {}

    // =========================
    // Key 5: living Secrets
    // =========================

    /** A word leaves the lips, curls up into something small and alive and slips into the host's chest. */
    static void secretPlanted(ServerLevel sl, LivingEntity owner, LivingEntity host, Heaven heaven) {}

    /** Every second from living on: the little creature of that gate clings to the host's chest or circles its heart. Each gate has a creature of its own: a lead toad (The Weight), a pale moth with a face on its wings (The Beloved), a bronze owl with scales (The Judge), a quicksilver magpie (The Thief of Words), a red-metal beetle with mandibles (The Butcher), a silver fish swimming round the head (The Dreamer), a golden larva of light (The Second Sun), a tiny door ajar (The Door). Ripe: larger, brighter, awake. */
    static void secretLives(ServerLevel sl, LivingEntity host, Heaven heaven, Implanted.Stage stage) {}

    /** The moment it becomes living, or ripe. */
    static void secretStage(ServerLevel sl, LivingEntity host, Heaven heaven, Implanted.Stage stage) {}

    /** It bites, tugs or whispers: a short move and a small sound. */
    static void secretActs(ServerLevel sl, LivingEntity host, Heaven heaven) {}

    /** Its worst: it bursts out large, each in its own way. */
    static void secretWakes(ServerLevel sl, LivingEntity host, Heaven heaven, float strength) {}

    /** Out of a dead host into the next one. */
    static void secretLeaps(ServerLevel sl, Vec3 from, LivingEntity to, Heaven heaven) {}

    /** Withered or washed out. */
    static void secretGone(ServerLevel sl, LivingEntity host, Heaven heaven) {}

    /** Two brows joined by a line of script. */
    static void shareKnowledge(ServerLevel sl, LivingEntity from, LivingEntity friend) {}

    /** A black book opens before the eyes and shuts again. */
    static void dangerousKnowledge(ServerLevel sl, LivingEntity reader) {}

    /** All of it said aloud: a wave of whispering script. */
    static void openSecret(ServerLevel sl, LivingEntity speaker, double radius) {}

    // =========================
    // Key 6: the philosophical world
    // =========================

    /** It stands in a pool of dim light with a slow Penrose stair and a great question mark of stone turning above, for this long. */
    static void question(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {}

    /** A blow took some of its time. */
    static void questionMoves(ServerLevel sl, LivingEntity target) {}
    static void questionEnds(ServerLevel sl, LivingEntity target) {}

    /** Marble grows over it. */
    static void questionStone(ServerLevel sl, LivingEntity target, int ticks) {}

    /** Its shadow has too many heads; laughing script. */
    static void questionMad(ServerLevel sl, LivingEntity target, int ticks) {}

    /** It loses control: cracks of violet light, a silent burst. */
    static void questionLost(ServerLevel sl, LivingEntity target, boolean dies) {}

    /** Somewhere a second you is thought into being, outline first. */
    static void thereAppears(ServerLevel sl, LivingEntity body) {}

    /** Every second: thoughts drift off it. */
    static void thereLives(ServerLevel sl, LivingEntity body) {}
    static void thereGone(ServerLevel sl, Vec3 at) {}
    static void tradePlaces(ServerLevel sl, Vec3 one, Vec3 other) {}

    /** It grows thin: its outline is dotted, bits of it rub out like pencil. */
    static void onlyAThought(ServerLevel sl, LivingEntity target, int ticks) {}

    /** An ally's belief holds it: a line of light between them. */
    static void believedIn(ServerLevel sl, LivingEntity target, LivingEntity believer) {}

    /** It is rubbed out; an empty outline stays for a moment. */
    static void neverThere(ServerLevel sl, LivingEntity target) {}

    /** A gray, plain circle where all glow dies: iron plates, a plumb line, cold daylight. */
    static void materialism(ServerLevel sl, Vec3 centre, double radius, int ticks) {}

    /** A power fizzles into dust there. */
    static void materialismHolds(ServerLevel sl, Vec3 at) {}

    /** From Sequence 2: the world throws them out. */
    static void expelled(ServerLevel sl, Vec3 from, Vec3 to) {}

    /** Rings at 8, 4, 2, 1 and half a block round them, each half as far as the last. */
    static void zeno(ServerLevel sl, LivingEntity caster, int ticks) {}

    /** What comes slows down at a ring, leaving after-images of itself. */
    static void zenoHolds(ServerLevel sl, Entity thing) {}

    /** A calm marble mask before the face. */
    static void stoicism(ServerLevel sl, LivingEntity target, int ticks) {}

    /** A blow leaves only a tally mark. */
    static void stoicismNotes(ServerLevel sl, LivingEntity target) {}

    /** The mask cracks and the bill arrives. */
    static void stoicismDue(ServerLevel sl, LivingEntity target, int ticks) {}

    /** Colour goes out of a circle in one breath. */
    static void nihilism(ServerLevel sl, LivingEntity caster, double radius) {}

    /** Its blessings fall off as ash; hollow rings where they were. */
    static void nihilismOn(ServerLevel sl, LivingEntity target, int ticks) {}

    // =========================
    // The Mythical Forms (shape = the Sequence they are taken at, 4 to 0)
    // =========================
    static void formTaken(ServerLevel sl, LivingEntity who, int shape) {}

    /** Every 10 ticks: keeps the worn model up and its small life going (see PLAN.md, 3). */
    static void formLives(ServerLevel sl, LivingEntity who, int shape) {}
    static void formEnds(ServerLevel sl, LivingEntity who, int shape) {}

    /** Its voice sinks into an enemy near it. */
    static void formReaches(ServerLevel sl, LivingEntity who, LivingEntity enemy, int shape) {}

    /** Sequence 2: a tentacle from under the robe takes hold. */
    static void formSeizes(ServerLevel sl, LivingEntity who, LivingEntity enemy, int ticks) {}

    /** Sequence 1: nothing to see but the shadow of ripples, now and then. */
    static void formWhispers(ServerLevel sl, LivingEntity who) {}
}
