package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Works: whatever somebody has set up somewhere and that still stands, all kinds in one list: fields (combat/Zone), laws (status/Decree),
 * creeds (combat/Creed), abolished rules (combat/Abolish), domes, walls and cages (combat/Dome, Wall, Enclosure). For a power that does not
 * care which of them it meets:
 *
 *   for (Works.Work one : Works.near(sl, at, 24, owner -> Spells.isEnemy(player, owner))) one.endWork();
 *   Works.Work aimed = Works.aimed(player, sl, 48);      // the one you look at or stand in, not your own; null: none
 *   Works.closeOf(enemy)                                 // whatever this one has set up is over. How many
 *
 * READING IT ANOTHER WAY. A work asks who is an enemy of its owner and who a friend. It can be told to ask that about somebody else, and
 * stays where it is, with its look and its time:
 *
 *   aimed.reading().favour(player)     // from now on it is read for 'player': whom it harmed it spares, its owner and their side it harms
 *   aimed.reading().favour(null)       // as it was written
 *   aimed.reading().except(player)     // it stays as it is, only this one it does not know
 *
 * It holds for whatever the work itself does on its beats (every callback of it runs under that reading, so Spells.isEnemy, isFriend and
 * enemiesAround of its owner answer the other way). What it has already sent on its way flies on as it was.
 *
 * A NEW KIND OF WORK: implement Work, keep a Reading, run what it does inside reading.during(owner, ...), and tell Works once:
 *   Works.add(sl -> MyThing.standing(sl));
 */
public final class Works {

    /** Something that stands somewhere. */
    public interface Work {
        /** "field", "law", "creed", "dome", "wall", "cage": for people. */
        String kind();
        LivingEntity owner();
        String name();
        Vec3 center();
        double radius();
        boolean covers(Vec3 at);
        Reading reading();
        /** It is over now, as if its time had run out. */
        void endWork();
        /** False for what is only a part of another work, or a puddle: nobody picks it. */
        default boolean counts() { return true; }
        /** The look and the place it takes up are flat: only whoever looks at it finds it. */
        default boolean crossedBy(Vec3 from, Vec3 to) { return false; }
    }

    /** For whom a work is read, and whom it does not know. */
    public static final class Reading {
        private @Nullable LivingEntity reader;
        private Set<UUID> excepted = Set.of();
        private @Nullable java.util.function.Consumer<LivingEntity> listener;

        /** Read for this one from now on; null: as it was written. */
        public void favour(@Nullable LivingEntity one) {
            reader = one;
            if (listener != null) listener.accept(one);
        }

        /** It does not act on this one any more. */
        public void except(LivingEntity one) {
            if (excepted.isEmpty()) excepted = new HashSet<>();
            excepted.add(one.getUUID());
        }

        /** For a work that keeps its own books: told when it is read another way (null: as it was written). */
        public void onTurned(java.util.function.Consumer<LivingEntity> what) { listener = what; }

        public @Nullable LivingEntity reader() {
            if (reader != null && (reader.isRemoved() || !reader.isAlive())) favour(null);
            return reader;
        }

        public boolean isTurned() { return reader() != null; }
        public boolean spares(@Nullable Entity one) { return one != null && !excepted.isEmpty() && excepted.contains(one.getUUID()); }

        /** Whoever has the good of it now. */
        public LivingEntity side(LivingEntity owner) {
            LivingEntity now = reader();
            return now == null ? owner : now;
        }

        /** Does something of the work, and all it asks about friends and enemies is answered the way it is read now. */
        public <T> T during(LivingEntity owner, Supplier<T> action) {
            LivingEntity now = reader();
            if (now == null) return action.get();
            Turn before = turn;
            turn = new Turn(owner, now);
            try {
                return action.get();
            } finally {
                turn = before;
            }
        }

        public void during(LivingEntity owner, Runnable action) {
            during(owner, () -> {
                action.run();
                return null;
            });
        }
    }

    private record Turn(LivingEntity owner, LivingEntity reader) {}

