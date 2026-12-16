package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Door's price "You cannot stand still": a Door does not stay shut under someone who stays in one place.
 *
 * Standing still means not getting anywhere: the bearer is still while they stay within MOVE_RADIUS blocks of the
 * spot where they last stood. Turning the camera, jumping, sneaking or shuffling on one block do not count as moving;
 * travelling does, on foot, flying, swimming or carried by a moving horse, boat or minecart (a parked boat or a seat
 * that goes nowhere is standing still). Open menus, sleeping and being stuck (cobweb, a stun) count as standing still:
 * the Door does not care why. A paused single-player game stops the server, so it stops the clock too.
 *
 *   1. After WHISPER_SECONDS still: a quiet warning ("the floor feels thin").
 *   2. After GRACE_SECONDS still: the timer appears on screen (client/door/DoorStillnessHud), a door that slowly
 *      opens under a countdown, with a key turning once a second, faster and higher at the end.
 *   3. After TIMER_SECONDS more: the floor opens like a trapdoor and they drop through it into the void, DROP_DEPTH
 *      blocks below the bottom of the world (just under the bedrock floor, where no block can be placed).
 *
 * The void is "Lost Between Doors" and it can be escaped. Below the world no block can stand, so the Door holds them
 * up instead: they hover (forced flight, so even someone with no blocks, no pearls and no way up can move), and
 * one way out is open: an exit Door EXIT_MIN..EXIT_MAX blocks away, at their height, shown with a glowing frame, a
 * thread of starlight towards it and an arrow with the distance on screen. Reaching it within LOST_SECONDS takes them
 * back to the exact spot they dropped from. Any other way out also counts (their own Open a Door, a pearl, a command):
 * as soon as they are back inside the world or in another dimension they are free. If the time runs out the hold
 * breaks and they fall, slowly (slow falling, a last chance to open a Door), into the void, which kills.
 * Logging out down there keeps them there; they come back to a fresh LOST_SECONDS.
 *
 * Every number is a constant here. It does nothing while DoorUniqueness.exempt (the Unshadowed helmet...) or while
 * the drawback does not apply (creative, spectator, not carried): the clock resets.
 *
 * Unsealed (DoorUnsealed), the floor grows thin sooner: the whisper and the grace are divided by rate(scale), which
 * takes UNSEALED_SHARE of DoorWatcher.unsealedScale (a scale of 1.5: whisper at 16 s, timer at 24 s), never below
 * MIN_WHISPER_SECONDS and MIN_GRACE_SECONDS. The timer itself always runs its full TIMER_SECONDS from the second it
 * appears (it never jumps when the Door is sealed or unsealed under it), and the void, the exit Door and LOST_SECONDS
 * stay as they are, so the way out is as fair as ever.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorStillness {

    /** Staying within this many blocks (any direction) of the last spot is standing still. */
    public static final double MOVE_RADIUS = 3.0;
    /** Seconds still before the first, quiet warning. */
    public static final int WHISPER_SECONDS = 20;
    /** Seconds still before the timer appears. */
    public static final int GRACE_SECONDS = 30;
    /** Seconds the timer runs: still at the end of it = the drop. */
    public static final int TIMER_SECONDS = 10;
    /** How far below the bottom of the world (Level.getMinY) they arrive: just under the bedrock floor. */
    public static final double DROP_DEPTH = 3.0;
    /** The exit Door stands this far away (blocks, flat), in a random direction. */
    public static final double EXIT_MIN = 18, EXIT_MAX = 26;
    /** Closer than this to the exit Door (blocks, from the body's middle) = through it. */
    public static final double EXIT_REACH = 1.7;
    /** Seconds they have below the world before the hold breaks. */
    public static final int LOST_SECONDS = 60;
    /** After the hold breaks: slow falling for this long (a last chance), ticks. */
    public static final int LAST_CHANCE_TICKS = 20 * 30;
    /** Coming back through the exit, the clock starts again from 0, and this long they cannot be dropped again (s). */
    public static final int RETURN_GRACE_SECONDS = 10;
    /** How much of the unsealed scale shortens the whisper and the grace (DoorWatcher.unsealedScale). */
    public static final float UNSEALED_SHARE = .5f;
    /** However unsealed, at least this long still before the whisper, and before the timer (s). */
    public static final int MIN_WHISPER_SECONDS = 8, MIN_GRACE_SECONDS = 15;

    /** The drawback core adds to the Door Uniqueness. */
    public static final UniquenessDrawback DRAWBACK = new Drawback();

    /** The saved "Lost Between Doors" state, in the player's persistent data (survives a relog, not a death). */
    static final String LOST = "coi_door_lost";

    /** The standing-still clock of one player (not saved: logging out resets it). */
    static final class Clock {
        Vec3 anchor;
        ResourceKey<Level> dimension;
        int still;              // seconds within MOVE_RADIUS of anchor
        int timerFrom;          // the still second the timer appeared (it always runs TIMER_SECONDS from there)
        int returnGrace;        // seconds left in which no drop happens (after coming back)
        boolean whispered, shown;
    }

    private static final Map<UUID, Clock> CLOCKS = new HashMap<>();
    /** Where each lost player was last tick (a jump of more than 6 blocks is a teleport out). */
    private static final Map<UUID, Vec3> LAST = new HashMap<>();

    private DoorStillness() {}

    // =====================================================================================
    // The drawback
    // =====================================================================================

    private static final class Drawback implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("You cannot stand still: stay in one place for " + GRACE_SECONDS + " s and a timer appears; still "
                    + TIMER_SECONDS + " s later, the floor opens and you drop into the void just under the bedrock. One Door there leads "
                    + "back; reach it within " + LOST_SECONDS + " s or fall. Unsealed, the timer comes sooner.");
        }

        @Override
        public void second(Wielder w) {
            ServerPlayer p = w.player();
            boolean active = UniquenessItem.active(this, w) && !DoorUniqueness.exempt(p);
            Outcome outcome = DoorStillness.second(p, active, () -> UniquenessItem.bites(this, w));
            if (outcome == Outcome.TIMER_STARTED || outcome == Outcome.DROPPED) w.reveal(this);
        }

        @Override
        public void died(Wielder w) {
            reset(w.player());
        }
    }

    /** What one second of the clock did (for the drawback and the game tests). */
    public enum Outcome { NOTHING, RESET, MOVED, STILL, WHISPER, TIMER_STARTED, TICKING, HELD_SHUT, DROPPED }

    /**
     * One second of the clock for 'p'. active: the drawback applies to them now (carried, not exempt). bites: asked
     * only at the moment of the drop (the Unshadowed share can hold the Door shut, Suppression.resists).
     */
    public static Outcome second(ServerPlayer p, boolean active, java.util.function.BooleanSupplier bites) {
        if (!active || !p.isAlive() || isLost(p)) {
            boolean had = CLOCKS.remove(p.getUUID()) != null;
            if (had) DoorStillnessFx.hideTimer(p);
            return had ? Outcome.RESET : Outcome.NOTHING;
        }
        Clock clock = CLOCKS.computeIfAbsent(p.getUUID(), id -> new Clock());
        Vec3 here = p.position();
        if (clock.anchor == null || clock.dimension != p.level().dimension() || here.distanceTo(clock.anchor) > MOVE_RADIUS) {
            boolean wasShown = clock.shown;
            boolean first = clock.anchor == null;
            clock.anchor = here;
            clock.dimension = p.level().dimension();
            clock.still = 0;
            clock.whispered = false;
            clock.shown = false;
            if (clock.returnGrace > 0) clock.returnGrace--;
            if (wasShown) DoorStillnessFx.timerBroken(p);
            return first ? Outcome.STILL : Outcome.MOVED;
        }
        if (clock.returnGrace > 0) {                     // just came back through the exit: a moment's peace
            clock.returnGrace--;
            return Outcome.STILL;
        }
        clock.still++;

        float scale = DoorWatcher.unsealedScale(p);
        int grace = graceSeconds(scale), whisper = whisperSeconds(scale);

        if (clock.shown && clock.still - clock.timerFrom >= TIMER_SECONDS) {
            if (!bites.getAsBoolean()) {                 // something held the Door shut (partial suppression)
                clock.still = 0;
                clock.whispered = false;
                clock.shown = false;
                DoorStillnessFx.heldShut(p);
                return Outcome.HELD_SHUT;
            }
            CLOCKS.remove(p.getUUID());
            drop(p);
            return Outcome.DROPPED;
        }
        if (clock.shown || clock.still >= grace) {
            boolean starting = !clock.shown;
            if (starting) clock.timerFrom = clock.still;
            int left = TIMER_SECONDS - (clock.still - clock.timerFrom);
            DoorStillnessFx.showTimer(p, left);
            DoorStillnessFx.tick(p, left);
            if (starting) {
                clock.shown = true;
                DoorStillnessFx.timerStarted(p);
                return Outcome.TIMER_STARTED;
            }
            return Outcome.TICKING;
        }
        if (clock.still >= whisper && !clock.whispered) {
            clock.whispered = true;
            DoorStillnessFx.whisper(p);
            return Outcome.WHISPER;
        }
        return Outcome.STILL;
    }

    /** How many times sooner the floor grows thin for an unsealed 'scale' (1 sealed; 1.25 at a scale of 1.5). */
    public static float rate(float scale) {
        return scale > 1f ? 1f + (scale - 1f) * UNSEALED_SHARE : 1f;
    }

    /** Seconds still before the timer appears, for an unsealed 'scale' (GRACE_SECONDS while sealed). */
    public static int graceSeconds(float scale) {
        if (!(scale > 1f)) return GRACE_SECONDS;
        return Math.max(MIN_GRACE_SECONDS, Math.round(GRACE_SECONDS / rate(scale)));
    }

    /** Seconds still before the quiet warning, for an unsealed 'scale' (WHISPER_SECONDS while sealed). Always before the timer. */
    public static int whisperSeconds(float scale) {
        if (!(scale > 1f)) return WHISPER_SECONDS;
        int whisper = Math.max(MIN_WHISPER_SECONDS, Math.round(WHISPER_SECONDS / rate(scale)));
        return Math.min(whisper, graceSeconds(scale) - 1);
    }

    /** Seconds 'p' has stood still so far (0 when moving, not carrying, or unknown). */
    public static int stillSeconds(Player p) {
        Clock clock = CLOCKS.get(p.getUUID());
        return clock == null ? 0 : clock.still;
    }

    /** Forgets the clock (and takes the timer off their screen). Not the void: see escape. */
    public static void reset(ServerPlayer p) {
        if (CLOCKS.remove(p.getUUID()) != null) DoorStillnessFx.hideTimer(p);
    }

    // =====================================================================================
    // The drop
    // =====================================================================================

    /** Where the drop sends someone standing at 'from' in 'level': straight down, just under the world's floor. */
    public static Vec3 voidSpot(ServerLevel level, Vec3 from) {
        return new Vec3(from.x, level.getMinY() - DROP_DEPTH, from.z);
    }

    /** Drops 'p' into the void under where they stand now, and holds them there (Lost Between Doors). */
    public static void drop(ServerPlayer p) {
        ServerLevel level = (ServerLevel) p.level();
        if (DoorHidden.isHidden(p)) DoorHidden.forceExit(p);        // the spirit world lets go of them first
        if (p.isPassenger()) p.stopRiding();
        if (p.isSleeping()) p.stopSleeping();
        p.closeContainer();

        Vec3 origin = p.position();
        float yaw = p.getYRot();
        Vec3 down = voidSpot(level, origin);
        double angle = p.getRandom().nextDouble() * Math.PI * 2;
        double reach = EXIT_MIN + p.getRandom().nextDouble() * (EXIT_MAX - EXIT_MIN);
        Vec3 exit = down.add(Math.cos(angle) * reach, 0, Math.sin(angle) * reach);

        Abilities abilities = p.getAbilities();
        CompoundTag lost = new CompoundTag();
        lost.putString("dim", level.dimension().identifier().toString());
        lost.putDouble("ox", origin.x);
        lost.putDouble("oy", origin.y);
        lost.putDouble("oz", origin.z);
        lost.putFloat("oyaw", yaw);
        lost.putDouble("ex", exit.x);
        lost.putDouble("ey", exit.y);
        lost.putDouble("ez", exit.z);
        lost.putInt("left", LOST_SECONDS * 20);
        lost.putBoolean("mayfly", abilities.mayfly);
        lost.putBoolean("flying", abilities.flying);
        p.getPersistentData().put(LOST, lost);

        DoorStillnessFx.hideTimer(p);
        DoorStillnessFx.floorOpens(level, p, origin, yaw);
        boolean moved = DoorTeleport.to(p, level, down, false);
        if (!moved || p.level() != level || p.getY() > level.getMinY() - 1) {
            p.teleportTo(down.x, down.y, down.z);                   // the shared helper declined a spot out of the world
        }
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        hold(p, true);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        DoorStillnessFx.arrived(level, p, exit);
        DoorStillnessFx.lostHud(p, exit, LOST_SECONDS * 20);
    }

    /** True while 'p' is held below the world (Lost Between Doors). */
    public static boolean isLost(Player p) {
        return p.getPersistentData().contains(LOST);
    }

    /** Where the exit Door of 'p' stands, or null when they are not lost. */
    public static Vec3 exitOf(Player p) {
        if (!isLost(p)) return null;
        CompoundTag lost = p.getPersistentData().getCompoundOrEmpty(LOST);
        return new Vec3(lost.getDoubleOr("ex", 0), lost.getDoubleOr("ey", 0), lost.getDoubleOr("ez", 0));
    }

    /** Ticks 'p' has left below the world before the hold breaks (0 when not lost). */
    public static int lostTicksLeft(Player p) {
        return isLost(p) ? p.getPersistentData().getCompoundOrEmpty(LOST).getIntOr("left", 0) : 0;
    }

    /** Keeps them flying below the world (on = start it, false = keep it on if something turned it off). */
    private static void hold(ServerPlayer p, boolean start) {
        if (p.isCreative() || p.isSpectator()) return;
        Abilities abilities = p.getAbilities();
        boolean changed = !abilities.mayfly || !abilities.flying;
        if (!changed && !start) return;
        abilities.mayfly = true;
        abilities.flying = true;
        p.onUpdateAbilities();
    }

    /** Gives back the flight they had before the drop and forgets the void. */
    private static void release(ServerPlayer p) {
        LAST.remove(p.getUUID());
        CompoundTag lost = p.getPersistentData().getCompoundOrEmpty(LOST);
        p.getPersistentData().remove(LOST);
        DoorStillnessFx.clearLost(p);
        if (p.isCreative() || p.isSpectator()) return;              // their game mode decides their flight
        Abilities abilities = p.getAbilities();
        boolean mayfly = lost.getBooleanOr("mayfly", false);
        abilities.mayfly = mayfly;
        abilities.flying = mayfly && lost.getBooleanOr("flying", false);
        p.onUpdateAbilities();
    }

    /** They went through the exit Door: back to the exact spot they dropped from, the clock from 0. */
    public static void escape(ServerPlayer p) {
        CompoundTag lost = p.getPersistentData().getCompoundOrEmpty(LOST);
        ServerLevel level = (ServerLevel) p.level();                // the void is under the world they dropped from
        Vec3 origin = new Vec3(lost.getDoubleOr("ox", p.getX()), lost.getDoubleOr("oy", p.getY()), lost.getDoubleOr("oz", p.getZ()));
        Vec3 exit = exitOf(p);
        release(p);
        if (exit != null) DoorStillnessFx.throughExit(level, p, exit);
        boolean moved = DoorTeleport.to(p, level, origin, false);
        if (!moved || p.level() != level || p.position().distanceTo(origin) > 2) p.teleportTo(origin.x, origin.y, origin.z);
        p.setYRot(lost.getFloatOr("oyaw", p.getYRot()));
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        DoorStillnessFx.backHome(level, p);
        Clock clock = new Clock();
        clock.anchor = p.position();
        clock.dimension = p.level().dimension();
        clock.returnGrace = RETURN_GRACE_SECONDS;
        CLOCKS.put(p.getUUID(), clock);
    }

    /** The hold broke: their flight goes back, and they fall (slowly at first). */
    private static void breakHold(ServerPlayer p) {
        Vec3 exit = exitOf(p);
        release(p);
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LAST_CHANCE_TICKS, 0, false, true));
        DoorStillnessFx.holdBroken((ServerLevel) p.level(), p, exit);
    }

    // =====================================================================================
    // Below the world, every tick
    // =====================================================================================

    /** One tick of Lost Between Doors (public for the game tests). */
    public static void lostTick(ServerPlayer p) {
        if (!isLost(p)) return;
        CompoundTag lost = p.getPersistentData().getCompoundOrEmpty(LOST);
        String dim = lost.getStringOr("dim", "");
        ServerLevel level = (ServerLevel) p.level();
        boolean sameWorld = dim.equals(level.dimension().identifier().toString());
        Vec3 last = LAST.put(p.getUUID(), p.position());
        boolean jumped = last != null && last.distanceTo(p.position()) > 6;   // a teleport, not flight
        if (p.isCreative() || p.isSpectator() || !sameWorld || jumped && p.getY() > level.getMinY()) {
            release(p);                                             // out by some other way: free
            DoorStillnessFx.freedOtherwise(p);
            return;
        }
        Vec3 exit = exitOf(p);
        if (exit != null && p.position().add(0, p.getBbHeight() / 2, 0).distanceTo(exit.add(0, 1, 0)) < EXIT_REACH) {
            escape(p);
            return;
        }
        int left = lost.getIntOr("left", 0) - 1;
        if (left <= 0) {
            breakHold(p);
            return;
        }
        lost.putInt("left", left);
        p.getPersistentData().put(LOST, lost);
        hold(p, false);
        p.fallDistance = 0;
        if (p.getY() < exit.y - 4 || p.getY() > level.getMinY() - 1.5) {
            // sank (something pushed them), or rose where no bedrock stops them (the End): back to the Door's height
            p.teleportTo(p.getX(), exit.y, p.getZ());
            LAST.put(p.getUUID(), p.position());
        }
        DoorStillnessFx.lostTick(level, p, exit, left);
    }

    @SubscribeEvent
    public static void onDoorStillnessPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer p && isLost(p)) {
            try {
                lostTick(p);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("Door stillness: the void tick failed; letting them go", e);
                release(p);
            }
        }
    }

    @SubscribeEvent
    public static void onDoorStillnessLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !isLost(p)) return;
        CompoundTag lost = p.getPersistentData().getCompoundOrEmpty(LOST);
        lost.putInt("left", LOST_SECONDS * 20);                     // back down there: a fresh minute
        p.getPersistentData().put(LOST, lost);
        hold(p, true);
        Vec3 exit = exitOf(p);
        DoorStillnessFx.arrived((ServerLevel) p.level(), p, exit);
        DoorStillnessFx.lostHud(p, exit, LOST_SECONDS * 20);
    }

    @SubscribeEvent
    public static void onDoorStillnessLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CLOCKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDoorStillnessRespawn(PlayerEvent.PlayerRespawnEvent event) {
        CLOCKS.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer p) {
            p.getPersistentData().remove(LOST);
            DoorStillnessFx.clearLost(p);
        }
    }

    @SubscribeEvent
    public static void onDoorStillnessDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            CLOCKS.remove(p.getUUID());
            if (isLost(p)) {
                p.getPersistentData().remove(LOST);
                DoorStillnessFx.clearLost(p);
            }
        }
    }

    @SubscribeEvent
    public static void onDoorStillnessDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        CLOCKS.remove(event.getEntity().getUUID());
    }

    /** The overlay message every stage of this uses (kept short: it shares the action bar). */
    static Component line(String text, ChatFormatting colour) {
        return Component.literal(text).withStyle(colour);
    }

    /** Sends the timer state to the client (DoorStillnessPacket). */
    static void send(ServerPlayer p, DoorStillnessPacket packet) {
        PacketHandler.sendToPlayer(packet, p);
    }
}
