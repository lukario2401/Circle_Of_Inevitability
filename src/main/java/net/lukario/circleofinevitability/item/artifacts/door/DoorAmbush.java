package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Ambush Door, the unsealed key's (KEY form) way into a fight. Contract: /mnt/project-files/door-unsealed/CONTRACT.md.
 *
 *   DoorAmbush.cast(player)              // the R entry "Ambush Door"
 *   DoorAmbush.armed(player, creature)   // arm the double blow (Open a Door may call it after stepping out behind one)
 *   DoorAmbush.isArmed(player)
 *
 * Cast: aim at a creature up to REACH blocks away (in sight). A thin door snaps shut on you and you come out of another
 * right at its back, facing it, at once (no time inside, unlike Open a Door). Your next melee blow within ARMED_TICKS
 * does DOUBLE damage (BLOW): a door slams in its back as it lands. Then the Ambush Door rests REST ticks (creative: none).
 *
 * Open a Door aimed at a creature already puts you behind it; in key form that arms the double blow too. DoorAmbush
 * sees it by itself (stepping out of a Door with a creature's back right before you), so DoorTeleport needs no change;
 * a direct call to armed(...) does the same.
 *
 * The landing goes through DoorTeleport.to with Lost Coordinates on, so the unsealed key's worse aim (task 10) applies:
 * a door can still open a few blocks off, and the blow stays armed wherever you come out. Someone Is Watching hears
 * every such door (DoorLostCoordinates.skew tells it).
 *
 * Refused (barred-door flicker, nothing spent): not in key form or while the form swaps (DoorUnsealed.swapping), in the
 * spirit world (DoorHidden: you touch nothing), lost under the world (DoorStillness), rooted against teleports, no
 * creature in sight, a sealed creature (DoorSeal), nowhere to stand behind it, or still resting.
 *
 * What counts as the "next blow": a melee swing of yours (a player attack whose direct source is you), not an
 * ability's strike (Spells.isSpellHit), so Door Thrust's second blow and Revolving Door never use it up.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorAmbush {

    private DoorAmbush() {}

    // =========================
    // Settings (ticks: 20 = 1 second, distances in blocks)
    // =========================

    public static final double REACH = 32.0;               // a creature this far (in sight) can be ambushed
    public static final int REST = DoorRests.of(20 * 8);                 // the Ambush Door rests this long after it opened
    public static final int ARMED_TICKS = 20 * 5;          // the double blow waits this long
    public static final float BLOW = 2.0f;                 // the next melee blow lands this many times over
    public static final double BEHIND = 0.9;               // you come out this far behind its back (plus half its width)
    public static final double SIDE_TRY = 1.1;             // no room behind it: try this far to its sides
    public static final double CLOSE_ENOUGH = 3.5;         // a landing further than this from its body is no ambush
    public static final double NOTICE_DOORWAY = 3.2;       // Open a Door: a creature's back this close when you step out
    public static final double NOTICE_LOOK = 0.8;          // ...right in front of you (dot of your look and the way to it)
    public static final double NOTICE_BACK = -0.2;         // ...facing away from you (dot of its look and the way to you)

    static final String REST_UNTIL = "circle_of_inevitability_door_ambush_rest_until";
    static final String ARMED_UNTIL = "circle_of_inevitability_door_ambush_armed_until";

    /** Whether each key-form bearer was inside an Open a Door last tick (to see them step out). */
    private static final Map<UUID, Boolean> WAS_INSIDE = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    // =========================
    // Form (one place, shared by DoorSwap and DoorSharpenedMemory)
    // =========================

    /** Game tests only: answers "in key form" in place of DoorUnsealed. Null in play. */
    static Predicate<Player> testKeyForm;

    /** In the KEY form and not in the middle of a form swap: the hand abilities work. */
    static boolean keyForm(Player p) {
        if (p == null) return false;
        if (testKeyForm != null) return testKeyForm.test(p);
        try {
            return DoorUnsealed.form(p) == DoorUnsealed.Form.KEY && !DoorUnsealed.swapping(p);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** True for a creature locked away behind a door (DoorSeal): nothing reaches it. */
    static boolean sealedAway(Entity e) {
        try {
            return DoorSeal.isSealed(e);
        } catch (RuntimeException | LinkageError ex) {
            return false;
        }
    }

    static boolean hidden(Entity e) {
        try {
            return DoorHidden.isHidden(e);
        } catch (RuntimeException | LinkageError ex) {
            return false;
        }
    }

    static boolean lostUnderTheWorld(Player p) {
        try {
            return DoorStillness.isLost(p);
        } catch (RuntimeException | LinkageError ex) {
            return false;
        }
    }

    /** "Ambush Door is not ready" and friends: in grey on the action bar, with the barred-door flicker. */
    static void refuse(ServerPlayer p, String why) {
        CastCheck.refuse(p, why, ChatFormatting.GRAY);
        DoorKeyAbilitiesFx.refused(p);
    }

    /**
     * What both hand doors (Ambush Door, Swap Places) ask before they open, in this order: the key in hand, out of the
     * spirit world, not lost under the world, rested ('restFormat': %s = seconds left), not already stepping through a
     * Door (no words), free to move. Said like refuse.
     */
    static CastCheck.Check keyDoorCheck(ServerPlayer p, String needsKey, String restKey, String restFormat) {
        return CastCheck.check(p).style(ChatFormatting.GRAY).fx(DoorKeyAbilitiesFx::refused)
                .form(keyForm(p), needsKey)
                .notHidden(hidden(p), "In the spirit world you touch nothing: step out first.")
                .unless(lostUnderTheWorld(p), "There is nothing here for a door to open onto.")
                .rested(restLeft(p, restKey), restFormat)
                .quietly(!DoorTeleport.inside(p))                                    // already stepping through a Door
                .canMove("Something holds you where you are: the door will not open.");
    }

    static int restLeft(Player p, String key) {
        return (int) Math.max(0, p.getPersistentData().getLongOr(key, 0L) - p.level().getGameTime());
    }

    // =========================
    // The R entry
    // =========================

    /** "Ambush Door": out of a door at the back of the creature you look at, the next blow doubled. True if it opened. */
    public static boolean cast(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel sl) || !p.isAlive()) return false;
        if (keyDoorCheck(p, "Ambush Door needs the key in your hand.", REST_UNTIL, "The Ambush Door rests for %s s more.").refused())
            return false;
        LivingEntity target = Spells.aimLiving(p, sl, REACH, false, e -> canAmbush(p, e));
        if (target == null) {
            refuse(p, "Look at a creature to come out behind it.");
            return false;
        }
        Vec3 spot = behind(p, sl, target);
        if (spot == null) {
            refuse(p, "There is no room behind " + target.getName().getString() + ".");
            return false;
        }

        boolean seen = !hidden(p);
        Vec3 from = p.position();
        float yaw = Spells.yawOf(target.position().subtract(spot));
        float pitch = pitchToward(spot.add(0, p.getEyeHeight(), 0), target.position().add(0, target.getBbHeight() * 0.6, 0));
        p.setYRot(yaw);
        p.setYHeadRot(yaw);
        p.setXRot(pitch);
        if (!DoorTeleport.to(p, sl, spot, true)) {
            refuse(p, "The door would not open there after all.");
            return false;
        }
        // the facing was set before the teleport, so the move the client is sent already looks at its back
        if (!p.isCreative()) p.getPersistentData().putLong(REST_UNTIL, sl.getGameTime() + REST);
        DoorKeyAbilitiesFx.ambushIn(sl, p, from, seen);
        DoorKeyAbilitiesFx.ambushOut(sl, p, target, seen);
        armed(p, target);
        return true;
    }

    /** May this creature be ambushed by p? Alive, not p, not a spectator, not hidden or sealed away, not the dragon. */
    static boolean canAmbush(ServerPlayer p, LivingEntity e) {
        if (e == p || !e.isAlive() || e.isSpectator()) return false;
        if (e instanceof Player other && (other.isSpectator() || hidden(other))) return false;
        if (e.getType() == EntityTypes.ENDER_DRAGON) return false;           // its body is a puppet of parts: no back to stand at
        return !sealedAway(e);
    }

    /**
     * Where p comes out at the target's back: BEHIND blocks behind it (plus half its width) along the way it faces,
     * where p fits and stands safely; failing that, at its sides; failing that, the nearest safe spot round its back
     * that is still CLOSE_ENOUGH to its body. Never on the other side of a wall from it. Null if there is none.
     */
    static Vec3 behind(ServerPlayer p, ServerLevel sl, LivingEntity target) {
        Vec3 facing = Spells.flatLook(target);
        if (facing.lengthSqr() < 1.0E-4) facing = target.position().subtract(p.position()).multiply(1, 0, 1);
        if (facing.lengthSqr() < 1.0E-4) facing = Spells.flatLook(p);
        facing = facing.normalize();
        double out = target.getBbWidth() / 2 + p.getBbWidth() / 2 + BEHIND - 0.3;
        Vec3 base = target.position();
        Vec3 side = facing.cross(Spells.UP).normalize();
        Vec3[] tries = {
                base.subtract(facing.scale(out)),
                base.subtract(facing.scale(out)).add(side.scale(SIDE_TRY)),
                base.subtract(facing.scale(out)).subtract(side.scale(SIDE_TRY)),
                base.subtract(facing.scale(out + 0.6)),
                base.add(side.scale(out)),
                base.subtract(side.scale(out)),
        };
        for (Vec3 wanted : tries) {
            if (Teleport.fits(p, sl, wanted) && DoorTeleport.safe(sl, wanted) && sameSide(p, sl, target, wanted)) return wanted;
        }
        Vec3 near = DoorTeleport.safeLanding(p, sl, tries[0], true);
        if (near != null && Spells.distanceToBody(target, near) <= CLOSE_ENOUGH && sameSide(p, sl, target, near)) return near;
        return null;
    }

    /** No wall between the target's body and someone standing at 'spot'. */
    private static boolean sameSide(ServerPlayer p, ServerLevel sl, LivingEntity target, Vec3 spot) {
        return Spells.clearLine(p, sl, target.getBoundingBox().getCenter(), spot.add(0, p.getBbHeight() * 0.5, 0));
    }

    private static float pitchToward(Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        return (float) -Math.toDegrees(Math.atan2(d.y, Math.max(1.0E-4, flat)));
    }

    // =========================
    // The double blow
    // =========================

    /** Arms the double blow for ARMED_TICKS (the key turns over their head). 'target' is only for the looks; may be null. */
    public static void armed(ServerPlayer p, LivingEntity target) {
        if (p == null || !(p.level() instanceof ServerLevel sl)) return;
        boolean was = isArmed(p);
        Timers.start(p, ARMED_UNTIL, ARMED_TICKS);
        if (!was) DoorKeyAbilitiesFx.armed(sl, p, ARMED_TICKS);
        p.sendOverlayMessage(Component.literal("Your next blow lands from behind: double damage.")
                .withStyle(s -> s.withColor(0xFFD98A)));
    }

    public static boolean isArmed(Player p) {
        return p != null && Timers.active(p, ARMED_UNTIL);
    }

    /** Forgets the double blow (it landed, the form changed, a test). */
    public static void disarm(ServerPlayer p) {
        Timers.clear(p, ARMED_UNTIL);
        if (p.level() instanceof ServerLevel sl) DoorKeyAbilitiesFx.disarmed(sl, p);
    }

    /** Lets the Ambush Door open again at once (tests, an admin). */
    public static void rested(Player p) {
        p.getPersistentData().remove(REST_UNTIL);
    }

    /** A melee swing of p's: a player attack whose direct source is p, and no ability's strike. */
    static boolean isSwing(ServerPlayer p, LivingEntity victim, DamageSource source) {
        return source.getEntity() == p && source.getDirectEntity() == p && source.is(DamageTypes.PLAYER_ATTACK)
                && !Spells.isSpellHit(victim);
    }

    // =========================
    // Events
    // =========================

    /** The armed blow lands doubled (HIGH: before the defenders' reductions read the amount). */
    @SubscribeEvent(priority = Priority.HIGH)
    public static void onDoorAmbushHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        if (!isArmed(p) || !isSwing(p, victim, event.getSource())) return;
        if (!keyForm(p)) {                                                  // the form changed while it waited
            disarm(p);
            return;
        }
        event.setAmount(event.getAmount() * BLOW);
        Timers.clear(p, ARMED_UNTIL);
        if (p.level() instanceof ServerLevel sl) DoorKeyAbilitiesFx.backstab(sl, p, victim);
    }

    /**
     * Key-form bearers: an armed blow that ran out takes its key away; and stepping out of an Open a Door with a
     * creature's back right before you arms the blow (DoorTeleport needs no hook for it).
     */
    @SubscribeEvent
    public static void onDoorAmbushPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl)) return;
        boolean armed = Timers.active(p, ARMED_UNTIL);
        if (Timers.ranOut(p, ARMED_UNTIL)) disarm(p);                       // it ran out
        if (!keyForm(p)) {
            if (armed) disarm(p);                                           // the key left the hand
            WAS_INSIDE.remove(p.getUUID());
            return;
        }
        boolean inside = DoorTeleport.inside(p);
        Boolean was = WAS_INSIDE.put(p.getUUID(), inside);
        if (Boolean.TRUE.equals(was) && !inside) steppedOut(p, sl);
    }

    /** Just out of an Open a Door: a creature's back right in front of you arms the double blow. */
    static void steppedOut(ServerPlayer p, ServerLevel sl) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle().normalize();
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(NOTICE_DOORWAY),
                e -> canAmbush(p, e) && !Spells.isFriend(p, e))) {
            Vec3 toIt = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
            double distance = Spells.distanceToBody(e, p.position());
            if (distance > NOTICE_DOORWAY || toIt.lengthSqr() < 1.0E-4) continue;
            if (toIt.normalize().dot(look) < NOTICE_LOOK) continue;          // not in front of you
            Vec3 toMe = p.position().subtract(e.position()).multiply(1, 0, 1);
            if (toMe.lengthSqr() > 1.0E-4 && Spells.flatLook(e).dot(toMe.normalize()) > NOTICE_BACK) continue;   // it faces you
            if (distance < bestDistance) {
                best = e;
                bestDistance = distance;
            }
        }
        if (best != null) armed(p, best);
    }

    @SubscribeEvent
    public static void onDoorAmbushDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Timers.clear(p, ARMED_UNTIL);                                 // WAS_INSIDE forgets them by itself
        }
    }

    @SubscribeEvent
    public static void onDoorAmbushLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Timers.clear(p, ARMED_UNTIL);                                 // WAS_INSIDE forgets them by itself
        }
    }
}