    private static @Nullable Turn turn;
    private static boolean asking;
    private static final List<Function<ServerLevel, List<? extends Work>>> KINDS = new ArrayList<>(List.of(
            Zone::standing, Decree::standing, Creed::standing, Abolish::standing, Enclosure::standing, Dome::standing, Wall::standing));

    private Works() {}

    /** One more kind of work. Once, in a static block. */
    public static void add(Function<ServerLevel, List<? extends Work>> kind) { KINDS.add(kind); }

    /** Spells asks this first: is 'other' on the side of 'caster', as the work that is acting now is read? null: ask as always. */
    static @Nullable Boolean friend(LivingEntity caster, LivingEntity other) {
        if (turn == null || asking || caster == null || !caster.getUUID().equals(turn.owner.getUUID())) return null;
        asking = true;
        try {
            return other == turn.reader || !other.getUUID().equals(turn.owner.getUUID()) && !Spells.isFriend(turn.owner, other) && Spells.isFriend(turn.reader, other);
        } finally {
            asking = false;
        }
    }

    /** ...and is it an enemy of it: the owner, and those who stand with them. */
    static @Nullable Boolean foe(LivingEntity caster, LivingEntity other) {
        if (turn == null || asking || caster == null || !caster.getUUID().equals(turn.owner.getUUID())) return null;
        asking = true;
        try {
            return other != turn.reader && (other.getUUID().equals(turn.owner.getUUID()) || Spells.isFriend(turn.owner, other));
        } finally {
            asking = false;
        }
    }

    // ---------- who is never kept out ----------

    private static final List<java.util.function.BiPredicate<LivingEntity, LivingEntity>> PASSES = new ArrayList<>();

    /** Once, in a static block: (owner, one) no Dome and no Wall of this owner stops this one, and no zone, decree or cage (Zone.addEscape) either. */
    public static void addPass(java.util.function.BiPredicate<LivingEntity, LivingEntity> rule) {
        PASSES.add(rule);
        Zone.addEscape(rule);
    }

    public static boolean passes(LivingEntity owner, LivingEntity one) {
        for (var rule : PASSES) if (rule.test(owner, one)) return true;
        return false;
    }

    // ---------- finding them ----------

    public static List<Work> all(ServerLevel sl, Predicate<LivingEntity> whose) {
        List<Work> found = new ArrayList<>();
        for (var kind : KINDS) for (Work one : kind.apply(sl)) if (one.counts() && whose.test(one.owner())) found.add(one);
        return found;
    }

    /** Those that reach within 'radius' blocks of a place. */
    public static List<Work> near(ServerLevel sl, Vec3 at, double radius, Predicate<LivingEntity> whose) {
        List<Work> found = all(sl, whose);
        found.removeIf(one -> one.center().distanceTo(at) > radius + one.radius());
        return found;
    }

    /** The one somebody means: whose shell or face they look at, else the smallest that covers what they look at, else the smallest they stand in. */
    public static @Nullable Work aimed(LivingEntity who, ServerLevel sl, double range) {
        List<Work> there = near(sl, who.position(), range, owner -> !owner.getUUID().equals(who.getUUID()));
        Vec3 eye = who.getEyePosition(), at = Spells.aimPoint(who, sl, range);
        Work best = null;
        int rank = 0;
        for (Work one : there) {
            int now = one.crossedBy(eye, at) ? 3 : one.covers(at) || one.covers(at.add(0, .1, 0)) ? 2 : one.covers(who.position()) ? 1 : 0;
            if (now > rank || now == rank && now > 0 && one.radius() < best.radius()) {
                best = one;
                rank = now;
            }
        }
        return best;
    }

    public static int closeOf(LivingEntity owner) {
        if (!(owner.level() instanceof ServerLevel sl)) return 0;
        List<Work> its = all(sl, one -> one.getUUID().equals(owner.getUUID()));
        its.forEach(Work::endWork);
        return its.size();
    }
}
