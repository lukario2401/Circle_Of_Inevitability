package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * One downside of a Uniqueness, reusable by any uniqueness. It applies from minLevel() (a corruption level index,
 * 0 = the first) and reads its strength for the wielder's level (Wielder.at). Every hook runs on the server, and only
 * while it applies and the wielder suffers (carried or bound, not creative), except second(), which is also called
 * when it is put away so lingering effects can wear off.
 *
 * A new one implements only the hooks it needs, and keeps its saved values in Wielder.state() under its own keys.
 */
public interface UniquenessDrawback {

    /** The lowest corruption level it applies at (0 = from the start). */
    default int minLevel() { return 0; }

    default boolean appliesAt(int level) {
        return level >= minLevel();
    }

    /** One tooltip / guide line (the strongest form, read by the item's tooltip). */
    Component describe();

    /** Once per second for everyone who ever carried it, carried or not. Check Wielder.suffering() yourself. */
    default void second(Wielder wielder) {}

    /** An ability was cast through it. */
    default void cast(Wielder wielder, UniquePower power) {}

    /** Non-null refuses the cast, with this message. */
    default Component blocksCast(Wielder wielder, UniquePower power) { return null; }

    /**
     * About to cast 'power'. Return the ability that really goes off: 'power' itself (the default), another one
     * (Distorted Intent), or null when the downside took the cast for itself (nothing goes off, it still counts).
     */
    default UniquePower distort(Wielder wielder, UniquePower power) { return power; }

    /** The wielder is hit. True: this hit gets through the uniqueness's protection whole (a loophole). */
    default boolean piercesProtection(Wielder wielder, net.minecraft.world.damagesource.DamageSource source) { return false; }

    /**
     * Something attacks the wielder, before anything can turn the blow away (status/Concealment included), so a
     * downside can still hear of a blow aimed at them while they are hidden. Called only while it bites.
     */
    default void attacked(Wielder wielder, net.minecraft.world.damagesource.DamageSource source) {}

    /**
     * The wielder takes 'amount' (after the uniqueness's protection and its boons). Return the new amount: more for a
     * price that leaves them frail (Seer's Frailty), less for one that numbs. Called only while it bites, and never for
     * the uniqueness's own damage (Wielder.hurt) or a blow from its own creatures.
     */
    default float taken(Wielder wielder, net.minecraft.world.damagesource.DamageSource source, float amount) { return amount; }

    /** A blow is about to kill the wielder (after armour, before any ward or totem). */
    default void lethalHit(Wielder wielder, net.minecraft.world.damagesource.DamageSource source) {}

    /** A totem of undying would save the wielder. True: it fails. */
    default boolean failsTotem(Wielder wielder) { return false; }

    /** The wielder tries to drop 'stack' (Q, or out of the inventory). True: it stays with them. */
    default boolean refusesToss(Wielder wielder, net.minecraft.world.item.ItemStack stack) { return false; }

    /** The wielder finished eating or drinking 'stack' (already applied: adjust their food after the fact). */
    default void ate(Wielder wielder, net.minecraft.world.item.ItemStack stack) {}

    /** The wielder killed something. */
    default void killed(Wielder wielder, LivingEntity victim) {}

    /** The wielder is healed by 'amount' (not by a spell: Healing.apply calls are let through). Return the new amount. */
    default float healed(Wielder wielder, float amount) { return amount; }

    /** Non-null keeps them out of bed, with this message. */
    default Component refusesSleep(Wielder wielder) { return null; }

    /** The wielder opened a menu (a chest, a villager's trades...). True closes it at once. */
    default boolean refusesMenu(Wielder wielder, AbstractContainerMenu menu) { return false; }

    /** The wielder tries to act: attack 'target' (null for using an item or a block). True swallows the input. */
    default boolean swallows(Wielder wielder, Entity target) { return false; }

    /** The wielder tries to switch the uniqueness from its mode into mode 'to' (Uniqueness.mode). Non-null refuses, with this message. */
    default Component refusesModeSwitch(Wielder wielder, int to) { return null; }

    /** The wielder switched it into mode 'to'. */
    default void modeSwitched(Wielder wielder, int to) {}

    /** A uniqueness that turns by itself (Uniqueness.turns) turned from mode 'from' into 'to' (after modeSwitched). */
    default void turned(Wielder wielder, int from, int to) {}

    /** The wielder tries to change its shape (Uniqueness.form) into form 'to'. Non-null refuses, with this message. */
    default Component refusesFormSwitch(Wielder wielder, int to) { return null; }

    /**
     * The wielder changed its shape from 'from' into 'to'. Called for each downside that acted in the old form; 'wielder'
     * already reads the new form, so check wielder.suffering() and Suppression.resists yourself, not UniquenessItem.bites.
     */
    default void formSwitched(Wielder wielder, int from, int to) {}

    /** The wielder died (while it applied). Called before the uniqueness forgets their corruption. */
    default void died(Wielder wielder) {}

    /**
     * This downside, applying only while the uniqueness is in 'mode' (a phase of a uniqueness that turns;
     * OnlyInMode.EVERY: always): .drawback(new EchoOfPainDrawback(-1, 40, .5f, 4).onlyInMode(PROCESS)).
     */
    default UniquenessDrawback onlyInMode(int mode) {
        return new net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.InModeDrawback(mode, this);
    }
}
