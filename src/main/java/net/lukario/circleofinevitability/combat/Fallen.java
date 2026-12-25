package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Fallen: who died where, lately. Every mob that dies is written down (its kind, where it fell, which way it
 * faced, when) and forgotten after KEEP_TICKS. Players, bosses (MAX_HEALTH or more) and marionettes are left out.
 * For abilities that raise the dead, call back what just fell, or count the bodies on a battlefield:
 *
 *   for (Fallen.Body body : Fallen.near(sl, spot, 8, 200)) {        // fell within 8 blocks in the last 10 seconds
 *       Mob risen = Fallen.rise(body, player, sl, 600);             // up again as what it was, fighting for the player
 *   }
 *
 * near(...) is nearest first. take(body) takes one off the list so it is found only once: take it when you start
 * showing it rise, and rise(...) it when the look is done (rise takes it too, if nobody did).
 * Nothing is saved: a restart forgets them all, as does the end of KEEP_TICKS.
 *
 * Two rules between the powers that use the dead:
 *   Fallen.addBodiless(e -> isMySandThing(e))     // once: this kind leaves nothing. Not written down, no soul, no kill to call back
 *   Fallen.leavesNoBody(entity)                   // asked by Fallen, KillMemory, The Hanged Man and The Death Lantern
 *   Fallen.claim(dead)                            // a power took what was in it (its soul). The body stays on the list
 *   Fallen.isClaimed(dead)                        // for a power that wants only the dead nobody else has used
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Fallen {

    /** How long a body is remembered (ticks). */
    public static int KEEP_TICKS = 400;
    /** Anything with this much maximum health or more is a boss and is not written down. */
    public static float MAX_HEALTH = 150f;

    /**
     * One that fell: what it was ('type'), where and which way ('where', 'yaw'), and at which game time. Who killed it
     * ('killer', null if nothing did; 'killerName', 'killedFrom' where they stood) and its death message ('cause').
     */
    public record Body(UUID id, EntityType<?> type, ResourceKey<Level> dimension, Vec3 where, float yaw, long tick, boolean baby, float maxHealth,
                       UUID killer, String killerName, Vec3 killedFrom, String cause) {
        public long age(ServerLevel sl) {
            return sl.getGameTime() - tick;
        }
    }

    private static final LinkedList<Body> BODIES = new LinkedList<>();
    private static final List<Predicate<LivingEntity>> BODILESS = new ArrayList<>();
    /** On the dead one itself: the game time it was claimed at. */
    private static final String CLAIMED = "circle_of_inevitability_fallen_claimed";

    private Fallen() {}

    // =========================
    // API
    // =========================

    /** The bodies that fell within 'radius' of 'center' in this level in the last 'maxAgeTicks', nearest first. */
    public static List<Body> near(ServerLevel sl, Vec3 center, double radius, int maxAgeTicks) {
        forgetOld(sl);
        List<Body> found = new ArrayList<>();
        for (Body body : BODIES) {
            if (body.dimension() != sl.dimension() || body.age(sl) > maxAgeTicks) continue;
            if (body.where().distanceTo(center) <= radius) found.add(body);
        }
        found.sort(Comparator.comparingDouble(body -> body.where().distanceToSqr(center)));
        return found;
    }

    /**
     * One more kind of creature that leaves nothing behind when it dies (a husk of ash, a body made of smoke): it is never
     * written down, so nothing raises it, and no power takes a soul from it or remembers it as a kill. Once, at setup.
     */
    public static void addBodiless(Predicate<LivingEntity> kind) {
        BODILESS.add(kind);
    }

    /** True for a creature that leaves nothing behind (addBodiless). */
    public static boolean leavesNoBody(LivingEntity entity) {
        for (Predicate<LivingEntity> kind : BODILESS) if (kind.test(entity)) return true;
        return false;
    }

    /** A power has taken this dead one's soul. It stays on the list: only powers that ask isClaimed leave it alone. */
    public static void claim(LivingEntity dead) {
        dead.getPersistentData().putLong(CLAIMED, dead.level().getGameTime());
    }

    /** True if a power has taken its soul in the last KEEP_TICKS. */
    public static boolean isClaimed(LivingEntity dead) {
        long age = dead.level().getGameTime() - dead.getPersistentData().getLongOr(CLAIMED, Long.MIN_VALUE / 2);
        return age >= 0 && age <= KEEP_TICKS;
    }

    /** Takes it off the list: it will not be found again. False if it was already taken. */
    public static boolean take(Body body) {
        return BODIES.remove(body);
    }

    /**
     * The body gets up again where it fell, as what it was (a skeleton as a skeleton, a baby as a baby), and fights
     * for 'master' for 'ticks' as a summon (Marionette.summon: it vanishes when its time is up, with no drops).
     * It is taken off the list if it is still on it. Null if it cannot rise (not a mob, no room, another dimension,
     * or it never really died).
     */
    public static Mob rise(Body body, LivingEntity master, ServerLevel sl, int ticks) {
        if (body.dimension() != sl.dimension()) return null;
        take(body);
        Entity same = sl.getEntity(body.id());
        if (same != null && same.isAlive()) return null;                // its death was cheated: it is still up
        Entity made = body.type().create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (!(made instanceof Mob mob)) {
            if (made != null) made.discard();
            return null;
        }
        mob.snapTo(body.where().x, body.where().y, body.where().z, body.yaw(), 0f);
        mob.setYHeadRot(body.yaw());
        if (body.baby()) mob.setBaby(true);
        if (!sl.addFreshEntity(mob)) return null;
        if (!Marionette.summon(mob, master, ticks)) {
            mob.discard();
            return null;
        }
        return mob;
    }

    // =========================
    // Internals
    // =========================

    private static void forgetOld(ServerLevel sl) {
        long now = sl.getGameTime();
        Iterator<Body> iterator = BODIES.iterator();
        while (iterator.hasNext()) {
            Body body = iterator.next();
            if (now - body.tick() > KEEP_TICKS || body.tick() > now) iterator.remove();     // old, or from before a /time change
        }
    }

    private static boolean remembered(LivingEntity entity) {
        if (entity instanceof Player || !(entity instanceof Mob)) return false;
        if (entity.getMaxHealth() >= MAX_HEALTH || leavesNoBody(entity)) return false;
        return !Marionette.isSummoned(entity);                           // a summon that vanishes left no body
    }

    // =========================
    // Events
    // =========================

    // LOWEST: whatever cheats death (DeathWard) has had its say first; rise() checks once more that it is gone
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onFallenDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel sl) || !remembered(entity)) return;
        try {
            forgetOld(sl);
            Entity killer = event.getSource().getEntity();
            BODIES.add(new Body(entity.getUUID(), entity.getType(), sl.dimension(), entity.position(), entity.getYRot(),
                    sl.getGameTime(), entity.isBaby(), entity.getMaxHealth(),
                    killer == null ? null : killer.getUUID(), killer == null ? "" : killer.getName().getString(),
                    killer == null ? null : killer.position(), event.getSource().getLocalizedDeathMessage(entity).getString()));
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("Fallen could not write down a death", e);
        }
    }
}
