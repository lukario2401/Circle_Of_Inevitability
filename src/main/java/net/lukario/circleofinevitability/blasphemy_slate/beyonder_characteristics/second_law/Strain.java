package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The one disease a Second Law Beyonder has raised: its name, its symptoms, how it travels and the samples found. Saved
 * with its owner, through death too. A Beyonder mob's is rolled once, with a name of its own.
 *
 *   Strain strain = Strain.of(owner);       // read it: what works now, with every Rule (below)
 *   Strain strain = Strain.own(owner);      // the one it raised itself, to change: strain.setSymptoms(...); strain.save(owner)
 *   strain.symptoms()   strain.carriers()   // the ids of what works at the owner's Sequence now (Trait.byId)
 *   Strain.slots(sequence)   Strain.carrierSlots(sequence)   Strain.sampleSlots(sequence)
 *   Strain.strength(sequence)               // how hard it bites (Case.strength uses it)
 *   strain.change()                         // it is a new Strain: nobody is immune to it any more
 *
 * Something from outside the Pathway that makes diseases (The Last Hourglass: LivingSand) adds a Rule, once, in a static block:
 *   Strain.addRule(new Strain.Rule() {
 *       public Strain instead(LivingEntity owner) { return holds(owner) ? Strain.lent("Living Sand", List.of("fever")) : null; }
 *       public float strength(LivingEntity owner) { return holds(owner) ? 1.5f : 1f; }
 *   });
 * A lent Strain is never saved and feeds no Colonies (Case.isLent). After an answer of a rule has changed: Cases.reshape(owner)
 * for who is ill now, and Cases.forgetImmunity(owner) for who has had it.
 */
public final class Strain {

    /** How many symptoms, ways to travel (besides contact) and rare symptoms it can carry, by Sequence 0 to 9. */
    private static final int[] SYMPTOMS = {10, 8, 7, 6, 5, 4, 3, 2, 2, 1};
    private static final int[] CARRIERS = {5, 5, 5, 4, 4, 3, 3, 2, 1, 0};
    private static final int[] RARE = {7, 5, 4, 3, 3, 2, 2, 1, 1, 1};
    /** How hard the whole disease bites, by Sequence 0 to 9: a half god from 4, authority over it from 2, the law itself at 0. */
    private static final float[] STRENGTH = {3.5f, 2.7f, 2.3f, 1.8f, 1.6f, 1.2f, 1.1f, 1f, 1f, 1f};
    /** A Beyonder mob's own disease never holds more than this, or meeting a strong one would be nothing but its plague. */
    private static final int MOB_SYMPTOMS = 5, MOB_CARRIERS = 3;

    public static final int NAME_LENGTH = 24;
    /** No Strain of someone's own has this one, so who was immune to a lent one is not immune to it. */
    private static final int LENT_GENERATION = -1;
    private static final String TAG = "coi_second_law_strain";
    private static final String[] FIRST = {"Grey", "Weeping", "Pale", "Hollow", "Sallow", "Creeping", "Red", "Winter", "Silent", "Bitter", "Marsh", "Widow's", "Yellow", "Tallow"};
    private static final String[] LAST = {"Cough", "Fever", "Rot", "Shivers", "Pox", "Sweat", "Ague", "Wasting", "Blight", "Bloom", "Itch", "Lung", "Sleep", "Canker"};

    public String name = "Nameless Strain";
    private final List<String> symptoms = new ArrayList<>(), carriers = new ArrayList<>(), samples = new ArrayList<>();
    /** Goes up with every change: who was immune to the last one is not immune to this one. */
    private int generation;
    /** Sudden Onset (3): it skips Incubation. */
    public boolean sudden;
    /** It leaves animals, villagers and other harmless creatures alone unless it is put on them on purpose. */
    public boolean sparesHarmless = true;
    /** /secondlaw symptoms unlock: everything can be chosen, whatever the Sequence. */
    private boolean unlocked;
    private int sequence;
    /** Not its owner's own but a Rule's: no slots, no samples needed, never saved. */
    private boolean lent;
    /** What Rules add on top of the slots. */
    private final List<String> more = new ArrayList<>();
    /** A Rule has had its say: this one is for reading only (own() is the one to change). */
    private boolean ruled;

    private static final List<Rule> RULES = new ArrayList<>();

    /**
     * What something from outside the Pathway makes of someone's disease. Every method is optional, and is asked with the
     * mind behind the body (an Avatar's owner), on the server, each time the disease does something: keep it cheap.
     */
    public interface Rule {
        /** This owner's Strain is this one instead of its own (Strain.lent), or null. The first rule with an answer decides. */
        default @Nullable Strain instead(LivingEntity owner) { return null; }
        /** Symptoms it has besides, over and above its slots. 'has': what it has without them; those are left out. */
        default List<String> more(LivingEntity owner, List<String> has) { return List.of(); }
        /** It bites this many times as hard: damage and Rot in full, holds and the like by the root of it. Rules multiply. */
        default float strength(LivingEntity owner) { return 1f; }
        /** It shows in the undead, golems and spirits too, whatever the owner's Sequence. Asked when they catch it. */
        default boolean showsInAll(LivingEntity owner) { return false; }
        /** It does not leave the harmless alone, whatever My Strain says. */
        default boolean sparesNobody(LivingEntity owner) { return false; }
        /** It does leave this one alone, sparesNobody or not, unless it is put on it on purpose. Asked only of whom it could take. */
        default boolean spares(LivingEntity owner, LivingEntity victim) { return false; }
        /** This symptom, brought by a Rule (instead or more), does not show in this one. What an owner raised themself is never asked about. */
        default boolean leavesOut(LivingEntity owner, LivingEntity victim, String symptom) { return false; }
    }

