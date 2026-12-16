package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Swap Places, the unsealed key's (KEY form) trick: you and the creature you look at trade places through two doors.
 * Contract: /mnt/project-files/door-unsealed/CONTRACT.md.
 *
 *   DoorSwap.cast(player)       // the R entry "Swap Places"
 *
 * Aim at a creature up to REACH blocks away, in sight: a door opens where each of you stands, facing the other's, and
 * you come out where it stood while it comes out where you stood. You keep facing it (it is now where you were, so you
 * look back the way you came). A mob comes out muddled (DAZE ticks of Slowness, its path forgotten) and a player
 * doesn't. Neither of you takes fall damage for FALL_GUARD ticks. Then Swap Places rests REST ticks (creative: none).
 *
 * Anyone works: an enemy (pull the archer off its tower, drop the brute where the lava is not), a friend (get them out
 * of the crowd), a player. It moves what it touches as a door does, so it is refused when it would move what will not
 * be moved: the dragon, something an addMoveImmunity rule keeps in place (Spells.cannotBeMoved), anything rooted
 * against teleports, a creature locked behind a door (DoorSeal), and anyone in the spirit world. A mount or a rider
 * is taken off first: only the two of you go.
 *
 * Each of you needs room where the other stood: the nearest spot within ROOM blocks with room for your body counts
 * (a silverfish's crack will not take you, a ghast's spot will not take ... a ghast). No room for either: refused.
 * Your door goes through DoorTeleport.to with Lost Coordinates on: the unsealed key's worse aim can put YOU a few blocks
 * off (the creature always lands where you stood). Someone Is Watching hears the door.
 *
 * Refused (barred-door flicker, nothing spent): not in key form or while the form swaps, in the spirit world, lost
 * under the world, resting, nothing in sight, or one of the above.
 */
public final class DoorSwap {

    private DoorSwap() {}

    // =========================
    // Settings (ticks: 20 = 1 second, distances in blocks)
    // =========================

    public static final double REACH = 40.0;               // a creature this far (in sight) can be swapped with
    public static final double MIN_DISTANCE = 1.5;         // nearer than this there is nothing to trade
    public static final int REST = 20 * 6;                 // Swap Places rests this long after it worked
    public static final double ROOM = 2.0;                 // each looks this far round the other's spot for room to stand
    public static final int FALL_GUARD = 60;               // neither of you takes fall damage this long after
    public static final int DAZE = 20;                     // a swapped mob is slowed this long...
    public static final int DAZE_AMPLIFIER = 2;            // ...this hard (Slowness III)

    static final String REST_UNTIL = "circle_of_inevitability_door_swap_rest_until";

    // =========================
    // The R entry
    // =========================

    /** "Swap Places": trade places with the creature you look at. True if you did. */
    public static boolean cast(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel sl) || !p.isAlive()) return false;
        if (!DoorAmbush.keyForm(p)) {
            DoorAmbush.refuse(p, "Swap Places needs the key in your hand.");
            return false;
        }
        if (DoorAmbush.hidden(p)) {
            DoorAmbush.refuse(p, "In the spirit world you touch nothing: step out first.");
            return false;
        }
        if (DoorAmbush.lostUnderTheWorld(p)) {
            DoorAmbush.refuse(p, "There is nothing here for a door to open onto.");
            return false;
        }
        int rest = DoorAmbush.restLeft(p, REST_UNTIL);
        if (rest > 0) {
            DoorAmbush.refuse(p, "Swap Places rests for " + (rest + 19) / 20 + " s more.");
            return false;
        }
        if (DoorTeleport.inside(p)) return false;                            // already stepping through a Door
        if (!Teleport.canGo(p)) {
            DoorAmbush.refuse(p, "Something holds you where you are: the door will not open.");
            return false;
        }
        LivingEntity other = Spells.aimLiving(p, sl, REACH, false, e -> DoorAmbush.canAmbush(p, e));
        if (other == null) {
            DoorAmbush.refuse(p, "Look at a creature to trade places with it.");
            return false;
        }
        String why = refusal(p, other);
        if (why != null) {
            DoorAmbush.refuse(p, why);
            return false;
        }
        if (!swap(p, sl, other)) {
            DoorAmbush.refuse(p, "There is no room for the two of you to trade places.");
            return false;
        }
        if (!p.isCreative()) p.getPersistentData().putLong(REST_UNTIL, sl.getGameTime() + REST);
        return true;
    }

    /** Why p cannot swap with this one, or null when it can. */
    static String refusal(ServerPlayer p, LivingEntity other) {
        String name = other.getName().getString();
        if (other.distanceTo(p) < MIN_DISTANCE) return name + " is right beside you already.";
        if (Spells.cannotBeMoved(other)) return name + " will not be moved.";
        if (!Teleport.canGo(other)) return "Something holds " + name + " where it is.";
        if (other.isVehicle() && other.getPassengers().contains(p)) return "You are riding " + name + ".";
        return null;
    }

    /**
     * Trades the places of p and 'other' in sl. Finds room for each where the other stood first, so either both go or
     * neither does. True if they did.
     */
    static boolean swap(ServerPlayer p, ServerLevel sl, LivingEntity other) {
        Vec3 mine = p.position(), theirs = other.position();
        Vec3 forMe = room(p, sl, theirs);
        Vec3 forThem = room(other, sl, mine);
        if (forMe == null || forThem == null) return false;

        boolean seen = !DoorAmbush.hidden(p);
        if (p.isPassenger()) p.stopRiding();
        if (other.isPassenger()) other.stopRiding();
        if (other.isVehicle()) other.ejectPassengers();

        // They go first: if it cannot (a root put on it this very tick), nobody moves.
        float theirYaw = other.getYRot();
        if (!Teleport.of(other).fallGuard(FALL_GUARD).go(sl, forThem)) return false;
        other.setYRot(theirYaw);
        other.setYHeadRot(theirYaw);

        // You keep facing them: where they are now is where you were.
        float yaw = Spells.yawOf(forThem.subtract(forMe).lengthSqr() < 1.0E-4 ? Spells.flatLook(p) : forThem.subtract(forMe));
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        if (!DoorTeleport.to(p, sl, forMe, true)) {
            Teleport.of(other).fallGuard(FALL_GUARD).go(sl, theirs);       // you could not come: it goes back
            return false;
        }

        if (other instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(Vec3.ZERO);
            mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, DAZE, DAZE_AMPLIFIER, false, true));
        }
        DoorKeyAbilitiesFx.swap(sl, p, mine, other, theirs, seen);
        return true;
    }

    /** The spot nearest 'wanted' (ROOM blocks round) where 'who' fits and stands safely; null if none. */
    static Vec3 room(LivingEntity who, ServerLevel sl, Vec3 wanted) {
        if (Teleport.fits(who, sl, wanted) && DoorTeleport.safe(sl, wanted)) return wanted;
        Vec3 near = Teleport.standNear(who, sl, wanted, ROOM);
        if (near != null && DoorTeleport.safe(sl, near)) return near;
        return null;
    }

    /** Lets Swap Places work again at once (tests, an admin). */
    public static void rested(Player p) {
        p.getPersistentData().remove(REST_UNTIL);
    }
}
