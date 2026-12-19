package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.BestiaryPowers;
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
 * Angel Of Redemption: the Circle of Inevitability pathway, Dancer (9) to Eternal Aeon (0)
 * (docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md). Every key is a wheel: sneak + key chooses an entry, the key alone fires
 * the last pick. No entry has a cooldown: spirituality is the limit.
 *
 * Every key is built:
 *   1 Dance           Summoning Dance, Borrowed Power, Enigmatic Dance, Wall of Spirituality, Memory Dance, Rhythm Step (9)   AngelOfRedemptionDance
 *   2 Ritual Spells   Read Luck, Prophecy Spell, Misfortune Gift, Animal Hide, Substitution, Exorcism (8)      AngelOfRedemptionRituals
 *   3 Contract Book   a list: Sign a Contract, Annul a Contract, then one row per Contract (7)              AngelOfRedemptionContracts
 *   4 Endurance       Endure, Mental Compression, Strength Compression, Erupt (6), Pent-up         AngelOfRedemptionEndurance
 *   5 River of Fate   Fate Observation, Appropriation, Exchange, Magnified Fate, Fate Ritual (5)       AngelOfRedemptionFate
 *   (key 4 also holds the Mythical Creature Form from Sequence 4)                                 AngelOfRedemptionForm
 *   6 The Circle      Circle of Self / Another / Place, Close the Circle (4), Present State (3)       AngelOfRedemptionCircle
 *   7 Past, Present, Future   a list of 10: Present, Past, Future and Cycle (3 to 0)             AngelOfRedemptionTrinity
 *
 * The Bestiary (bestiary/) is one declaration per creature for both the Summoning Dance and Contracts: add a creature
 * there. To add a wheel ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...)
 * with a .description(...) and .costBy(AngelOfRedemption::cost) below, and its icon in tools/model_gen/eternal_aeon/icons.py.
 * Looks: AngelOfRedemptionFx. Numbers: the top of each key's class. Passives: SequencePassives ("Angel Of Redemption") and passives(...) here.
 *
 * Beginning, Process, End (the sacred three, every Sequence): every third Angel Of Redemption cast within BEAD_WINDOW is the End:
 * it costs half (cost) and lands a third stronger (power). Three beads by the hotbar count them.
 */
public class AngelOfRedemption {

    public static final String PATHWAY = "Angel Of Redemption";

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
            .entry("summoning_dance", AngelOfRedemptionFx.icon("summoning_dance"), "Summoning Dance",
                    AngelOfRedemptionDance.SUMMON_SEQUENCE, AngelOfRedemptionDance.SUMMON_COST, 0, AngelOfRedemptionDance::summoningDance)
            .description(AngelOfRedemptionDance::summonDescription)
            .free(AngelOfRedemptionDance::possessed)
            .costBy(AngelOfRedemption::cost)
            .notCopyable()
            .entry("borrowed_power", AngelOfRedemptionFx.icon("borrowed_power"), "Borrowed Power",
                    AngelOfRedemptionDance.SUMMON_SEQUENCE, 0, 0, AngelOfRedemptionDance::borrowedPower)
            .description(AngelOfRedemptionDance::borrowedDescription)
            .notCopyable()
            .entry("enigmatic_dance", AngelOfRedemptionFx.icon("enigmatic_dance"), "Enigmatic Dance",
                    AngelOfRedemptionDance.ENIGMA_SEQUENCE, AngelOfRedemptionDance.ENIGMA_COST, 0, AngelOfRedemptionDance::enigmaticDance)
            .description("A dance that appeases the Circle of Inevitability. The black thorn sigil burns on your chest and weakens hostile creatures around you for 10 seconds. Danced at a Ritual Table of the Circle, it counts as a prayer.")
            .costBy(AngelOfRedemption::cost)
            .entry("wall_of_spirituality", AngelOfRedemptionFx.icon("wall_of_spirituality"), "Spirit Wall",
                    AngelOfRedemptionDance.WALL_SEQUENCE, AngelOfRedemptionDance.WALL_COST, 0, AngelOfRedemptionDance::wallOfSpirituality)
            .description("A ring of spirituality 6 blocks across for 60 seconds. Spirits and summoned creatures cannot cross it, and dances inside it draw nothing unwanted. Pick it again to end it.")
            .costBy(AngelOfRedemption::cost)
            .entry("memory_dance", AngelOfRedemptionFx.icon("memory_dance"), "Memory Dance",
                    AngelOfRedemptionDance.MEMORY_SEQUENCE, 1, 0, AngelOfRedemptionDance::memoryDance)
            .description("Costs all your spirituality. Dance over something that died in the last minute and glimpse one of its memories: who killed it, what killed it, or its last sight. You cannot ask it anything.")
            .costBy((player, cost) -> Math.max(1, (int) SoulCore.getSpirituality(player)))
            .entry("rhythm_step", AngelOfRedemptionFx.icon("rhythm_step"), "Rhythm Step",
                    AngelOfRedemptionDance.STEP_SEQUENCE, AngelOfRedemptionDance.STEP_COST, 0, AngelOfRedemptionDance::rhythmStep)
            .description(player -> "A dancer's sidestep: slip " + (player != null && Beyonder.hasSequence(player, FATE_APPROPRIATOR) ? 6 : 4)
                    + " blocks the way you are moving (back if you stand still), untouchable for a moment, with no fall damage.")
            .costBy(AngelOfRedemption::cost);

