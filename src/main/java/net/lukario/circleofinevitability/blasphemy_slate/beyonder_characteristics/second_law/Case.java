package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** One creature ill with one Strain. Cases makes them, runs them and ends them; Trait does the work. */
public final class Case {

    public enum Stage { INCUBATION, SYMPTOMS, CRISIS }

    public final LivingEntity victim;
    public final UUID owner;
    /** The dead and what has no flesh carry it and pass it on, but nothing shows. */
    public final boolean silent;
    String name;
    int generation;
    final List<Trait> traits = new ArrayList<>();
    Stage stage = Stage.INCUBATION;
    /** Disease time in this stage, and what is left of the running second (ticks). */
    double inStage, clock;
    /** Let It Sleep: it stays in Incubation this many more ticks. */
    int asleep;
    /** Patient Zero: it stays in Crisis this many more ticks, and only purity cures it. */
    int zero;
    int burning;
    /** Whether the symptoms were started (so they are ended exactly once). */
    boolean showing;
    private final Map<String, Float> numbers = new HashMap<>();

    Case(LivingEntity victim, UUID owner) {
        this.victim = victim;
        this.owner = owner;
        this.silent = !Cases.showsIn(victim);
    }

    /** The one whose Strain it is, or null: gone, dead for good or offline. */
    public @Nullable LivingEntity owner() {
        return Cases.ownerOf(this);
    }

    public ServerLevel level() {
        return (ServerLevel) victim.level();
    }

    public String name() { return name; }
    public Stage stage() { return stage; }
    public boolean isPatientZero() { return zero > 0; }
    public boolean isAsleep() { return asleep > 0; }
    public List<Trait> traits() { return List.copyOf(traits); }

    public boolean has(String traitId) {
        for (Trait trait : traits) if (trait.id.equals(traitId)) return true;
        return false;
    }

    /** 1 while the symptoms show, 2 in Crisis, 0 before that. */
    public int power() {
        return switch (stage) {
            case INCUBATION -> 0;
            case SYMPTOMS -> 1;
            case CRISIS -> 2;
        };
    }

    /** Damage of the disease itself: credited to its owner, and a death by it bears its name. */
    public void hurt(float amount) {
        Cases.hurt(this, amount);
    }

    /** The same, unsoftened by armour. */
    public void drain(float amount) {
        Cases.drain(this, amount);
    }

    // a small memory for the traits, by name: "tumour" -> what it has eaten so far

    public float number(String key) {
        return numbers.getOrDefault(key, 0f);
    }

    public void number(String key, float value) {
        numbers.put(key, value);
    }

    /** Counts up by one and returns the new count: if (c.count("cough") % 4 == 0) ... */
    public int count(String key) {
        return Math.round(numbers.merge(key, 1f, Float::sum));
    }
}
