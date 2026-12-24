package net.lukario.circleofinevitability.combat;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What is about to hit someone, found before it lands: for any "sense danger" power (the Fool's Danger Intuition, a
 * warning drawback, a mob that flinches away). Server side; it only looks, it changes nothing.
 *
 *   List<Threats.Threat> all = Threats.incoming(player, sl, 24, 20);   // within 24 blocks, landing within 20 ticks
 *   Threats.Threat worst = Threats.first(player, sl, 24, 20);         // the most urgent one, or null
 *   Component where = Threats.side(player, worst.from());             // "behind you", "to your left", "above you"...
 *
 * It sees four kinds (Kind):
 *   SHOT      a flying projectile not of theirs or a friend's whose straight path passes within HIT_RADIUS of their body
 *             in the next 'lookaheadTicks' (gravity is left out: it is a warning, not an aimbot)
 *   AIMED     someone (mob or player) drawing a bow or loading a crossbow at them: a mob that targets them, or anyone
 *             whose look passes within AIM_RADIUS of their body
 *   FUSE      a creeper within FUSE_RANGE whose fuse is burning
 *   CLOSING   a mob that targets them, within CLOSING_RANGE, and outside their view (more than BLIND_ANGLE degrees off
 *             where they look): the blow they would not see coming
 * Friends (Spells.isFriend) never count. ticks() says how soon each lands (0 = now); first() picks the smallest.
 */
public final class Threats {
    /** How close (blocks, to the body's centre) a shot's path must pass to count as coming at them. */
    public static final double HIT_RADIUS = 1.4;
    /** How close a drawn bow's line of sight must pass to their body. */
    public static final double AIM_RADIUS = 1.2;
    /** How near a burning creeper counts (its blast reaches about this far). */
    public static final double FUSE_RANGE = 7.0;
    /** How near an unseen melee foe counts. */
    public static final double CLOSING_RANGE = 5.0;
    /** Degrees off their look beyond which a foe counts as unseen. */
    public static final double BLIND_ANGLE = 100.0;
    /** Ticks given to the kinds whose moment is not known: a drawn bow, a burning fuse, a closing foe. */
    public static final int AIMED_TICKS = 10, FUSE_TICKS = 15, CLOSING_TICKS = 12;

    private Threats() {}

    /** One danger: what it is, where it comes from, its source entity, and about how many ticks until it lands. */
    public record Threat(Kind kind, Entity source, Vec3 from, int ticks) {}

    public enum Kind { SHOT, AIMED, FUSE, CLOSING }

    /** Everything about to hit 'who' within 'range' blocks and 'lookaheadTicks' ticks, most urgent first. */
    public static List<Threat> incoming(LivingEntity who, ServerLevel sl, double range, int lookaheadTicks) {
        List<Threat> found = new ArrayList<>();
        Vec3 body = who.getBoundingBox().getCenter();

        for (Projectile shot : Spells.hostileShotsAround(who, sl, body, range)) {
            int ticks = shotTicks(shot.position(), shot.getDeltaMovement(), body, lookaheadTicks);
            if (ticks >= 0) found.add(new Threat(Kind.SHOT, shot, shot.position(), ticks));
        }

        AABB area = who.getBoundingBox().inflate(range);
        for (LivingEntity other : sl.getEntitiesOfClass(LivingEntity.class, area, e -> e != who && e.isAlive())) {
            if (Spells.isFriend(who, other)) continue;
            double distance = other.distanceTo(who);
            if (distance > range) continue;
            boolean targets = other instanceof Mob mob && mob.getTarget() == who;

            if (drawing(other) && (targets || aimsAt(other, body))) {
                found.add(new Threat(Kind.AIMED, other, other.getEyePosition(), AIMED_TICKS));
                continue;
            }
            if (other instanceof Creeper creeper && distance <= FUSE_RANGE && creeper.getSwellDir() > 0) {
                found.add(new Threat(Kind.FUSE, creeper, creeper.position(), FUSE_TICKS));
                continue;
            }
            if (targets && distance <= CLOSING_RANGE && !inView(who, other.position()))
                found.add(new Threat(Kind.CLOSING, other, other.position(), CLOSING_TICKS));
        }
        found.removeIf(t -> t.ticks() > lookaheadTicks);
        found.sort(Comparator.comparingInt(Threat::ticks));
        return found;
    }