    static final AbilityWheel RITUALS = wheel("angel_of_redemption_rituals", "Ritual Spells")
            .entry("read_luck", AngelOfRedemptionFx.icon("read_luck"), "Read Luck",
                    AngelOfRedemptionRituals.READ_SEQUENCE, AngelOfRedemptionRituals.READ_COST, 0, AngelOfRedemptionRituals::readLuck)
            .description(player -> "For 30 seconds see the fortune of everything within 24 blocks: gold for good luck, ashen red for bad, a black flicker when a disaster is on its way, pink for love."
                    + (player != null && Beyonder.hasSequence(player, CONTRACTEE) ? " You read what you look at exactly." : ""))
            .costBy(AngelOfRedemption::ritualCost)
            .entry("prophecy_spell", AngelOfRedemptionFx.icon("prophecy_spell"), "Prophecy Spell",
                    AngelOfRedemptionRituals.PROPHECY_SEQUENCE, AngelOfRedemptionRituals.PROPHECY_COST, 0, AngelOfRedemptionRituals::prophecySpell)
            .description("Needs a tulip, a spider eye and a feather. Pour the concoction into the mouth of an undead you look at and ask it three questions about the future. Only the future, and one thing per question.")
            .costBy(AngelOfRedemption::ritualCost)
            .entry("misfortune_gift", AngelOfRedemptionFx.icon("misfortune_gift"), "Misfortune Gift",
                    AngelOfRedemptionRituals.GIFT_SEQUENCE, AngelOfRedemptionRituals.GIFT_COST, 0, AngelOfRedemptionRituals::misfortuneGift)
            .description("Needs a resin clump and bad luck. Pray your bad luck into the item in your off hand: your luck mends now. Whoever takes it when it is not theirs to take inherits your misfortune; left unpassed for 3 days, it sinks back into you.")
            .costBy(AngelOfRedemption::ritualCost)
            .entry("animal_hide", AngelOfRedemptionFx.icon("animal_hide"), "Animal Hide",
                    AngelOfRedemptionRituals.HIDE_SEQUENCE, AngelOfRedemptionRituals.HIDE_COST, 0, AngelOfRedemptionRituals::animalHide)
            .description(AngelOfRedemptionRituals::hideDescription)
            .costBy(AngelOfRedemption::ritualCost)
            .free(AngelOfRedemptionRituals::disguised)
            .entry("substitution", AngelOfRedemptionFx.icon("substitution"), "Substitution",
                    AngelOfRedemptionRituals.SUB_SEQUENCE, AngelOfRedemptionRituals.SUB_COST, 0, AngelOfRedemptionRituals::substitution)
            .description("Near your bed, give every emerald you carry to the villager, tame animal or ally you look at: for 10 minutes it lives as you. Misfortune, curses and creatures hunting you find it instead.")
            .costBy(AngelOfRedemption::ritualCost)
            .notCopyable()
            .entry("exorcism", AngelOfRedemptionFx.icon("exorcism"), "Exorcism",
                    AngelOfRedemptionRituals.EXORCISM_SEQUENCE, AngelOfRedemptionRituals.EXORCISM_COST, 0, AngelOfRedemptionRituals::exorcism)
            .description(player -> riteWords(player, AngelOfRedemptionRituals.EXORCISM_RITE) + ": spirits, wraiths and other people's summons within 12 blocks are unmade, weak undead are banished and strong ones lose 30% of their health. Hold a name tag with a creature's true name to banish even a strong one." + SHORTENED_NOTE)
            .costBy(AngelOfRedemption::ritualCost);

