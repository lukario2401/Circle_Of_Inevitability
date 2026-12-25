package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * One thing a Strain can be made of: a symptom, a rare symptom that must be taken as a sample, or a way to travel. Each is
 * one chain in Symptoms, RareSymptoms or Carriers, and shows by itself in My Strain (and, a sample, in the Samples book):
 *
 *   Trait.symptom("fever", "Fever", 9, "It burns: 1 damage a second...").second(c -> c.hurt(...));
 *   Trait.sample("deafness", "Deafness", "...")...            Trait.carrier("air", "Air", 8, "...")...
 *
 * When its parts run (Cases calls them): a symptom only while the case shows (Symptoms and Crisis, never in Incubation
 * and in the undead and in golems only from Sequence 4), a way to travel during the whole case, Incubation too.
 *   .starts(c)        the symptom begins to show / the case begins (a way to travel). Also right after a Mutate
 *   .tick(c)          every tick
 *   .second(c)        every second of the DISEASE: a faster course (Short Course, a hurried River) has more of them, so
 *                     whatever counts by the second takes the same toll in less time. Prefer this over tick
 *   .struck(c, e)     a blow lands on the victim (LivingHurtEvent: change the amount if you like)
 *   .strikes(c, e)    the victim lands a blow
 *   .ends(c)          it stops showing, for any reason: cured, mutated away, the case is over, the victim died. Undo
 *                     everything that was put on the victim here
 *   .died(c)          the victim died of anything while the case ran (before ends)
 * Multiply what it does, so that it grows with its owner's Sequence and doubles in Crisis:
 *   c.strength()      damage, and whatever is taken for good
 *   c.might()         everything else that has a size: slowness, chances, shares. It grows more gently
 *   c.hold(40, 8)     a hold of 40 ticks every 8 seconds, in ticks: never so long that the victim cannot act between two
 *   c.power()         only 1 in Symptoms and 2 in Crisis: for counts
 */
public final class Trait {

    public enum Kind { SYMPTOM, SAMPLE, CARRIER }

    @FunctionalInterface
    public interface Blow {
        void run(Case sick, LivingHurtEvent event);
    }

    private static final Map<String, Trait> ALL = new LinkedHashMap<>();

    public final Kind kind;
    public final String id, name, description;
    /** The Sequence it can be chosen from. */
    public final int sequence;
    private Consumer<Case> starts = c -> {}, tick = c -> {}, second = c -> {}, ends = c -> {}, died = c -> {};
    private Blow struck = (c, e) -> {}, strikes = (c, e) -> {};

    private Trait(Kind kind, String id, String name, int sequence, String description) {
        this.kind = kind;
        this.id = id;
        this.name = name;
        this.sequence = sequence;
        this.description = description;
        if (ALL.put(id, this) != null) throw new IllegalStateException("Two Strain traits are called " + id);
    }

    public static Trait symptom(String id, String name, int sequence, String description) {
        return new Trait(Kind.SYMPTOM, id, name, sequence, description);
    }

    /** A rare symptom: chosen at any Sequence, once its sample is found (Samples says where). */
    public static Trait sample(String id, String name, String description) {
        return new Trait(Kind.SAMPLE, id, name, SecondLaw.PATIENT, description);
    }

    public static Trait carrier(String id, String name, int sequence, String description) {
        return new Trait(Kind.CARRIER, id, name, sequence, description);
    }

    public Trait starts(Consumer<Case> action) { starts = action; return this; }
    public Trait tick(Consumer<Case> action) { tick = action; return this; }
    public Trait second(Consumer<Case> action) { second = action; return this; }
    public Trait ends(Consumer<Case> action) { ends = action; return this; }
    public Trait died(Consumer<Case> action) { died = action; return this; }
    public Trait struck(Blow action) { struck = action; return this; }
    public Trait strikes(Blow action) { strikes = action; return this; }

    void start(Case c) { starts.accept(c); }
    void ticked(Case c) { tick.accept(c); }
    void secondPassed(Case c) { second.accept(c); }
    void end(Case c) { ends.accept(c); }
    void victimDied(Case c) { died.accept(c); }
    void wasStruck(Case c, LivingHurtEvent event) { struck.run(c, event); }
    void struckOther(Case c, LivingHurtEvent event) { strikes.run(c, event); }

    public boolean isCarrier() {
        return kind == Kind.CARRIER;
    }

    /** Its picture in the menus: textures/gui/second_law/trait_[id].png. */
    public String icon() {
        return "second_law/trait_" + id;
    }

    // =========================
    // All of them
    // =========================

    /** Null: there is no such trait (any more). */
    public static Trait byId(String id) {
        return all().stream().filter(trait -> trait.id.equals(id)).findFirst().orElse(null);
    }

    public static Collection<Trait> all() {
        Symptoms.init();
        RareSymptoms.init();
        Carriers.init();
        return ALL.values();
    }

    public static List<Trait> all(Kind kind) {
        List<Trait> found = new ArrayList<>();
        for (Trait trait : all()) if (trait.kind == kind) found.add(trait);
        return found;
    }

    /** Whether this one is strong enough for it and, for a sample, has found it. */
    public boolean openTo(LivingEntity owner) {
        Strain strain = Strain.own(owner);
        return strain.reaches(this) && (kind != Kind.SAMPLE || strain.hasSample(id));
    }
}
