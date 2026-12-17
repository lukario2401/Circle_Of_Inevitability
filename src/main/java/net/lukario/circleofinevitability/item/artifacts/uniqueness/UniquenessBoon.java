package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * One power of a Uniqueness beyond the abilities it lends: the other side of a UniquenessDrawback, reusable by any
 * uniqueness. It works while the uniqueness is carried or bound (creative players too), from minLevel() on. Every hook
 * runs on the server; Uniquenesses calls them, so a boon never needs its own event subscriber.
 *
 * A new one implements only the hooks it needs and keeps its saved values in Wielder.state() under its own keys.
 */
public interface UniquenessBoon {

    /** The lowest corruption level it works at (0 = from the start). */
    default int minLevel() { return 0; }

    /** One tooltip / guide line. */
    Component describe();

    /** Once per second while it works. */
    default void second(Wielder wielder) {}

    /** Once per second while it does not work (taken off, put away): let what it gave wear off. */
    default void idle(Wielder wielder) {}

    /** The wielder right-clicked 'target' with 'hand'. True: it was handled (the click does nothing else). */
    default boolean interact(Wielder wielder, Entity target, InteractionHand hand) { return false; }

    /** A blow would kill the wielder. True: it does not (the boon has already left them standing). */
    default boolean savesFromDeath(Wielder wielder, DamageSource source) { return false; }

    /** 'mob' is about to pick the wielder as its target. True: it cannot. */
    default boolean refusesTarget(Wielder wielder, Mob mob) { return false; }

    /** A projectile is about to hit the wielder. True: it does not (the boon has already dealt with it). */
    default boolean deflects(Wielder wielder, net.minecraft.world.entity.projectile.Projectile shot) { return false; }

    /** The wielder hurt 'victim' (any damage, any source of theirs). */
    default void struck(Wielder wielder, LivingEntity victim) {}

    /** The wielder deals 'amount' to 'victim' (after the uniqueness's own might). Return the new amount. */
    default float dealt(Wielder wielder, LivingEntity victim, DamageSource source, float amount) { return amount; }

    /** The wielder takes 'amount' (after the uniqueness's protection). Return the new amount; 0 shrugs it off. */
    default float taken(Wielder wielder, DamageSource source, float amount) { return amount; }

    /** How visible the wielder is to 'looker' (a mob picking targets; null: anyone): a multiplier, 1 = unchanged. */
    default double visibility(Wielder wielder, @org.jspecify.annotations.Nullable Entity looker) { return 1; }

    /** The wielder lands after falling 'distance' blocks. True cancels the fall damage. */
    default boolean landed(Wielder wielder, double distance) { return false; }

    /** The wielder killed 'victim'. */
    default void killed(Wielder wielder, LivingEntity victim) {}

    /** A uniqueness that turns by itself (Uniqueness.turns) turned from mode 'from' into mode 'to'. */
    default void turned(Wielder wielder, int from, int to) {}

    /** It changed shape (Uniqueness.form) from form 'from' into 'to'. Called for every boon, working or not. */
    default void formSwitched(Wielder wielder, int from, int to) {}

    /**
     * This boon, working only while the uniqueness is in 'mode' (a phase of a uniqueness that turns; OnlyInMode.EVERY:
     * always): .boon(new WingsBoon("Wings of Redemption", 3, .9).onlyInMode(PROCESS)).
     */
    default UniquenessBoon onlyInMode(int mode) {
        return new net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.InModeBoon(mode, this);
    }

    /** Whether this boon works for this wielder now (and in the form the uniqueness is in, if it was given one). */
    default boolean worksFor(Wielder wielder) {
        return wielder.empowered() && wielder.corruptionLevel() >= minLevel() && wielder.uniqueness().inForm(this, wielder);
    }
}