    static final AbilityWheel ENDURANCE = wheel("angel_of_redemption_endurance", "Endurance")
            .entry("endure", AngelOfRedemptionFx.icon("endure"), "Endure",
                    AngelOfRedemptionEndurance.ENDURE_SEQUENCE, AngelOfRedemptionEndurance.ENDURE_COST, 0, AngelOfRedemptionEndurance::endure)
            .description("Brace for 5 seconds: no knockback, 30% less damage, and every point of damage you take is stored as 2 Pent-up.")
            .costBy(AngelOfRedemption::cost)
            .entry("mental_compression", AngelOfRedemptionFx.icon("mental_compression"), "Mental Compression",
                    AngelOfRedemptionEndurance.MENTAL_SEQUENCE, AngelOfRedemptionEndurance.MENTAL_COST, 0, AngelOfRedemptionEndurance::mentalCompression)
            .description("Press your emotions and desires down. Fear, taunts and madness are stored as Pent-up instead of felt, and Contract burdens and sealed artifact downsides weigh 30% less. Pick it again to let go. Vent often: 30 seconds at full Pent-up and you snap.")
            .costBy(AngelOfRedemption::cost)
            .free(AngelOfRedemptionEndurance::mentalOn)
            .entry("strength_compression", AngelOfRedemptionFx.icon("strength_compression"), "Strength Compression",
                    AngelOfRedemptionEndurance.STRENGTH_SEQUENCE, AngelOfRedemptionEndurance.STRENGTH_COST, 0, AngelOfRedemptionEndurance::strengthCompression)
            .description("Compress your strength for 2 seconds, then let go: a quarter of your spirituality floods back and you swell into a giant for 90 seconds (5 more for every 10 Pent-up it uses). Weak and slow for 10 seconds afterwards. Pick it again to shrink back.")
            .costBy(AngelOfRedemption::cost)
            .free(player -> player.getPersistentData().getBooleanOr(AngelOfRedemptionEndurance.GIANT, false))
            .entry("erupt", AngelOfRedemptionFx.icon("erupt"), "Erupt",
                    AngelOfRedemptionEndurance.ERUPT_SEQUENCE, AngelOfRedemptionEndurance.ERUPT_COST, 0, AngelOfRedemptionEndurance::erupt)
            .description("Let out everything you held in: a shockwave that grows with your Pent-up (34 damage over 9 blocks at 100), and 1% of your spirituality back for each Pent-up. Empties it.")
            .costBy(AngelOfRedemption::cost)
            .entry("mythical_form", AngelOfRedemptionFx.icon("mythical_form"), "Mythical Form",
                    AngelOfRedemptionForm.FORM_SEQUENCE, AngelOfRedemptionForm.FORM_COST, 0, AngelOfRedemptionForm::mythicalForm)
            .description(AngelOfRedemptionForm::description)
            .costBy(AngelOfRedemption::cost)
            .free(AngelOfRedemptionForm::inForm)
            .notCopyable();

