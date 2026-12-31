package net.lukario.circleofinevitability.menu;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.demoness.DemonessGuide;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest.RedPriestPathwayGuide;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyterGuide;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathwayGuide;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropyGuide;
import net.lukario.circleofinevitability.combat.AbilityCombos.Combo;
import net.lukario.circleofinevitability.combat.AbilityCombos.Input;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Read-only field guide. Descriptions live with the pathway and bindings are resolved by the viewing client.
 *
 * Notes: what is true for one player only, written over the same cards. A line under a card's name, a picture shown dim
 * until something is found, a headline over a section. Worked out on the server each time the guide is opened:
 *
 *   AbilityGuide.addNotes("My Pathway", player -> {              // once, as the mod starts (a static block, setUp)
 *       Notes notes = new Notes();
 *       notes.card("Deafness", "Found");                         // the card's name, what is said on it
 *       notes.missing("Weightlessness", "Not found yet");        // the same, with its picture dimmed
 *       notes.headline("Samples", "1 of 2 found");               // the section's name (Card.section)
 *       return notes;
 *   });
 *
 * A Pathway may add several: a later one's words replace an earlier one's for the same card. A passive card shows the
 * note in place of the word "Passive"; every other card shows it after its key. AbilityGuide.notes(pathway, player) reads
 * them, COpenGuidePacket.of(player, pathway) sends them. A guide without notes looks as it always did.
 */
public record AbilityGuide(String title, List<Card> cards) {
    public static final Map<String, Supplier<AbilityGuide>> PATHWAYS = Map.ofEntries(
            Map.entry("Demoness", DemonessGuide::guide),
            Map.entry("Red Priest", RedPriestPathwayGuide::guide),
            Map.entry("Profane Presbyter", ProfanePresbyterGuide::guide),
            Map.entry("Hanged Man", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathwayGuide::guide),
            Map.entry("Death", DeathPathwayGuide::guide),
            Map.entry("Eternal Aeon", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.EternalAeonGuide::guide),
            Map.entry("Chaos Mist", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayGuide::guide),
            Map.entry("Eternal Edict", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictGuide::guide),
            Map.entry("Duke Of Entropy", DukeOfEntropyGuide::guide),
            Map.entry("Black Emperor", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.BlackEmperorGuide::guide),
            Map.entry("Door", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorGuide::guide),
            Map.entry("Darkness", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessGuide::guide),
            Map.entry("Fool", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolGuide::guide),
            Map.entry("Second Law", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawGuide::guide),
            Map.entry("Everlasting", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingGuide::guide),
            Map.entry("Tail Devourer", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerGuide::guide),
            Map.entry("Chaos Primogenitor", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorGuide::guide),
            Map.entry("Patriarch", net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch.PatriarchGuide::guide));

    private static final Map<String, List<Function<ServerPlayer, Notes>>> NOTES = new HashMap<>();

    public AbilityGuide {
        cards = List.copyOf(cards);
    }

    public enum Gesture { PRESS, HOLD_RELEASE, ATTACK, SNEAK, CHORD, HOLD_CHORD, ORDERED, WHEEL, SNEAK_WHEEL, PASSIVE }

    public record Card(String section, String name, String icon, String summary, String details,
                       int sequence, float baseCost, int cooldown, Gesture gesture, int first, int second) {
        public static final int VARIABLE_COST = -1;

        public static Card combo(String section, Combo combo, String icon, String summary, String details) {
            Gesture gesture = combo.rule().metered() ? Gesture.HOLD_CHORD
                    : combo.input() == Input.CHORD ? Gesture.CHORD : Gesture.ORDERED;
            if (combo.rule().metered()) {
                var rule = combo.rule();
                details += " Pay " + rule.installmentCost() + " more every " + seconds(rule.intervalTicks())
                        + "s. Fires automatically at " + seconds(rule.maxTicks()) + "s or at the last funded tier.";
            }
            String timing = combo.input() == Input.CHORD ? " Press both within " + combo.input().window() + " ticks."
                    : " Release the first key, then press the second within " + combo.input().window() + " ticks of the first press.";
            return new Card(section, combo.name(), icon, summary, details + timing, combo.sequence(), combo.cost(),
                    combo.cooldown(), gesture, combo.first(), combo.second());
        }

        public static Card wheel(String section, int slot, AbilityWheel.Entry entry, String summary, String details) {
            return wheel(section, slot, Gesture.WHEEL, entry, summary, details);
        }

        public static Card wheel(String section, int slot, Gesture gesture, AbilityWheel.Entry entry, String summary, String details) {
            return new Card(section, entry.name(), entry.icon(), summary, details, entry.sequence(), entry.cost(),
                    entry.cooldown(), gesture, slot, 0);
        }
    }

    // =========================
    // Notes: what is true for one player only
    // =========================

    /** What a card says to this player; 'missing' dims its picture. */
    public record Note(String text, boolean missing) {}

    /** One player's notes: by the card's name, and a headline by the section's name. */
    public record Notes(Map<String, Note> cards, Map<String, String> headlines) {
        public Notes() {
            this(new LinkedHashMap<>(), new LinkedHashMap<>());
        }

        public Notes card(String name, String text) {
            cards.put(name, new Note(text, false));
            return this;
        }

        public Notes missing(String name, String text) {
            cards.put(name, new Note(text, true));
            return this;
        }

        public Notes headline(String section, String text) {
            headlines.put(section, text);
            return this;
        }
    }

    /** What this Pathway's guide says to each player. Once, as the mod starts. */
    public static void addNotes(String pathway, Function<ServerPlayer, Notes> notes) {
        NOTES.computeIfAbsent(pathway, name -> new ArrayList<>()).add(notes);
    }

    /** All notes of this Pathway's guide for this player, now. Empty: it has none. */
    public static Notes notes(String pathway, ServerPlayer player) {
        Notes all = new Notes();
        for (var part : NOTES.getOrDefault(pathway, List.of())) {
            Notes some = part.apply(player);
            all.cards.putAll(some.cards);
            all.headlines.putAll(some.headlines);
        }
        return all;
    }

    public static String seconds(int ticks) {
        return ticks % 20 == 0 ? Integer.toString(ticks / 20) : Float.toString(ticks / 20f);
    }
}
