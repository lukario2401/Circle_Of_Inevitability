package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The one disease a Second Law Beyonder has raised: its name, its symptoms, how it travels and the samples found. Saved
 * with its owner, through death too. A Beyonder mob's is rolled once, with a name of its own.
 *
 *   Strain strain = Strain.of(owner);       // read it (a copy: change it, then strain.save(owner))
 *   strain.symptoms()   strain.carriers()   // the ids of what works at the owner's Sequence now (Trait.byId)
 *   Strain.slots(sequence)   Strain.carrierSlots(sequence)   Strain.sampleSlots(sequence)
 *   Strain.strength(sequence)               // how hard it bites (Case.strength uses it)
 *   strain.change()                         // it is a new Strain: nobody is immune to it any more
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

    private Strain() {}

    public static int slots(int sequence) { return SYMPTOMS[Math.clamp(sequence, 0, 9)]; }
    public static int carrierSlots(int sequence) { return CARRIERS[Math.clamp(sequence, 0, 9)]; }
    public static int sampleSlots(int sequence) { return RARE[Math.clamp(sequence, 0, 9)]; }
    public static float strength(int sequence) { return STRENGTH[Math.clamp(sequence, 0, 9)]; }

    // =========================
    // Reading and saving
    // =========================

    public static Strain of(LivingEntity owner) {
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

    public void save(LivingEntity owner) {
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

    /** The symptoms that work now: what the owner has grown too weak for, or has no room for, is left out. */
    public List<String> symptoms() {
        List<String> now = new ArrayList<>();
        int rare = 0;
        for (String id : symptoms) {
            Trait trait = Trait.byId(id);
            if (trait == null || !reaches(trait) || now.size() >= slots(sequence)) continue;
            if (trait.kind == Trait.Kind.SAMPLE && (!hasSample(id) || ++rare > sampleSlots(sequence))) continue;
            now.add(id);
        }
        return now;
    }

    public List<String> carriers() {
        List<String> now = new ArrayList<>();
        for (String id : carriers) {
            Trait trait = Trait.byId(id);
            if (trait != null && reaches(trait) && now.size() < carrierSlots(sequence)) now.add(id);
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