    static final AbilityWheel FATE = wheel("angel_of_redemption_fate", "River of Fate")
            .entry("fate_observation", AngelOfRedemptionFx.icon("fate_observation"), "Fate Observation",
                    AngelOfRedemptionFate.OBSERVE_SEQUENCE, AngelOfRedemptionFate.OBSERVE_COST, 0, AngelOfRedemptionFate::fateObservation)
            .description(player -> "Look at a creature within 32 blocks and read its River of Fate: its past, its present and what is coming."
                    + (player != null && Beyonder.hasSequence(player, CIRCLE_INHABITANT) ? " You filter out the dangerous parts."
                    : " Reading something two Sequences above you costs 2 Madness."))
            .costBy(AngelOfRedemption::cost)
            .entry("fate_appropriation", AngelOfRedemptionFx.icon("fate_appropriation"), "Fate Appropriation",
                    AngelOfRedemptionFate.TAKE_SEQUENCE, AngelOfRedemptionFate.TAKE_COST, 0, AngelOfRedemptionFate::fateAppropriation)
            .description(player -> "Reach into a creature's River of Fate within 15 blocks and pull out a Fate Fragment: Fortune, Misfortune, Youth, Flight or Vigor, or a Death from a body that died in the last 30 seconds. Or steal all its Luck or Hex straight into your own. Hold still and do not strike it; heavier and stronger fates take longer."
                    + (player != null && Beyonder.hasSequence(player, CIRCLE_INHABITANT) ? " Instant after a Fate Observation of it." : ""))
            .costBy(AngelOfRedemption::cost)
            .entry("fate_exchange", AngelOfRedemptionFx.icon("fate_exchange"), "Fate Exchange",
                    AngelOfRedemptionFate.EXCHANGE_SEQUENCE, AngelOfRedemptionFate.EXCHANGE_COST, 0, AngelOfRedemptionFate::fateExchange)
            .description("Put one of your Fate Fragments into the creature you look at (or yourself, looking at nothing) and take one of its fates back. The same kind swaps at once; different kinds take 6 seconds. A given Death comes for it 5 seconds later.")
            .costBy(AngelOfRedemption::cost)
            .entry("magnified_fate", AngelOfRedemptionFx.icon("magnified_fate"), "Magnified Fate",
                    AngelOfRedemptionFate.MAGNIFY_SEQUENCE, AngelOfRedemptionFate.MAGNIFY_COST, 0, AngelOfRedemptionFate::magnifiedFate)
            .description("Lean on a creature's next ten seconds toward the misfortune its surroundings already hold: a stumble near a cliff, fire near lava, lightning in a storm, a monster turning on it, a dropped weapon, a missed blow.")
            .costBy(AngelOfRedemption::cost)
            .entry("fate_ritual", AngelOfRedemptionFx.icon("fate_ritual"), "Fate Ritual",
                    AngelOfRedemptionFate.RITUAL_SEQUENCE, AngelOfRedemptionFate.RITUAL_COST, 0, AngelOfRedemptionFate::fateRitual)
            .description(player -> "Needs a tulip. " + riteWords(player, AngelOfRedemptionFate.RITUAL_SECONDS) + " on a creature you touched in the last 30 minutes, wherever it is: bend its fate for 10 minutes toward Misfortune, Fortune, Weariness, Peril or Solitude. You choose the direction, never the details.")
            .costBy(AngelOfRedemption::cost);

