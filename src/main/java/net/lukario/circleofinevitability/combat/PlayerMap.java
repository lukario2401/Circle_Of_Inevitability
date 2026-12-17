package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Memory kept per player (or per entity) that forgets them by itself: no more logout, death and dimension handlers
 * that only remove a key.
 *
 *   private static final Map<UUID, Long> LAST_SEEN = PlayerMap.untilLogout();
 *   private static final Map<UUID, Clock> CLOCKS = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH, Clear.DIMENSION);
 *   private static final Map<UUID, Boolean> FLAGS = PlayerMap.concurrent(Clear.LOGOUT);   // read off the server thread too
 *
 * It is a Map<UUID, V> (keyed by entity UUID), so code that used a HashMap keeps working unchanged. The entry for a
 * player goes when one of its Clear events happens to them:
 *
 *   LOGOUT     they leave the server
 *   LOGIN      they join (what a crash left behind)
 *   DEATH      they die (any living entity: a map keyed by mobs forgets a mob when it dies)
 *   RESPAWN    they respawn (after death, or out of the End)
 *   CLONE      their body is replaced (death or the End exit; the old body's data is gone)
 *   DIMENSION  they change worlds
 *
 * The entry is forgotten at LOWEST priority, after every other listener had its say: a logout or death handler that
 * still needs the value (to save it, or to undo what it did) reads it first, and a death that is cancelled (a death
 * ward) forgets nothing. A handler that must do more than forget (put an attribute back, close a door) stays as it is.
 *
 * PlayerSet is the same for a Set<UUID>.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlayerMap<V> implements Map<UUID, V> {

    /** When an entry is forgotten. */
    public enum Clear { LOGOUT, LOGIN, DEATH, RESPAWN, CLONE, DIMENSION }

    /** Every map made, so the events below can reach them. Maps live in static fields, so this never shrinks. */
    private static final List<PlayerMap<?>> ALL = new CopyOnWriteArrayList<>();

    private final Map<UUID, V> map;
    private final Set<Clear> clearOn;

    private PlayerMap(Map<UUID, V> map, Set<Clear> clearOn) {
        this.map = map;
        this.clearOn = clearOn;
        ALL.add(this);
    }

    /** A map (a HashMap underneath, server thread only) that forgets a player on these events. */
    public static <V> PlayerMap<V> clearedOn(Clear first, Clear... more) {
        return new PlayerMap<>(new HashMap<>(), EnumSet.of(first, more));
    }

    /** As clearedOn, over a ConcurrentHashMap (for maps also read off the server thread, as the ones it replaces were). */
    public static <V> PlayerMap<V> concurrent(Clear first, Clear... more) {
        return new PlayerMap<>(new ConcurrentHashMap<>(), EnumSet.of(first, more));
    }

    /** The usual one: forgets a player when they leave the server. */
    public static <V> PlayerMap<V> untilLogout() {
        return clearedOn(Clear.LOGOUT);
    }

    /** True when this map forgets a player on 'event'. */
    public boolean clearsOn(Clear event) {
        return clearOn.contains(event);
    }

    // =========================
    // By entity (shorthands for the UUID calls)
    // =========================

    public V get(Entity entity) {
        return map.get(entity.getUUID());
    }

    public V put(Entity entity, V value) {
        return map.put(entity.getUUID(), value);
    }

    public V remove(Entity entity) {
        return map.remove(entity.getUUID());
    }

    public boolean has(Entity entity) {
        return map.containsKey(entity.getUUID());
    }

    // =========================
    // The events (one listener each, for every map)
    // =========================

    /** Forgets 'id' in every map that clears on 'event'. Tests may call it to act an event out. */
    static void forget(Clear event, UUID id) {
        for (PlayerMap<?> one : ALL) {
            if (one.clearOn.contains(event)) one.map.remove(id);
        }
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPlayerMapLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(Clear.LOGOUT, event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPlayerMapLogin(PlayerEvent.PlayerLoggedInEvent event) {
        forget(Clear.LOGIN, event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPlayerMapDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) forget(Clear.DEATH, event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPlayerMapRespawn(PlayerEvent.PlayerRespawnEvent event) {
        forget(Clear.RESPAWN, event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPlayerMapClone(PlayerEvent.Clone event) {
        forget(Clear.CLONE, event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPlayerMapDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        forget(Clear.DIMENSION, event.getEntity().getUUID());
    }

    // =========================
    // Map
    // =========================

    @Override public int size() { return map.size(); }
    @Override public boolean isEmpty() { return map.isEmpty(); }
    @Override public boolean containsKey(Object key) { return map.containsKey(key); }
    @Override public boolean containsValue(Object value) { return map.containsValue(value); }
    @Override public V get(Object key) { return map.get(key); }
    @Override public V put(UUID key, V value) { return map.put(key, value); }
    @Override public V remove(Object key) { return map.remove(key); }
    @Override public void putAll(Map<? extends UUID, ? extends V> from) { map.putAll(from); }
    @Override public void clear() { map.clear(); }
    @Override public Set<UUID> keySet() { return map.keySet(); }
    @Override public Collection<V> values() { return map.values(); }
    @Override public Set<Entry<UUID, V>> entrySet() { return map.entrySet(); }
    @Override public V getOrDefault(Object key, V fallback) { return map.getOrDefault(key, fallback); }
    @Override public void forEach(BiConsumer<? super UUID, ? super V> action) { map.forEach(action); }
    @Override public void replaceAll(BiFunction<? super UUID, ? super V, ? extends V> function) { map.replaceAll(function); }
    @Override public V putIfAbsent(UUID key, V value) { return map.putIfAbsent(key, value); }
    @Override public boolean remove(Object key, Object value) { return map.remove(key, value); }
    @Override public boolean replace(UUID key, V oldValue, V newValue) { return map.replace(key, oldValue, newValue); }
    @Override public V replace(UUID key, V value) { return map.replace(key, value); }
    @Override public V computeIfAbsent(UUID key, Function<? super UUID, ? extends V> function) { return map.computeIfAbsent(key, function); }
    @Override public V computeIfPresent(UUID key, BiFunction<? super UUID, ? super V, ? extends V> function) { return map.computeIfPresent(key, function); }
    @Override public V compute(UUID key, BiFunction<? super UUID, ? super V, ? extends V> function) { return map.compute(key, function); }
    @Override public V merge(UUID key, V value, BiFunction<? super V, ? super V, ? extends V> function) { return map.merge(key, value, function); }
    @Override public boolean equals(Object other) { return map.equals(other); }
    @Override public int hashCode() { return map.hashCode(); }
    @Override public String toString() { return map.toString(); }
}
