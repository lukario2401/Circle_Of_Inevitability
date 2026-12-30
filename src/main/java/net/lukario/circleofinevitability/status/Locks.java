package net.lukario.circleofinevitability.status;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Locks: every living thing is shut with a handful of locks, and an ability opens one of them for a while. Different deeds open different
 * locks, and how many stand open at once decides what can be done to it: "three are control, seven leave it helpless". Which locks there
 * are is an enum of yours, so any Pathway can have its own set:
 *
 *   static final Locks&lt;Authority> LOCKS = Locks.of(Authority.class);
 *   boolean sprang = LOCKS.open(player, target, Authority.DOOR, 300);       // for 15 seconds; true if it was shut until now
 *   LOCKS.isOpen(player, target, Authority.DOOR)                            // opened by this player
 *   LOCKS.isOpen(target, Authority.SPACE)                                   // opened by anybody
 *   LOCKS.openedBy(player, target)      LOCKS.open(target)                  // the set of those that are open
 *   LOCKS.shut(player, target)          LOCKS.shut(target)                  // all of them, of one opener or of everybody
 *   for (Locks.Pair&lt;Authority> one : LOCKS.pairs(server)) ...               // who has what open in whom, for looks and effects
 *
 * Every opener has locks of their own in a victim. What an open lock does is yours: ask from your events. The Door Pathway's seven
 * (door_pathway/DoorLocks) are the example to copy. Not saved. Call sweep now and then (pairs does it by itself).
 */
public final class Locks<L extends Enum<L>> {

    /** What 'opener' has open in 'who'. */
    public record Pair<L extends Enum<L>>(UUID opener, UUID who, Set<L> open) {}

    private final Class<L> kinds;
    private final Map<UUID, Map<UUID, EnumMap<L, Long>>> until = new HashMap<>();       // victim, opener, lock

    private Locks(Class<L> kinds) { this.kinds = kinds; }

    public static <L extends Enum<L>> Locks<L> of(Class<L> kinds) { return new Locks<>(kinds); }

    private static long now(LivingEntity one) {
        MinecraftServer server = one.level().getServer();
        return server == null ? 0 : server.getTickCount();
    }

    /** Opens it, or starts its time anew. True if it was shut. */
    public boolean open(LivingEntity opener, LivingEntity who, L lock, int ticks) {
        long now = now(who);
        EnumMap<L, Long> locks = until.computeIfAbsent(who.getUUID(), id -> new HashMap<>()).computeIfAbsent(opener.getUUID(), id -> new EnumMap<>(kinds));
        long before = locks.getOrDefault(lock, 0L);
        locks.put(lock, Math.max(before, now + ticks));
        return before <= now;
    }

    public boolean isOpen(LivingEntity opener, LivingEntity who, L lock) { return openedBy(opener, who).contains(lock); }

    public boolean isOpen(LivingEntity who, L lock) { return open(who).contains(lock); }

    public Set<L> openedBy(LivingEntity opener, LivingEntity who) {
        Map<UUID, EnumMap<L, Long>> all = until.get(who.getUUID());
        return all == null ? EnumSet.noneOf(kinds) : still(all.get(opener.getUUID()), now(who));
    }

    public Set<L> open(LivingEntity who) {
        Map<UUID, EnumMap<L, Long>> all = until.get(who.getUUID());
        EnumSet<L> out = EnumSet.noneOf(kinds);
        if (all != null) for (EnumMap<L, Long> one : all.values()) out.addAll(still(one, now(who)));
        return out;
    }

    private EnumSet<L> still(Map<L, Long> locks, long now) {
        EnumSet<L> out = EnumSet.noneOf(kinds);
        if (locks != null) locks.forEach((lock, end) -> { if (end > now) out.add(lock); });
        return out;
    }

    /** They shut. How many were open. */
    public int shut(LivingEntity opener, LivingEntity who) {
        int open = openedBy(opener, who).size();
        Map<UUID, EnumMap<L, Long>> all = until.get(who.getUUID());
        if (all != null) all.remove(opener.getUUID());
        return open;
    }

    /** Only this one of theirs shuts. */
    public void shut(LivingEntity opener, LivingEntity who, L lock) {
        Map<UUID, EnumMap<L, Long>> all = until.get(who.getUUID());
        EnumMap<L, Long> locks = all == null ? null : all.get(opener.getUUID());
        if (locks != null) locks.remove(lock);
    }

    public void shut(LivingEntity who) {
        until.remove(who.getUUID());
    }

    /** Everything that is open anywhere now. */
    public List<Pair<L>> pairs(MinecraftServer server) {
        if (until.isEmpty()) return Collections.emptyList();
        long now = server.getTickCount();
        sweep(now);
        List<Pair<L>> out = new ArrayList<>();
        until.forEach((who, all) -> all.forEach((opener, locks) -> out.add(new Pair<>(opener, who, still(locks, now)))));
        return out;
    }

    private void sweep(long now) {
        until.values().forEach(one -> one.values().forEach(locks -> locks.values().removeIf(end -> end <= now)));
        until.values().forEach(one -> one.values().removeIf(Map::isEmpty));
        until.values().removeIf(Map::isEmpty);
    }

    public void clear() { until.clear(); }
}