    static final AbilityWheel CIRCLE = wheel("angel_of_redemption_circle", "The Circle")
            .entry("circle_of_self", AngelOfRedemptionFx.icon("circle_of_self"), "Circle of Self",
                    AngelOfRedemptionCircle.CIRCLE_SEQUENCE, AngelOfRedemptionCircle.SELF_COST, 0, AngelOfRedemptionCircle::circleOfSelf)
            .description("Draw a Circle around yourself. When its trigger is met you return to how you were when you drew it. After the last loop, the Destined Fate you chose arrives.")
            .costBy(AngelOfRedemption::cost)
            .free(AngelOfRedemptionForm::circlesFree)
            .notCopyable()
            .entry("circle_of_another", AngelOfRedemptionFx.icon("circle_of_another"), "Circle of Another",
                    AngelOfRedemptionCircle.CIRCLE_SEQUENCE, AngelOfRedemptionCircle.ANOTHER_COST, 0, AngelOfRedemptionCircle::circleOfAnother)
            .description("Draw a Circle around the creature you look at. Each time it meets the trigger it loops back to how it was. Creatures stronger than you shrug off half of it; two Sequences up it fails.")
            .costBy(AngelOfRedemption::cost)
            .free(AngelOfRedemptionForm::circlesFree)
            .notCopyable()
            .entry("circle_of_place", AngelOfRedemptionFx.icon("circle_of_place"), "Circle of Place",
                    AngelOfRedemptionCircle.CIRCLE_SEQUENCE, AngelOfRedemptionCircle.PLACE_COST, 0, AngelOfRedemptionCircle::circleOfPlace)
            .description("Draw a Circle 48 blocks across. Enemies who reach its edge walk back in, and when its trigger is met everyone inside returns to how they were. Your side is left out.")
            .costBy(AngelOfRedemption::cost)
            .free(AngelOfRedemptionForm::circlesFree)
            .notCopyable()
            .entry("close_the_circle", AngelOfRedemptionFx.icon("close_the_circle"), "Close the Circle",
                    AngelOfRedemptionCircle.CIRCLE_SEQUENCE, 0, 0, AngelOfRedemptionCircle::closeTheCircle)
            .description("End your Circle now. Its Destined Fate does not arrive.")
            .notCopyable()
            .entry("present_state", AngelOfRedemptionFx.icon("present_state"), "Present State",
                    AngelOfRedemptionCircle.PRESENT_SEQUENCE, AngelOfRedemptionCircle.PRESENT_COST, 0, AngelOfRedemptionCircle::presentState)
            .description("Fix your mind in the present for 30 seconds: fear, sleep, silence and madness slide off, and none of it sets off your own Circle.")
            .costBy(AngelOfRedemption::cost);

