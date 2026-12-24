package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.HalfWay;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Keys 5 and above of the Everlasting Pathway as a Beyonder mob casts them (MobKit). EverlastingMobs calls register() once, after
 * its own keys 1 to 4. One method for each key. Each says or shows what it is about to do, and each has an answer:
 *
 *   5  a living Secret of its gates (5; The Door 3): milk or any cleanse takes out the youngest one
 *      Open Secret (5, sneak): two seconds' warning. Drink the milk now, get 48 blocks away, or shut its mouth
 *   6  The Question (4): a second and a half's warning. Get out of its sight. Too late: click an answer, any answer, and you are free
 *      Zeno's Paradox (4, sneak, 6 seconds): nothing that has a way to go arrives. An ability needs no way, and it is soon over
 *      Mythical Form (4, sneak, 20 seconds), once it is badly hurt: keep away, its voice sinks into whoever is near
 *   7  The True Name (3): three seconds of gathering breath. Get out of earshot, silence it, or give it one good blow
 *      Sealed Letter (3, sneak): two seconds' warning. Nothing stops a letter, but whoever brings it stands right behind you: turn round
 *      The Inextinguishable Ravings (0, sneak): three seconds' warning, three sentences, 32 blocks. No wall helps. Run, silence it before
 *      it begins, or hit it hard: every tenth of its health strikes out a sentence, and with none left the last word is not said
 */
final class EverlastingHigherMobs {

    private static final String P = Everlasting.PATHWAY;

    // 5: Secrets
    static final int TELLS = 25, OPENS = 40;
    private static final int SECRET_COOLDOWN = 400, OPEN_COOLDOWN = 600;

    // 6: Philosophy
    static final int ASKS = 30, ZENO_TICKS = 120;
    private static final int QUESTION_COOLDOWN = 700, ZENO_COOLDOWN = 700, FORM_COOLDOWN = 2400;
    /** How much further its target may have gone while it took breath. */
    private static final double QUESTION_SLACK = 4;
    /** It bends the way once it is hurt, and takes its Mythical Form when it is badly hurt (shares of its health). */
    private static final float ZENO_UNDER = 0.8f, FORM_UNDER = 0.5f;

    // 7: The Voice
    static final int NAMES = 60;
    private static final int NAME_COOLDOWN = 1200;
    /** It begins from no further than this, and one blow for this share of its health makes it lose the name. */
    private static final double NAMES_AT = 24;
    static final float NAME_LOST = 0.05f;
    static final int POSTS = 40, CALLS = 60;
    private static final int LETTER_COOLDOWN = 800, RAVINGS_COOLDOWN = 2400;
    private static final double LETTER_AT = 48, LETTER_FROM = 5;
    /** Who writes for a mob: letters somebody can still do something about once they are open. */
    static final String[] SENDERS = {"circle", "mist", "hunger"};
    private static final String[] ADVICE = {"For 5 seconds after that, all you suffer comes back to you twice: let nothing touch you.",
            "For 12 seconds after that half of all you do goes astray.", "It takes a bite out of you, past all armour, and heals by it."};
    /** Its Ravings: fewer sentences, not so far, once it is hurt, and each such share of its health it loses takes one of them away. */
    static final int RAVES = 3;
    static final double RAVES_WITHIN = 32;
    static final float RAVES_LOST = 0.10f;
    private static final float RAVES_UNDER = 0.7f;

    private EverlastingHigherMobs() {}

    static void register() {
        secrets();
        philosophy();
        theVoice();
    }

    private static boolean isBusy(Mob mob) {
        return Performance.of(mob) != null || EverlastingSongs.isSinging(mob) || EverlastingOratory.hasTheFloor(mob) || EverlastingLetters.isMail(mob) || EverlastingRaving.isSpeaking(mob);
    }

    // =========================
    // 5: Secrets
    // =========================

