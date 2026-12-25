package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What of The Fate Spindle's looks STAYS round a bearer (the three women, the small river, the laws hanging in the air, the Judge's
 * blade), told to every game that can see them. The one place of it on the server: SpindleLadies, SpindleRiver, SpindleEdictWords and
 * SpindleBladeLook each change their own part here, nothing else sends.
 *
 * Two packets. SpindleAroundPacket says how all of it stands: once a tick at the most and only when it changed, and to whoever
 * comes into sight of the bearer later. SpindleMomentPacket says that something happened to it just now (a thread taken, a piece
 * of work done, a law broken). How it all moves, sways and fades is worked out by each game (client/fate_spindle/SpindleBearers):
 * nothing is sent while nothing changes.
 *
 * It ends with the bearer's death, logout, another world, and clear(...). Only looks: a call with null, on the client, or for
 * somebody who can't be reached does nothing.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class SpindleAround {

    /** Laws that can hang over one bearer. */
    static final int SLOTS = 3;
    /** The river follows the bearer's look by itself; only a flow this far beside it (degrees) is told, and again when it turned so much. */
    private static final float BESIDE = 12, TURNED = 8;
    /** How often it is looked at what nobody calls for: daylight, a round that has been forgotten, a law whose time is over. */
    private static final int LOOKS_EVERY = 20;

    /** A law that hangs over them. number: no two are alike, so that the same slot spoken again is a new law. */
    private record Law(int number, String words, boolean everyone, float radius, long spoken, long until) {}

    private static final class State {
        final ServerPlayer player;
        boolean stands, river, blade, day, unseen, changed;
        int lead = -1, round, done, of = 1;
        float radius;
        /** NaN: it goes where they look. */
        float flow = Float.NaN;
        final Law[] laws = new Law[SLOTS];

        State(ServerPlayer player) {
            this.player = player;
            day = player.level().isBrightOutside();
            unseen = isUnseen(player);
        }

        boolean isEmpty() {
            for (Law law : laws) if (law != null) return false;
            return !stands && !river && !blade;
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();
    private static int numbers;

    private SpindleAround() {}

    /**
     * Walking away from a death that was none (False Death, Prepared Death, Eternal Life): nobody notices them and their body isn't drawn,
     * so three women behind them would give them away. A form of theirs hides the body too, but there everybody sees who it is.
     * (Concealment and invisibility every game knows by itself.)
     */
    private static boolean isUnseen(ServerPlayer player) {
        return HiddenBody.isHidden(player) && Unnoticed.isUnnoticed(player);
    }

    /** Theirs, made if there is none yet and make says so. Null: nothing to show. */
    private static @Nullable State state(@Nullable Player player, boolean make) {
        if (!(player instanceof ServerPlayer sp) || sp.level().isClientSide()) return null;
        State state = STATES.get(sp.getUUID());
        if (state != null && state.player != sp) state = null;                 // an old body's
        if (state != null || !make || sp.isSpectator()) return state;
        STATES.put(sp.getUUID(), state = new State(sp));
        return state;
    }

    // =========================
    // The women
    // =========================

    static void stand(Player player) {
        State state = state(player, true);
        if (state == null || state.stands) return;
        state.stands = state.changed = true;
    }

    static void leave(Player player) {
        State state = state(player, false);
        if (state == null || !state.stands) return;
        state.stands = false;
        state.lead = -1;
        state.round = state.done = 0;
        state.changed = true;
    }

    static void leads(Player player, int lady, int round) {
        State state = state(player, true);
        if (state == null || lady < 0 || lady > 2) return;
        if (state.stands && state.lead == lady && state.round == round && state.done == 0) return;
        state.stands = true;                                                // (whoever leads is there)
        state.lead = lady;
        state.round = Math.clamp(round, 0, 5);
        state.done = 0;
        state.changed = true;
    }

    static void works(Player player, int lady, int done, int of) {
        State state = state(player, false);
        if (state == null || !state.stands) return;
        if (state.done != done || state.of != Math.max(1, of)) {
            state.done = Math.max(0, done);
            state.of = Math.max(1, of);
            state.changed = true;
        }
        moment(state, SpindleMomentPacket.Kind.WORKS, null, lady);
    }

    static void roundTurns(Player player, int round) {
        State state = state(player, false);
        if (state == null || !state.stands) return;
        if (state.round != round) {
            state.round = Math.clamp(round, 0, 5);
            state.changed = true;
        }
        moment(state, SpindleMomentPacket.Kind.TURNS, null, round);
    }

    // =========================
    // The river
    // =========================

    static void river(Player player, double radius) {
        State state = state(player, true);
        if (state == null || state.river && state.radius == (float) radius) return;
        state.river = state.changed = true;
        state.radius = (float) Math.clamp(radius, 4, 48);
        state.flow = Float.NaN;
    }

    static void flow(Player player, @Nullable Vec3 flow) {
        State state = state(player, false);
        if (state == null || !state.river) return;
        float yaw = Float.NaN;
        if (flow != null && flow.horizontalDistanceSqr() > 1.0E-6) {
            float toward = (float) Math.toDegrees(Math.atan2(-flow.x, flow.z));
            if (apart(toward, player.getYRot()) > BESIDE) yaw = toward;
        }
        boolean same = Float.isNaN(yaw) ? Float.isNaN(state.flow) : !Float.isNaN(state.flow) && apart(yaw, state.flow) < TURNED;
        if (same) return;
        state.flow = yaw;
        state.changed = true;
    }

    private static float apart(float a, float b) {
        float d = Math.abs(a - b) % 360;
        return d > 180 ? 360 - d : d;
    }

    static void riverDoes(Player player, @Nullable Entity one, boolean heals) {
        State state = state(player, false);
        if (state != null && state.river && one != null) moment(state, heals ? SpindleMomentPacket.Kind.HEALS : SpindleMomentPacket.Kind.TAKES, one, 0);
    }

    static void riverEnds(Player player) {
        State state = state(player, false);
        if (state == null || !state.river) return;
        state.river = false;
        state.changed = true;
    }

    // =========================
    // The laws
    // =========================

    static void speaks(Player player, int slot, @Nullable String words, double radius, int ticks, boolean everyone) {
        State state = state(player, true);
        if (state == null || slot < 0 || slot >= SLOTS || words == null || words.isBlank() || ticks <= 0) return;
        long now = player.level().getGameTime();
        String said = words.strip();
        if (said.length() > SpindleAroundPacket.LONGEST) said = said.substring(0, SpindleAroundPacket.LONGEST - 3) + "...";
        state.laws[slot] = new Law(++numbers, said, everyone, (float) radius, now, now + ticks);
        state.changed = true;
    }

    static void lawEnds(Player player, int slot) {
        State state = state(player, false);
        if (state == null || slot < 0 || slot >= SLOTS || state.laws[slot] == null) return;
        state.laws[slot] = null;
        state.changed = true;
    }

    /** slot -1: nobody said which. */
    static void lawStrikes(Player player, int slot, @Nullable Entity breaker) {
        State state = state(player, false);
        if (state != null && breaker != null) moment(state, SpindleMomentPacket.Kind.STRUCK, breaker, slot);
    }

    // =========================
    // The blade
    // =========================

    static void blade(Player player, boolean on) {
        State state = state(player, on);
        if (state == null || state.blade == on) return;
        state.blade = on;
        state.changed = true;
    }

    static void bladeSwings(Player player) {
        State state = state(player, false);
        if (state != null && state.blade) moment(state, SpindleMomentPacket.Kind.SWINGS, null, 0);
    }

    // =========================
    // All of it
    // =========================

    /** Everything of theirs goes, at once: the games let it fade. */
    static void clear(@Nullable Player player) {
        if (player == null || player.level().isClientSide()) return;
        State state = STATES.remove(player.getUUID());
        if (state != null && player instanceof ServerPlayer sp) send(SpindleAroundPacket.nothing(player.getId()), sp);
    }

    private static void flush(State state) {
        state.changed = false;
        send(packet(state), state.player);
        if (state.isEmpty()) STATES.remove(state.player.getUUID(), state);
    }

    private static SpindleAroundPacket packet(State state) {
        long now = state.player.level().getGameTime();
        List<SpindleAroundPacket.Law> laws = new ArrayList<>(SLOTS);
        for (int slot = 0; slot < SLOTS; slot++) {
            Law law = state.laws[slot];
            if (law != null && law.until > now)
                laws.add(new SpindleAroundPacket.Law(law.number, slot, law.words, law.everyone, law.radius, (int) (now - law.spoken), (int) (law.until - now)));
        }
        return new SpindleAroundPacket(state.player.getId(), state.stands, state.river, state.blade, state.day, state.unseen, state.lead, state.round, state.done, state.of,
                state.radius, state.flow, laws);
    }

    /** Something happened to it: how it stands goes first, if that has changed. */
    private static void moment(State state, SpindleMomentPacket.Kind kind, @Nullable Entity one, int number) {
        if (state.changed) flush(state);
        send(new SpindleMomentPacket(state.player.getId(), kind, one == null ? -1 : one.getId(), number), state.player);
    }

    private static void send(Object packet, ServerPlayer player) {
        try {
            if (player.connection != null) PacketHandler.sendToTrackingAndSelf(packet, player);
        } catch (RuntimeException ignored) {
            // only a look: whoever can't be reached misses it
        }
    }

    @SubscribeEvent
    public static void onSpindleAroundTick(TickEvent.PlayerTickEvent.Post event) {
        if (STATES.isEmpty() || !(event.player() instanceof ServerPlayer player)) return;
        State state = state(player, false);
        if (state == null) return;
        if (player.isSpectator()) {
            clear(player);
            return;
        }
        if (state.unseen != isUnseen(player)) {
            state.unseen = !state.unseen;
            state.changed = true;
        }
        long now = player.level().getGameTime();
        if ((now + player.getId()) % LOOKS_EVERY == 0) {
            boolean day = player.level().isBrightOutside();
            if (day != state.day) {
                state.day = day;
                state.changed = true;
            }
            // a fight that is over takes the rounds, and nobody calls for that; a preview has no Turning behind it and keeps its own
            if (state.stands && Turning.leads(player) != null && Turning.round(player) < state.round) {
                state.round = Turning.round(player);
                state.changed = true;
            }
            for (int slot = 0; slot < SLOTS; slot++) {
                if (state.laws[slot] == null || state.laws[slot].until > now) continue;
                state.laws[slot] = null;                                    // (every game has seen it come undone by itself)
                state.changed = true;
            }
        }
        if (state.changed) flush(state);
    }

    /** Whoever comes into sight of a bearer finds it all standing. */
    @SubscribeEvent
    public static void onSpindleAroundSeen(PlayerEvent.StartTracking event) {
        if (STATES.isEmpty() || !(event.getEntity() instanceof ServerPlayer viewer) || !(event.getTarget() instanceof ServerPlayer bearer)) return;
        State state = state(bearer, false);
        if (state == null || state.isEmpty()) return;
        try {
            PacketHandler.sendToPlayer(packet(state), viewer);
        } catch (RuntimeException ignored) {
            // only a look
        }
    }

    /** After everyone who might save them. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSpindleAroundDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSpindleAroundWorld(PlayerEvent.PlayerChangedDimensionEvent event) {
        clear(event.getEntity());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSpindleAroundLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onSpindleAroundServerStops(ServerStoppingEvent event) {
        STATES.clear();
    }

    /** How it stands round them now, as a game that comes to see them is told. Null: nothing does. For tests. */
    static @Nullable SpindleAroundPacket of(Player player) {
        State state = state(player, false);
        return state == null || state.isEmpty() ? null : packet(state);
    }
}