    static final AbilityWheel TRINITY = wheel("angel_of_redemption_trinity", "Past, Present, Future")
            .entry("reenactment", AngelOfRedemptionFx.icon("reenactment"), "Present: Reenactment",
                    AngelOfRedemptionTrinity.REENACT_SEQUENCE, AngelOfRedemptionTrinity.REENACT_COST, 0, AngelOfRedemptionTrinity::reenactment)
            .description("Give one of your Sufferings back: a hurt you survived (10% of your health or more) is reproduced on the creature you look at, as strong as it was deep. Each can be given back three times.")
            .costBy(AngelOfRedemption::cost)
            .notCopyable()
            .entry("return_to_the_past", AngelOfRedemptionFx.icon("return_to_the_past"), "Past: Return to the Past",
                    AngelOfRedemptionTrinity.PAST_SEQUENCE, AngelOfRedemptionTrinity.PAST_COST, 0, AngelOfRedemptionTrinity::returnToThePast)
            .description("Step back into a moment up to 30 seconds ago (where you stood, your body, your spirituality), or wear one of your past selves for 30 seconds.")
            .costBy(AngelOfRedemption::cost)
            .notCopyable()
            .entry("sins_come_due", AngelOfRedemptionFx.icon("sins_come_due"), "Past: Sins Come Due",
                    AngelOfRedemptionTrinity.SINS_SEQUENCE, AngelOfRedemptionTrinity.SINS_COST, 0, AngelOfRedemptionTrinity::sinsComeDue)
            .description("Anchor a creature's past sins: it takes half of every harm it did in the last five minutes, and more for every life it took.")
            .costBy(AngelOfRedemption::cost)
            .entry("false_cause", AngelOfRedemptionFx.icon("false_cause"), "Past: False Cause",
                    AngelOfRedemptionTrinity.FALSE_SEQUENCE, AngelOfRedemptionTrinity.FALSE_COST, 0, AngelOfRedemptionTrinity::falseCause)
            .description("Plant a false cause in a creature's past: an old wound, a sleepless week, a broken oath or a debt. It is washed away within a second, but what it caused stays.")
            .costBy(AngelOfRedemption::cost)
            .entry("fixed_fate", AngelOfRedemptionFx.icon("fixed_fate"), "Future: Fixed Fate",
                    AngelOfRedemptionTrinity.FIXED_SEQUENCE, AngelOfRedemptionTrinity.FIXED_COST, 0, AngelOfRedemptionTrinity::fixedFate)
            .description("Fix up to three creatures onto one current: they will live, will not escape, will fall, or will miss. Fixing something greater than you lashes back.")
            .costBy(AngelOfRedemption::cost)
            .entry("a_new_possibility", AngelOfRedemptionFx.icon("a_new_possibility"), "Future: A New Possibility",
                    AngelOfRedemptionTrinity.NEW_SEQUENCE, AngelOfRedemptionTrinity.NEW_COST, 0, AngelOfRedemptionTrinity::aNewPossibility)
            .description("Make a way out where there was none: seals, exile, locks, silence, stored damage, a coming death or an enemy's Circle break, for you or the ally you look at. Falling into lava or the void, you land on your last safe ground.")
            .costBy(AngelOfRedemption::cost)
            .entry("through_the_river", AngelOfRedemptionFx.icon("through_the_river"), "Future: Through the River",
                    AngelOfRedemptionTrinity.RIVER_SEQUENCE, AngelOfRedemptionTrinity.RIVER_COST, 0, AngelOfRedemptionTrinity::throughTheRiver)
            .description("Dive into the River of Fate for 3 seconds, untouchable, then rise in holy light into the future you chose: unharmed, elsewhere, or unburdened. Once every 3 minutes.")
            .costBy(AngelOfRedemption::cost)
            .entry("it_is_inevitable", AngelOfRedemptionFx.icon("it_is_inevitable"), "Cycle: It Is Inevitable",
                    AngelOfRedemptionTrinity.CYCLE_SEQUENCE, AngelOfRedemptionTrinity.CYCLE_COST, 0, AngelOfRedemptionTrinity::itIsInevitable)
            .description("Name the end of up to three creatures. In 30 seconds it comes, and nothing they do can stop it; only killing you can.")
            .costBy(AngelOfRedemption::cost)
            .notCopyable()
            .entry("the_great_cycle", AngelOfRedemptionFx.icon("the_great_cycle"), "Cycle: The Great Cycle",
                    AngelOfRedemptionTrinity.CYCLE_SEQUENCE, AngelOfRedemptionTrinity.CYCLE_COST, 0, AngelOfRedemptionTrinity::theGreatCycle)
            .description("Loop the whole battlefield: for 27 seconds every enemy within 64 blocks is sent back each time it acts, while you are not. Then one Destined Fate falls on them all.")
            .costBy(AngelOfRedemption::cost)
            .notCopyable()
            .entry("every_suffering", AngelOfRedemptionFx.icon("every_suffering"), "Cycle: Every Suffering",
                    AngelOfRedemptionTrinity.CYCLE_SEQUENCE, AngelOfRedemptionTrinity.CYCLE_COST, 0, AngelOfRedemptionTrinity::everySuffering)
            .description("The Calamity of the Aeon: every Suffering in your ledger is reenacted at once at 150% on every enemy within 32 blocks, and the ledger empties.")
            .costBy(AngelOfRedemption::cost)
            .notCopyable();