    private static void secrets() {
        for (Heaven heaven : Heaven.all()) {
            MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, heaven.secret(), heaven.sequenceOr(Everlasting.SECRET_TRANSMITTER), SECRET_COOLDOWN, EverlastingSecrets.PLANT_RANGE)
                    .entry("secret_" + heaven.id).weight(12).sight()
                    .when((mob, target, sl) -> !isBusy(mob) && Gates.isOpen(mob, heaven) && mayTell(mob, target, heaven))
                    .cast((mob, target, sl) -> EverlastingMobs.warn(mob, target, sl, TELLS, "Come here. I have to tell you something.",
                            "It wants to plant a Secret in you. Get away from it, or keep milk at hand: it takes out the youngest one.", () -> EverlastingSecrets.plant(mob, sl, target, heaven))));
        }
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "Open Secret", Everlasting.SECRET_TRANSMITTER, OPEN_COOLDOWN, EverlastingSecrets.OPEN_RANGE)
                .entry("open_secret").weight(18)
                .when((mob, target, sl) -> !isBusy(mob) && EverlastingSecrets.in(target, mob).stream().anyMatch(Implanted::isRipe))
                .cast((mob, target, sl) -> EverlastingMobs.warn(mob, target, sl, OPENS, "Shall I tell them?",
                        "It is about to say your Secret aloud. Drink milk now, or shut its mouth.", () -> EverlastingSecrets.open(mob, sl))));
    }

    /** The target has heard it, and has room for this one. */
    private static boolean mayTell(Mob mob, LivingEntity target, Heaven heaven) {
        return Resonance.of(mob, target) > 0 && EverlastingSecrets.whyNot(mob, target, heaven, 1) == null;
    }

    // =========================
    // 6: Philosophy
    // =========================

    private static void philosophy() {
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "The Question", Everlasting.PHILOSOPHER, QUESTION_COOLDOWN, EverlastingQuestion.RANGE).entry("the_question").weight(16).sight()
                .when((mob, target, sl) -> !isBusy(mob) && EverlastingQuestion.whyNot(mob, target).isEmpty())
                .cast((mob, target, sl) -> EverlastingMobs.warn(mob, target, sl, ASKS, "Let me ask you something.",
                        "It is about to ask you a question. Get out of its sight. If it is too late: any answer sets you free, but each has its price.", () -> {
                            if (target.isAlive() && target.level() == sl && mob.distanceTo(target) <= EverlastingQuestion.RANGE + QUESTION_SLACK && mob.hasLineOfSight(target))
                                EverlastingQuestion.ask(mob, sl, target);
                        })));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Zeno's Paradox", Everlasting.PHILOSOPHER, ZENO_COOLDOWN, 24).entry("zenos_paradox").weight(12)
                .when((mob, target, sl) -> !isBusy(mob) && MobSpells.hurt(mob, ZENO_UNDER) && HalfWay.of(mob) == null)
                .cast((mob, target, sl) -> {
                    if (!EverlastingPhilosophy.halfWay(mob, sl, ZENO_TICKS)) return false;
                    Spells.tell(target, Component.literal("For 6 seconds neither you nor your shots arrive. Abilities do, and so does whoever it strikes."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Mythical Form", Everlasting.PHILOSOPHER, FORM_COOLDOWN, 32).entry("mythical_form").weight(20)
                .when((mob, target, sl) -> MobSpells.hurt(mob, FORM_UNDER) && !EverlastingForms.isIn(mob))
                .cast((mob, target, sl) -> {
                    if (!EverlastingForms.take(mob, sl)) return false;
                    Spells.tell(target, Component.literal("It is not pretending to be a person any more. For 20 seconds its voice sinks into whoever is near: keep away."));
                    return true;
                }));
    }

    // =========================
    // 7: The Voice
    // =========================

    private static void theVoice() {
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "The True Name", Everlasting.MESSENGER, NAME_COOLDOWN, NAMES_AT).entry("the_true_name").weight(14)
                .when((mob, target, sl) -> !isBusy(mob) && EverlastingVoice.share(target) > 0 && Voice.hears(target, mob, NAMES_AT))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (!EverlastingVoice.gathers(mob, sl, target, NAMES, NAME_LOST)) return false;
                    SpokenWords.say(mob, "There is a name I should not say.", EverlastingOratory.SAID, NAMES, 1.2f);
                    Spells.tell(target, Component.literal("It is about to say a name nobody should hear. Three seconds: get out of earshot, silence it, or hit it hard."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "Sealed Letter", Everlasting.MESSENGER, LETTER_COOLDOWN, LETTER_AT).entry("sealed_letter").weight(14)
                .when((mob, target, sl) -> !isBusy(mob) && mob.distanceTo(target) >= LETTER_FROM)
                .cast((mob, target, sl) -> {
                    int which = mob.getRandom().nextInt(SENDERS.length);
                    GreatOldOne sender = GreatOldOnes.byId(SENDERS[which]);
                    return EverlastingMobs.warn(mob, target, sl, POSTS, "There is a letter for you.",
                            "It becomes a letter and nothing stops it. When it is opened it stands right behind you: turn round and strike. " + ADVICE[which],
                            () -> EverlastingLetters.send(mob, sl, target, sender));
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "The Inextinguishable Ravings", Everlasting.EVERLASTING, RAVINGS_COOLDOWN, RAVES_WITHIN).entry("the_inextinguishable_ravings").weight(24)
                .when((mob, target, sl) -> !isBusy(mob) && MobSpells.hurt(mob, RAVES_UNDER))
                .cast((mob, target, sl) -> EverlastingMobs.warn(mob, target, sl, CALLS, "Can you hear the door?",
                        "The sky is about to speak: three sentences, and no wall keeps them out. Get " + (int) RAVES_WITHIN + " blocks away, or hit it hard: every tenth of its health takes one sentence from it.",
                        () -> EverlastingRaving.speak(mob, sl, RAVES, RAVES_WITHIN, RAVES_LOST))));
    }
}
