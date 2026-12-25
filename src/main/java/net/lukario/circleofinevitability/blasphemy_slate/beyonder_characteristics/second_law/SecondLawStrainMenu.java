package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.CurrentFoe;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.StrainActionPacket;
import net.lukario.circleofinevitability.network.StrainPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * My Strain: the window where the disease is named and built (client/second_law/StrainScreen), and the window of Mutate,
 * where exactly one symptom may be swapped, in a fight too:
 *
 *   SecondLawStrainMenu.openMutate(player, strain -> {      // called once it has been swapped and saved, never if it was closed
 *       if (!Colonies.spend(player, 2)) return;             // take the price here
 *       Cases.remake(player);                               // who is ill gets the new symptom
 *   });
 *
 * The screen only shows; everything it sends is checked again here (problem). Cases that run keep what they were caught with.
 */
public final class SecondLawStrainMenu implements SecondLawPart {

    /** Hit someone or was hit this recently: in a fight (ticks). */
    static final int FIGHT = 160;
    static final String IN_FIGHT = "You cannot change it in a fight.";

    /** What the open window may do. 'changed' is null in My Strain. */
    private record Open(@Nullable Consumer<Strain> changed) {}

    private static final Map<UUID, Open> OPEN = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH);

    // =========================
    // Opening it
    // =========================

    static AbilityWheel.Result myStrain(ServerPlayer player, ServerLevel sl) {
        OPEN.put(player.getUUID(), new Open(null));
        PacketHandler.sendToPlayer(shown(player, false), player);
        return AbilityWheel.Result.FREE;
    }

    /** The same window for one swap of a symptom, whatever is going on. 'changed' runs after the new Strain was saved. */
    static void openMutate(ServerPlayer player, Consumer<Strain> changed) {
        OPEN.put(player.getUUID(), new Open(changed));
        PacketHandler.sendToPlayer(shown(player, true), player);
    }

    static StrainPacket shown(ServerPlayer player, boolean mutate) {
        Strain strain = Strain.own(player);
        int sequence = SecondLaw.sequenceOf(player);
        List<StrainPacket.Row> rows = new ArrayList<>();
        for (Trait trait : Trait.all()) {
            int kind = switch (trait.kind) {
                case SYMPTOM -> StrainPacket.SYMPTOM;
                case SAMPLE -> StrainPacket.SAMPLE;
                case CARRIER -> StrainPacket.CARRIER;
            };
            rows.add(new StrainPacket.Row(trait.id, kind, trait.name, trait.icon(), trait.description, trait.sequence, closed(player, trait)));
        }
        return new StrainPacket(mutate, !mutate && inFight(player) ? IN_FIGHT : "", strain.name, sequence, Strain.slots(sequence), Strain.sampleSlots(sequence),
                Strain.carrierSlots(sequence), strain.symptoms(), strain.carriers(), strain.sudden, canBeSudden(player), strain.sparesHarmless,
                SecondLawGuide.times(Strain.strength(sequence) * Strain.boost(player)), Colonies.of(player), Colonies.cap(player), rows);
    }

    /** Why this one cannot be chosen, or "". */
    private static String closed(ServerPlayer player, Trait trait) {
        if (trait.openTo(player)) return "";
        if (trait.kind != Trait.Kind.SAMPLE) return "From Sequence " + trait.sequence + ".";
        Samples.Sample sample = SecondLawGuide.sampleOf(trait.id);
        if (sample == null) return "Not found yet.";
        String from = "Not found yet. Take it from: " + SecondLawGuide.source(sample) + ".";
        return sample.pathway() ? from : from + " " + SecondLawGuide.sentence(sample.where());   // how to meet a Beyonder is in the book
    }

    static boolean inFight(ServerPlayer player) {
        return CurrentFoe.inFight(player, FIGHT);
    }

    static boolean canBeSudden(ServerPlayer player) {
        return SecondLaw.sequenceOf(player) <= SecondLaw.LEFT_HAND;
    }

    // =========================
    // What comes back
    // =========================

    public static void closed(ServerPlayer player) {
        OPEN.remove(player.getUUID());
    }

    /** From the window: saves it, or says why not. */
    public static void saved(ServerPlayer player, StrainActionPacket wanted) {
        Open open = OPEN.remove(player.getUUID());
        if (open == null) return;
        String problem = open.changed == null ? change(player, wanted) : mutate(player, wanted.symptoms(), open.changed);
        if (problem != null) Spells.tell(player, Component.literal(problem));
    }

    /** Everything My Strain can change. Returns why it was refused (nothing is changed then), or null. */
    static @Nullable String change(ServerPlayer player, StrainActionPacket wanted) {
        if (!SecondLaw.isSecondLaw(player, SecondLaw.PATIENT)) return "You carry no Strain.";
        if (inFight(player)) return IN_FIGHT;
        String problem = problem(player, wanted.symptoms(), wanted.carriers());
        if (problem != null) return problem;
        if (wanted.sudden() && !canBeSudden(player)) return "Sudden Onset comes with Sequence " + SecondLaw.LEFT_HAND + ".";
        Strain strain = Strain.own(player);
        strain.name = named(wanted.name(), strain.name);
        // the same ones in another order are not a new Strain
        if (!sameOnes(strain.symptoms(), wanted.symptoms())) strain.setSymptoms(wanted.symptoms());
        if (!sameOnes(strain.carriers(), wanted.carriers())) strain.setCarriers(wanted.carriers());
        strain.sudden = wanted.sudden();
        strain.sparesHarmless = wanted.sparesHarmless();
        strain.save(player);
        Spells.tell(player, Component.literal("Your Strain is " + strain.name + ": " + names(strain.symptoms()) + "."));
        return null;
    }

    /** One symptom in the place of another. Returns why it was refused (nothing is changed then), or null. */
    static @Nullable String mutate(ServerPlayer player, List<String> symptoms, Consumer<Strain> changed) {
        if (!SecondLaw.isSecondLaw(player, SecondLaw.PATIENT)) return "You carry no Strain.";
        Strain strain = Strain.own(player);
        String problem = problem(player, symptoms, strain.carriers());
        if (problem != null) return problem;
        if (!isOneSwap(strain.symptoms(), symptoms)) return "Swap exactly one symptom.";
        strain.setSymptoms(symptoms);
        strain.save(player);
        changed.accept(strain);
        return null;
    }

    /** What is wrong with a Strain made of these, for this player, or null if they can have it. */
    static @Nullable String problem(ServerPlayer player, List<String> symptoms, List<String> carriers) {
        int sequence = SecondLaw.sequenceOf(player), rare = 0;
        if (new HashSet<>(symptoms).size() < symptoms.size() || new HashSet<>(carriers).size() < carriers.size()) return "It cannot carry the same thing twice.";
        for (String id : symptoms) {
            Trait trait = Trait.byId(id);
            if (trait == null || trait.isCarrier()) return "There is no such symptom.";
            if (!trait.openTo(player)) return trait.name + ": " + closed(player, trait);
            if (trait.kind == Trait.Kind.SAMPLE) rare++;
        }
        for (String id : carriers) {
            Trait trait = Trait.byId(id);
            if (trait == null || !trait.isCarrier()) return "There is no such way to travel.";
            if (!trait.openTo(player)) return trait.name + ": " + closed(player, trait);
        }
        if (symptoms.size() > Strain.slots(sequence)) return "Your Strain can carry no more than " + Strain.slots(sequence) + (Strain.slots(sequence) == 1 ? " symptom." : " symptoms.");
        if (rare > Strain.sampleSlots(sequence)) return "Your Strain can carry no more than " + Strain.sampleSlots(sequence) + " of the rare symptoms.";
        if (carriers.size() > Strain.carrierSlots(sequence)) return "Your Strain cannot travel in so many ways yet.";
        return null;
    }

    static boolean isOneSwap(List<String> before, List<String> now) {
        if (before.size() != now.size()) return false;
        return now.stream().filter(id -> !before.contains(id)).count() == 1;
    }

    private static boolean sameOnes(List<String> one, List<String> other) {
        return new HashSet<>(one).equals(new HashSet<>(other));
    }

    /** What was typed, without anything that is not plain text; the old name if nothing is left. */
    static String named(String typed, String old) {
        String name = StringUtil.filterText(typed).strip();
        if (name.length() > Strain.NAME_LENGTH) name = name.substring(0, Strain.NAME_LENGTH).strip();
        return name.isEmpty() ? old : name;
    }

    private static String names(List<String> ids) {
        return ids.isEmpty() ? "no symptoms" : ids.stream().map(id -> Trait.byId(id).name).collect(Collectors.joining(", "));
    }
}