    static {
        AngelOfRedemptionCircle.init();
        AngelOfRedemptionTrinity.init();
        AngelOfRedemptionEndurance.init();                         // Mental Compression's immunities and Suppression share
    }

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns()
                .onCast((player, sl, entry) -> counted(player, sl));
    }

    // =========================
    // The keys
    // =========================

    /** Key 1: the Dance wheel. */
    public static void angelOfRedemptionDance(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, DANCER)) DANCE.press(player);
    }

    /** Key 2: the Ritual Spells wheel. */
    public static void angelOfRedemptionRituals(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, ALMS_MONK)) RITUALS.press(player);
    }

    /** Key 3: the Contract Book (a list: sneak + key opens it, the key alone casts the readied Contract). */
    public static void angelOfRedemptionContracts(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (!ready(player, bypassClassCheck, CONTRACTEE) || !(player instanceof ServerPlayer serverPlayer)) return;
        if (player.isShiftKeyDown()) AngelOfRedemptionContracts.openBook(serverPlayer);
        else AngelOfRedemptionContracts.castReady(serverPlayer, sl);
    }

    /** Key 4: the Endurance wheel. */
    public static void angelOfRedemptionEndurance(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, ASCETIC)) ENDURANCE.press(player);
    }

    /** Key 6: The Circle wheel. */
    public static void angelOfRedemptionCircle(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, CIRCLE_INHABITANT)) CIRCLE.press(player);
    }

    /** Key 7: Past, Present, Future (a list: it has 10 entries). */
    public static void angelOfRedemptionTrinity(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SUFFERER)) TRINITY.press(player);
    }

    /** Key 5: the River of Fate wheel. */
    public static void angelOfRedemptionFate(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, FATE_APPROPRIATOR)) FATE.press(player);
    }

    // =========================
    // Beginning, Process, End
    // =========================

    /** True when the next Angel Of Redemption cast of this player is the third: the End. */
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

    /** An Angel Of Redemption cast went off: one more bead; the third is the End. */
    static void counted(ServerPlayer player, ServerLevel sl) {
        var data = player.getPersistentData();
        long now = sl.getGameTime();
        int beads = data.getLongOr(BEADS_UNTIL, 0L) > now ? data.getIntOr(BEADS, 0) + 1 : 1;
        if (beads >= 3) {
            beads = 0;
            AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.LOOP_ARROW, player.position().add(0, player.getBbHeight() + 0.6, 0),
                    player.getYRot(), AngelOfRedemptionFx.TULIP_CRIMSON, 0.8f, 24);
            endLook(sl, player);
        } else beadLook(sl, player, beads);
        data.putInt(BEADS, beads);
        data.putLong(BEADS_UNTIL, now + BEAD_WINDOW);
        HudCounter.show(player, BEAD_COUNTER, AngelOfRedemptionFx.icon("the_great_cycle"),
                beads == 2 ? "The End" : "Beads", beads, 3, beads == 2 ? 0xC2324B : 0xDCE2F4);
    }

    /** Beginning or Process: a bead slides along the string (only the caster hears it click). */
    static void beadLook(ServerLevel sl, ServerPlayer player, int beads) {
        AngelOfRedemptionFx.beadRing(sl, player, beads, beads == 2 ? AngelOfRedemptionFx.TULIP_CRIMSON : AngelOfRedemptionFx.SLATE_LIGHT);
        AngelOfRedemptionFx.soundFor(player, "bead", 0.5f, beads == 2 ? 1.12f : 1f);
    }

    /** The End: the third bead closes the string, thorns and petals fall. */
    static void endLook(ServerLevel sl, ServerPlayer player) {
        AngelOfRedemptionFx.beadRing(sl, player, 3, AngelOfRedemptionFx.TULIP_CRIMSON);
        AngelOfRedemptionFx.thornBurst(sl, player.position().add(0, player.getBbHeight() + 0.6, 0), 8, 0.16);
        AngelOfRedemptionFx.petals(sl, player.position(), 1.2, 2.4, 8);
        AngelOfRedemptionFx.sound(sl, player.position(), "the_end", 0.8f, 1f);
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
        if (player == null || !isAngelOfRedemption(player, ASCETIC)) return false;
        return Beyonder.hasSequence(player, SHORT_RITES_SEQUENCE)
                || player.getPersistentData().getBooleanOr(AngelOfRedemptionEndurance.GIANT, false)
                || AngelOfRedemptionForm.inForm(player);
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
        if (!isAngelOfRedemption(player, ALMS_MONK)) return false;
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
        if (seen != null) AngelOfRedemptionRituals.halo(sl, seen, 24, 0.6f);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class AngelOfRedemptionEvents {

        @SubscribeEvent
        public static void onAngelOfRedemptionTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (player.tickCount % 20 == 0) bodyTick(player);
            if (!SoulCore.getPathway(player).equals(PATHWAY)) return;
            BestiaryPowers.tick(player);
            AngelOfRedemptionDance.tick(player, sl);
            if (player.tickCount % 20 != 0) return;
            EntitySight.tick(player);
            AngelOfRedemptionDance.secondTick(player, sl);
            AngelOfRedemptionRituals.secondTick(player, sl);
            AngelOfRedemptionEndurance.secondTick(player, sl);
            AngelOfRedemptionFate.secondTick(player, sl);
            AngelOfRedemptionCircle.secondTick(player, sl);
            if (player.getPersistentData().getLongOr(BEADS_UNTIL, 0L) <= sl.getGameTime()
                    && player.getPersistentData().getIntOr(BEADS, 0) > 0) {
                player.getPersistentData().putInt(BEADS, 0);
                HudCounter.hide(player, BEAD_COUNTER);
            }
        }

        @SubscribeEvent
        public static void onAngelOfRedemptionContractsTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 20 != 0
                    || !(player.level() instanceof ServerLevel sl)) return;
            AngelOfRedemptionContracts.secondTick(player, sl);          // burdens stay even if the Pathway changes
        }

        @SubscribeEvent
        public static void onAngelOfRedemptionHurt(LivingHurtEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            var source = event.getSource();
            if (source.getEntity() instanceof LivingEntity attacker && source.getDirectEntity() == attacker)
                BestiaryPowers.hit(attacker, event.getEntity());
            AngelOfRedemptionMobs.hurt(event.getEntity(), event.getAmount());
            AngelOfRedemptionDance.hurt(event);
            AngelOfRedemptionRituals.hurt(event);
        }

        @SubscribeEvent
        public static boolean onAngelOfRedemptionFall(LivingFallEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            if (BestiaryPowers.fall(event.getEntity(), event.getDistance())) return true;
            if (event.getEntity() instanceof Player player && isAngelOfRedemption(player, DANCER))
                event.setDamageMultiplier(event.getDamageMultiplier() * RHYTHM_FALL);
            return false;
        }

        @SubscribeEvent
        public static void onAngelOfRedemptionDeath(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            AngelOfRedemptionDance.died(event);
        }

        @SubscribeEvent
        public static void onAngelOfRedemptionLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onAngelOfRedemptionRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }
    }

    // =========================
    // Shared helpers
    // =========================

    public static boolean isAngelOfRedemption(Player player, int sequence) {
        return SoulCore.getPathway(player).equals(PATHWAY) && Beyonder.hasSequence(player, sequence);
    }

    /** The same for anyone: a player as above, a Beyonder mob of this Pathway by its own Sequence. */
    public static boolean isAngelOfRedemption(LivingEntity entity, int sequence) {
        if (entity instanceof Player player) return isAngelOfRedemption(player, sequence);
        return PATHWAY.equals(Beyonders.pathwayOf(entity)) && Beyonder.hasSequence(entity, sequence);
    }

    /** Has this Pathway (or the check is skipped) and has reached the Sequence the key needs. */
    static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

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
        AngelOfRedemptionDance.clearState(player);
        AngelOfRedemptionRituals.clearState(player);
        AngelOfRedemptionEndurance.clearState(player);
        AngelOfRedemptionFate.clearState(player);
        AngelOfRedemptionCircle.clearState(player);
        AngelOfRedemptionTrinity.clearState(player);
    }
}
