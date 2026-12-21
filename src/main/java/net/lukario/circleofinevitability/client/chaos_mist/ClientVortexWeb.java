package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.VortexWebPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The client's copy of every Vortex it was told about (VortexWebPacket, from ChaosMistVortex on the server): which
 * bearer (entity id) holds which enemies, until when, and where the web lies. Part 9 draws the threads and the mist
 * from it; nothing here draws.
 *
 *   ClientVortexWeb.isWoven(entityId)        // tied into some bearer's web
 *   ClientVortexWeb.ownerOf(entityId)        // that bearer's entity id, or -1
 *   ClientVortexWeb.webs()                   // every web: owner, members, center, radius, fraction left
 *   ClientVortexWeb.mine()                   // the local player's own web, or null
 *
 * A web the server stops repeating is forgotten when its time runs out (plus a short grace), so a lost packet never
 * leaves threads hanging in the air.
 */
public final class ClientVortexWeb {

    /** Kept this many ticks past its end without word from the server. */
    private static final int GRACE_TICKS = 20;

    /** One bearer's web as the client knows it. untilTick and startTick are client game times. */
    public record Web(int owner, int[] members, Vec3 center, float radius, long startTick, long untilTick) {
        /** 1 just woven (or just told), 0 at its end. */
        public float left(long now) {
            long length = Math.max(1, untilTick - startTick);
            return Math.clamp((untilTick - now) / (float) length, 0f, 1f);
        }

        public boolean holds(int entityId) {
            for (int id : members) if (id == entityId) return true;
            return false;
        }
    }

    private static final Map<Integer, Web> WEBS = new ConcurrentHashMap<>();

    private ClientVortexWeb() {}

    /** From VortexWebPacket. */
    public static void receive(VortexWebPacket packet) {
        if (packet.isCleared()) {
            WEBS.remove(packet.owner());
            return;
        }
        long now = now();
        Web old = WEBS.get(packet.owner());
        long start = old != null ? old.startTick() : now;
        WEBS.put(packet.owner(), new Web(packet.owner(), packet.members().clone(), new Vec3(packet.x(), packet.y(), packet.z()),
                packet.radius(), start, now + packet.ticksLeft()));
    }

    /** Every web still standing. */
    public static List<Web> webs() {
        long now = now();
        WEBS.values().removeIf(web -> now > web.untilTick() + GRACE_TICKS);
        return new ArrayList<>(WEBS.values());
    }

    /** True while this entity is tied into some bearer's web. */
    public static boolean isWoven(int entityId) {
        return ownerOf(entityId) >= 0;
    }

    /** The entity id of the bearer whose web holds this entity, or -1. */
    public static int ownerOf(int entityId) {
        for (Web web : webs()) if (web.holds(entityId)) return web.owner();
        return -1;
    }

    /** This bearer's web, or null. */
    public static @Nullable Web of(int ownerId) {
        webs();
        return WEBS.get(ownerId);
    }

    /** The local player's own web, or null. */
    public static @Nullable Web mine() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : of(mc.player.getId());
    }

    /** Forgets every web (a new world, a test). */
    public static void clear() {
        WEBS.clear();
    }

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }
}