    private Strain() {}

    /** Once, in a static block. */
    public static void addRule(Rule rule) {
        RULES.add(rule);
    }

    /** A Strain that is nobody's own, for Rule.instead: this name and exactly these symptoms and ways to travel, at any Sequence. */
    public static Strain lent(String name, List<String> symptoms, List<String> carriers) {
        Strain strain = new Strain();
        strain.name = name;
        strain.symptoms.addAll(symptoms);
        strain.carriers.addAll(carriers);
        strain.generation = LENT_GENERATION;
        strain.unlocked = strain.lent = strain.ruled = true;
        return strain;
    }

    public static Strain lent(String name, List<String> symptoms) {
        return lent(name, symptoms, List.of());
    }

    /** How many times as hard the Rules make this owner's disease bite (1 with none). */
    public static float boost(LivingEntity owner) {
        float boost = 1f;
        for (Rule rule : RULES) boost *= rule.strength(owner);
        return boost;
    }

    /** Whether a Rule lets this owner's disease show in what has no living flesh. */
    static boolean showsInAll(LivingEntity owner) {
        for (Rule rule : RULES) if (rule.showsInAll(owner)) return true;
        return false;
    }

    /** Whether a Rule keeps this owner's disease from spreading to this one by itself. */
    static boolean spares(LivingEntity owner, LivingEntity victim) {
        for (Rule rule : RULES) if (rule.spares(owner, victim)) return true;
        return false;
    }

    /** Whether a Rule keeps this symptom out of this victim: only one that Rules have brought, never the owner's own. */
    boolean leavesOut(LivingEntity owner, LivingEntity victim, String symptom) {
        if (!lent && !more.contains(symptom)) return false;
        for (Rule rule : RULES) if (rule.leavesOut(owner, victim, symptom)) return true;
        return false;
    }

    public static int slots(int sequence) { return SYMPTOMS[Math.clamp(sequence, 0, 9)]; }
    public static int carrierSlots(int sequence) { return CARRIERS[Math.clamp(sequence, 0, 9)]; }
    public static int sampleSlots(int sequence) { return RARE[Math.clamp(sequence, 0, 9)]; }
    public static float strength(int sequence) { return STRENGTH[Math.clamp(sequence, 0, 9)]; }

    // =========================
    // Reading and saving
    // =========================

    /** This owner's disease as it works now: its own, or the one a Rule lends it, with what Rules add. */
    public static Strain of(LivingEntity owner) {
        owner = SecondLawBodies.mindOf(owner);
        Strain strain = null;
        for (Rule rule : RULES) if (strain == null) strain = rule.instead(owner);
        if (strain == null) strain = own(owner);
        for (Rule rule : RULES) {
            List<String> has = strain.symptoms();
            for (String id : rule.more(owner, has)) {
                if (Trait.byId(id) == null || has.contains(id) || strain.more.contains(id)) continue;
                strain.more.add(id);
                strain.ruled = true;
            }
            if (strain.sparesHarmless && rule.sparesNobody(owner)) {
                strain.sparesHarmless = false;
                strain.ruled = true;
            }
        }
        return strain;
    }

    /** The one it raised itself, whatever the Rules say: a copy, to be changed and saved. The first time a player gets a Fever. */
    public static Strain own(LivingEntity owner) {
        owner = SecondLawBodies.mindOf(owner);
        CompoundTag tag = root(owner).getCompoundOrEmpty(TAG);
        Strain strain = new Strain();
        strain.sequence = SecondLaw.sequenceOf(owner);
        if (tag.isEmpty()) {
            if (owner instanceof Player) strain.symptoms.add("fever");
            else strain.roll(owner.getRandom());
            strain.save(owner);
            return strain;
        }
        strain.name = tag.getStringOr("name", strain.name);
        read(tag, "symptoms", strain.symptoms);
        read(tag, "carriers", strain.carriers);
        read(tag, "samples", strain.samples);
        strain.generation = tag.getIntOr("generation", 0);
        strain.sudden = tag.getBooleanOr("sudden", false);
        strain.sparesHarmless = tag.getBooleanOr("spares", true);
        strain.unlocked = tag.getBooleanOr("unlocked", false);
        return strain;
    }

    /** Does nothing to one that a Rule has changed: what is lent must not become its own. */
    public void save(LivingEntity owner) {
        if (ruled) return;
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        write(tag, "symptoms", symptoms);
        write(tag, "carriers", carriers);
        write(tag, "samples", samples);
        tag.putInt("generation", generation);
        tag.putBoolean("sudden", sudden);
        tag.putBoolean("spares", sparesHarmless);
        tag.putBoolean("unlocked", unlocked);
        CompoundTag root = root(owner);
        root.put(TAG, tag);
        store(owner, root);
    }

