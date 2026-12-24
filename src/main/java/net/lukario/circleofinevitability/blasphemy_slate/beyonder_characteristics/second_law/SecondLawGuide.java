package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityGuide.Notes;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Second Law Pathway's field guide (/sequence opens it), with the book of samples. A wheel entry's summary is its
 * .description(...) hover text; its details come from details(key), built from the classes' constants. A new key is one
 * line in KEYS, a new passive one line in passives(), and a new sample shows by itself.
 */
public final class SecondLawGuide {

    /** One key: its sections' name, what it is about and its wheel. */
    private record Key(String name, String section, int slot, int sequence, AbilityWheel wheel, String summary) {}

    private static final List<Key> KEYS = List.of(
            new Key("Patient", "Patient", 1, SecondLaw.PATIENT, SecondLaw.PATIENT_WHEEL, "Be sick near people: hurt yourself a little to hurt everyone else more."),
            new Key("Office", "Office", 2, SecondLaw.SECRETARY, SecondLaw.OFFICE, "Speak for a village, a team or a pack. Strong with your staff around, weak alone."),
            new Key("Corruption", "Corruption", 3, SecondLaw.VERMIN, SecondLaw.CORRUPTION, "Hollow out a group from inside, feed on it, then push it over."),
            new Key("Disease", "Disease", 4, SecondLaw.DISEASE_ENVOY, SecondLaw.DISEASE, "Decide when the plague begins: let it sleep, let it spread, then wake it everywhere at once."),
            new Key("Putrid Body", "Putrid Body", 5, SecondLaw.CHILD_OF_DECAY, SecondLaw.PUTRID_BODY, "You are pathogens in the shape of a person, and shapes can be changed. Every extra body is paid for in Colonies."),
            new Key("Decay and Doom", "Decay and Doom", 6, SecondLaw.DOOMED_ONE, SecondLaw.DOOM, "A strike is certain to hit or certain to kill, never both."),
            new Key("Time and the End", "Time and the End", 7, SecondLaw.TIME_GIANT, SecondLaw.TIME_AND_THE_END, "Hurry time, slow it or break it. It can never be stopped or turned back."));

    static final String SAMPLES = "Samples";
    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";
    /** How a sample is taken. */
    private static final String TAKE = "How: infect it with your Strain and stay within " + n(Samples.RANGE) + " blocks until its case reaches Crisis or it dies ill. "
            + "The undead and golems also give it if you kill them at " + n(Samples.ROT) + " Rot or more.";

