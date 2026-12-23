package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Implanted: something alive that one creature plants in another. It lies still as a seed, then lives, then is ripe; it acts on its host
 * by itself all the while, can be woken to do its worst at once, and leaps to somebody else when the host dies. For
 * secrets, parasites, curses with a will of their own, seeds of any kind. For players and mobs, from any class:
 *
 *   private static final Implanted.Kind LEECH = Implanted.kind("my_class_leech")     // once, in a static block
 *           .grows(80, 240)                                   // living after 4 s, ripe 12 s after that
 *           .lasts(800)                                       // 40 s in all, then it withers
 *           .every(20, (one, sl) -> Spells.strike(one.owner(), one.host(), one.isRipe() ? 4 : 2))    // from living on
 *           .onStage((one, sl) -> ...)                        // it has become living or ripe: a look
 *           .onWake((one, sl, strength) -> ...)               // wake(...): its worst; it is gone after it
 *           .onEnd((one, end) -> ...)                         // once, however it ended: WITHERED, WOKEN, CLEANSED, LEFT, HOST_DIED
 *           .leaps(10, (one, from, sl) -> ...)                // the host dies: into the nearest enemy of the owner within 10 blocks, living
 *           .register();
 *
 *   Implanted one = Implanted.plant(owner, host, LEECH);      // null: not now (full, immune, the same kind of this owner is in it)
 *   Implanted.in(host)    Implanted.of(owner)    Implanted.find(host, owner, LEECH)
 *   one.wake(1f);   one.ripen();   one.remove();
 *   Implanted.pace((one) -> 2.0)                              // how fast it grows (multiplied)
 *   Implanted.room(owner -> 3)                                // how many one owner can have in one heart (the highest rule; 1 by default)
 *   Implanted.addImmunity((owner, host) -> ...)
 *
 * One that leaps is still the same one: onEnd does not run, one.host() is the new host, it has what was left of its time
 * (LEAP_LEAST ticks at least) and has to ripen again. HOST_DIED means nobody near could take it. A wake is final: whoever dies of it
 * passes nothing on (their other ones may leap).
 *
 * It rests while its owner is dead, and withers (LEFT) when the owner has left the game or is gone; its host may be unloaded or
 * change world meanwhile. A cleanse (status/Cleansing, a milk bucket) takes the youngest one out. Creative players and
 * spectators cannot be hosts. Kept in memory only.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Implanted {
    public enum Stage { SEED, LIVING, RIPE }
    /** Its time was up, wake(...), a cleanse, remove() or an owner who is gone, or a host that died with nobody near to leap into. */
    public enum End { WITHERED, WOKEN, CLEANSED, LEFT, HOST_DIED }

    @FunctionalInterface public interface Act { void run(Implanted one, ServerLevel sl); }
    @FunctionalInterface public interface Wake { void run(Implanted one, ServerLevel sl, float strength); }
    @FunctionalInterface public interface Ended { void run(Implanted one, End end); }
    @FunctionalInterface public interface Leap { void run(Implanted one, LivingEntity from, ServerLevel sl); }

    /** One that has just leapt lives at least this much longer. */
    public static final int LEAP_LEAST = 200;

    /** What it is and what it does; made once. */
    public static final class Kind {
        public final String id;
        private int toLiving = 80, toRipe = 240, lasts = 800, every = 20;
        private double leapBlocks;
        private Act act = (one, sl) -> {}, onStage = (one, sl) -> {};
        private Wake onWake = (one, sl, strength) -> {};
        private Ended onEnd = (one, end) -> {};
        private Leap onLeap = (one, from, sl) -> {};

        private Kind(String id) { this.id = id; }

        /** Living after so many ticks, and ripe so many after that. */
        public Kind grows(int toLiving, int toRipe) {
            this.toLiving = Math.max(0, toLiving);
            this.toRipe = Math.max(0, toRipe);
            return this;
        }

        /** How long it lives in all. */
        public Kind lasts(int ticks) { lasts = Math.max(1, ticks); return this; }
        /** What it does to its host again and again, from living on. */
        public Kind every(int ticks, Act act) {
            every = Math.max(1, ticks);
            this.act = act;
            return this;
        }
        /** It has just become living or ripe. */
        public Kind onStage(Act act) { onStage = act; return this; }
        /** Its worst, once. */
        public Kind onWake(Wake wake) { onWake = wake; return this; }
        public Kind onEnd(Ended ended) { onEnd = ended; return this; }
        /** When the host dies it goes into the nearest enemy of its owner within so many blocks. 'leap' has been given the new host. */
        public Kind leaps(double blocks, Leap leap) {
            leapBlocks = blocks;
            onLeap = leap;
            return this;
        }
        /** Now Implanted.byId finds it. */
        public Kind register() {
            if (KINDS.put(id, this) != null) CircleOfInevitability.LOGGER.warn("Two kinds of Implanted are called {}", id);
            return this;
        }
        public int ticksToLiving() { return toLiving; }
        public int ticksToRipe() { return toRipe; }
    }

    private static final Map<String, Kind> KINDS = new LinkedHashMap<>();
    /** By host, the oldest first. */
    private static final Map<UUID, List<Implanted>> HOSTS = new HashMap<>();
    private static final List<ToDoubleFunction<Implanted>> PACES = new ArrayList<>();
    private static final List<ToIntFunction<LivingEntity>> ROOMS = new ArrayList<>();
    private static final List<BiPredicate<LivingEntity, LivingEntity>> IMMUNE = new ArrayList<>();

    static {
        Cleansing.addListener(Implanted::cleanse);
    }

    private final Kind kind;
    private LivingEntity owner, host;
    private Stage stage = Stage.SEED;
    private double grown;
    private int age, left, lived;
    private boolean over;

    private Implanted(Kind kind, LivingEntity owner, LivingEntity host) {
        this.kind = kind;
        this.owner = owner;
        this.host = host;
        left = kind.lasts;
    }

    // =========================
    // Kinds and rules (once, in a static block)
    // =========================

    public static Kind kind(String id) { return new Kind(id); }
    public static @Nullable Kind byId(String id) { return KINDS.get(id); }
    /** How fast one grows (multiplied). */
    public static void pace(ToDoubleFunction<Implanted> scale) { PACES.add(scale); }
    /** How many one owner can have in one heart: the highest rule counts, 1 without any. */
    public static void room(ToIntFunction<LivingEntity> rule) { ROOMS.add(rule); }
    /** (owner, host): nothing of this owner takes root in it. */
    public static void addImmunity(BiPredicate<LivingEntity, LivingEntity> rule) { IMMUNE.add(rule); }

    // =========================
    // Planting and finding
    // =========================

    /** A seed in this host, or null when it cannot take root: dead, immune, full, or one of this kind and owner is in it. */
    public static @Nullable Implanted plant(LivingEntity owner, LivingEntity host, Kind kind) {
        if (!canPlant(owner, host, kind)) return null;
        Implanted one = new Implanted(kind, owner, host);
        HOSTS.computeIfAbsent(host.getUUID(), id -> new ArrayList<>()).add(one);
        if (kind.toLiving == 0) one.grow(0);
        return one;
    }

    /** Would plant(...) work: to say why not before anything is paid. */
    public static boolean canPlant(LivingEntity owner, LivingEntity host, Kind kind) {
        return takes(owner, host) && find(host, owner, kind) == null && countOf(owner, host) < roomOf(owner);
    }

    /** How many this owner can have in one heart. */
    public static int roomOf(LivingEntity owner) {
        int most = 1;
        for (ToIntFunction<LivingEntity> rule : ROOMS) most = Math.max(most, rule.applyAsInt(owner));
        return most;
    }

    private static boolean takes(LivingEntity owner, LivingEntity host) {
        if (host.level().isClientSide() || !host.isAlive() || host.isRemoved()) return false;
        if (host instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
        for (BiPredicate<LivingEntity, LivingEntity> rule : IMMUNE) if (rule.test(owner, host)) return false;
        return true;
    }

    private static int countOf(LivingEntity owner, LivingEntity host) {
        int count = 0;
        for (Implanted one : in(host)) if (one.isOf(owner)) count++;
        return count;
    }

    /** Everything planted in it, the oldest first. */
    public static List<Implanted> in(Entity host) {
        if (HOSTS.isEmpty()) return List.of();
        List<Implanted> inside = HOSTS.get(host.getUUID());
        return inside == null ? List.of() : List.copyOf(inside);
    }

    /** Everything this one has planted, in every host. */
    public static List<Implanted> of(Entity owner) {
        if (HOSTS.isEmpty()) return List.of();
        List<Implanted> result = new ArrayList<>();
        for (List<Implanted> inside : HOSTS.values()) for (Implanted one : inside) if (one.isOf(owner)) result.add(one);
        return result;
    }

    /** One of this kind in it: this owner's, or anyone's with null. */
    public static @Nullable Implanted find(Entity host, @Nullable Entity owner, Kind kind) {
        for (Implanted one : in(host)) if (one.kind == kind && (owner == null || one.isOf(owner))) return one;
        return null;
    }

    private boolean isOf(Entity someone) { return owner.getUUID().equals(someone.getUUID()); }

    // =========================
    // One of them
    // =========================

    public Kind kind() { return kind; }
    public LivingEntity owner() { return owner; }
    public LivingEntity host() { return host; }
    public Stage stage() { return stage; }
    public boolean isLiving() { return stage != Stage.SEED; }
    public boolean isRipe() { return stage == Stage.RIPE; }
    /** Ticks since it was planted, a leap or not. */
    public int age() { return age; }
    public int ticksLeft() { return over ? 0 : Math.max(0, left); }
    /** It has withered, been woken or taken out. */
    public boolean isOver() { return over; }

    /** Ripe from now on. */
    public void ripen() {
        if (!over && stage != Stage.RIPE) grow(kind.toLiving + kind.toRipe - grown);
    }

    /** It does its worst now and is gone. 'strength' 1 is all of it. A seed can be woken too: ask isLiving() if yours cannot. */
    public void wake(float strength) {
        if (over || !(host.level() instanceof ServerLevel sl)) return;
        takeOut();
        run(() -> kind.onWake.run(this, sl, strength));
        run(() -> kind.onEnd.run(this, End.WOKEN));
    }

    public void remove() { end(End.LEFT); }

    private void end(End how) {
        if (over) return;
        takeOut();
        run(() -> kind.onEnd.run(this, how));
    }

    private void takeOut() {
        over = true;
        leaveHost();
    }

    private void leaveHost() {
        List<Implanted> inside = HOSTS.get(host.getUUID());
        if (inside == null) return;
        inside.remove(this);
        if (inside.isEmpty()) HOSTS.remove(host.getUUID());
    }

    // a cleanse takes the youngest one out
    private static void cleanse(LivingEntity host) {
        Implanted youngest = null;
        for (Implanted one : in(host)) if (youngest == null || one.age <= youngest.age) youngest = one;
        if (youngest != null) youngest.end(End.CLEANSED);
    }

    // =========================
    // Its life
    // =========================

    private void tick(MinecraftServer server) {
        if (over) return;
        age++;
        if (host.isDeadOrDying() || host.isRemoved() && host.getRemovalReason() == Entity.RemovalReason.KILLED) {
            hostDied();
            return;
        }
        if (--left <= 0) {
            end(End.WITHERED);
            return;
        }
        if (!ownerIsThere(server)) {
            end(End.LEFT);
            return;
        }
        if (host.isRemoved()) {                                            // unloaded, logged out, or gone into another world
            Entity.RemovalReason why = host.getRemovalReason();
            LivingEntity body = Resonance.find(server, host.getUUID());
            if (body != null) host = body;
            else if (why == Entity.RemovalReason.DISCARDED) end(End.LEFT);
            return;
        }
        if (!owner.isAlive() || !(host.level() instanceof ServerLevel sl)) return;
        double pace = 1;
        for (ToDoubleFunction<Implanted> rule : PACES) pace *= Math.max(0, rule.applyAsDouble(this));
        grow(pace);
        if (!over && isLiving() && ++lived % kind.every == 0) run(() -> kind.act.run(this, sl));
    }

    /** The owner's body now, also a new one after a death. False: they are gone. */
    private boolean ownerIsThere(MinecraftServer server) {
        if (!owner.isRemoved()) return true;
        LivingEntity body = Resonance.find(server, owner.getUUID());
        if (body != null) owner = body;
        return body != null;
    }

    private void grow(double by) {
        grown += by;
        Stage now = grown < kind.toLiving ? Stage.SEED : grown < kind.toLiving + kind.toRipe ? Stage.LIVING : Stage.RIPE;
        if (now.ordinal() <= stage.ordinal()) return;
        stage = now;
        if (host.level() instanceof ServerLevel sl) run(() -> kind.onStage.run(this, sl));
    }

    /** Into the nearest enemy of its owner that can take it, or it dies with its host. */
    private void hostDied() {
        LivingEntity from = host;
        if (kind.leapBlocks > 0 && owner.isAlive() && from.level() instanceof ServerLevel sl) {
            Vec3 at = from.position();
            List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(owner, sl, at, kind.leapBlocks));
            near.removeIf(one -> one == from || !canPlant(owner, one, kind));
            LivingEntity next = Spells.nearest(near, at);
            if (next != null) {
                leaveHost();
                host = next;
                HOSTS.computeIfAbsent(next.getUUID(), id -> new ArrayList<>()).add(this);
                stage = Stage.LIVING;
                grown = kind.toLiving;
                left = Math.max(left, LEAP_LEAST);
                run(() -> kind.onLeap.run(this, from, sl));
                return;
            }
        }
        end(End.HOST_DIED);
    }

    private void run(Runnable what) {
        try {
            what.run();
        } catch (RuntimeException error) {
            CircleOfInevitability.LOGGER.error("Something implanted ({}) failed", kind.id, error);
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onImplantedServerTick(TickEvent.ServerTickEvent.Post event) {
        if (HOSTS.isEmpty()) return;
        List<Implanted> all = new ArrayList<>();
        HOSTS.values().forEach(all::addAll);
        for (Implanted one : all) one.tick(event.server());
    }

    @SubscribeEvent
    public static void onImplantedServerStops(ServerStoppingEvent event) {
        HOSTS.clear();
    }
}