    /** The most urgent threat to 'who' (fewest ticks away), or null when nothing is coming. */
    public static @Nullable Threat first(LivingEntity who, ServerLevel sl, double range, int lookaheadTicks) {
        List<Threat> all = incoming(who, sl, range, lookaheadTicks);
        return all.isEmpty() ? null : all.getFirst();
    }

    /**
     * Ticks until a shot at 'from' moving 'velocity' per tick passes closest to 'body', if it passes within HIT_RADIUS
     * no more than 'lookaheadTicks' from now; -1 when it misses, moves away, or comes later. Gravity and drag are left out.
     */
    public static int shotTicks(Vec3 from, Vec3 velocity, Vec3 body, int lookaheadTicks) {
        double speed2 = velocity.lengthSqr();
        if (speed2 < 1.0E-6) return -1;
        Vec3 toBody = body.subtract(from);
        double t = toBody.dot(velocity) / speed2;                       // ticks to the closest point of its path
        if (t < 0 || t > lookaheadTicks) return -1;
        Vec3 closest = from.add(velocity.scale(t));
        return closest.distanceTo(body) <= HIT_RADIUS ? (int) Math.floor(t) : -1;
    }

    /** True while 'who' draws a bow or loads a crossbow. */
    public static boolean drawing(LivingEntity who) {
        if (!who.isUsingItem()) return false;
        Item item = who.getUseItem().getItem();
        return item instanceof BowItem || item instanceof CrossbowItem;
    }

    /** True when the line 'looker' looks along passes within AIM_RADIUS of 'body'. */
    public static boolean aimsAt(LivingEntity looker, Vec3 body) {
        Vec3 eye = looker.getEyePosition();
        Vec3 look = looker.getLookAngle().normalize();
        Vec3 toBody = body.subtract(eye);
        double along = toBody.dot(look);
        if (along <= 0) return false;
        return eye.add(look.scale(along)).distanceTo(body) <= AIM_RADIUS;
    }

    /** Degrees between where 'who' looks (flat) and the direction of 'point' (flat): 0 straight ahead, 180 behind. */
    public static double angleOff(LivingEntity who, Vec3 point) {
        Vec3 look = Spells.flatLook(who);
        Vec3 to = new Vec3(point.x - who.getX(), 0, point.z - who.getZ());
        if (to.lengthSqr() < 1.0E-6 || look.lengthSqr() < 1.0E-6) return 0;
        double cos = Math.clamp(look.normalize().dot(to.normalize()), -1, 1);
        return Math.toDegrees(Math.acos(cos));
    }

    /** True when 'point' is within BLIND_ANGLE degrees of where 'who' looks. */
    public static boolean inView(LivingEntity who, Vec3 point) {
        return angleOff(who, point) <= BLIND_ANGLE;
    }

    /** Where 'from' is, in words, as seen by 'who': "above you", "below you", "in front of you", "behind you", "to your left/right". */
    public static Component side(LivingEntity who, Vec3 from) {
        Vec3 to = from.subtract(who.getEyePosition());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        // whoever stands beside them is neither above nor below, however close: only what is over the head or under the feet
        double up = Math.max(0, to.y), down = Math.max(0, who.getY() - from.y);
        if (up > flat * 1.5) return Component.literal("above you");
        if (down > flat * 1.5) return Component.literal("below you");
        Vec3 look = Spells.flatLook(who);
        double off = flat < 1.0E-3 ? 0 : Math.toDegrees(Math.acos(Math.clamp((look.x * to.x + look.z * to.z) / flat, -1, 1)));
        if (off <= 45) return Component.literal("in front of you");
        if (off >= 135) return Component.literal("behind you");
        Vec3 right = Spells.rightOf(who);
        return Component.literal(right.x * to.x + right.z * to.z > 0 ? "to your right" : "to your left");
    }
}
