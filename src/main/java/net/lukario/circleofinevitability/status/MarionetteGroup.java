package net.lukario.circleofinevitability.status;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * A named, capped group of marionettes (status/Marionette) for one power, so it never counts or frees another power's
 * marionettes: the Fool's Spirit Body Threads hold three, a Pathway's brood six, and each only sees its own.
 *
 *   static final MarionetteGroup THREADS = MarionetteGroup.of("fool_spirit_threads", 3);
 *
 *   if (!THREADS.full(player)) THREADS.take(mob, player, 20 * 60);   // false if it could not be taken
 *   THREADS.of(player)              // its members held by the player: alive, in the player's world, nearest first
 *   THREADS.nearest(player, 16)     // the nearest member within 16 blocks, or null
 *   THREADS.count(player) / room(player) / full(player)
 *   THREADS.isMember(entity) / isOf(entity, player)
 *   THREADS.releaseAll(player)      // lets every member go (they are their old selves again)
 *
 * Marionette.controlInGroup does the holding, so a member fights the way every marionette does, counts as its owner's
 * ally (Spells.isFriend) and shows the control bar. Note that take on a full group lets the group's first member go to
 * make room (Marionette's rule): ask full() first when the newest should not push an old one out.
 */
public final class MarionetteGroup {

    private final String group;
    private final int cap;

    private MarionetteGroup(String group, int cap) {
        this.group = group;
        this.cap = Math.max(1, cap);
    }

    /** A group called 'group' (saved on each member: keep the name stable) holding at most 'cap' per owner. */
    public static MarionetteGroup of(String group, int cap) {
        if (group == null || group.isBlank()) throw new IllegalArgumentException("A marionette group needs a name");
        return new MarionetteGroup(group, cap);
    }

    /** Its members show no control bar and no strings (something else than threads holds them). At setup: MarionetteGroup.of(...).withoutStrings(). */
    public MarionetteGroup withoutStrings() {
        Marionette.noStrings(group);
        return this;
    }

    public String name() { return group; }

    public int cap() { return cap; }

    /** Hands 'mob' to 'owner' as a member for 'ticks' (again: its time starts over). False if it could not be taken. */
    public boolean take(Mob mob, LivingEntity owner, int ticks) {
        return Marionette.controlInGroup(mob, owner, ticks, group, cap);
    }

    /** A marionette of this group, whoever holds it. */
    public boolean isMember(@Nullable Entity entity) {
        return entity != null && Marionette.isMarionette(entity) && group.equals(Marionette.groupOf(entity));
    }

    /** A member held by 'owner'. */
    public boolean isOf(@Nullable Entity entity, @Nullable Entity owner) {
        return isMember(entity) && Marionette.isMarionetteOf(entity, owner);
    }

    /** The members 'owner' holds: alive and loaded in the owner's world, nearest first. */
    public List<Mob> of(LivingEntity owner) {
        List<Mob> held = Marionette.of(owner);
        held.removeIf(mob -> !group.equals(Marionette.groupOf(mob)));
        held.sort(Comparator.comparingDouble(owner::distanceToSqr));
        return held;
    }

    public int count(LivingEntity owner) {
        return of(owner).size();
    }

    /** Places left before the cap. */
    public int room(LivingEntity owner) {
        return Math.max(0, cap - count(owner));
    }

    public boolean full(LivingEntity owner) {
        return count(owner) >= cap;
    }

    /** The nearest member within 'range' of the owner, or null. */
    public @Nullable Mob nearest(LivingEntity owner, double range) {
        for (Mob mob : of(owner)) return owner.distanceToSqr(mob) <= range * range ? mob : null;
        return null;
    }

    /** Lets every member 'owner' holds go (loaded ones in the owner's world). */
    public void releaseAll(LivingEntity owner) {
        for (Mob mob : of(owner)) Marionette.release(mob);
    }
}
