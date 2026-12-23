package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;

/**
 * Threads of fate: how much of one creature's fate another holds in its hand. A holder gathers threads on a target by
 * watching, plucking or striking it, abilities grow with how many it holds, and the great ones use them all up. Built
 * for the Eternal Edict Pathway, and open to any ability, artifact or mob that wants "the longer I work on you, the
 * worse it gets":
 *
 *   int now = FateThreads.gather(caster, target, 1);   // how many are held after it (0: this one has no threads for you)
 *   FateThreads.count(caster, target);                 // 0 .. cap(caster)
 *   int used = FateThreads.spend(caster, target, 2);   // takes up to 2, returns how many it took
 *   int all = FateThreads.takeAll(caster, target);     // for a judgement: every one of them
 *   FateThreads.of(caster)                             // everything it holds threads of, most threads first
 *   FateThreads.keep(caster, 200);                     // none of its threads frays for 10 seconds
 *   FateThreads.cut(target);                           // nobody holds anything of it any more (it slipped its fate)
 *   FateThreads.drop(caster);                          // it lets go of everything
 *
 * One thread frays every FRAY_TICKS after the last one gathered; from a creature of a stronger Sequence they fray
 * faster (SequenceGap). How many one holder can keep of one creature is DEFAULT_CAP, or the highest addCapRule.
 *
 *   FateThreads.addCapRule(who -> isFateWeaver(who) ? 9 : 0);
 *   FateThreads.addImmunity((holder, target) -> hasNoFate(target));
 *   FateThreads.addListener((holder, target, before, now) -> ...);   // on every change
 *
 * Kept in memory only: a restart lets go of everything. A target's death ends what is held of it. Holders and targets
 * are kept by id, so a hold survives an unloaded chunk; Hold.lastSeen says where the target was.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FateThreads {

    public static final int DEFAULT_CAP = 3;
    /** One thread is lost this long after the last one was gathered, and then one after every such stretch. */
    public static final int FRAY_TICKS = 400;
    /** Threads of someone far stronger never fray faster than this. */
    public static final int FRAY_FASTEST = 100;
    private static final int CHECK_EVERY = 10;

    @FunctionalInterface
    public interface Listener {
        void changed(LivingEntity holder, LivingEntity target, int before, int now);
    }

    /** What one holder has of one target. */
    public static final class Hold {
        private final UUID target;
        private int count;
        private int fray = FRAY_TICKS;
        private long fraysAt;
        private String name = "";
        private ResourceKey<Level> level;
        private Vec3 seen = Vec3.ZERO;

        private Hold(UUID target) {
            this.target = target;
        }

        public UUID target() { return target; }
        public int count() { return count; }
        /** Its name when it was last near. */
        public String name() { return name; }
        public ResourceKey<Level> level() { return level; }
        /** Where it was when it was last loaded. */
        public Vec3 lastSeen() { return seen; }

        private void see(LivingEntity one) {
            name = one.getDisplayName().getString();
            level = one.level().dimension();
            seen = one.position();
        }
    }

    private static final Map<UUID, Map<UUID, Hold>> HELD = new HashMap<>();
    private static final Map<UUID, Long> KEPT = new HashMap<>();
    private static final List<ToIntFunction<LivingEntity>> CAPS = new ArrayList<>();
    private static final List<BiPredicate<LivingEntity, LivingEntity>> IMMUNE = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();

    private FateThreads() {}

    // =========================
    // Rules
    // =========================

    /** How many threads of one creature this holder can keep; the highest rule counts, 0 means "not mine to say". */
    public static void addCapRule(ToIntFunction<LivingEntity> rule) {
        CAPS.add(rule);
    }

    /** (holder, target): no thread of this target can be taken by this holder. */
    public static void addImmunity(BiPredicate<LivingEntity, LivingEntity> rule) {
        IMMUNE.add(rule);
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    public static int cap(LivingEntity holder) {
        int most = 0;
        for (var rule : CAPS) most = Math.max(most, rule.applyAsInt(holder));
        return most > 0 ? most : DEFAULT_CAP;
    }

    // =========================
    // Gathering and using
    // =========================

    /** Takes up to 'amount' more threads of the target. Returns how many are held now. */
    public static int gather(LivingEntity holder, LivingEntity target, int amount) {
        if (amount <= 0 || holder == target || !target.isAlive() || !(target.level() instanceof ServerLevel sl)) return count(holder, target);
        for (var rule : IMMUNE) if (rule.test(holder, target)) return 0;
        Hold hold = HELD.computeIfAbsent(holder.getUUID(), id -> new HashMap<>()).computeIfAbsent(target.getUUID(), Hold::new);
        int before = hold.count;
        hold.count = Math.max(before, Math.min(cap(holder), before + amount));
        hold.fray = Math.clamp((int) Math.round(FRAY_TICKS * SequenceGap.scale(SequenceGap.of(holder, target))), FRAY_FASTEST, FRAY_TICKS);
        hold.fraysAt = sl.getServer().overworld().getGameTime() + hold.fray;
        hold.see(target);
        if (hold.count != before) tell(holder, target, before, hold.count);
        return hold.count;
    }

    public static int count(Entity holder, Entity target) {
        Hold hold = hold(holder, target.getUUID());
        return hold == null ? 0 : hold.count;
    }

    /** What is held of this creature, or null. */
    public static @Nullable Hold hold(Entity holder, UUID target) {
        Map<UUID, Hold> mine = HELD.get(holder.getUUID());
        return mine == null ? null : mine.get(target);
    }

    /** Uses up to 'amount' threads. Returns how many were used. */
    public static int spend(LivingEntity holder, LivingEntity target, int amount) {
        Hold hold = hold(holder, target.getUUID());
        if (hold == null || amount <= 0) return 0;
        int before = hold.count, used = Math.min(before, amount);
        hold.count -= used;
        if (hold.count <= 0) forget(holder.getUUID(), target.getUUID());
        if (used > 0) tell(holder, target, before, hold.count);
        return used;
    }

    /** Uses every thread held of the target. Returns how many there were. */
    public static int takeAll(LivingEntity holder, LivingEntity target) {
        return spend(holder, target, Integer.MAX_VALUE);
    }

    /** Everything this holder has threads of, most threads first. */
    public static List<Hold> of(Entity holder) {
        Map<UUID, Hold> mine = HELD.get(holder.getUUID());
        if (mine == null) return List.of();
        List<Hold> all = new ArrayList<>(mine.values());
        all.sort(Comparator.comparingInt(Hold::count).reversed());
        return all;
    }

    /** The loaded creatures of this level this holder has threads of, most threads first. */
    public static List<LivingEntity> targets(LivingEntity holder, ServerLevel sl) {
        List<LivingEntity> all = new ArrayList<>();
        for (Hold hold : of(holder)) if (sl.getEntity(hold.target) instanceof LivingEntity one && one.isAlive()) all.add(one);
        return all;
    }

    /** None of this holder's threads frays for this long. A shorter call never cuts a longer one. */
    public static void keep(LivingEntity holder, int ticks) {
        if (holder.level() instanceof ServerLevel sl)
            KEPT.merge(holder.getUUID(), sl.getServer().overworld().getGameTime() + ticks, Math::max);
    }

    /** Whoever holds threads of this creature loses them. */
    public static void cut(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel sl)) return;
        for (UUID id : List.copyOf(HELD.keySet())) {
            Hold hold = HELD.get(id).get(target.getUUID());
            if (hold == null) continue;
            int before = hold.count;
            hold.count = 0;
            forget(id, target.getUUID());
            if (find(sl, id) instanceof LivingEntity holder) tell(holder, target, before, 0);
        }
    }

    /** This holder lets go of everything. */
    public static void drop(LivingEntity holder) {
        Map<UUID, Hold> mine = HELD.remove(holder.getUUID());
        KEPT.remove(holder.getUUID());
        if (mine == null || !(holder.level() instanceof ServerLevel sl)) return;
        for (Hold hold : mine.values()) if (sl.getEntity(hold.target) instanceof LivingEntity one) tell(holder, one, hold.count, 0);
    }

    private static void forget(UUID holder, UUID target) {
        Map<UUID, Hold> mine = HELD.get(holder);
        if (mine == null) return;
        mine.remove(target);
        if (mine.isEmpty()) HELD.remove(holder);
    }

    private static void tell(LivingEntity holder, LivingEntity target, int before, int now) {
        for (Listener listener : LISTENERS) listener.changed(holder, target, before, now);
    }

    private static @Nullable Entity find(ServerLevel sl, UUID id) {
        for (ServerLevel level : sl.getServer().getAllLevels()) {
            Entity one = level.getEntity(id);
            if (one != null) return one;
        }
        return null;
    }

    // =========================
    // Time
    // =========================

    @SubscribeEvent
    public static void onFateThreadsServerTick(TickEvent.ServerTickEvent.Post event) {
        ServerLevel overworld = event.server().overworld();
        long now = overworld.getGameTime();
        if (now % CHECK_EVERY != 0 || HELD.isEmpty()) return;
        KEPT.values().removeIf(until -> until <= now);
        List<Runnable> told = new ArrayList<>();
        for (Iterator<Map.Entry<UUID, Map<UUID, Hold>>> all = HELD.entrySet().iterator(); all.hasNext(); ) {
            var entry = all.next();
            boolean kept = KEPT.containsKey(entry.getKey());
            for (Iterator<Hold> mine = entry.getValue().values().iterator(); mine.hasNext(); ) {
                Hold hold = mine.next();
                LivingEntity target = find(overworld, hold.target) instanceof LivingEntity one ? one : null;
                if (target != null) hold.see(target);
                if (kept) hold.fraysAt = Math.max(hold.fraysAt, now + hold.fray / 2);
                if (hold.fraysAt > now) continue;
                int before = hold.count--;
                hold.fraysAt = now + hold.fray;
                if (hold.count <= 0) mine.remove();
                if (target != null && find(overworld, entry.getKey()) instanceof LivingEntity holder)
                    told.add(() -> tell(holder, target, before, before - 1));
            }
            if (entry.getValue().isEmpty()) all.remove();
        }
        told.forEach(Runnable::run);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onFateThreadsDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        cut(event.getEntity());
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player)) drop(event.getEntity());
    }

    @SubscribeEvent
    public static void onFateThreadsServerStops(ServerStoppingEvent event) {
        HELD.clear();
        KEPT.clear();
    }
}
