package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.LevelEvent;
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
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Captives: a marked circle that creatures can step into and not out of. A magic circle, a pen of light, a trap that waits for half an hour,
 * an arena. For players and mobs as its owner, from any class:
 *
 *   Captives circle = Captives.at(ground, 2)                 // its middle on the ground, and how far it reaches (blocks)
 *           .cap(6)                                          // how many it holds (default 6)
 *           .lasts(36000)                                    // ticks it stays (default 6000)
 *           .height(3)                                       // how far above the ground it still catches someone (default 3)
 *           .only(one -> one instanceof Animal)              // who can be caught, besides the rules below (default: any)
 *           .onCatch(one -> ...)                             // it has stepped in
 *           .onKept(one -> ...)                              // it wanted to walk out: once a second at most
 *           .onLetGo(one -> ...)                             // it is free again (not when it died in there)
 *           .onBeat(100, here -> MyFx.circle(here.center(), here.count()))    // the look, only while somebody could see it
 *           .onEnd((here, why) -> ...)                       // once: TIME, CLOSED, OWNER_GONE or UNLOADED
 *           .open(player, sl, "my_class_circle");
 *   circle.inside()   circle.count()   circle.ticksLeft()   circle.close()
 *   Captives.of(player, "my_class_circle")                   // every circle of theirs under that name, the oldest first
 *   Captives.isCaptive(entity)   Captives.holding(entity)    // the circle that has it, or null
 *   Captives.letGo(entity)                                   // out of whichever circle has it. Move it out, or it is caught again
 *
 * Who is caught: living creatures that the circle finds inside, except its owner, their side (Spells.isFriend) and armor stands, and never a
 * player unless .players() says so. One creature is in one circle at a time.
 * What a captive can do: everything but leave. It walks, eats, breeds and fights as always, and it does not teleport out (it counts as held:
 * root/Root, TELEPORT). It does not despawn. Nothing hurts it: what the circle is for is yours to do.
 * When it is let go: the circle ends, its owner has left the game (a mob: is dead or gone), letGo(...), or some power took it further than
 * LOST blocks away. The owner may die, change world or walk away: the circle waits.
 * What it costs: nothing while its chunk is asleep, else one small search every LOOK_EVERY ticks. Many circles may wait for a long time.
 * Kept in memory only: a restart lets everyone go.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Captives {

    /** Ticks between two looks for somebody new in it. */
    public static int LOOK_EVERY = 10;
    /** So far past the edge something must have taken it away: it is let go (blocks). */
    public static double LOST = 16;
    /** Ticks that a captive may be out of the world (its chunk is asleep) while the circle is awake. */
    private static final int MISSING_TICKS = 100;
    private static final int KEPT_EVERY = 20;
    /** A step down out of the circle counts as walking out of it (blocks). */
    private static final double BELOW = 1.5;

    /** How a circle ended. */
    public enum End { TIME, CLOSED, OWNER_GONE, UNLOADED }

    private static final class Held {
        LivingEntity one;
        int missing;
        long toldAt = Long.MIN_VALUE / 2;

        Held(LivingEntity one) { this.one = one; }
    }

    private static final List<Captives> OPEN = new ArrayList<>();
    private static final Map<UUID, Captives> HELD_BY = new HashMap<>();

    static {
        Root.addHold((entity, restriction) -> restriction == RootRestriction.TELEPORT && !HELD_BY.isEmpty() && HELD_BY.containsKey(entity.getUUID()));
    }

    private final UUID id = UUID.randomUUID();
    private final Vec3 center;
    private final double radius;
    private double height = 3;
    private int cap = 6, lasts = 6000, beat = 100;
    private boolean players;
    private @Nullable Predicate<LivingEntity> only;
    private @Nullable Consumer<LivingEntity> onCatch, onKept, onLetGo;
    private @Nullable Consumer<Captives> onBeat;
    private @Nullable BiConsumer<Captives, End> onEnd;

    private final Map<UUID, Held> held = new LinkedHashMap<>();
    private ServerLevel level;
    private LivingEntity owner;
    private UUID ownerId;
    private boolean ownerIsPlayer, over;
    private String name = "";
    private long until, opened;

    private Captives(Vec3 center, double radius) {
        this.center = center;
        this.radius = radius;
    }

    // =========================
    // Making one
    // =========================

    /** A circle with its middle on this spot of the ground. Nothing happens until open(...). */
    public static Captives at(Vec3 ground, double radius) { return new Captives(ground, Math.max(0.5, radius)); }

    public Captives height(double blocks) { this.height = Math.max(1, blocks); return this; }

    public Captives cap(int most) { this.cap = Math.max(1, most); return this; }

    public Captives lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }

    /** Only these, of all it could catch. */
    public Captives only(Predicate<LivingEntity> who) { this.only = who; return this; }

    /** Players are caught too (never creative ones or spectators). */
    public Captives players() { this.players = true; return this; }

    public Captives onCatch(Consumer<LivingEntity> action) { this.onCatch = action; return this; }

    public Captives onKept(Consumer<LivingEntity> action) { this.onKept = action; return this; }

    public Captives onLetGo(Consumer<LivingEntity> action) { this.onLetGo = action; return this; }

    /** Every so many ticks, the first time at once, but never while its chunk is asleep. */
    public Captives onBeat(int every, Consumer<Captives> action) { this.beat = Math.max(1, every); this.onBeat = action; return this; }

    public Captives onEnd(BiConsumer<Captives, End> action) { this.onEnd = action; return this; }

    /** It lies there from now on, and whoever stands in it already is caught at once. */
    public Captives open(LivingEntity owner, ServerLevel level, String name) {
        this.owner = owner;
        this.ownerId = owner.getUUID();
        this.ownerIsPlayer = owner instanceof Player;
        this.level = level;
        this.name = name;
        this.opened = level.getGameTime();
        this.until = opened + lasts;
        OPEN.add(this);
        look();
        beat();
        return this;
    }

    // =========================
    // Asking
    // =========================

    /** Every open circle of this owner under that name, the oldest first, in any world. */
    public static List<Captives> of(Entity owner, String name) {
        List<Captives> theirs = new ArrayList<>();
        for (Captives circle : OPEN) if (circle.ownerId.equals(owner.getUUID()) && circle.name.equals(name)) theirs.add(circle);
        return theirs;
    }

    /** The circle that holds this one, or null. */
    public static @Nullable Captives holding(@Nullable Entity one) {
        return HELD_BY.isEmpty() || one == null ? null : HELD_BY.get(one.getUUID());
    }

    public static boolean isCaptive(@Nullable Entity one) { return holding(one) != null; }

    /** Its captives that are alive and in the world now. */
    public List<LivingEntity> inside() {
        List<LivingEntity> here = new ArrayList<>();
        for (Held each : held.values()) if (each.one.isAlive() && !each.one.isRemoved()) here.add(each.one);
        return here;
    }

    /** How many it holds, the ones whose chunk is asleep too. */
    public int count() {
        int alive = 0;
        for (Held each : held.values()) if (!each.one.isDeadOrDying()) alive++;
        return alive;
    }

    public UUID id() { return id; }

    public Vec3 center() { return center; }

    public double radius() { return radius; }

    public ServerLevel level() { return level; }

    public UUID ownerId() { return ownerId; }

    public boolean isOpen() { return !over; }

    public int ticksLeft() { return over ? 0 : (int) Math.max(0, until - level.getGameTime()); }

    /** Is that spot in it. */
    public boolean covers(Vec3 at) {
        double x = at.x - center.x, z = at.z - center.z;
        return x * x + z * z <= radius * radius && at.y >= center.y - BELOW && at.y <= center.y + height;
    }

    // =========================
    // Letting go
    // =========================

    /** Lets go of this one, whoever has it. False: nobody has. It is caught again if it still stands in there. */
    public static boolean letGo(@Nullable Entity one) {
        Captives circle = holding(one);
        if (circle == null) return false;
        circle.free(one.getUUID());
        return true;
    }

    public void close() { end(End.CLOSED); }

    /** Every circle of this owner under that name ends. */
    public static void closeAll(Entity owner, String name) {
        for (Captives circle : of(owner, name)) circle.close();
    }

    private void free(UUID who) {
        Held gone = held.remove(who);
        HELD_BY.remove(who, this);
        if (gone != null && gone.one.isAlive() && !gone.one.isRemoved() && onLetGo != null) run(() -> onLetGo.accept(gone.one));
    }

    private void end(End why) {
        if (over) return;
        over = true;
        OPEN.remove(this);
        for (UUID who : List.copyOf(held.keySet())) free(who);
        if (onEnd != null) run(() -> onEnd.accept(this, why));
    }

    // =========================
    // Keeping them
    // =========================

    private void tick(long now) {
        if (now >= until) {
            end(End.TIME);
            return;
        }
        long age = now - opened;
        if (age % 20 == 0 && isOwnerGone()) {
            end(End.OWNER_GONE);
            return;
        }
        if (held.isEmpty() && age % LOOK_EVERY != 0 && age % beat != 0) return;
        if (!level.isPositionEntityTicking(BlockPos.containing(center))) return;                      // nobody near: it costs nothing
        for (Held each : List.copyOf(held.values())) keep(each, now);
        if (!over && age % LOOK_EVERY == 0) look();
        if (!over && age % beat == 0) beat();
    }

    private boolean isOwnerGone() {
        if (ownerIsPlayer) return level.getServer().getPlayerList().getPlayer(ownerId) == null;
        if (owner.isDeadOrDying()) return true;
        if (!owner.isRemoved()) return false;
        if (level.getEntity(ownerId) instanceof LivingEntity again) owner = again;                    // its chunk was asleep
        return owner.isRemoved() && owner.getRemovalReason().shouldDestroy();
    }

    private void beat() {
        if (onBeat != null) run(() -> onBeat.accept(this));
    }

    /** Whoever stands in it now and is not held yet. */
    private void look() {
        if (held.size() >= cap) return;
        AABB area = new AABB(center.x - radius, center.y - BELOW, center.z - radius, center.x + radius, center.y + height, center.z + radius);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, area, this::catches)) {
            if (over || held.size() >= cap) return;
            held.put(one.getUUID(), new Held(one));
            HELD_BY.put(one.getUUID(), this);
            if (onCatch != null) run(() -> onCatch.accept(one));
        }
    }

    private boolean catches(LivingEntity one) {
        if (!one.isAlive() || one.isSpectator() || one instanceof ArmorStand || one.getUUID().equals(ownerId)) return false;
        if (one instanceof Player player && (!players || player.isCreative())) return false;
        if (HELD_BY.containsKey(one.getUUID()) || !covers(one.position()) || Spells.isFriend(owner(), one)) return false;
        return only == null || only.test(one);
    }

    /** The owner as they are now (a player has a new body after dying). */
    private LivingEntity owner() {
        if (ownerIsPlayer && level.getServer().getPlayerList().getPlayer(ownerId) instanceof Player now) return now;
        return owner;
    }

    private void keep(Held each, long now) {
        LivingEntity one = each.one;
        if (one.isRemoved() && !one.getRemovalReason().shouldDestroy() && level.getEntity(one.getUUID()) instanceof LivingEntity again) each.one = one = again;
        if (one.isRemoved()) {                                                // dead, gone to another world, or its chunk is asleep
            if (one.getRemovalReason().shouldDestroy() || one.getRemovalReason() == Entity.RemovalReason.CHANGED_DIMENSION || ++each.missing > MISSING_TICKS) free(one.getUUID());
            return;
        }
        each.missing = 0;
        if (one.isDeadOrDying() || one.level() != level) {
            free(one.getUUID());
            return;
        }
        double x = one.getX() - center.x, z = one.getZ() - center.z, away = Math.sqrt(x * x + z * z);
        double reach = Math.max(0.2, radius - one.getBbWidth() / 2);
        boolean offLevel = one.getY() < center.y - BELOW || one.getY() > center.y + height;
        if (away <= reach && !offLevel) return;
        if (away > radius + LOST || Math.abs(one.getY() - center.y) > height + LOST) {
            free(one.getUUID());
            return;
        }
        putBack(one, away <= reach ? one.position() : new Vec3(center.x + x / away * reach, one.getY(), center.z + z / away * reach), offLevel);
        if (onKept == null || now - each.toldAt < KEPT_EVERY) return;
        each.toldAt = now;
        LivingEntity told = one;
        run(() -> onKept.accept(told));
    }

    private void putBack(LivingEntity one, Vec3 to, boolean offLevel) {
        one.stopRiding();
        Vec3 spot = offLevel ? new Vec3(to.x, center.y + 0.05, to.z) : to;
        if (!Teleport.fits(one, level, spot)) spot = center.add(0, 0.05, 0);
        if (one instanceof Player) one.teleportTo(spot.x, spot.y, spot.z);
        else one.setPos(spot);
        one.setDeltaMovement(0, Math.min(0, one.getDeltaMovement().y), 0);
        one.hurtMarked = true;
        one.fallDistance = 0;
        if (one instanceof Mob mob) mob.getNavigation().stop();
    }

    private static void run(Runnable action) {
        try {
            action.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("A circle of captives failed", e);
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onCaptivesLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (OPEN.isEmpty() || !(event.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        for (Captives circle : List.copyOf(OPEN)) if (circle.level == level && !circle.over) circle.tick(now);
    }

    /** A monster held in a circle is still there when its owner comes back. */
    @SubscribeEvent
    public static void onCaptivesDespawn(MobSpawnEvent.AllowDespawn event) {
        if (isCaptive(event.getEntity())) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static void onCaptivesLevelUnload(LevelEvent.Unload event) {
        for (Captives circle : List.copyOf(OPEN)) if (circle.level == event.getLevel()) circle.end(End.UNLOADED);
    }

    @SubscribeEvent
    public static void onCaptivesServerStops(ServerStoppingEvent event) {
        for (Captives circle : List.copyOf(OPEN)) circle.end(End.UNLOADED);
        HELD_BY.clear();
    }
}
