package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Looks and sounds of key 7 of the Everlasting Pathway and of its Sequence 0: letters of the Great Old Ones, the True Name, the Voice of
 * the Heart, creeds, the Inextinguishable Ravings, and the spirit that remains. See EverlastingFx for the colours and the style.
 * /everlastingfxhighest shows them (EverlastingFxHighestPreview).
 */
public final class EverlastingFxHighest {

    private EverlastingFxHighest() {}

    // =========================
    // Sealed Letter and Borrowed Thought
    // =========================

    /** They fold up like paper into an envelope sealed with the sender's sigil. */
    static void letterFolds(ServerLevel sl, LivingEntity caster, GreatOldOne sender) {}

    /** Every tick of the flight. */
    static void letterFlies(ServerLevel sl, Vec3 at, Vec3 direction, GreatOldOne sender) {}

    /** The seal breaks at the target's chest and what the sender sent comes out: each of the ten in its own colour and sign. */
    static void letterArrives(ServerLevel sl, LivingEntity target, GreatOldOne sender) {}

    /** What it does goes on for this long (0: once more, a pulse). */
    static void letterWorks(ServerLevel sl, LivingEntity target, GreatOldOne sender, int ticks) {}

    /** A facet of another mind: its sigil burns behind their head like a halo. */
    static void aspect(ServerLevel sl, LivingEntity caster, GreatOldOne of, int ticks) {}
    static void aspectActs(ServerLevel sl, LivingEntity caster, LivingEntity on, GreatOldOne of) {}
    static void aspectEnds(ServerLevel sl, LivingEntity caster) {}

    // =========================
    // The True Name, Listen to Him, Voice of the Heart, Think of Me
    // =========================

    /** The light round them leans in; a black mouth opens slowly before the caster's face. */
    static void trueNameGathers(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {}

    /** The name: symbols no one can read go through it, the picture tears. */
    static void trueName(ServerLevel sl, LivingEntity caster, LivingEntity target, boolean dies) {}
    static void trueNameEcho(ServerLevel sl, LivingEntity near) {}

    /** Something vast bends down to their ear: a huge dim ear-ring of script overhead. */
    static void listens(ServerLevel sl, LivingEntity caster, int ticks) {}

    /** Begins: a heartbeat that everybody hears. */
    static void voiceOfTheHeart(ServerLevel sl, LivingEntity caster, int ticks) {}

    /** Every second on whoever hears it: a small mouth opens over the heart. */
    static void inTheHeart(ServerLevel sl, LivingEntity target) {}

    /** They step out of somebody's chest. */
    static void outOfTheHeart(ServerLevel sl, Vec3 from, LivingEntity caster, LivingEntity host) {}

    // =========================
    // Take a Body
    // =========================

    /** A stream of thought pours into it; its eyes turn lilac while it is held. */
    static void bodyTaken(ServerLevel sl, LivingEntity caster, LivingEntity host) {}

    /** Every second. */
    static void bodyHeld(ServerLevel sl, LivingEntity host) {}
    static void bodyLeft(ServerLevel sl, Vec3 at) {}

    /** Every second in a block: the faintest breath of script on its sides. */
    static void inThing(ServerLevel sl, Vec3 middleOfBlock) {}

    // =========================
    // Sequence 0
    // =========================

    /** Tablets of that creed stand round the caster and a banner of script runs along the horizon. */
    static void creed(ServerLevel sl, LivingEntity caster, String id, double radius, int ticks) {}

    /** Every 2 s while it lasts. */
    static void creedPulse(ServerLevel sl, Vec3 centre, String id, double radius) {}

    /** The creed takes effect on someone: its sign over their head. */
    static void believes(ServerLevel sl, LivingEntity who, String id) {}
    static void creedEnds(ServerLevel sl, Vec3 centre, String id) {}

    /** The Formless Door stands in the sky, vast, and opens. */
    static void doorInTheSky(ServerLevel sl, LivingEntity caster, Vec3 centre, int ticks) {}

    /** Sentence 0 to 4: the sky speaks, each louder than the last; the ground answers in rings. */
    static void ravingSentence(ServerLevel sl, Vec3 centre, int sentence, double radius) {}

    /** The last word on one enemy. */
    static void ravingTakes(ServerLevel sl, LivingEntity target, boolean ends) {}

    /** The door closes, and it is quiet. */
    static void ravingEnds(ServerLevel sl, Vec3 centre, double radius) {}

    /** They died, and a voice stays: ripples where the body fell, and whispers. */
    static void remains(ServerLevel sl, LivingEntity dead, int ticks) {}

    /** Every second at wherever the spirit is. */
    static void remainsNear(ServerLevel sl, LivingEntity spirit) {}

    /** Somebody remembered: they are spoken back into the world, word by word. */
    static void returns(ServerLevel sl, LivingEntity caster) {}
}