    /** What outlives a death: the persisted part of a player, all of a mob. After a change: store(owner, root). */
    static CompoundTag root(LivingEntity owner) {
        CompoundTag data = owner.getPersistentData();
        return owner instanceof Player ? data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG) : data;
    }

    static void store(LivingEntity owner, CompoundTag root) {
        if (owner instanceof Player) owner.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, root);
    }

    private static void read(CompoundTag tag, String key, List<String> into) {
        for (var one : tag.getListOrEmpty(key)) one.asString().ifPresent(into::add);
    }

    private static void write(CompoundTag tag, String key, List<String> from) {
        ListTag list = new ListTag();
        for (String one : from) list.add(StringTag.valueOf(one));
        tag.put(key, list);
    }

    /** A Beyonder mob's own disease: a name and as many symptoms and ways to travel as its Sequence can carry. */
    private void roll(RandomSource random) {
        name = FIRST[random.nextInt(FIRST.length)] + " " + LAST[random.nextInt(LAST.length)];
        symptoms.addAll(some(random, Trait.all(Trait.Kind.SYMPTOM), Math.min(MOB_SYMPTOMS, slots(sequence))));
        carriers.addAll(some(random, Trait.all(Trait.Kind.CARRIER), Math.min(MOB_CARRIERS, carrierSlots(sequence))));
        if (random.nextFloat() < 0.25f) {                                   // one in four has something rare, to be met before it is found
            List<String> rare = some(random, Trait.all(Trait.Kind.SAMPLE), 1);
            samples.addAll(rare);
            if (!rare.isEmpty() && !symptoms.isEmpty()) symptoms.set(symptoms.size() - 1, rare.getFirst());
        }
    }

    private List<String> some(RandomSource random, List<Trait> from, int count) {
        List<String> open = new ArrayList<>();
        for (Trait trait : from) if (sequence <= trait.sequence) open.add(trait.id);
        for (int i = open.size() - 1; i > 0; i--) Collections.swap(open, i, random.nextInt(i + 1));
        return open.subList(0, Math.min(count, open.size()));
    }

    // =========================
    // What it is made of
    // =========================

    /** Whether it is nobody's own (Rule.instead). */
    public boolean isLent() {
        return lent;
    }

    /** The symptoms that work now: what the owner has grown too weak for, or has no room for, is left out. */
    public List<String> symptoms() {
        List<String> now = new ArrayList<>();
        if (lent) {
            for (String id : symptoms) if (Trait.byId(id) != null) now.add(id);
            now.addAll(more);
            return now;
        }
        int rare = 0;
        for (String id : symptoms) {
            Trait trait = Trait.byId(id);
            if (trait == null || !reaches(trait) || now.size() >= slots(sequence)) continue;
            if (trait.kind == Trait.Kind.SAMPLE && (!hasSample(id) || ++rare > sampleSlots(sequence))) continue;
            now.add(id);
        }
        now.addAll(more);
        return now;
    }

    public List<String> carriers() {
        List<String> now = new ArrayList<>();
        for (String id : carriers) {
            Trait trait = Trait.byId(id);
            if (trait != null && reaches(trait) && (lent || now.size() < carrierSlots(sequence))) now.add(id);
        }
        return now;
    }

    /** Gives it exactly these symptoms (My Strain, Mutate). What does not fit is dropped when it is read. True if it changed. */
    public boolean setSymptoms(List<String> ids) {
        if (symptoms.equals(ids)) return false;
        symptoms.clear();
        symptoms.addAll(ids);
        change();
        return true;
    }

    public boolean setCarriers(List<String> ids) {
        if (carriers.equals(ids)) return false;
        carriers.clear();
        carriers.addAll(ids);
        return true;
    }

    /** It is another Strain from now on: nobody is immune to it. */
    public void change() {
        generation++;
    }

    public int generation() {
        return generation;
    }

    public boolean has(String id) {
        return symptoms().contains(id) || carriers().contains(id);
    }

    // =========================
    // Samples
    // =========================

    /** Whether the owner's Sequence is high enough for this one, or everything was unlocked. */
    boolean reaches(Trait trait) {
        return unlocked || sequence <= trait.sequence;
    }

    /** Every symptom, rare or not, and every way to travel can be chosen from now on. Save it afterwards. */
    public void unlockAll() {
        unlocked = true;
        for (Trait trait : Trait.all(Trait.Kind.SAMPLE)) addSample(trait.id);
    }

    /** Only what its Sequence allows again, and no samples found. Save it afterwards. */
    public void lockAll() {
        unlocked = false;
        samples.clear();
    }

    public boolean hasSample(String id) {
        return samples.contains(id);
    }

    public List<String> samples() {
        return List.copyOf(samples);
    }

    /** True if it is new. Save it afterwards. */
    public boolean addSample(String id) {
        return !samples.contains(id) && samples.add(id);
    }
}
