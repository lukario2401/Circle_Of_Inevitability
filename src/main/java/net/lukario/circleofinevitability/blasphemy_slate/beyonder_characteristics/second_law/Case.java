package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** One creature ill with one Strain. Cases makes them, runs them and ends them; Trait does the work. */
public final class Case {

    public enum Stage { INCUBATION, SYMPTOMS, CRISIS }

    /** The share of what a Sequence adds to the disease that a boss feels. */
    static final float BOSS_SHARE = 1f / 3;
    /** A hold that comes again and again takes at most this share of the time between two. */
    static final double HOLD_MOST = 0.6;

    public final LivingEntity victim;
    public final UUID owner;
    /** The undead and what has no flesh carry a weak owner's Strain and pass it on, but nothing shows (Cases.showsIn). */
    public final boolean silent;
    String name;
    int generation;
    /** The Strain is not its owner's own but lent by a Strain.Rule: its owner need not be of this Pathway. */
    private boolean lent;
    final List<Trait> traits = new ArrayList<>();
    Stage stage = Stage.INCUBATION;
    /** Disease time in this stage, and what is left of the running second (ticks). */
    double inStage, clock;
    /** Let It Sleep: it stays in Incubation this many more ticks. */
    int asleep;
    /** Patient Zero: it stays in Crisis this many more ticks, and only purity cures it. */
    int zero;
    int burning;
    /** How fast the disease runs in it now (Short Course, a hurried River). */
    double pace = 1;
    /** Whether the symptoms were started (so they are ended exactly once). */
    boolean showing;
    private final Map<String, Float> numbers = new HashMap<>();

    Case(LivingEntity victim, LivingEntity owner) {
        this.victim = victim;
        this.owner = owner.getUUID();
        this.silent = !Cases.showsIn(victim, owner);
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
    /** Not of the owner's own Strain but of one that something else lends it (Strain.Rule): it feeds no Colonies. */
    public boolean isLent() { return lent; }
    public List<Trait> traits() { return List.copyOf(traits); }

    public boolean has(String traitId) {
        for (Trait trait : traits) if (trait.id.equals(traitId)) return true;
        return false;
    }

    /** What this case is made of if it is of this Strain: its symptoms that show in this victim, then its ways to travel. */
    List<Trait> traitsOf(Strain strain) {
        List<Trait> traits = new ArrayList<>();
        LivingEntity owner = owner();
        for (String id : strain.symptoms()) if (owner == null || !strain.leavesOut(owner, victim, id)) traits.add(Trait.byId(id));
        for (String id : strain.carriers()) traits.add(Trait.byId(id));
        return traits;
    }

    /** It is of this Strain from now on. */
    void fill(Strain strain) {
        name = strain.name;
        generation = strain.generation();
        lent = strain.isLent();
        traits.clear();
        traits.addAll(traitsOf(strain));
    }

    /** 1 while the symptoms show, 2 in Crisis, 0 before that. */
    public int power() {
        return switch (stage) {
            case INCUBATION -> 0;
            case SYMPTOMS -> 1;
            case CRISIS -> 2;
        };
    }

    /** power() times how hard this Strain bites in this victim (scale). For damage. */
    public float strength() {
        return power() * scale();
    }

    /** The same for what is not damage: it grows only with the root of the scale. */
    public float might() {
        return power() * (float) Math.sqrt(scale());
    }

    /**
     * What the owner's Sequence makes of the disease (Strain.strength). Whoever stands above the owner feels less of it, a
     * boss only a part of what the Sequence adds, and a mob's disease in a player none of it. What Strain.Rules add counts in full.
     */
    public float scale() {
        LivingEntity owner = owner();
        if (owner == null) return 1f;
        float scale = owner instanceof Player || !(victim instanceof Player) ? Strain.strength(SecondLaw.sequenceOf(owner)) : 1f;
        if (Spells.isBoss(victim)) scale = 1f + (scale - 1f) * BOSS_SHARE;
        scale *= Strain.boost(owner);
        int gap = SequenceGap.of(owner, victim);
        return gap < 0 ? scale * (float) SequenceGap.scale(gap) : scale;
    }

    /** How long a hold that comes every so many seconds lasts now (ticks). It always leaves some time to act. */
    public int hold(int ticks, int everySeconds) {
        double most = everySeconds * 20 * HOLD_MOST / Math.max(1, pace);
        return Spells.holdLength(victim, (int) Math.max(1, Math.min(most, ticks * might())));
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
