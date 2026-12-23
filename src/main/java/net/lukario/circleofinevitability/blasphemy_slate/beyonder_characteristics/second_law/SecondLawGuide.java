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
            new Key("Corruption", "Corruption", 3, SecondLaw.VERMIN, SecondLaw.CORRUPTION, "Hollow out a group from inside, feed on it, then push it over."));

    static final String SAMPLES = "Samples";
    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";
    /** How a sample is taken. */
    private static final String TAKE = "How: infect it with your Strain and stay within " + n(Samples.RANGE) + " blocks until its case reaches Crisis or it dies ill. "
            + "What cannot fall ill gives its sample if you kill it at " + n(Samples.ROT) + " Rot or more.";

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
                        + ". Rare symptoms: " + row(Strain::sampleSlots) + ".");
        card(cards, "Disease", "A Case", SecondLawFx.WHEEL + "open_an_ulcer", SecondLaw.PATIENT, "Incubation, Symptoms, Crisis. The Rot it leaves stays.",
                "Incubation " + s(Cases.INCUBATION) + "s: nothing shows, but it can pass on. Symptoms " + s(Cases.SYMPTOMS) + "s: " + n(Cases.SYMPTOMS_ROT) + " Rot a second. Crisis "
                        + s(Cases.CRISIS) + "s: symptoms twice as strong, everything within " + n(Cases.CRISIS_REACH) + " blocks catches it, " + n(Cases.CRISIS_ROT) + " Rot a second. "
                        + "Milk and any cleanse end it, and so does burning for " + s(Cases.BURNS_OUT) + "s during Incubation. Whoever had it is immune for "
                        + s(Cases.IMMUNE) + "s, or until you change a symptom.");
        card(cards, "Disease", "Colonies", "second_law/colonies", SecondLaw.PATIENT, "What lives in you: your ammunition now, your spare lives later.",
                "You gain " + Colonies.PER_CASE + " for each new case, " + Colonies.PER_DEATH + " when someone dies ill, 1 for each heart you lose and " + Colonies.PER_ROTTEN_MEAL
                        + " for rotten food. With nobody ill for " + Colonies.STARVES_AFTER + "s one dies every " + Colonies.STARVE_EVERY + "s, down to a quarter of your limit. Fire kills one for each point of damage.");
        card(cards, "Disease", "Rot", SecondLawFx.WHEEL + "collapse", SecondLaw.PATIENT, "What your victims have lost for good, from 0 to 100. Time does not lower it.",
                "25: it heals less, and good effects run out sooner. 50: weaker blows and slower steps, and its gear wears out. 75: one blow or ability in four fails. 100: it cannot heal and dies of it. "
                        + "Only purifying powers and an enchanted golden apple lower it. A player who gains none for 3 minutes recovers. Golems and other made things do not fall ill, but they rust.");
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
