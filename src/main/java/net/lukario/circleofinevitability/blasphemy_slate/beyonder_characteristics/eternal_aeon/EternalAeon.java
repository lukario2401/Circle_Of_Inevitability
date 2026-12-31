package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.bestiary.BestiaryPowers;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eternal Aeon: the Circle of Inevitability pathway, Dancer (9) to Eternal Aeon (0)
 * (docs/pathways/eternal_aeon/ETERNAL_AEON.md). Every key is a wheel: sneak + key chooses an entry, the key alone fires
 * the last pick. No entry has a cooldown: spirituality is the limit.
 *
 * Every key is built:
 *   1 Dance           Summoning Dance, Borrowed Power, Enigmatic Dance, Wall of Spirituality, Memory Dance, Rhythm Step (9)   EternalAeonDance
 *   2 Ritual Spells   Read Luck, Prophecy Spell, Misfortune Gift, Animal Hide, Substitution, Exorcism (8)      EternalAeonRituals
 *   3 Contract Book   a list: Sign a Contract, Annul a Contract, then one row per Contract (7)              EternalAeonContracts
 *   4 Endurance       Endure, Mental Compression, Strength Compression, Erupt (6), Pent-up         EternalAeonEndurance
 *   5 River of Fate   Fate Observation, Appropriation, Exchange, Magnified Fate, Fate Ritual (5)       EternalAeonFate
 *   (key 4 also holds the Mythical Creature Form from Sequence 4)                                 EternalAeonForm
 *   6 The Circle      Circle of Self / Another / Place, Close the Circle (4), Present State (3)       EternalAeonCircle
 *   7 Past, Present, Future   a list of 10: Present, Past, Future and Cycle (3 to 0)             EternalAeonTrinity
 *
 * The Bestiary (bestiary/) is one declaration per creature for both the Summoning Dance and Contracts: add a creature
 * there. To add a wheel ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...)
 * with a .description(...) and .costBy(EternalAeon::cost) below, and its icon in tools/model_gen/eternal_aeon/icons.py.
 * Looks: EternalAeonFx. Numbers: the top of each key's class. Passives: SequencePassives ("Eternal Aeon") and passives(...) here.
 *
 * Beginning, Process, End (the sacred three, every Sequence): every third Eternal Aeon cast within BEAD_WINDOW is the End:
 * it costs half (cost) and lands a third stronger (power). Three beads by the hotbar count them.
 */
public class EternalAeon {

    public static final String PATHWAY = "Eternal Aeon";

    // =========================
    // The Sequences
    // =========================
    public static final int DANCER = 9;
    public static final int ALMS_MONK = 8;
    public static final int CONTRACTEE = 7;
    public static final int ASCETIC = 6;
    public static final int FATE_APPROPRIATOR = 5;
    public static final int CIRCLE_INHABITANT = 4;
    public static final int SUFFERER = 3;
    public static final int SINNER = 2;
    public static final int ANGEL_OF_REDEMPTION = 1;
    public static final int ETERNAL_AEON = 0;

