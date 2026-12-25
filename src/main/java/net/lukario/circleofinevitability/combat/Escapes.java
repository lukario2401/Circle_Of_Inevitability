package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.lukario.circleofinevitability.status.Fear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Escapes: is this one getting away from me? One who was close in a fight and now runs, flees in fear or is suddenly elsewhere. For
 * whatever answers that: a foe that is brought back, a chain that pulls tight, a last shot in the back. Any watcher, any creature.
 *
 *   private static final Escapes WATCH = new Escapes(12, 16, 64);      // it was within 12, is gone from 16 on, and counts up to 64 blocks
 *
 *   switch (WATCH.see(player, foe, fighting)) {     // at a steady beat, about once a second, for each one you keep an eye on
 *       case NO -> {}                                // close, coming back, standing, never been close, thrown, or out of reach
 *       case RUNS -> ...                             // past 16, walking away by itself, and no longer after you
 *       case AFRAID -> ...                           // fear or panic drives it off (this one counts from AFRAID_FROM blocks on)
 *       case VANISHED -> ...                         // it was close and is far: a blink, a pearl, a door. Said until it comes back
 *   }
 *   WATCH.forget(player, foe);    WATCH.forget(player);                 // you moved it yourself; you watch no longer
 *   WATCH.keepOnly(player, foes);                                       // only these are still watched
 *
 * 'fighting': whether the two are in a fight now (yours to say). Only then being close is remembered, for MEMORY ticks, so a cow that
 * wanders by never flees from you.
 *
 * NOT TAKEN FOR RUNNING: one that still hunts you, whatever way it walks; one that fights from afar by nature (a bow in its hand, a witch, a
 * ghast), unless it is afraid; and one that your own blow or a push (Deeds.thrown) has just thrown. A leap that no teleport told of is
 * a throw too as long as it still hunts you.
 *
 * Its neighbour: Fleeing (a player runs from whatever hunts them; also the sums of it). Server side, nothing is saved.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Escapes {

    /** Fear and panic count from this many blocks on: any closer and it is still in the fight. */
    public static final double AFRAID_FROM = 8;
    /** Blocks a second it has to put between you by its own feet, and how straight (1: dead away, 0: sideways). */
    public static final double LEAST_PACE = 1, STRAIGHT = Fleeing.AWAY_ALIGNMENT;
    /** Nobody walks this far in a second; and a teleport that was told counts from this far on. */
    public static final double LEAP = 10, BLINK = 4;
    /** How long being close is remembered, and how old the last look may be to say anything about how it got where it is (ticks). */
    public static final int MEMORY = 300, STALE = 60;

    public enum How { NO, RUNS, AFRAID, VANISHED }

    /** Where it was at the last look, when that was, when it was last close, and whether it has vanished since. */
    private record Seen(Vec3 at, long when, long close, boolean vanished) {}

    private static final long NEVER = Long.MIN_VALUE / 2;
    private static final int SWEEP_ABOVE = 256;

    private static final List<Escapes> ALL = new CopyOnWriteArrayList<>();
    /** When someone who is watched teleported last. */
    private static final PlayerMap<Long> TELEPORTED = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH);

    static {
        Teleport.addListener(Escapes::teleported);
    }

    private final double close, far, reach;
    /** By watcher, then by the one that is watched. */
    private final PlayerMap<Map<UUID, Seen>> seen = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH, Clear.DIMENSION);

    /** Keep it in a static field. close: this near is "in the fight"; far: whoever walks off counts from here; reach: and no further than this. */
    public Escapes(double close, double far, double reach) {
        this.close = close;
        this.far = far;
        this.reach = reach;
        ALL.add(this);
    }

    // =========================
    // Watching
    // =========================

    /** One look, about a second after the last: is it getting away from the watcher, and how? */
    public How see(LivingEntity watcher, LivingEntity one, boolean fighting) {
        if (one == watcher || !one.isAlive() || one.level() != watcher.level() || !(watcher.level() instanceof ServerLevel sl)) {
            forget(watcher, one);
            return How.NO;
        }
        long now = sl.getGameTime();
        double distance = one.distanceTo(watcher);
        Map<UUID, Seen> mine = seen.computeIfAbsent(watcher.getUUID(), id -> new HashMap<>());
        Seen last = mine.get(one.getUUID());
        long since = last == null ? 0 : now - last.when;
        boolean known = last != null && since > 0 && since <= STALE;
        long wasClose = distance <= close && fighting ? now : last == null ? NEVER : last.close;
        boolean counts = known && now - wasClose <= MEMORY && distance <= reach;
        boolean thrown = known && (Deeds.isThrown(one) || one.getLastHurtByMob() == watcher && one.tickCount - one.getLastHurtByMobTimestamp() <= since + 5);
        boolean carried = thrown || one instanceof Mob mob && LoseTrack.isTargeting(mob, watcher);
        boolean vanished = counts && distance > close && (last.vanished || jumped(one, last.at, since, carried, now));
        if (last != null && since <= 0) return How.NO;                              // twice in one tick: the first look stands
        mine.put(one.getUUID(), new Seen(one.position(), now, wasClose, vanished));
        if (!counts || Fleeing.away(last.at, one.position(), watcher.position()) <= -LEAST_PACE * since / 20.0) return How.NO;     // or it comes back by itself
        if (vanished) return How.VANISHED;
        if (!walksOff(last.at, one.position(), watcher.position(), since)) return How.NO;
        if (distance > AFRAID_FROM && isScared(one, sl)) return How.AFRAID;
        return distance > far && !thrown && leaves(one, watcher) ? How.RUNS : How.NO;
    }

    /** The watcher keeps no eye on this one any more: what it does next begins anew. */
    public void forget(Entity watcher, Entity one) {
        Map<UUID, Seen> mine = seen.get(watcher);
        if (mine == null) return;
        mine.remove(one.getUUID());
        if (mine.isEmpty()) seen.remove(watcher);
    }

    public void forget(Entity watcher) {
        seen.remove(watcher);
    }

    /** Forgets everyone but these. */
    public void keepOnly(Entity watcher, Collection<? extends Entity> these) {
        Map<UUID, Seen> mine = seen.get(watcher);
        if (mine == null) return;
        Set<UUID> kept = new HashSet<>();
        for (Entity one : these) kept.add(one.getUUID());
        mine.keySet().retainAll(kept);
        if (mine.isEmpty()) seen.remove(watcher);
    }

    // =========================
    // Telling
    // =========================

    /** From there to here in so many ticks: away from the watcher, straight enough and fast enough to mean it. */
    public static boolean walksOff(Vec3 from, Vec3 to, Vec3 watcher, long ticks) {
        return Fleeing.away(from, to, watcher) >= LEAST_PACE * ticks / 20.0 && Fleeing.alignment(from, to, watcher) >= STRAIGHT;
    }

    /** It did not walk here: it was told to have teleported since the last look, or it is further off than anyone walks. */
    private static boolean jumped(LivingEntity one, Vec3 from, long since, boolean carried, long now) {
        double way = one.position().distanceTo(from);
        Long when = TELEPORTED.get(one);
        return way >= BLINK && when != null && now - when <= since || way >= LEAP * since / 20.0 && way >= LEAP && !carried;
    }

    private static boolean isScared(LivingEntity one, ServerLevel sl) {
        return Fear.isAfraid(one) || one instanceof Mob && Intentions.of(one, sl).kind() == Intentions.Kind.FLEE;
    }

    /** It goes of its own will and is done with the watcher. */
    private static boolean leaves(LivingEntity one, LivingEntity watcher) {
        if (one instanceof Player) return true;
        return one instanceof Mob mob && !LoseTrack.isTargeting(mob, watcher) && !fightsFromAfar(mob) && mob.getNavigation().isInProgress();
    }

    /** At a distance by nature: that it is far away says nothing. */
    private static boolean fightsFromAfar(Mob mob) {
        return mob instanceof RangedAttackMob || mob instanceof Ghast || mob.getMainHandItem().getItem() instanceof ProjectileWeaponItem;
    }

    // =========================
    // Teleports
    // =========================

    private static void teleported(LivingEntity one, Vec3 from, Vec3 to) {
        UUID id = one.getUUID();
        if (from.distanceTo(to) < BLINK || ALL.stream().noneMatch(watch -> watch.seen.values().stream().anyMatch(mine -> mine.containsKey(id)))) return;
        long now = one.level().getGameTime();
        if (TELEPORTED.size() > SWEEP_ABOVE) TELEPORTED.values().removeIf(when -> now - when > STALE || when > now);
        TELEPORTED.put(id, now);
    }

    /** The game's own: an enderman, a pearl, a chorus fruit. LOWEST: after whoever forbids it. (Whether it then really went is seen at the next look.) */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onEscapesTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof LivingEntity one && !one.level().isClientSide()) teleported(one, one.position(), event.getTarget());
    }

    @SubscribeEvent
    public static void onEscapesServerStops(ServerStoppingEvent event) {
        for (Escapes watch : ALL) watch.seen.clear();
        TELEPORTED.clear();
    }
}
