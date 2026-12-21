package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.DamageWeb;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Weave the Vortex's web (Chaos Mist part 6), as other parts read it: who is woven, by whom, for how long, and where
 * the web lies. ChaosMistVortex weaves and ends webs and does the blinking; this class only keeps and answers.
 *
 *   VortexWeb.isWoven(entity)          // true while it is tied into any Sphere bearer's web (part 9: draw its threads)
 *   VortexWeb.active(player)           // true while this bearer's web stands (part 10: the hunger drain)
 *   VortexWeb.members(player)          // the enemies tied into it, alive, nearest first
 *   VortexWeb.ownerOf(entity)          // the bearer whose web holds it, or null
 *   VortexWeb.of(player)               // the whole Woven record (center, radius, start, end, the DamageWeb)
 *   VortexWeb.onWoven((player, woven) -> ...)            // a web was woven
 *   VortexWeb.onEnded((player, woven, why) -> ...)       // a web ended, and why
 *   VortexWeb.onBlink((player, from, to) -> ...)         // R inside it moved the bearer
 *
 * The client keeps its own copy (client/chaos_mist/ClientVortexWeb, from VortexWebPacket): who is woven to whom, for
 * the threads and the mist look.
 */
public final class VortexWeb {

    /** Why a web ended. */
    public enum End {
        /** Its 20 s ran out. */ TIME,
        /** The bearer went out of it (further than LEAVE_RADIUS from its center). */ LEFT,
        /** Every enemy tied into it is dead (or gone). */ ALL_DEAD,
        /** The bearer died, logged out or changed dimension. */ OWNER_GONE,
        /** The bearer no longer carries the Mist Sphere. */ SPHERE_GONE,
        /** Ended by code (a test, a command, another power). */ CANCELLED
    }

    /** One standing web: its bearer, where it lies, from when to when, and the DamageWeb that splits the hits. */
    public static final class Woven {
        private final UUID owner;
        private final ServerLevel level;
        private final Vec3 center;
        private final double radius;
        private final long started;
        private final long ends;
        private final DamageWeb.Web web;
        private final float power;
        int blinks;

        Woven(UUID owner, ServerLevel level, Vec3 center, double radius, long started, long ends, DamageWeb.Web web, float power) {
            this.owner = owner;
            this.level = level;
            this.center = center;
            this.radius = radius;
            this.started = started;
            this.ends = ends;
            this.web = web;
            this.power = power;
        }

        public UUID owner() { return owner; }
        public ServerLevel level() { return level; }
        /** Where it was woven (the bearer's feet then). */
        public Vec3 center() { return center; }
        /** How far from its center the web reaches: blinks land within it. */
        public double radius() { return radius; }
        public long started() { return started; }
        public long ends() { return ends; }
        /** The DamageWeb that splits the hits over its members. */
        public DamageWeb.Web web() { return web; }
        /** The Sphere's power when it was woven (1 held, 0.5 carried). */
        public float power() { return power; }
        /** How many times the bearer blinked inside it. */
        public int blinks() { return blinks; }

        /** Ticks left (0 once over). */
        public int ticksLeft() {
            return web.ended() ? 0 : (int) Math.max(0, ends - level.getGameTime());
        }

        /** 1 just woven, 0 at its end: for a fading look. */
        public float left() {
            long length = Math.max(1, ends - started);
            return Math.clamp(ticksLeft() / (float) length, 0f, 1f);
        }