    /** Every Sequence past the one an ability unlocks at makes it this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    // Beginning, Process, End
    static final int BEAD_WINDOW = 400;                      // three casts within 20 seconds
    static final float END_POWER = 4f / 3f;                  // the End lands a third stronger...
    static final float END_COST = 0.5f;                      // ...and costs half
    static final String BEADS = "angel_of_redemption_beads";
    static final String BEADS_UNTIL = "eternal_aeon_beads_until";
    static final String BEAD_COUNTER = "angel_of_redemption_beads";

    // Passives
    static final double RHYTHM_SPEED = 0.08;                 // Dancer: 8% faster
    static final double CONTRACTEE_SPEED = 0.12;             // Contractee: 12% faster
    static final float RHYTHM_FALL = 0.7f;                   // 30% less fall damage
    static final double HUMILITY_DISCOUNT = 0.75;            // Ritual Spells cost 25% less...
    static final double HUMILITY_LONGER = 1.25;              // ...and last 25% longer

    // Shortened rites: the Ascetic's transformation (Strength Compression's giant or the Mythical Form) hurries every
    // ritual's prayer, and from SHORT_RITES_SEQUENCE on they are always shortened
    static final double RITE_SHORTENED = 0.5;                // rites take half as long (rounded up, at least 1 second)
    static final int SHORT_RITES_SEQUENCE = FATE_APPROPRIATOR;
    static final String SHORTENED_NOTE = " Rites take half as long while you are transformed as an Ascetic (a giant or the Mythical Form), and always from Sequence 5.";
    static final int HUMILITY_STACKS = 9;                    // while you carry this many stacks or fewer
    private static final net.minecraft.resources.Identifier SPEED = Physique.id("eternal_aeon_rhythm_speed");

    // =========================
    // The wheels
    // =========================

    static final AbilityWheel DANCE = wheel("angel_of_redemption_dance", "Dance")
            .entry("summoning_dance", EternalAeonFx.icon("summoning_dance"), "Summoning Dance",
                    EternalAeonDance.SUMMON_SEQUENCE, EternalAeonDance.SUMMON_COST, 0, EternalAeonDance::summoningDance)
            .description(EternalAeonDance::summonDescription)
            .free(EternalAeonDance::possessed)
            .costBy(EternalAeon::cost)
            .notCopyable()
            .entry("borrowed_power", EternalAeonFx.icon("borrowed_power"), "Borrowed Power",
                    EternalAeonDance.SUMMON_SEQUENCE, 0, 0, EternalAeonDance::borrowedPower)
            .description(EternalAeonDance::borrowedDescription)
            .notCopyable()
            .entry("enigmatic_dance", EternalAeonFx.icon("enigmatic_dance"), "Enigmatic Dance",
                    EternalAeonDance.ENIGMA_SEQUENCE, EternalAeonDance.ENIGMA_COST, 0, EternalAeonDance::enigmaticDance)
            .description("A dance that appeases the Circle of Inevitability. The black thorn sigil burns on your chest and weakens hostile creatures around you for 10 seconds. Danced at a Ritual Table of the Circle, it counts as a prayer.")
            .costBy(EternalAeon::cost)
            .entry("wall_of_spirituality", EternalAeonFx.icon("wall_of_spirituality"), "Spirit Wall",
                    EternalAeonDance.WALL_SEQUENCE, EternalAeonDance.WALL_COST, 0, EternalAeonDance::wallOfSpirituality)
            .description("A ring of spirituality 6 blocks across for 60 seconds. Spirits and summoned creatures cannot cross it, and dances inside it draw nothing unwanted. Pick it again to end it.")
            .costBy(EternalAeon::cost)
            .entry("memory_dance", EternalAeonFx.icon("memory_dance"), "Memory Dance",
                    EternalAeonDance.MEMORY_SEQUENCE, 1, 0, EternalAeonDance::memoryDance)
            .description("Costs all your spirituality. Dance over something that died in the last minute and glimpse one of its memories: who killed it, what killed it, or its last sight. You cannot ask it anything.")
            .costBy((player, cost) -> Math.max(1, (int) SoulCore.getSpirituality(player)))
            .entry("rhythm_step", EternalAeonFx.icon("rhythm_step"), "Rhythm Step",
                    EternalAeonDance.STEP_SEQUENCE, EternalAeonDance.STEP_COST, 0, EternalAeonDance::rhythmStep)
            .description(player -> "A dancer's sidestep: slip " + (player != null && Beyonder.hasSequence(player, FATE_APPROPRIATOR) ? 6 : 4)
                    + " blocks the way you are moving (back if you stand still), untouchable for a moment, with no fall damage.")
            .costBy(EternalAeon::cost);

    static final AbilityWheel RITUALS = wheel("angel_of_redemption_rituals", "Ritual Spells")
            .entry("read_luck", EternalAeonFx.icon("read_luck"), "Read Luck",
                    EternalAeonRituals.READ_SEQUENCE, EternalAeonRituals.READ_COST, 0, EternalAeonRituals::readLuck)
            .description(player -> "For 30 seconds see the fortune of everything within 24 blocks: gold for good luck, ashen red for bad, a black flicker when a disaster is on its way, pink for love."
                    + (player != null && Beyonder.hasSequence(player, CONTRACTEE) ? " You read what you look at exactly." : ""))
            .costBy(EternalAeon::ritualCost)
            .entry("prophecy_spell", EternalAeonFx.icon("prophecy_spell"), "Prophecy Spell",
                    EternalAeonRituals.PROPHECY_SEQUENCE, EternalAeonRituals.PROPHECY_COST, 0, EternalAeonRituals::prophecySpell)
            .description("Needs a tulip, a spider eye and a feather. Pour the concoction into the mouth of an undead you look at and ask it three questions about the future. Only the future, and one thing per question.")
            .costBy(EternalAeon::ritualCost)
            .entry("misfortune_gift", EternalAeonFx.icon("misfortune_gift"), "Misfortune Gift",
                    EternalAeonRituals.GIFT_SEQUENCE, EternalAeonRituals.GIFT_COST, 0, EternalAeonRituals::misfortuneGift)
            .description("Needs a resin clump and bad luck. Pray your bad luck into the item in your off hand: your luck mends now. Whoever takes it when it is not theirs to take inherits your misfortune; left unpassed for 3 days, it sinks back into you.")
            .costBy(EternalAeon::ritualCost)
            .entry("animal_hide", EternalAeonFx.icon("animal_hide"), "Animal Hide",
                    EternalAeonRituals.HIDE_SEQUENCE, EternalAeonRituals.HIDE_COST, 0, EternalAeonRituals::animalHide)
            .description(EternalAeonRituals::hideDescription)
            .costBy(EternalAeon::ritualCost)
            .free(EternalAeonRituals::disguised)
            .entry("substitution", EternalAeonFx.icon("substitution"), "Substitution",
                    EternalAeonRituals.SUB_SEQUENCE, EternalAeonRituals.SUB_COST, 0, EternalAeonRituals::substitution)
            .description("Near your bed, give every emerald you carry to the villager, tame animal or ally you look at: for 10 minutes it lives as you. Misfortune, curses and creatures hunting you find it instead.")
            .costBy(EternalAeon::ritualCost)
            .notCopyable()
            .entry("exorcism", EternalAeonFx.icon("exorcism"), "Exorcism",
                    EternalAeonRituals.EXORCISM_SEQUENCE, EternalAeonRituals.EXORCISM_COST, 0, EternalAeonRituals::exorcism)
            .description(player -> riteWords(player, EternalAeonRituals.EXORCISM_RITE) + ": spirits, wraiths and other people's summons within 12 blocks are unmade, weak undead are banished and strong ones lose 30% of their health. Hold a name tag with a creature's true name to banish even a strong one." + SHORTENED_NOTE)
            .costBy(EternalAeon::ritualCost);

    static final AbilityWheel ENDURANCE = wheel("angel_of_redemption_endurance", "Endurance")
            .entry("endure", EternalAeonFx.icon("endure"), "Endure",
                    EternalAeonEndurance.ENDURE_SEQUENCE, EternalAeonEndurance.ENDURE_COST, 0, EternalAeonEndurance::endure)
            .description("Brace for 5 seconds: no knockback, 30% less damage, and every point of damage you take is stored as 2 Pent-up.")
            .costBy(EternalAeon::cost)
            .entry("mental_compression", EternalAeonFx.icon("mental_compression"), "Mental Compression",
                    EternalAeonEndurance.MENTAL_SEQUENCE, EternalAeonEndurance.MENTAL_COST, 0, EternalAeonEndurance::mentalCompression)
            .description("Press your emotions and desires down. Fear, taunts and madness are stored as Pent-up instead of felt, and Contract burdens and sealed artifact downsides weigh 30% less. Pick it again to let go. Vent often: 30 seconds at full Pent-up and you snap.")
            .costBy(EternalAeon::cost)
            .free(EternalAeonEndurance::mentalOn)
            .entry("strength_compression", EternalAeonFx.icon("strength_compression"), "Strength Compression",
                    EternalAeonEndurance.STRENGTH_SEQUENCE, EternalAeonEndurance.STRENGTH_COST, 0, EternalAeonEndurance::strengthCompression)
            .description("Compress your strength for 2 seconds, then let go: a quarter of your spirituality floods back and you swell into a giant for 90 seconds (5 more for every 10 Pent-up it uses). Weak and slow for 10 seconds afterwards. Pick it again to shrink back.")
            .costBy(EternalAeon::cost)
            .free(player -> player.getPersistentData().getBooleanOr(EternalAeonEndurance.GIANT, false))
            .entry("erupt", EternalAeonFx.icon("erupt"), "Erupt",
                    EternalAeonEndurance.ERUPT_SEQUENCE, EternalAeonEndurance.ERUPT_COST, 0, EternalAeonEndurance::erupt)
            .description("Let out everything you held in: a shockwave that grows with your Pent-up (34 damage over 9 blocks at 100), and 1% of your spirituality back for each Pent-up. Empties it.")
            .costBy(EternalAeon::cost)
            .entry("mythical_form", EternalAeonFx.icon("mythical_form"), "Mythical Form",
                    EternalAeonForm.FORM_SEQUENCE, EternalAeonForm.FORM_COST, 0, EternalAeonForm::mythicalForm)
            .description(EternalAeonForm::description)
            .costBy(EternalAeon::cost)
            .free(EternalAeonForm::inForm)
            .notCopyable();

    static final AbilityWheel FATE = wheel("angel_of_redemption_fate", "River of Fate")
            .entry("fate_observation", EternalAeonFx.icon("fate_observation"), "Fate Observation",
                    EternalAeonFate.OBSERVE_SEQUENCE, EternalAeonFate.OBSERVE_COST, 0, EternalAeonFate::fateObservation)
            .description(player -> "Look at a creature within 32 blocks and read its River of Fate: its past, its present and what is coming."
                    + (player != null && Beyonder.hasSequence(player, CIRCLE_INHABITANT) ? " You filter out the dangerous parts."
                    : " Reading something two Sequences above you costs 2 Madness."))
            .costBy(EternalAeon::cost)
            .entry("fate_appropriation", EternalAeonFx.icon("fate_appropriation"), "Fate Appropriation",
                    EternalAeonFate.TAKE_SEQUENCE, EternalAeonFate.TAKE_COST, 0, EternalAeonFate::fateAppropriation)
            .description(player -> "Reach into a creature's River of Fate within 15 blocks and pull out a Fate Fragment: Fortune, Misfortune, Youth, Flight or Vigor, or a Death from a body that died in the last 30 seconds. Or steal all its Luck or Hex straight into your own. Hold still and do not strike it; heavier and stronger fates take longer."
                    + (player != null && Beyonder.hasSequence(player, CIRCLE_INHABITANT) ? " Instant after a Fate Observation of it." : ""))
            .costBy(EternalAeon::cost)
            .entry("fate_exchange", EternalAeonFx.icon("fate_exchange"), "Fate Exchange",
                    EternalAeonFate.EXCHANGE_SEQUENCE, EternalAeonFate.EXCHANGE_COST, 0, EternalAeonFate::fateExchange)
            .description("Put one of your Fate Fragments into the creature you look at (or yourself, looking at nothing) and take one of its fates back. The same kind swaps at once; different kinds take 6 seconds. A given Death comes for it 5 seconds later.")
            .costBy(EternalAeon::cost)
            .entry("magnified_fate", EternalAeonFx.icon("magnified_fate"), "Magnified Fate",
                    EternalAeonFate.MAGNIFY_SEQUENCE, EternalAeonFate.MAGNIFY_COST, 0, EternalAeonFate::magnifiedFate)
            .description("Lean on a creature's next ten seconds toward the misfortune its surroundings already hold: a stumble near a cliff, fire near lava, lightning in a storm, a monster turning on it, a dropped weapon, a missed blow.")
            .costBy(EternalAeon::cost)
            .entry("fate_ritual", EternalAeonFx.icon("fate_ritual"), "Fate Ritual",
                    EternalAeonFate.RITUAL_SEQUENCE, EternalAeonFate.RITUAL_COST, 0, EternalAeonFate::fateRitual)
            .description(player -> "Needs a tulip. " + riteWords(player, EternalAeonFate.RITUAL_SECONDS) + " on a creature you touched in the last 30 minutes, wherever it is: bend its fate for 10 minutes toward Misfortune, Fortune, Weariness, Peril or Solitude. You choose the direction, never the details.")
            .costBy(EternalAeon::cost);

    static final AbilityWheel CIRCLE = wheel("angel_of_redemption_circle", "The Circle")
            .entry("circle_of_self", EternalAeonFx.icon("circle_of_self"), "Circle of Self",
                    EternalAeonCircle.CIRCLE_SEQUENCE, EternalAeonCircle.SELF_COST, 0, EternalAeonCircle::circleOfSelf)
            .description("Draw a Circle around yourself. When its trigger is met you return to how you were when you drew it. After the last loop, the Destined Fate you chose arrives.")
            .costBy(EternalAeon::cost)
            .free(EternalAeonForm::circlesFree)
            .notCopyable()
            .entry("circle_of_another", EternalAeonFx.icon("circle_of_another"), "Circle of Another",
                    EternalAeonCircle.CIRCLE_SEQUENCE, EternalAeonCircle.ANOTHER_COST, 0, EternalAeonCircle::circleOfAnother)
            .description("Draw a Circle around the creature you look at. Each time it meets the trigger it loops back to how it was. Creatures stronger than you shrug off half of it; two Sequences up it fails.")
            .costBy(EternalAeon::cost)
            .free(EternalAeonForm::circlesFree)
            .notCopyable()
            .entry("circle_of_place", EternalAeonFx.icon("circle_of_place"), "Circle of Place",
                    EternalAeonCircle.CIRCLE_SEQUENCE, EternalAeonCircle.PLACE_COST, 0, EternalAeonCircle::circleOfPlace)
            .description("Draw a Circle 48 blocks across. Enemies who reach its edge walk back in, and when its trigger is met everyone inside returns to how they were. Your side is left out.")
            .costBy(EternalAeon::cost)
            .free(EternalAeonForm::circlesFree)
            .notCopyable()
            .entry("close_the_circle", EternalAeonFx.icon("close_the_circle"), "Close the Circle",
                    EternalAeonCircle.CIRCLE_SEQUENCE, 0, 0, EternalAeonCircle::closeTheCircle)
            .description("End your Circle now. Its Destined Fate does not arrive.")
            .notCopyable()
            .entry("present_state", EternalAeonFx.icon("present_state"), "Present State",
                    EternalAeonCircle.PRESENT_SEQUENCE, EternalAeonCircle.PRESENT_COST, 0, EternalAeonCircle::presentState)
            .description("Fix your mind in the present for 30 seconds: fear, sleep, silence and madness slide off, and none of it sets off your own Circle.")
            .costBy(EternalAeon::cost);

    static final AbilityWheel TRINITY = wheel("angel_of_redemption_trinity", "Past, Present, Future")
            .entry("reenactment", EternalAeonFx.icon("reenactment"), "Present: Reenactment",
                    EternalAeonTrinity.REENACT_SEQUENCE, EternalAeonTrinity.REENACT_COST, 0, EternalAeonTrinity::reenactment)
            .description("Give one of your Sufferings back: a hurt you survived (10% of your health or more) is reproduced on the creature you look at, as strong as it was deep. Each can be given back three times.")
            .costBy(EternalAeon::cost)
            .notCopyable()
            .entry("return_to_the_past", EternalAeonFx.icon("return_to_the_past"), "Past: Return to the Past",
                    EternalAeonTrinity.PAST_SEQUENCE, EternalAeonTrinity.PAST_COST, 0, EternalAeonTrinity::returnToThePast)
            .description("Step back into a moment up to 30 seconds ago (where you stood, your body, your spirituality), or wear one of your past selves for 30 seconds.")
            .costBy(EternalAeon::cost)
            .notCopyable()
            .entry("sins_come_due", EternalAeonFx.icon("sins_come_due"), "Past: Sins Come Due",
                    EternalAeonTrinity.SINS_SEQUENCE, EternalAeonTrinity.SINS_COST, 0, EternalAeonTrinity::sinsComeDue)
            .description("Anchor a creature's past sins: it takes half of every harm it did in the last five minutes, and more for every life it took.")
            .costBy(EternalAeon::cost)
            .entry("false_cause", EternalAeonFx.icon("false_cause"), "Past: False Cause",
                    EternalAeonTrinity.FALSE_SEQUENCE, EternalAeonTrinity.FALSE_COST, 0, EternalAeonTrinity::falseCause)
            .description("Plant a false cause in a creature's past: an old wound, a sleepless week, a broken oath or a debt. It is washed away within a second, but what it caused stays.")
            .costBy(EternalAeon::cost)
            .entry("fixed_fate", EternalAeonFx.icon("fixed_fate"), "Future: Fixed Fate",
                    EternalAeonTrinity.FIXED_SEQUENCE, EternalAeonTrinity.FIXED_COST, 0, EternalAeonTrinity::fixedFate)
            .description("Fix up to three creatures onto one current: they will live, will not escape, will fall, or will miss. Fixing something greater than you lashes back.")
            .costBy(EternalAeon::cost)
            .entry("a_new_possibility", EternalAeonFx.icon("a_new_possibility"), "Future: A New Possibility",
                    EternalAeonTrinity.NEW_SEQUENCE, EternalAeonTrinity.NEW_COST, 0, EternalAeonTrinity::aNewPossibility)
            .description("Make a way out where there was none: seals, exile, locks, silence, stored damage, a coming death or an enemy's Circle break, for you or the ally you look at. Falling into lava or the void, you land on your last safe ground.")
            .costBy(EternalAeon::cost)
            .entry("through_the_river", EternalAeonFx.icon("through_the_river"), "Future: Through the River",
                    EternalAeonTrinity.RIVER_SEQUENCE, EternalAeonTrinity.RIVER_COST, 0, EternalAeonTrinity::throughTheRiver)
            .description("Dive into the River of Fate for 3 seconds, untouchable, then rise in holy light into the future you chose: unharmed, elsewhere, or unburdened. Once every 3 minutes.")
            .costBy(EternalAeon::cost)
            .entry("it_is_inevitable", EternalAeonFx.icon("it_is_inevitable"), "Cycle: It Is Inevitable",
                    EternalAeonTrinity.CYCLE_SEQUENCE, EternalAeonTrinity.CYCLE_COST, 0, EternalAeonTrinity::itIsInevitable)
            .description("Name the end of up to three creatures. In 30 seconds it comes, and nothing they do can stop it; only killing you can.")
            .costBy(EternalAeon::cost)
            .notCopyable()
            .entry("the_great_cycle", EternalAeonFx.icon("the_great_cycle"), "Cycle: The Great Cycle",
                    EternalAeonTrinity.CYCLE_SEQUENCE, EternalAeonTrinity.CYCLE_COST, 0, EternalAeonTrinity::theGreatCycle)
            .description("Loop the whole battlefield: for 27 seconds every enemy within 64 blocks is sent back each time it acts, while you are not. Then one Destined Fate falls on them all.")
            .costBy(EternalAeon::cost)
            .notCopyable()
            .entry("every_suffering", EternalAeonFx.icon("every_suffering"), "Cycle: Every Suffering",
                    EternalAeonTrinity.CYCLE_SEQUENCE, EternalAeonTrinity.CYCLE_COST, 0, EternalAeonTrinity::everySuffering)
            .description("The Calamity of the Aeon: every Suffering in your ledger is reenacted at once at 150% on every enemy within 32 blocks, and the ledger empties.")
            .costBy(EternalAeon::cost)
            .notCopyable();

    static {
        EternalAeonCircle.init();
        EternalAeonTrinity.init();
        EternalAeonEndurance.init();                         // Mental Compression's immunities and Suppression share
    }

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns()
                .onCast((player, sl, entry) -> counted(player, sl));
    }

    // =========================
    // The keys
    // =========================

    /** Key 1: the Dance wheel. */
    public static void eternalAeonDance(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, DANCER)) DANCE.press(player);
    }

    /** Key 2: the Ritual Spells wheel. */
    public static void eternalAeonRituals(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, ALMS_MONK)) RITUALS.press(player);
    }

    /** Key 3: the Contract Book (a list: sneak + key opens it, the key alone casts the readied Contract). */
    public static void eternalAeonContracts(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (!ready(player, bypassClassCheck, CONTRACTEE) || !(player instanceof ServerPlayer serverPlayer)) return;
        if (player.isShiftKeyDown()) EternalAeonContracts.openBook(serverPlayer);
        else EternalAeonContracts.castReady(serverPlayer, sl);
    }

    /** Key 4: the Endurance wheel. */
    public static void eternalAeonEndurance(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, ASCETIC)) ENDURANCE.press(player);
    }

    /** Key 6: The Circle wheel. */
    public static void eternalAeonCircle(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, CIRCLE_INHABITANT)) CIRCLE.press(player);
    }

    /** Key 7: Past, Present, Future (a list: it has 10 entries). */
    public static void eternalAeonTrinity(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SUFFERER)) TRINITY.press(player);
    }

    /** Key 5: the River of Fate wheel. */
    public static void eternalAeonFate(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, FATE_APPROPRIATOR)) FATE.press(player);
    }

    // =========================
    // Beginning, Process, End
    // =========================

    /** True when the next Eternal Aeon cast of this player is the third: the End. */
    public static boolean isEnd(Player player) {
        return player.getPersistentData().getIntOr(BEADS, 0) == 2
                && player.getPersistentData().getLongOr(BEADS_UNTIL, 0L) > player.level().getGameTime();
    }

    /** Every wheel entry's cost: half on the End. */
    static int cost(ServerPlayer player, int cost) {
        return isEnd(player) ? Math.max(1, Math.round(cost * END_COST)) : cost;
    }

    /** A Ritual Spell's cost: Humility and the End. */
    static int ritualCost(ServerPlayer player, int cost) {
        return cost(player, humble(player) ? (int) Math.round(cost * HUMILITY_DISCOUNT) : cost);
    }

    /** An Eternal Aeon Beyonder cast went off: one more bead; the third is the End. */
    static void counted(ServerPlayer player, ServerLevel sl) {
        var data = player.getPersistentData();
        long now = sl.getGameTime();
        int beads = data.getLongOr(BEADS_UNTIL, 0L) > now ? data.getIntOr(BEADS, 0) + 1 : 1;
        if (beads >= 3) {
            beads = 0;
            EternalAeonFx.flash(sl, EternalAeonFx.LOOP_ARROW, player.position().add(0, player.getBbHeight() + 0.6, 0),
                    player.getYRot(), EternalAeonFx.TULIP_CRIMSON, 0.8f, 24);
            endLook(sl, player);
        } else beadLook(sl, player, beads);
        data.putInt(BEADS, beads);
        data.putLong(BEADS_UNTIL, now + BEAD_WINDOW);
        HudCounter.show(player, BEAD_COUNTER, EternalAeonFx.icon("the_great_cycle"),
                beads == 2 ? "The End" : "Beads", beads, 3, beads == 2 ? 0xC2324B : 0xDCE2F4);
    }

    /** Beginning or Process: a bead slides along the string (only the caster hears it click). */
    static void beadLook(ServerLevel sl, ServerPlayer player, int beads) {
        EternalAeonFx.beadRing(sl, player, beads, beads == 2 ? EternalAeonFx.TULIP_CRIMSON : EternalAeonFx.SLATE_LIGHT);
        EternalAeonFx.soundFor(player, "bead", 0.5f, beads == 2 ? 1.12f : 1f);
    }

    /** The End: the third bead closes the string, thorns and petals fall. */
    static void endLook(ServerLevel sl, ServerPlayer player) {
        EternalAeonFx.beadRing(sl, player, 3, EternalAeonFx.TULIP_CRIMSON);
        EternalAeonFx.thornBurst(sl, player.position().add(0, player.getBbHeight() + 0.6, 0), 8, 0.16);
        EternalAeonFx.petals(sl, player.position(), 1.2, 2.4, 8);
        EternalAeonFx.sound(sl, player.position(), "the_end", 0.8f, 1f);
    }

    /** How much stronger an ability unlocked at 'sequence' lands for this caster now (growth, and a third more on the End). */
    public static float power(LivingEntity caster, int sequence) {
        int past = 0;
        for (int s = sequence - 1; s >= 0; s--) if (Beyonder.hasSequence(caster, s)) past++;
        float growth = 1f + GROWTH_PER_SEQUENCE * past;
        return caster instanceof Player player && isEnd(player) ? growth * END_POWER : growth;
    }

    /** True while this caster's rituals are shortened: transformed as an Ascetic, or always from SHORT_RITES_SEQUENCE. */
    static boolean ritesShortened(Player player) {
        if (player == null || !isEternalAeon(player, ASCETIC)) return false;
        return Beyonder.hasSequence(player, SHORT_RITES_SEQUENCE)
                || player.getPersistentData().getBooleanOr(EternalAeonEndurance.GIANT, false)
                || EternalAeonForm.inForm(player);
    }

    /** How many seconds of prayer a ritual takes for this caster (see ritesShortened). */
    static int riteSeconds(Player player, int seconds) {
        return ritesShortened(player) ? Math.max(1, (int) Math.ceil(seconds * RITE_SHORTENED)) : seconds;
    }

    /** The words a ritual's hover text uses for its length, e.g. "A 6-second rite" or "A 3-second rite". */
    static String riteWords(ServerPlayer player, int seconds) {
        return "A " + riteSeconds(player, seconds) + "-second rite";
    }

    /** A duration scaled for the caster: Humility makes Ritual Spells last longer. */
    static int ritualTicks(Player player, int ticks) {
        return humble(player) ? (int) Math.round(ticks * HUMILITY_LONGER) : ticks;
    }

    /** Humility (Alms Monk): nothing heavier than leather, and few enough item stacks: you live like a beggar. */
    static boolean humble(Player player) {
        if (!isEternalAeon(player, ALMS_MONK)) return false;
        for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
                net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.FEET}) {
            var armor = player.getItemBySlot(slot);
            if (!armor.isEmpty() && !armor.getItem().getDescriptionId().contains("leather")) return false;
        }
        int stacks = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (!inventory.getItem(i).isEmpty()) stacks++;
        return stacks <= HUMILITY_STACKS;
    }

    // =========================
    // Passives (the ones that are not one SequencePassives line)
    // =========================

    /** Once a second for every player: Rhythm Master's and the Contractee's speed is on only while it should be. */
    static void bodyTick(ServerPlayer player) {
        boolean mine = SoulCore.getPathway(player).equals(PATHWAY);
        double speed = !mine ? 0 : Beyonder.hasSequence(player, CONTRACTEE) ? CONTRACTEE_SPEED : RHYTHM_SPEED;
        Physique.keep(player, Attributes.MOVEMENT_SPEED, SPEED, speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, speed > 0);
    }

    /** Alms Monk, Endurance: powder snow never freezes you, Nausea never takes, hunger drains slower. */
    public static void endurance(Player player) {
        player.setTicksFrozen(0);
        player.removeEffect(MobEffects.NAUSEA);
        var food = player.getFoodData();
        if (food.getSaturationLevel() < food.getFoodLevel()) food.setSaturation(Math.min(food.getFoodLevel(), food.getSaturationLevel() + 0.05f));
    }

    /** Alms Monk, Luck Intuition: a faint luck halo over whatever you look at. */
    public static void luckIntuition(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel sl)) return;
        LivingEntity seen = Spells.aimLiving(serverPlayer, sl, 16, false, e -> e != player);
        if (seen != null) EternalAeonRituals.halo(sl, seen, 24, 0.6f);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class EternalAeonEvents {

        @SubscribeEvent
        public static void onEternalAeonTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (player.tickCount % 20 == 0) bodyTick(player);
            if (!SoulCore.getPathway(player).equals(PATHWAY)) return;
            BestiaryPowers.tick(player);
            EternalAeonDance.tick(player, sl);
            if (player.tickCount % 20 != 0) return;
            EntitySight.tick(player);
            EternalAeonDance.secondTick(player, sl);
            EternalAeonRituals.secondTick(player, sl);
            EternalAeonEndurance.secondTick(player, sl);
            EternalAeonFate.secondTick(player, sl);
            EternalAeonCircle.secondTick(player, sl);
            if (player.getPersistentData().getLongOr(BEADS_UNTIL, 0L) <= sl.getGameTime()
                    && player.getPersistentData().getIntOr(BEADS, 0) > 0) {
                player.getPersistentData().putInt(BEADS, 0);
                HudCounter.hide(player, BEAD_COUNTER);
            }
        }

        @SubscribeEvent
        public static void onEternalAeonContractsTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 20 != 0
                    || !(player.level() instanceof ServerLevel sl)) return;
            EternalAeonContracts.secondTick(player, sl);          // burdens stay even if the Pathway changes
        }

        @SubscribeEvent
        public static void onEternalAeonHurt(LivingHurtEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            var source = event.getSource();
            if (source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker)
                BestiaryPowers.hit(attacker, event.getEntity());
            EternalAeonMobs.hurt(event.getEntity(), event.getAmount());
            EternalAeonDance.hurt(event);
            EternalAeonRituals.hurt(event);
        }

        @SubscribeEvent
        public static boolean onEternalAeonFall(LivingFallEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            if (BestiaryPowers.fall(event.getEntity(), event.getDistance())) return true;
            if (event.getEntity() instanceof Player player && isEternalAeon(player, DANCER))
                event.setDamageMultiplier(event.getDamageMultiplier() * RHYTHM_FALL);
            return false;
        }

        @SubscribeEvent
        public static void onEternalAeonDeath(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            EternalAeonDance.died(event);
        }

        @SubscribeEvent
        public static void onEternalAeonLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onEternalAeonRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }
    }

    // =========================
    // Shared helpers
    // =========================

    public static boolean isEternalAeon(Player player, int sequence) {
        return SoulCore.getPathway(player).equals(PATHWAY) && Beyonder.hasSequence(player, sequence);
    }

    /** The same for anyone: a player as above, a Beyonder mob of this Pathway by its own Sequence. */
    public static boolean isEternalAeon(LivingEntity entity, int sequence) {
        if (entity instanceof Player player) return isEternalAeon(player, sequence);
        return PATHWAY.equals(Beyonders.pathwayOf(entity)) && Beyonder.hasSequence(entity, sequence);
    }

    /** Has this Pathway (or the check is skipped) and has reached the Sequence the key needs. */
    static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { EternalAeonForm.mythicalForm(player, sl); }

    /** The Sequence this player is at (9 if they have none). */
    static int sequenceOf(Player player) {
        for (int s = Beyonder.STRONGEST_SEQUENCE; s <= Beyonder.WEAKEST_SEQUENCE; s++) if (Beyonder.hasSequence(player, s)) return s;
        return Beyonder.WEAKEST_SEQUENCE;
    }

    static Vec3 chest(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.65, 0);
    }

    /** After a relog or a death: nothing of the timed casts is left over. Contracts, gifts and Fate Fragments are kept. */
    static void clearState(Player player) {
        player.getPersistentData().remove(BEADS);
        player.getPersistentData().remove(BEADS_UNTIL);
        HudCounter.hide(player, BEAD_COUNTER);                     // else a dead player's beads stay on screen
        BestiaryPowers.clear(player);
        EternalAeonDance.clearState(player);
        EternalAeonRituals.clearState(player);
        EternalAeonEndurance.clearState(player);
        EternalAeonFate.clearState(player);
        EternalAeonCircle.clearState(player);
        EternalAeonTrinity.clearState(player);
    }
}
