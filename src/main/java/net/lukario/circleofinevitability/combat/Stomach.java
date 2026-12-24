package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * Stomach: somebody keeps what they swallowed as morsels, each of a kind, and later spits them, digests them or uses them up. For a
 * Pathway that eats, a sealed artifact that swallows fire, a bag of storms.
 *
 *   static final Stomach.Kind SHOT = Stomach.kind("shot", "Arrow", 0xFFC8B080)
 *           .spit((owner, sl, morsel, target, at, strength) -> ...)     // target may be null: then toward 'at'. False: it stays inside
 *           .digest((owner, sl, morsel) -> ...)
 *           .lasts(1200);                                                // digests by itself after this (0: never)
 *   Stomach.rooms(one -> 5);                                             // once: how many morsels this one holds (the largest answer counts)
 *   Stomach.paces(one -> isFull(one) ? 2 : 1);                           // once: how fast morsels digest by themselves (the largest counts)
 *   Stomach.swallow(owner, Stomach.morsel(SHOT).named("Fireball").rgb(0xFFFF8030).power(12).with(tag))
 *   Stomach.of(owner)   Stomach.newest(owner)   Stomach.spit(owner, sl, morsel, target, at, strength)   Stomach.digest(owner, sl, morsel)
 *   Stomach.remove(owner, morsel)                                        // used up in some other way (cooked)
 *   Stomach.addListener((owner, sl, morsel, what) -> ...)                // once: every change, for a counter on screen or a look
 *
 * Full? The oldest goes off inside: spat at its owner at half strength (or what Kind.inside says). For a kind that has a life of its own
 * in there: .second(...) runs every second, .released(...) when its owner dies, leaves or is emptied, so that nothing is lost for good.
 * Not saved: a player who leaves the game leaves with an empty Stomach. Players and mobs. Nobody is shown anything by itself.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Stomach {

    /** How strong the oldest morsel goes off inside when there is no room. */
    public static final float OVEREATEN = 0.5f;

    @FunctionalInterface
    public interface Spit {
        boolean spit(LivingEntity owner, ServerLevel sl, Morsel morsel, LivingEntity target, Vec3 at, float strength);
    }

    @FunctionalInterface
    public interface Digest {
        void digest(LivingEntity owner, ServerLevel sl, Morsel morsel);
    }

    @FunctionalInterface
    public interface Inside {
        void goesOff(LivingEntity owner, ServerLevel sl, Morsel morsel, float strength);
    }

    /** What happened to a morsel. USED: remove. RELEASED: the owner died, left or was emptied. */
    public enum Change { SWALLOWED, SPAT, DIGESTED, OVEREATEN, USED, RELEASED }

    @FunctionalInterface
    public interface Listener {
        void changed(LivingEntity owner, ServerLevel sl, Morsel morsel, Change what);
    }

    private static final Map<String, Kind> KINDS = new LinkedHashMap<>();
    private static final List<ToIntFunction<LivingEntity>> ROOMS = new ArrayList<>();
    private static final List<ToDoubleFunction<LivingEntity>> PACES = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();

    public static final class Kind {
        public final String id, name;
        public final int rgb;
        Spit spit = (owner, sl, morsel, target, at, strength) -> false;
        Digest digest = (owner, sl, morsel) -> {};
        Digest second, released;
        Inside inside;
        int lasts = 1200;
        boolean stubborn;

        private Kind(String id, String name, int rgb) {
            this.id = id;
            this.name = name;
            this.rgb = rgb;
        }

        public Kind spit(Spit spit) { this.spit = spit; return this; }
        public Kind digest(Digest digest) { this.digest = digest; return this; }
        public Kind lasts(int ticks) { this.lasts = ticks; return this; }
        /** Every second that it is in there. */
        public Kind second(Digest action) { this.second = action; return this; }
        /** Its owner died, left the game or was emptied (Stomach.empty): let out what must not be lost, a living creature for one. */
        public Kind released(Digest action) { this.released = action; return this; }
        /** What it does when it goes off inside, instead of being spat at its owner. */
        public Kind inside(Inside action) { this.inside = action; return this; }
        /** Digest-all (Stomach.digestAll) leaves it alone, and it does not go off inside when the Stomach overflows. */
        public Kind stubborn() { this.stubborn = true; return this; }
        public boolean isStubborn() { return stubborn; }
    }

    /** One thing in there. */
    public static final class Morsel {
        public final Kind kind;
        public final UUID id = UUID.randomUUID();
        public String name;
        public int rgb;
        /** How strong it is: what the blow would have done, or whatever the kind makes of it. */
        public float power;
        /** Anything else the kind needs. */
        public CompoundTag tag = new CompoundTag();
        /** Anything that cannot be written down (a cast, a creature). */
        public Object thing;
        /** Ticks it has been in there, counted at the pace of its owner. */
        public int age;

        private float ages;

        private Morsel(Kind kind) {
            this.kind = kind;
            this.name = kind.name;
            this.rgb = kind.rgb;
        }

        public Morsel named(String name) { this.name = name; return this; }
        public Morsel rgb(int rgb) { this.rgb = rgb; return this; }
        public Morsel power(float power) { this.power = power; return this; }
        public Morsel with(CompoundTag tag) { this.tag = tag; return this; }
        public Morsel with(Object thing) { this.thing = thing; return this; }

        /** Ticks until it digests by itself, at the plain pace. -1: never. */
        public int ticksLeft() { return kind.lasts <= 0 ? -1 : Math.max(0, kind.lasts - age); }
    }

    /** Somebody and what is in them, oldest first. */
    private static final class Belly {
        LivingEntity owner;
        final List<Morsel> morsels = new ArrayList<>();
    }

    private static final Map<UUID, Belly> BELLIES = new HashMap<>();

    private Stomach() {}

    // =========================
    // Kinds and rules, once
    // =========================

    public static Kind kind(String id, String name, int rgb) {
        Kind kind = new Kind(id, name, rgb);
        KINDS.put(id, kind);
        return kind;
    }

    public static Kind byId(String id) {
        return KINDS.get(id);
    }

    public static Collection<Kind> kinds() {
        return List.copyOf(KINDS.values());
    }

    public static void rooms(ToIntFunction<LivingEntity> rule) {
        ROOMS.add(rule);
    }

    public static void paces(ToDoubleFunction<LivingEntity> rule) {
        PACES.add(rule);
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    // =========================
    // Using it
    // =========================

    public static Morsel morsel(Kind kind) {
        return new Morsel(kind);
    }

    public static int room(LivingEntity owner) {
        int most = 0;
        for (ToIntFunction<LivingEntity> rule : ROOMS) most = Math.max(most, rule.applyAsInt(owner));
        return most;
    }

    /**
     * Down it goes. With no room left the oldest morsel goes off inside first. False when it has no Stomach at all (room 0), or when all
     * of it is taken by stubborn ones.
     */
    public static boolean swallow(LivingEntity owner, Morsel morsel) {
        if (!(owner.level() instanceof ServerLevel sl) || !owner.isAlive()) return false;
        int room = room(owner);
        if (room <= 0) return false;
        while (of(owner).size() >= room) {
            Morsel oldest = oldest(owner);
            if (oldest == null) return false;
            goesOff(owner, sl, oldest);
            if (!owner.isAlive()) return true;                      // it was one too many
        }
        Belly belly = BELLIES.computeIfAbsent(owner.getUUID(), id -> new Belly());
        belly.owner = owner;
        belly.morsels.add(morsel);
        tell(owner, sl, morsel, Change.SWALLOWED);
        return true;
    }

    /** Oldest first. */
    public static List<Morsel> of(LivingEntity owner) {
        Belly belly = BELLIES.get(owner.getUUID());
        return belly == null ? List.of() : List.copyOf(belly.morsels);
    }

    public static Morsel newest(LivingEntity owner) {
        List<Morsel> all = of(owner);
        return all.isEmpty() ? null : all.getLast();
    }

    /** False when it is not in there, or when its kind would not leave (it stays). target may be null. */
    public static boolean spit(LivingEntity owner, ServerLevel sl, Morsel morsel, LivingEntity target, Vec3 at, float strength) {
        if (!holds(owner, morsel) || !morsel.kind.spit.spit(owner, sl, morsel, target, at, strength)) return false;
        if (drop(owner, morsel)) tell(owner, sl, morsel, Change.SPAT);
        return true;
    }

    public static void digest(LivingEntity owner, ServerLevel sl, Morsel morsel) {
        if (!drop(owner, morsel)) return;
        morsel.kind.digest.digest(owner, sl, morsel);
        tell(owner, sl, morsel, Change.DIGESTED);
    }

    /** All but the stubborn ones. How many. */
    public static int digestAll(LivingEntity owner, ServerLevel sl) {
        int count = 0;
        for (Morsel morsel : of(owner)) {
            if (morsel.kind.stubborn) continue;
            digest(owner, sl, morsel);
            count++;
        }
        return count;
    }

    /** Used up in some other way: neither spat nor digested, and 'released' does not run. */
    public static boolean remove(LivingEntity owner, Morsel morsel) {
        if (!drop(owner, morsel)) return false;
        if (owner.level() instanceof ServerLevel sl) tell(owner, sl, morsel, Change.USED);
        return true;
    }

    /** Gone, without spitting or digesting (Kind.released runs). */
    public static void empty(LivingEntity owner) {
        Belly belly = BELLIES.remove(owner.getUUID());
        if (belly == null || !(owner.level() instanceof ServerLevel sl)) return;
        for (Morsel morsel : belly.morsels) {
            if (morsel.kind.released != null) morsel.kind.released.digest(owner, sl, morsel);
            tell(owner, sl, morsel, Change.RELEASED);
        }
    }

    // =========================
    // Inside
    // =========================

    private static boolean holds(LivingEntity owner, Morsel morsel) {
        Belly belly = BELLIES.get(owner.getUUID());
        return belly != null && belly.morsels.contains(morsel);
    }

    private static boolean drop(LivingEntity owner, Morsel morsel) {
        Belly belly = BELLIES.get(owner.getUUID());
        if (belly == null || !belly.morsels.remove(morsel)) return false;
        if (belly.morsels.isEmpty()) BELLIES.remove(owner.getUUID());
        return true;
    }

    /** The one that goes when there is no room: never a stubborn one. */
    private static Morsel oldest(LivingEntity owner) {
        for (Morsel morsel : of(owner)) if (!morsel.kind.stubborn) return morsel;
        return null;
    }

    private static void goesOff(LivingEntity owner, ServerLevel sl, Morsel morsel) {
        drop(owner, morsel);
        if (morsel.kind.inside != null) morsel.kind.inside.goesOff(owner, sl, morsel, OVEREATEN);
        else morsel.kind.spit.spit(owner, sl, morsel, owner, owner.getBoundingBox().getCenter(), OVEREATEN);
        tell(owner, sl, morsel, Change.OVEREATEN);
    }

    private static void tell(LivingEntity owner, ServerLevel sl, Morsel morsel, Change what) {
        for (Listener listener : LISTENERS) listener.changed(owner, sl, morsel, what);
    }

    private static void tick(LivingEntity owner, ServerLevel sl) {
        double pace = 1;
        for (ToDoubleFunction<LivingEntity> rule : PACES) pace = Math.max(pace, rule.applyAsDouble(owner));
        boolean second = (sl.getGameTime() + owner.getId()) % 20 == 0;
        for (Morsel morsel : of(owner)) {
            morsel.ages += (float) pace;
            morsel.age = (int) morsel.ages;
            if (second && morsel.kind.second != null) morsel.kind.second.digest(owner, sl, morsel);
            if (morsel.kind.lasts > 0 && morsel.age >= morsel.kind.lasts) digest(owner, sl, morsel);
        }
    }

    @SubscribeEvent
    public static void onStomachServerTick(TickEvent.ServerTickEvent.Post event) {
        if (BELLIES.isEmpty()) return;
        for (Belly belly : List.copyOf(BELLIES.values())) {
            LivingEntity owner = belly.owner;
            if (owner.isRemoved()) {
                if (!(owner instanceof Player)) empty(owner);
            } else if (owner.level() instanceof ServerLevel sl) tick(owner, sl);
        }
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onStomachDeath(LivingDeathEvent event) {
        if (!BELLIES.isEmpty() && !event.getEntity().level().isClientSide()) empty(event.getEntity());
    }

    @SubscribeEvent
    public static void onStomachLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        empty(event.getEntity());
    }

    /** Out of the End they have a new body with the same things in it. */
    @SubscribeEvent
    public static void onStomachRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Belly belly = BELLIES.get(event.getEntity().getUUID());
        if (belly != null) belly.owner = event.getEntity();
    }

    @SubscribeEvent
    public static void onStomachServerStops(ServerStoppingEvent event) {
        for (Belly belly : List.copyOf(BELLIES.values())) empty(belly.owner);
        BELLIES.clear();
    }
}