    private SecondLawGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        for (Key key : KEYS) key(cards, key);
        for (Key key : KEYS) for (var entry : key.wheel.entries()) {
            cards.add(Card.wheel(key.section, key.slot, SNEAK_WHEEL, entry, entry.description(null), details(entry.key())));
        }
        disease(cards);
        for (Samples.Sample sample : Samples.all()) cards.add(sample(sample));
        passives(cards);
        return new AbilityGuide("Second Law", cards);
    }

    // =========================
    // The book of samples
    // =========================

    /** What this player has found, and how much of all. */
    static Notes notes(ServerPlayer player) {
        Notes notes = new Notes();
        Strain strain = Strain.of(player);
        for (Samples.Sample sample : Samples.all()) {
            boolean has = strain.hasSample(sample.id());
            if (has) notes.card(nameOf(sample), "Found");
            else notes.missing(nameOf(sample), "Not found yet");
        }
        return notes.headline(SAMPLES, Samples.found(player) + " of " + Samples.all().size() + " found. A rare symptom takes one of your normal symptom slots.");
    }

    private static Card sample(Samples.Sample sample) {
        Trait trait = Trait.byId(sample.id());
        String does = trait == null ? "" : trait.description;
        return new Card(SAMPLES, nameOf(sample), trait == null ? "second_law/sample_empty" : trait.icon(), "From: " + source(sample),
                "Where: " + sentence(sample.where()) + "\n" + TAKE + "\nWhat it does: " + does
                        + "\nYou keep it for good. Choose it in My Strain.", SecondLaw.PATIENT, 0, 0, PASSIVE, 0, 0);
    }

    private static String nameOf(Samples.Sample sample) {
        Trait trait = Trait.byId(sample.id());
        return trait == null ? sample.id() : trait.name;
    }

    static Samples.@Nullable Sample sampleOf(String id) {
        for (Samples.Sample sample : Samples.all()) if (sample.id().equals(id)) return sample;
        return null;
    }

    static String source(Samples.Sample sample) {
        return sample.pathway() ? "a Beyonder of the " + sample.source() + " Pathway" : sample.source();
    }

    /** With a capital and a full stop, whichever way it was written. */
    static String sentence(String text) {
        if (text == null || text.isBlank()) return "";
        String whole = Character.toUpperCase(text.charAt(0)) + text.substring(1);
        return whole.endsWith(".") ? whole : whole + ".";
    }

    // =========================
    // The disease and the passives
    // =========================

    private static void disease(List<Card> cards) {
        card(cards, "Disease", "Your Strain", SecondLawFx.WHEEL + "my_strain", SecondLaw.PATIENT, "One disease, and it is yours. Name it and build it in My Strain.",
                "You, your friends and your servants never catch it. Symptoms at Sequence 9 to 0: " + row(Strain::slots) + ". Ways to travel besides touch: " + row(Strain::carrierSlots)
                        + ". Rare symptoms among them: " + row(Strain::sampleSlots) + ".");
        card(cards, "Disease", "Strength of the Plague", SecondLawFx.WHEEL + "outbreak", SecondLaw.PATIENT, "The higher you stand, the harder your Strain bites.",
                "Its damage and its Rot at Sequence 9 to 0: times " + strengths() + ". Holds, slowness and chances grow too, but more gently. Whoever stands above you feels less of it, and a boss a third of what is added. "
                        + "From Sequence " + Cases.TAKES_ALL + " the symptoms work on the undead, golems and spirits too; before that these only carry it and rot. Before Sequence " + Cases.KILLS_ANYONE + " your symptoms alone cannot kill a boss or anyone of your Sequence or stronger: they keep " + pct(Cases.SPARED) + " of their health.");
        card(cards, "Disease", "A Case", SecondLawFx.WHEEL + "open_an_ulcer", SecondLaw.PATIENT, "Incubation, Symptoms, Crisis. The Rot it leaves stays.",
                "Incubation " + s(Cases.INCUBATION) + "s: nothing shows, but it can pass on. Symptoms " + s(Cases.SYMPTOMS) + "s: " + n(Cases.SYMPTOMS_ROT) + " Rot a second at Sequence 9. Crisis "
                        + s(Cases.CRISIS) + "s: symptoms twice as strong, everything within " + n(Cases.CRISIS_REACH) + " blocks catches it, " + n(Cases.CRISIS_ROT) + " Rot a second. "
                        + "Milk and any cleanse end it, and so does burning for " + s(Cases.BURNS_OUT) + "s during Incubation. Whoever had it is immune for "
                        + s(Cases.IMMUNE) + "s, or until you change a symptom.");
        card(cards, "Disease", "Colonies", "second_law/colonies", SecondLaw.PATIENT, "What lives in you: your ammunition now, your spare lives later.",
                "You gain " + Colonies.PER_CASE + " for each new case, " + Colonies.PER_DEATH + " when someone dies ill, 1 for each heart you lose and " + Colonies.PER_ROTTEN_MEAL
                        + " for rotten food. One grows back by itself every " + row(Colonies::growsEvery) + " seconds at Sequence 9 to 0. Fire kills one for each point of damage.");
        card(cards, "Disease", "Rot", SecondLawFx.WHEEL + "collapse", SecondLaw.PATIENT, "What your victims have lost for good, from 0 to 100. Time does not lower it.",
                "25: it heals less, and good effects run out sooner. 50: weaker blows and slower steps, and its gear wears out. 75: one blow or ability in four fails. 100: it cannot heal and dies of it. "
                        + "Only purifying powers and an enchanted golden apple lower it. A player who gains none for 3 minutes recovers. Golems and other made things rust.");
    }

    private static void passives(List<Card> cards) {
        passive(cards, "Growth", SecondLawFx.WHEEL + "spit", SecondLaw.PATIENT, "Your powers grow as you advance.",
                "Every damaging ability is " + pct(SecondLaw.GROWTH_PER_SEQUENCE) + " stronger for each Sequence past the one it unlocks at.");
        passive(cards, "Disease Constitution", SecondLawFx.WHEEL + "sickbed", SecondLaw.PATIENT, "Poison, hunger and every disease do not take.",
                "Rotten and tainted food is safe and feeds your Colonies. You have two more hearts.");
        passive(cards, "Contagious", SecondLawFx.WHEEL + "taint", SecondLaw.PATIENT, "Who touches you may fall ill.", "Whoever hits you by hand has a 25% chance to catch your Strain. Your own blows always pass it on.");
        passive(cards, "Eloquence", SecondLawFx.WHEEL + "take_office", SecondLaw.SECRETARY, "Villagers trade 20% cheaper.", "The price is your empathy: healing you give to others is 10% weaker.");
        passive(cards, "Corruption Aura", SecondLawFx.WHEEL + "corrupt", SecondLaw.VERMIN, "Now and then someone near you is hollowed without a word.",
                "A member of an organisation within 12 blocks, about one every 20 seconds.");
        passive(cards, "Nose for Sickness", SecondLawFx.WHEEL + "patient_zero", SecondLaw.DISEASE_ENVOY, "You see the sick through walls.",
                "Every creature ill with your Strain within " + n(SecondLawPassives.NOSE) + " blocks, with its stage and its Rot.");
        passive(cards, "Embodiment", SecondLawFx.WHEEL + "divide", SecondLaw.CHILD_OF_DECAY, "A killing blow costs Colonies instead of your life.",
                SecondLawBodies.EMBODIMENT_COLONIES + " Colonies, once every " + s(SecondLawBodies.EMBODIMENT_EVERY) + "s. If it cannot answer, an Avatar does, then a Reservoir. What pierces, like another Certain Death, is not stopped.");
        passive(cards, "Partial Godhood", SecondLawFx.WHEEL + "mythical_form", SecondLaw.DOOMED_ONE, "Four more hearts and Resistance I.",
                "Arrows and thrown things do a quarter less to you. Exactly at Sequence 3 two of the hearts are in the hand, and every older ability keeps its Sequence 4 strength.");
        passive(cards, "Prayers", SecondLawFx.WHEEL + "the_left_hand", SecondLaw.LEFT_HAND, "You hear who prays to the Monarch of Decay.",
                "At a Ritual Table within " + n(SecondLawPassives.PRAYER_HEARING) + " blocks. Answering costs " + SecondLawPassives.PRAYER_COST + " spirituality, cures them, and gives you " + SecondLawPassives.PRAYER_LEVELS + " of their levels.");
        passive(cards, "Sudden Onset", SecondLawFx.WHEEL + "outbreak", SecondLaw.LEFT_HAND, "Your Strain can skip Incubation.", "Switch it on or off in My Strain.");
        passive(cards, "Out of Step", SecondLawFx.WHEEL + "the_rivers_pace", SecondLaw.TIME_GIANT, "Time does not treat you like the others.",
                "Enemies within " + n(SecondLawPassives.OUT_OF_STEP) + " blocks are slowed, and what is put on you runs out in half the time.");
        passive(cards, "The Most Terrible Pathogen", SecondLawFx.WHEEL + "old_age", SecondLaw.GOD_OF_DECAY, "The Rot you cause stays.",
                "Only a purifier of your Sequence or stronger can lower it. Nothing slows you.");
        passive(cards, "Virus Incarnation", SecondLawFx.WHEEL + "one_virus", SecondLaw.SECOND_LAW, "You have no single body.",
                "While anything carries your Strain and you hold at least " + SecondLawBodies.VIRUS_COLONIES + " Colonies, death costs you all of them and you stand up out of the nearest carrier at half health.");
        passive(cards, "Entropy", SecondLawFx.WHEEL + "the_arrow", SecondLaw.SECOND_LAW, "Whatever an enemy does wears it down.",
                "Each blow and each ability within " + n(SecondLawPassives.ENTROPY) + " blocks of you adds " + n(SecondLawPassives.ENTROPY_ROT) + " Rot to whoever did it.");
    }

    // =========================
    // Numbers
    // =========================

    /** The numbers of an entry; "" when its hover text already says all. */
    static String details(String key) {
        return switch (key) {
            case "open_an_ulcer" -> n(SecondLawPatient.ULCER_RADIUS) + " blocks, and " + n(SecondLawPatient.ULCER_AURA) + " for " + s(SecondLawPatient.ULCER_TICKS) + "s; both "
                    + n(SecondLawPatient.ULCER_WIDER) + " wider for each Sequence past 9. It takes " + n(SecondLawPatient.ULCER_BLOOD) + " health and never kills you.";
            case "spit" -> "Reach " + n(SecondLawPatient.SPIT_RANGE) + " blocks, " + n(SecondLawPatient.SPIT_DAMAGE) + " damage, " + SecondLawPatient.SPIT_COLONIES + " Colony. It blinds whoever faces you.";
            case "taint" -> SecondLawPatient.COAT_HITS + " hits, " + n(SecondLawPatient.COAT_DAMAGE) + " more damage each. Reach for tainting " + n(SecondLawPatient.TAINT_REACH)
                    + " blocks. Whoever opens the chest, eats the food or steps into the water within " + n(SecondLawPatient.TAINT_WATER_RADIUS) + " blocks of the spot falls ill, but never your friends. "
                    + SecondLawPatient.TAINT_MOST + " chests and waters at once.";
            case "sickbed" -> "Up to " + s(SecondLawPatient.SICKBED_TICKS) + "s. One blow for " + pct(SecondLawPatient.SICKBED_STRUCK) + " of your health gets you up, and so does picking it again.";
            case "my_strain" -> "In a fight you can only look. A fight is over " + s(SecondLawStrainMenu.FIGHT) + "s after the last blow.";
            case "take_office" -> "Staff within " + n(SecondLawOffice.STAFF_REACH) + " blocks: each gives you " + pct(SecondLawOffice.STAFF_DAMAGE) + " more damage and " + pct(SecondLawOffice.STAFF_SHELTER)
                    + " less damage taken, up to " + SecondLawOffice.STAFF_MOST + ". With none, everything on this key lasts half as long.";
            case "pending_approval" -> "Reach " + n(SecondLawOffice.PENDING_RANGE) + " blocks. " + s(SecondLawOffice.PENDING_TICKS) + "s; a filed blow comes due after " + s(SecondLawOffice.PENDING_DUE) + "s.";
            case "pass_it_down" -> s(SecondLawOffice.PASS_TICKS) + "s, " + pct(SecondLawOffice.PASS_SHARE) + " of every blow.";
            case "loophole" -> "It waits " + s(SecondLawOffice.LOOPHOLE_WAITS) + "s and holds " + s(SecondLawOffice.LOOPHOLE_TICKS) + "s.";
            case "read_the_superior" -> n(SecondLawOffice.READ_RANGE) + " blocks, " + s(SecondLawOffice.READ_TICKS) + "s.";
            case "corrupt" -> "Reach " + n(SecondLawCorruption.CORRUPT_RANGE) + " blocks. A hollow one gains " + n(Hollow.ROT) + " Rot every " + Hollow.ROT_EVERY + "s.";
            case "parasitic_counterpart" -> "Reach " + n(SecondLawCorruption.COUNTERPART_RANGE) + " blocks. It cannot replace a player.";
            case "live_off_the_host" -> n(SecondLawCorruption.HOST_REACH) + " blocks, " + SecondLawCorruption.HOST_MOST + " members at most.";
            case "collapse" -> "The one you look at if any of it is hollow, else the most hollow one within " + n(SecondLawCorruption.COLLAPSE_REACH) + " blocks. Never your own.";
            case "release" -> "Aim up to " + n(SecondLawDisease.RELEASE_RANGE) + " blocks. Radius " + n(SecondLawDisease.RELEASE_RADIUS) + ", then " + n(SecondLawDisease.RELEASE_RADIUS_5) + ", then as wide as Decline. " + SecondLawDisease.RELEASE_COLONIES + " Colonies.";
            case "let_it_sleep" -> "Lasts " + s(SecondLawDisease.SLEEP_TICKS) + "s, and whoever catches it meanwhile sleeps too. Cases that already show are not put back to sleep.";
            case "outbreak" -> n(SecondLawDisease.OUTBREAK_REACH) + " blocks. It ends Let It Sleep.";
            case "mutate" -> "" + SecondLawDisease.MUTATE_COLONIES + " Colonies, paid when you have chosen.";
            case "patient_zero" -> "Reach " + n(SecondLawDisease.ZERO_RANGE) + " blocks, " + s(SecondLawDisease.ZERO_TICKS) + "s, burst " + n(SecondLawDisease.ZERO_BURST) + " blocks. Immunity does not help. " + SecondLawDisease.ZERO_COLONIES + " Colonies.";
            case "call_it_back" -> "Reach " + n(SecondLawDisease.CALL_BACK_RANGE) + " blocks. It cannot cure a Patient Zero.";
            case "rot_away" -> "Reach " + n(SecondLawRotting.ROT_RANGE) + " blocks, " + SecondLawRotting.ROT_SECONDS + "s. A cleanse does not stop it, your death does.";
            case "dissolve" -> s(SecondLawRotting.DISSOLVE_TICKS) + "s. Your own blows do nothing meanwhile, but you can cast.";
            case "divide" -> "Bodies at Sequence 5 to 0: 1, 1, 2, 3, 4, 6. The Colonies stay locked in a body and are lost if it is killed. The copy at 5 has " + pct(SecondLawBodies.COPY_HEALTH) + " of your health for " + s(SecondLawBodies.COPY_TICKS) + "s, and you miss " + pct(SecondLawBodies.COPY_MISSES) + ". Trade places within " + n(SecondLawBodies.TRADE_RANGE) + " blocks.";
            case "reservoir" -> "Reach " + n(SecondLawBodies.RESERVOIR_RANGE) + " blocks, one at a time. A cure of its host ends it.";
            case "burst" -> "" + SecondLawBodies.BURST_COLONIES + " Colonies. Certain Death " + n(SecondLawBodies.BURST_DEATH_RADIUS) + " blocks. Sure Hit " + SecondLawBodies.BURST_SURE_TARGETS + " enemies within " + n(SecondLawBodies.BURST_SURE_RADIUS) + ", " + n(SecondLawBodies.BURST_SURE_DAMAGE) + " damage each.";
            case "mythical_form" -> s(SecondLawForms.SWOLLEN_TICKS) + "s at Sequence 4, " + s(SecondLawForms.HAND_TICKS) + "s at 3, " + s(SecondLawForms.TIME_TICKS) + "s at 2, until you end it from 1. A sore infects " + n(SecondLawForms.SORE_RADIUS) + " blocks. After it you are weak for " + s(SecondLawForms.WEAK_TICKS) + "s, except at Sequence 0.";
            case "decline" -> "48, 64, 96, 128 blocks at Sequence 4 to 1. " + n(SecondLawDecline.ROT_NEAR) + " Rot a second within " + n(SecondLawDecline.NEAR) + " blocks, " + n(SecondLawDecline.ROT_FAR) + " beyond. Powers lose " + pct(SecondLawDecline.WEAR) + " a second, shots " + pct(SecondLawDecline.SHOT_LOSS) + " a block. Purifying light halves it.";
            case "certain_death" -> "Those stronger than you lose " + pct(SecondLawDoom.DEATH_LOSS_STRONGER) + ". Dying takes 1.5% of max health a second until it is purified. Stand-ins and Avatars die in place of the real one, and no ward helps.";
            case "sure_hit" -> "Reach " + n(SecondLawDoom.SURE_RANGE) + " blocks, at whoever you look at or saw in the last " + s(SecondLawDoom.SEEN_FOR) + "s. Shields and death wards still work.";
            case "the_left_hand" -> "It opens " + s(SecondLawHand.HEARTBEAT) + "s after the heartbeat. Sequence 2 and stronger get free after " + s(SecondLawHand.ANGEL_HELD) + "s. A blow for " + pct(SecondLawHand.LOWERED_BY) + " of your health lowers it. In the Mythical Form it costs half and lasts " + s(SecondLawHand.GROWN_TICKS) + "s.";
            case "withering_palm" -> s(SecondLawDoom.PALM_TICKS) + "s, everything from within " + n(SecondLawDoom.PALM_ANGLE) + " degrees to each side.";
            case "grave_dirt" -> "" + SecondLawDoom.DIRT_PIECES + " pieces, " + n(SecondLawDoom.DIRT_DAMAGE) + " damage each.";
            case "the_rivers_pace" -> n(SecondLawTime.PACE_RADIUS) + " blocks, " + s(SecondLawTime.PACE_TICKS) + "s, where you cast it. Bosses keep two thirds of their speed. Broken: " + pct(SecondLawTime.BROKEN_MISSES) + " of blows miss and casts come late. Nothing slows a God of Decay.";
            case "cut_the_moment" -> "Reach " + n(SecondLawTime.CUT_RANGE) + " blocks. No beginning and No outcome wait " + s(SecondLawTime.CUT_LASTS) + "s for their " + SecondLawTime.CUT_THINGS + " things. No process finishes a disease, Rot Away, burning, poison and Dying, but not Old Age.";
            case "old_age" -> "Reach " + n(SecondLawAges.OLD_AGE_RANGE) + " blocks. It gives " + n(SecondLawAges.OLD_AGE_ROT) + " Rot a second for " + SecondLawAges.OLD_AGE_SECONDS + "s, so about 20 Rot from earlier in the fight is enough. Bosses take half. If you die or leave, all it lost comes back.";
            case "the_years_fall" -> n(SecondLawAges.YEARS_RADIUS) + " blocks, " + n(SecondLawAges.YEARS_ROT) + " Rot a second. The undead lose " + pct(SecondLawAges.UNDEAD_CRUMBLE) + " of their health a second, bosses 1%. The world is back after " + s(SecondLawAges.YEARS_BACK) + "s.";
            case "it_is_obsolete" -> n(SecondLawAges.OBSOLETE_RANGE) + " blocks. A sealed artifact sleeps " + s(SecondLawAges.ARTIFACT_SLEEPS) + "s, an ability is gone for " + s(SecondLawAges.ABILITY_GONE) + "s. With nothing there it costs nothing.";
            case "the_arrow" -> n(SecondLawEnd.ARROW_RADIUS) + " blocks, " + s(SecondLawEnd.ARROW_TICKS) + "s, where you cast it. It ends if you die or leave the dimension.";
            case "equilibrium" -> n(SecondLawEnd.EVEN_RADIUS) + " blocks. It cannot kill. A boss gives or takes at most " + pct(SecondLawEnd.EVEN_BOSS) + " of its health.";
            case "one_virus" -> "Nothing is paid until you pick. The carrier dies; a boss or player loses " + pct(SecondLawBodies.GREAT_LOSES) + " of its health instead.";
            case "ragnarok" -> n(SecondLawRagnarok.RADIUS) + " blocks, " + SecondLawRagnarok.SECONDS + "s, about 60 Rot in all. The end takes whoever has " + n(SecondLawRagnarok.ENDS_AT) + " Rot. Bosses take half and never end outright. It stops if your last body dies or an enemy drives you out.";
            default -> "";
        };
    }

    /** What a rule gives at Sequence 9 to 0: "1, 1, 2, ...". */
    private static String row(java.util.function.IntUnaryOperator rule) {
        StringBuilder text = new StringBuilder();
        for (int sequence = SecondLaw.PATIENT; sequence >= SecondLaw.SECOND_LAW; sequence--) {
            text.append(text.isEmpty() ? "" : ", ").append(rule.applyAsInt(sequence));
        }
        return text.toString();
    }

    private static String strengths() {
        StringBuilder text = new StringBuilder();
        for (int sequence = SecondLaw.PATIENT; sequence >= SecondLaw.SECOND_LAW; sequence--) text.append(text.isEmpty() ? "" : ", ").append(times(Strain.strength(sequence)));
        return text.toString();
    }

    /** 3.5 or 1, without the noise of a float. */
    static String times(float strength) {
        return n(Math.round(strength * 10) / 10.0);
    }

    private static void passive(List<Card> cards, String name, String icon, int sequence, String summary, String details) {
        card(cards, "Passives", name, icon, sequence, summary, details);
    }

    private static void card(List<Card> cards, String section, String name, String icon, int sequence, String summary, String details) {
        cards.add(new Card(section, name, icon, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    private static void key(List<Card> cards, Key key) {
        String icon = key.wheel.entries().getFirst().icon();
        cards.add(new Card("Abilities", key.name, icon, "Fire your last " + key.name + " pick.", RECAST, key.sequence, Card.VARIABLE_COST, 0, PRESS, key.slot, 0));
        cards.add(new Card("Sneak", key.name + (key.wheel.showsAsList() ? " List" : " Wheel"), icon, key.summary,
                key.wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost.", key.sequence, 0, 0, SNEAK, key.slot, 0));
    }

    private static String s(int ticks) {
        return AbilityGuide.seconds(ticks);
    }

    private static String n(double value) {
        return value == Math.rint(value) ? Long.toString(Math.round(value)) : Double.toString(value);
    }

    private static String pct(float share) {
        return Math.round(share * 100f) + "%";
    }
}