        /** The enemies still tied into it, alive, nearest to 'to' first (to null: as woven). */
        public List<LivingEntity> members(@Nullable Entity to) {
            List<LivingEntity> alive = web.members(level);
            if (to != null) alive.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(to)));
            return alive;
        }

        /** True if this spot lies inside it (within radius of its center, same dimension). */
        public boolean contains(ServerLevel sl, Vec3 spot) {
            return sl == level && spot.distanceToSqr(center) <= radius * radius;
        }
    }

    @FunctionalInterface public interface WovenListener { void woven(Player owner, Woven woven); }
    @FunctionalInterface public interface EndListener { void ended(@Nullable Player owner, Woven woven, End why); }
    @FunctionalInterface public interface BlinkListener { void blinked(Player owner, Vec3 from, Vec3 to); }

    private static final Map<UUID, Woven> BY_OWNER = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> OWNER_OF = new ConcurrentHashMap<>();   // member -> bearer
    private static final List<WovenListener> WOVEN = new CopyOnWriteArrayList<>();
    private static final List<EndListener> ENDED = new CopyOnWriteArrayList<>();
    private static final List<BlinkListener> BLINKS = new CopyOnWriteArrayList<>();

    private VortexWeb() {}

    // =========================
    // Asking
    // =========================

    /** This bearer's standing web, or null. */
    public static @Nullable Woven of(@Nullable Player owner) {
        if (owner == null) return null;
        Woven woven = BY_OWNER.get(owner.getUUID());
        return woven == null || woven.web.ended() ? null : woven;
    }

    /** True while this bearer's web stands. */
    public static boolean active(@Nullable Player owner) {
        return of(owner) != null;
    }

    /** True while this entity is tied into a bearer's web. */
    public static boolean isWoven(@Nullable LivingEntity entity) {
        if (entity == null) return false;
        UUID owner = OWNER_OF.get(entity.getUUID());
        if (owner == null) return false;
        Woven woven = BY_OWNER.get(owner);
        return woven != null && woven.web.has(entity);
    }

    /** The bearer whose web holds this entity, or null. */
    public static @Nullable UUID ownerOf(@Nullable LivingEntity entity) {
        return isWoven(entity) ? OWNER_OF.get(entity.getUUID()) : null;
    }

    /** The web that holds this entity, or null. */
    public static @Nullable Woven holding(@Nullable LivingEntity entity) {
        UUID owner = ownerOf(entity);
        return owner == null ? null : BY_OWNER.get(owner);
    }

    /** The enemies tied into this bearer's web, alive, nearest to them first (empty without a web). */
    public static List<LivingEntity> members(@Nullable Player owner) {
        Woven woven = of(owner);
        return woven == null ? Collections.emptyList() : woven.members(owner);
    }

    /** Ticks left of this bearer's web (0 without one). */
    public static int ticksLeft(@Nullable Player owner) {
        Woven woven = of(owner);
        return woven == null ? 0 : woven.ticksLeft();
    }

    /** True while the bearer stands inside their own web: they are mist there. */
    public static boolean inside(@Nullable Player owner) {
        Woven woven = of(owner);
        return woven != null && owner.level() instanceof ServerLevel sl && woven.contains(sl, owner.position());
    }

    /** Every standing web (for the client sync and tests). */
    public static List<Woven> all() {
        List<Woven> list = new ArrayList<>();
        for (Woven woven : BY_OWNER.values()) if (!woven.web.ended()) list.add(woven);
        return list;
    }

    // =========================
    // Listening
    // =========================

    public static void onWoven(WovenListener listener) { WOVEN.add(listener); }
    public static void onEnded(EndListener listener) { ENDED.add(listener); }
    public static void onBlink(BlinkListener listener) { BLINKS.add(listener); }

    // =========================
    // Keeping (ChaosMistVortex only)
    // =========================

    static void put(Player owner, Woven woven) {
        Woven old = BY_OWNER.put(owner.getUUID(), woven);
        if (old != null && old != woven) forgetMembers(old);
        for (UUID id : woven.web.ids()) OWNER_OF.put(id, owner.getUUID());
        for (WovenListener listener : WOVEN) {
            try {
                listener.woven(owner, woven);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A Vortex woven listener failed", e);
            }
        }
    }

    /** Takes the bearer's web away (its DamageWeb ends too) and tells the listeners why. False if there was none. */
    static boolean remove(UUID owner, @Nullable Player ownerEntity, End why) {
        Woven woven = BY_OWNER.remove(owner);
        if (woven == null) return false;
        forgetMembers(woven);
        woven.web.end();
        for (EndListener listener : ENDED) {
            try {
                listener.ended(ownerEntity, woven, why);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A Vortex end listener failed", e);
            }
        }
        return true;
    }

    /** The stored record whether or not its DamageWeb already ended (for the tick that notices the end). */
    static @Nullable Woven stored(UUID owner) {
        return BY_OWNER.get(owner);
    }

    static java.util.Set<UUID> owners() {
        return BY_OWNER.keySet();
    }

    static void blinked(Player owner, Vec3 from, Vec3 to) {
        for (BlinkListener listener : BLINKS) {
            try {
                listener.blinked(owner, from, to);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A Vortex blink listener failed", e);
            }
        }
    }

    private static void forgetMembers(Woven woven) {
        OWNER_OF.values().removeIf(owner -> owner.equals(woven.owner));
    }
}
