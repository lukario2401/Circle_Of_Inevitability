package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.ToDoubleBiFunction;

/**
 * Resonance: how deep one speaker's voice sits in a creature, 0 to 100, counted for each speaker. For whatever wins by being
 * heard: the longer someone listens to you, the more they are yours. For players and mobs, from any class:
 *
 *   float now = Resonance.add(speaker, listener, 15);         // scaled by who listens; what it is after it
 *   Resonance.addAll(speaker, listeners, 15);                  // the same words to all of them: a crowd carries a voice
 *   Resonance.of(speaker, listener)                            // 0 .. 100
 *   Resonance.stage(speaker, listener)                         // SILENT, LISTENING 25, MOVED 50, CONVINCED 75, ENTHRALLED 100
 *   Resonance.atLeast(speaker, listener, Resonance.Stage.MOVED)
 *   float used = Resonance.spend(speaker, listener, 50);       // takes up to 50; how much it took
 *   Resonance.set(speaker, listener, 100);                     // unscaled
 *   Resonance.listeners(speaker, sl)                           // everyone in this world it sits in, deepest first
 *   Resonance.heard(speaker)                                   // all of them, in every world: id, name, world, last seen, value
 *   LivingEntity body = Resonance.find(sl, one.id());          // one of those as a creature, or null while its chunk is not loaded
 *
 * What it does by itself: from MOVED a creature does 15% less damage to that speaker. Everything else is the ability's.
 * What scales a gain (SCALE_...): 0.8 for each Sequence the listener stands above the speaker (never under a quarter), half for a boss, 0.6
 * for a player or the undead, nothing for what has no mind (BodyKind.CONSTRUCT, addMindless).
 * It fades FADE a second once the listener has heard nothing of that speaker for QUIET ticks. Every add(...) that gets through
 * counts as hearing them.
 *
 *   Resonance.addFade((speaker, listener) -> 0.5)              // how fast it fades (multiplied; 0: never)
 *   Resonance.addGain((speaker, listener) -> 1.5)              // how fast it grows (multiplied)
 *   Resonance.addMindless((speaker, listener) -> ...)          // no voice gets into this one
 *   Resonance.addListener((speaker, listener, before, now) -> ...)      // when the stage changes
 *
 * Kept in memory only; a listener's death ends it (at the end of that tick, so a death handler can still read it), a speaker's does
 * not. Held by id, so it survives an unloaded chunk and another world. A speaker keeps the KEPT deepest listeners; one who is not
 * there at all (left the game, a mob that is gone) fades out of every head even if addFade says never.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Resonance {
    public static final float MAX = 100;
    public static final int QUIET = 120;
    public static final float FADE = 4;

    /** What a gain is multiplied by: for each Sequence the listener stands above the speaker (and never less than), and for who it is. */
    public static final float SCALE_SEQUENCE = 0.8f, SCALE_LEAST = 0.25f, SCALE_BOSS = 0.5f, SCALE_PLAYER = 0.6f, SCALE_UNDEAD = 0.6f;
    /** What each other listener of the same words adds, and the most they add. */
    public static final float CROWD = 0.05f, CROWD_MOST = 0.5f;
    /** From MOVED on it does this much less damage to the speaker. */
    public static final float MOVED_LESS = 0.15f;
    /** How many listeners are kept for one speaker (the shallowest are forgotten first). */
    public static final int KEPT = 256;
    /** How fast it fades at least, of FADE, when the speaker is nowhere to be found. */
    private static final double GONE = 0.25;

    public enum Stage {
        SILENT(0, "Silent"), LISTENING(25, "Listening"), MOVED(50, "Moved"), CONVINCED(75, "Convinced"), ENTHRALLED(100, "Enthralled");

        public final int from;
        public final String title;

        Stage(int from, String title) {
            this.from = from;
            this.title = title;
        }

        public static Stage at(float value) {
            Stage now = SILENT;
            for (Stage stage : values()) if (value >= stage.from) now = stage;
            return now;
        }
    }

    @FunctionalInterface public interface Listener { void changed(LivingEntity speaker, LivingEntity listener, Stage before, Stage now); }

    /** One creature a speaker's voice sits in, and where it was last. */
    public record Heard(UUID id, String name, ResourceKey<Level> level, Vec3 lastSeen, float value) {}

    /** What is remembered of one listener. */
    private static final class Entry {
        final UUID id;
        String name;
        ResourceKey<Level> level;
        Vec3 at;
        float value;
        long lastHeard;
        double fade = 1;
        /** Its body while it is loaded. */
        @Nullable LivingEntity body;

        Entry(LivingEntity one) {
            id = one.getUUID();
            see(one);
        }

        void see(LivingEntity one) {
            body = one;
            name = one.getName().getString();
            level = one.level().dimension();
            at = one.position();
        }
    }

    /** Speaker, then listener. */
    private static final Map<UUID, Map<UUID, Entry>> HEARD = new HashMap<>();
    private static final Set<UUID> DEAD = new HashSet<>();

    private static final List<ToDoubleBiFunction<UUID, LivingEntity>> FADES = new ArrayList<>();
    private static final List<ToDoubleBiFunction<LivingEntity, LivingEntity>> GAINS = new ArrayList<>();
    private static final List<BiPredicate<LivingEntity, LivingEntity>> MINDLESS = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();

    private Resonance() {}

    // =========================
    // Rules (once, in a static block)
    // =========================

    /** How fast a speaker (by id: they may not be there) fades from this listener. Multiplied; 0: never. */
    public static void addFade(ToDoubleBiFunction<UUID, LivingEntity> scale) { FADES.add(scale); }
    public static void addGain(ToDoubleBiFunction<LivingEntity, LivingEntity> scale) { GAINS.add(scale); }
    public static void addMindless(BiPredicate<LivingEntity, LivingEntity> rule) { MINDLESS.add(rule); }
    public static void addListener(Listener listener) { LISTENERS.add(listener); }

    // =========================
    // Raising and lowering it
    // =========================

    /** The voice sinks deeper, scaled by who listens. What it is after it. */
    public static float add(LivingEntity speaker, LivingEntity listener, float amount) {
        return amount <= 0 ? of(speaker, listener) : gain(speaker, listener, amount);
    }

    /** The same words to all of them: CROWD more for each other one who listens. */
    public static void addAll(LivingEntity speaker, List<LivingEntity> listeners, float amount) {
        if (amount <= 0) return;
        int minds = 0;
        for (LivingEntity one : listeners) if (hasMind(speaker, one)) minds++;
        float crowd = 1f + Math.min(CROWD_MOST, CROWD * Math.max(0, minds - 1));
        for (LivingEntity one : List.copyOf(listeners)) gain(speaker, one, amount * crowd);
    }

    private static float gain(LivingEntity speaker, LivingEntity listener, float amount) {
        float scale = scale(speaker, listener);
        if (scale <= 0 || !listener.isAlive() || listener == speaker || speaker.level().isClientSide()) return of(speaker, listener);
        return put(speaker, listener, of(speaker, listener) + amount * scale);
    }

    /** What a gain is multiplied by for this pair: 0 when no voice gets into it. */
    public static float scale(LivingEntity speaker, LivingEntity listener) {
        if (!hasMind(speaker, listener)) return 0;
        int above = SequenceGap.sequenceOf(speaker) - SequenceGap.sequenceOf(listener);
        double scale = above > 0 ? Math.max(SCALE_LEAST, Math.pow(SCALE_SEQUENCE, above)) : 1;
        if (listener instanceof Player) scale *= SCALE_PLAYER;
        else if (Spells.isBoss(listener)) scale *= SCALE_BOSS;
        if (BodyKind.of(listener) == BodyKind.UNDEAD) scale *= SCALE_UNDEAD;
        for (ToDoubleBiFunction<LivingEntity, LivingEntity> rule : GAINS) scale *= rule.applyAsDouble(speaker, listener);
        return (float) Math.max(0, scale);
    }

    /** Exactly this much, whoever listens. */
    public static void set(LivingEntity speaker, LivingEntity listener, float value) {
        if (!speaker.level().isClientSide() && listener.isAlive()) put(speaker, listener, value);
    }

    /** Uses up to 'most' of it. How much it took. */
    public static float spend(LivingEntity speaker, LivingEntity listener, float most) {
        float used = Math.clamp(most, 0f, of(speaker, listener));
        Entry entry = entry(speaker.getUUID(), listener.getUUID());
        if (used > 0 && entry != null) change(speaker, listener, entry, entry.value - used);
        return used;
    }

    public static void forget(Entity speaker, Entity listener) { drop(speaker.getUUID(), listener.getUUID()); }
    public static void forgetAll(Entity speaker) { HEARD.remove(speaker.getUUID()); }

    private static float put(LivingEntity speaker, LivingEntity listener, float value) {
        Entry entry = entry(speaker.getUUID(), listener.getUUID());
        if (entry == null) {
            if (value <= 0) return 0;
            entry = new Entry(listener);
            Map<UUID, Entry> all = HEARD.computeIfAbsent(speaker.getUUID(), id -> new HashMap<>());
            if (all.size() >= KEPT) all.remove(Collections.min(all.values(), Comparator.comparingDouble(one -> one.value)).id);
            all.put(entry.id, entry);
        }
        entry.see(listener);
        entry.lastHeard = listener.level().getGameTime();
        change(speaker, listener, entry, value);
        return entry.value;
    }

    /** Sets the number and tells whoever cares when that is another stage. Either may be null: not there now. */
    private static void change(@Nullable LivingEntity speaker, @Nullable LivingEntity listener, Entry entry, float value) {
        Stage before = Stage.at(entry.value);
        entry.value = Math.clamp(value, 0f, MAX);
        Stage now = Stage.at(entry.value);
        if (now == before || speaker == null || listener == null) return;
        for (Listener one : LISTENERS) {
            try {
                one.changed(speaker, listener, before, now);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A resonance listener failed", e);
            }
        }
    }

    // =========================
    // Asking about it
    // =========================

    /** 0 to 100. Either may be null. */
    public static float of(@Nullable Entity speaker, @Nullable Entity listener) {
        if (speaker == null || listener == null) return 0;
        Entry entry = entry(speaker.getUUID(), listener.getUUID());
        return entry == null ? 0 : entry.value;
    }

    public static Stage stage(Entity speaker, Entity listener) { return Stage.at(of(speaker, listener)); }
    public static boolean atLeast(Entity speaker, Entity listener, Stage stage) { return stage != Stage.SILENT && of(speaker, listener) >= stage.from; }

    /** Everyone in this world it sits in who is there now, deepest first. */
    public static List<LivingEntity> listeners(LivingEntity speaker, ServerLevel sl) {
        List<LivingEntity> result = new ArrayList<>();
        for (Entry entry : sorted(speaker)) {
            LivingEntity body = find(sl, entry.id);
            if (body != null && body.level() == sl && body.isAlive()) result.add(body);
        }
        return result;
    }

    /** Everyone it sits in, in every world, loaded or not, deepest first. */
    public static List<Heard> heard(Entity speaker) {
        List<Heard> result = new ArrayList<>();
        for (Entry entry : sorted(speaker)) {
            if (entry.body != null && !entry.body.isRemoved()) entry.see(entry.body);
            result.add(new Heard(entry.id, entry.name, entry.level, entry.at, entry.value));
        }
        return result;
    }

    /** The living body with this id in any world of the server, or null while it is not loaded. */
    public static @Nullable LivingEntity find(ServerLevel any, UUID id) {
        return any.getEntity(id) instanceof LivingEntity here ? here : find(any.getServer(), id);
    }

    /** Has this creature a mind that a voice could get into. */
    public static boolean hasMind(LivingEntity speaker, LivingEntity listener) {
        if (BodyKind.of(listener) == BodyKind.CONSTRUCT) return false;
        for (BiPredicate<LivingEntity, LivingEntity> rule : MINDLESS) if (rule.test(speaker, listener)) return false;
        return true;
    }

    private static @Nullable Entry entry(UUID speaker, UUID listener) {
        Map<UUID, Entry> all = HEARD.get(speaker);
        return all == null ? null : all.get(listener);
    }

    private static List<Entry> sorted(Entity speaker) {
        Map<UUID, Entry> all = HEARD.get(speaker.getUUID());
        if (all == null) return List.of();
        List<Entry> result = new ArrayList<>(all.values());
        result.sort(Comparator.comparingDouble(entry -> -entry.value));
        return result;
    }

    private static void drop(UUID speaker, UUID listener) {
        Map<UUID, Entry> all = HEARD.get(speaker);
        if (all != null && all.remove(listener) != null && all.isEmpty()) HEARD.remove(speaker);
    }

    /** The same from the server. */
    public static @Nullable LivingEntity find(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) return player.isRemoved() ? null : player;
        for (ServerLevel level : server.getAllLevels()) if (level.getEntity(id) instanceof LivingEntity one) return one;
        return null;
    }

    // =========================
    // Fading
    // =========================

    @SubscribeEvent
    public static void onResonanceServerTick(TickEvent.ServerTickEvent.Post event) {
        if (!DEAD.isEmpty()) {
            for (UUID speaker : List.copyOf(HEARD.keySet())) for (UUID dead : DEAD) drop(speaker, dead);
            DEAD.clear();
        }
        if (HEARD.isEmpty() || event.server().getTickCount() % 20 != 0) return;
        long now = event.server().overworld().getGameTime();
        for (UUID speaker : List.copyOf(HEARD.keySet())) fade(event.server(), speaker, now);
    }

    /** A second goes by for everyone who has heard this speaker. */
    private static void fade(MinecraftServer server, UUID speakerId, long now) {
        Map<UUID, Entry> all = HEARD.get(speakerId);
        if (all == null) return;
        LivingEntity speaker = find(server, speakerId);
        for (Entry entry : List.copyOf(all.values())) {
            LivingEntity body = entry.body;
            if (body == null || body.isRemoved()) {
                Entity.RemovalReason why = body == null ? null : body.getRemovalReason();
                body = find(server, entry.id);
                if (body == null && why != null && why.shouldDestroy()) {      // gone for good, and nobody killed it
                    drop(speakerId, entry.id);
                    continue;
                }
                entry.body = body;
            }
            if (body != null) {
                entry.see(body);
                entry.fade = fadeScale(speakerId, body);
            }
            if (now - entry.lastHeard <= QUIET) continue;
            double scale = speaker == null ? Math.max(GONE, entry.fade) : entry.fade;
            if (scale > 0) change(speaker, body, entry, (float) (entry.value - FADE * scale));
            if (entry.value <= 0) drop(speakerId, entry.id);
        }
    }

    private static double fadeScale(UUID speaker, LivingEntity listener) {
        double scale = 1;
        for (ToDoubleBiFunction<UUID, LivingEntity> rule : FADES) scale *= rule.applyAsDouble(speaker, listener);
        return Math.max(0, scale);
    }

    // =========================
    // Events
    // =========================

    // whoever is Moved pulls its blows
    @SubscribeEvent
    public static void onResonanceHurt(LivingHurtEvent event) {
        if (HEARD.isEmpty() || event.getEntity().level().isClientSide()) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && atLeast(event.getEntity(), attacker, Stage.MOVED))
            event.setAmount(event.getAmount() * (1f - MOVED_LESS));
    }

    // forgotten at the end of the tick: what happens at this death may still ask how deep it was
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onResonanceDeath(LivingDeathEvent event) {
        if (!HEARD.isEmpty() && !event.getEntity().level().isClientSide()) DEAD.add(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onResonanceServerStops(ServerStoppingEvent event) {
        HEARD.clear();
        DEAD.clear();
    }
}
