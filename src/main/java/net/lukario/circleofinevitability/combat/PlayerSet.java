package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.minecraft.world.entity.Entity;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.UUID;

/**
 * A Set<UUID> of players (or entities) that forgets them by itself, as PlayerMap does:
 *
 *   private static final Set<UUID> JUST_JOINED = PlayerSet.clearedOn(Clear.LOGOUT);
 *
 * See PlayerMap for the Clear events and when they run.
 */
public final class PlayerSet extends AbstractSet<UUID> {

    private final PlayerMap<Boolean> map;

    private PlayerSet(PlayerMap<Boolean> map) {
        this.map = map;
    }

    /** A set (server thread only) that forgets a player on these events. */
    public static PlayerSet clearedOn(Clear first, Clear... more) {
        return new PlayerSet(PlayerMap.clearedOn(first, more));
    }

    /** As clearedOn, safe to read off the server thread too. */
    public static PlayerSet concurrent(Clear first, Clear... more) {
        return new PlayerSet(PlayerMap.concurrent(first, more));
    }

    /** Forgets a player when they leave the server. */
    public static PlayerSet untilLogout() {
        return clearedOn(Clear.LOGOUT);
    }

    public boolean add(Entity entity) {
        return add(entity.getUUID());
    }

    public boolean has(Entity entity) {
        return contains(entity.getUUID());
    }

    public boolean remove(Entity entity) {
        return remove(entity.getUUID());
    }

    @Override public boolean add(UUID id) { return map.put(id, Boolean.TRUE) == null; }
    @Override public boolean contains(Object id) { return map.containsKey(id); }
    @Override public boolean remove(Object id) { return map.remove(id) != null; }
    @Override public void clear() { map.clear(); }
    @Override public int size() { return map.size(); }
    @Override public boolean isEmpty() { return map.isEmpty(); }
    @Override public Iterator<UUID> iterator() { return map.keySet().iterator(); }
}
