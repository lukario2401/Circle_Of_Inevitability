package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The Turning of The Fate Spindle (part 4): which of the three women leads behind the bearer. The one place that knows it;
 * every other part asks here.
 *
 *   Turning.Lady lady = Turning.leads(player);                 // null: sealed, or no spindle on them
 *   if (Turning.leads(player, Turning.Lady.WEAVER)) ...
 *   int round = Turning.round(player);                         // 0..5, full rounds done in this fight
 *   float gift = Turning.gift(player);                         // how strong her gift is now: power, 15% more for each round (0: nobody leads)
 *   Turning.onTurn((player, before, now, round) -> ...);       // once, in SpindleWiring: 'now' has just stepped forward (before: null the first time)
 *   Turning.onGone(player -> ...);                             // nobody leads any more: sealed, put away, death, logout, another world
 *   Turning.worked(player, Turning.Lady.GATHERER, 1);          // a piece of her work was done; nothing happens unless she leads
 *
 * WHO LEADS CHANGES ONLY BY WORK, never by a clock, and no bar or number shows it (luka's plan of 2026-12-25). The Gatherer
 * leads first. Her work done, the Weaver steps forward, then the Judge, then the Gatherer again:
 *
 *   GATHERER   9 threads gathered by any means    her gift: GathererRiver, a small River of Fate round the bearer
 *   WEAVER     5 weaves came true on foes         her gift: WeaverStitches, blows that sew
 *   JUDGE      3 judged                           her gift: JudgesHand, the blade for free
 *
 * What counts as work is seen to by those three classes for everything that goes through FateThreads, FateWeave, or
 * damage and death; only a power that gathers, weaves or judges by other means calls worked(...) itself. What is left over
 * when she is done does not count for the next one. Only what is done to foes counts (isWork), never to friends or cattle.
 *
 * A ROUND is full when the Judge steps back. Each makes every gift ROUND_STRONGER stronger, ROUNDS_MOST times at most,
 * until the fight ends: ROUNDS_KEPT_SECONDS without a blow to or from a foe, and without work. The end of a fight takes only the
 * rounds: whoever leads goes on leading, with what she has done, for that hangs on no clock.
 *
 * It is there while the spindle is unsealed and on them. Dormant, she leads all the same, at half strength (FateSpindle.power).
 * Server only: on the client leads(...) is always null, and looks are told by FateSpindleFx. Nothing is saved.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Turning {

    /** The three women, in the order in which they lead. */
    public enum Lady {
        /** She has no arms. */
        GATHERER("The Gatherer"),
        /** She has no eyes. */
        WEAVER("The Weaver"),
        /** She has no head. */
        JUDGE("The Judge");

        private final String title;

        Lady(String title) {
            this.title = title;
        }

        public String title() {
            return title;
        }

        /** Who leads after her. */
        public Lady next() {
            return values()[(ordinal() + 1) % values().length];
        }

        /** How much work she does before the next one leads. */
        public int work() {
            return switch (this) {
                case GATHERER -> SpindleTuning.GATHERER_WORK;
                case WEAVER -> SpindleTuning.WEAVER_WORK;
                case JUDGE -> SpindleTuning.JUDGE_WORK;
            };
        }
    }

    /** Told when a woman steps forward. */
    @FunctionalInterface
    public interface TurnListener {
        /** before: who led until now, null when the spindle has just been unsealed. round: full rounds done, 0..ROUNDS_MOST. */
        void turned(ServerPlayer player, @Nullable Lady before, Lady now, int round);
    }

    /** One bearer's. */
    private static final class Dance {
        final ServerPlayer player;
        Lady lady = Lady.GATHERER;
        float done;
        int round;
        long worked;                                            // game time of the last work

        Dance(ServerPlayer player) {
            this.player = player;
        }
    }

    private static final Map<UUID, Dance> DANCES = new HashMap<>();
    private static final List<TurnListener> TURNS = new CopyOnWriteArrayList<>();
    private static final List<Consumer<ServerPlayer>> GONE = new CopyOnWriteArrayList<>();

    private Turning() {}

    // =========================
    // Listeners
    // =========================

    /** A woman has just stepped forward: once each time, on the server, when leads(player) already names her. */
    public static void onTurn(TurnListener listener) {
        TURNS.add(listener);
    }

    /** Takes a listener off again (a game test's own). */
    public static void offTurn(TurnListener listener) {
        TURNS.remove(listener);
    }

    /** Nobody leads any more. The player may be dead, leaving or in another world by now: clean up, do not cast. */
    public static void onGone(Consumer<ServerPlayer> listener) {
        GONE.add(listener);
    }

    /** Takes a listener off again (a game test's own). */
    public static void offGone(Consumer<ServerPlayer> listener) {
        GONE.remove(listener);
    }

    // =========================
    // Asking
    // =========================

    /** Who leads behind this player. Null while the spindle is sealed or not on them, for the dead and spectators, and on the client. */
    public static @Nullable Lady leads(@Nullable Player player) {
        if (player == null || player.level().isClientSide() || !player.isAlive() || player.isSpectator() || !FateSpindle.unsealed(player)) return null;
        Dance dance = dance(player);
        return dance == null ? Lady.GATHERER : dance.lady;
    }

    /** True while it is this one who leads. */
    public static boolean leads(@Nullable Player player, Lady lady) {
        return leads(player) == lady;
    }

    /** Full rounds done in this fight, 0..ROUNDS_MOST. */
    public static int round(@Nullable Player player) {
        Dance dance = leads(player) == null ? null : dance(player);
        return dance == null ? 0 : dance.round;
    }

    /** How strong the leading woman's gift is: the spindle's power, ROUND_STRONGER more for each round. 0 when nobody leads. */
    public static float gift(@Nullable Player player) {
        return leads(player) == null ? 0 : FateSpindle.power(player) * (1 + SpindleTuning.ROUND_STRONGER * round(player));
    }

    /** What the leading woman has done of her work so far, 0..1. For looks and tests; it is never shown as a bar. */
    public static float done(@Nullable Player player) {
        Dance dance = leads(player) == null ? null : dance(player);
        return dance == null ? 0 : Math.clamp(dance.done / dance.lady.work(), 0, 1);
    }

    private static @Nullable Dance dance(@Nullable Player player) {
        Dance dance = player == null ? null : DANCES.get(player.getUUID());
        return dance != null && dance.player == player ? dance : null;      // never an old body's
    }

    // =========================
    // Working
    // =========================

    /**
     * 'amount' of this woman's work was done. Nothing happens unless she leads. When all of it is done the next one steps
     * forward at once. True when that happened.
     */
    public static boolean worked(ServerPlayer player, Lady lady, float amount) {
        if (amount <= 0 || leads(player) != lady) return false;
        Dance dance = begin(player);
        if (dance(player) != dance || dance.lady != lady) return false;        // a listener of begin ended or turned it
        dance.worked = player.level().getGameTime();
        dance.done += amount;
        if (dance.done < lady.work()) {
            safely(() -> FateSpindleFx.ladyWorks(player, lady.ordinal(), (int) dance.done, lady.work()));
            return false;
        }
        turn(dance);
        return true;
    }

    /** Whose threads, weaves and end count as work: a foe, dead or alive. Never a friend, nor an animal that has done nothing. */
    static boolean isWork(ServerPlayer player, LivingEntity on) {
        return Spells.isFoe(player, on) && !Spells.isFriend(player, on);
    }

    private static void turn(Dance dance) {
        Lady before = dance.lady;
        dance.lady = before.next();
        dance.done = 0;
        boolean full = before == Lady.JUDGE && dance.round < SpindleTuning.ROUNDS_MOST;
        if (full) dance.round++;
        tell(dance, before, dance.lady, dance.round);
        if (full && dance(dance.player) == dance) safely(() -> FateSpindleFx.roundTurns(dance.player, dance.round));
    }

    private static void tell(Dance dance, @Nullable Lady before, Lady now, int round) {
        ServerPlayer player = dance.player;
        safely(() -> player.sendOverlayMessage(Component.literal(now.title() + " steps forward.").withStyle(ChatFormatting.GRAY)));
        safely(() -> FateSpindleFx.ladyLeads(player, now.ordinal(), round));
        for (TurnListener listener : TURNS) {
            safely(() -> listener.turned(player, before, now, round));
            if (dance(player) != dance || dance.lady != now) return;        // a listener ended or turned it: the rest have heard of that
        }
    }

    /** Their Turning; where there was none the Gatherer steps forward. */
    private static Dance begin(ServerPlayer player) {
        Dance dance = dance(player);
        if (dance != null) return dance;
        if (DANCES.get(player.getUUID()) instanceof Dance old) gone(old, player);
        dance = new Dance(player);
        DANCES.put(player.getUUID(), dance);
        safely(() -> FateSpindleFx.ladiesStand(player));
        tell(dance, null, Lady.GATHERER, 0);
        return dance;
    }

    // =========================
    // Time and endings
    // =========================

    /** Once a second while the spindle is on them, sealed or not (TurningBoon). */
    static void second(ServerPlayer player) {
        if (leads(player) == null) {
            ended(player);
            return;
        }
        Dance dance = begin(player);
        if (dance.round > 0 && calm(dance)) dance.round = 0;
        GathererRiver.second(player);
    }

    /** The fight is over: no blow and no work for so long. */
    private static boolean calm(Dance dance) {
        long ticks = SpindleTuning.ROUNDS_KEPT_SECONDS * 20L;
        return SpindleFoes.sinceFight(dance.player) >= ticks && dance.player.level().getGameTime() - dance.worked >= ticks;
    }

    /** Sealed, put away, dead, gone, or in another world (FateSpindle.onEnd): the women leave, and nothing of it is kept. */
    static void ended(ServerPlayer player) {
        Dance dance = DANCES.get(player.getUUID());
        if (dance != null) gone(dance, player);
    }

    private static void gone(Dance dance, ServerPlayer player) {
        if (!DANCES.remove(player.getUUID(), dance)) return;
        safely(() -> FateSpindleFx.ladiesLeave(player));
        for (Consumer<ServerPlayer> listener : GONE) safely(() -> listener.accept(player));
    }

    /** She leads now, in this round, with nothing done yet. For game tests (and a power that makes one step forward). */
    static void set(ServerPlayer player, Lady lady, int round) {
        if (leads(player) == null) return;
        Dance dance = begin(player);
        Lady before = dance.lady;
        dance.lady = lady;
        dance.done = 0;
        dance.round = Math.clamp(round, 0, SpindleTuning.ROUNDS_MOST);
        dance.worked = player.level().getGameTime();
        if (before != lady) tell(dance, before, lady, dance.round);
    }

    /** As if nobody had done any of the work for so many ticks more. For game tests. */
    static void rest(ServerPlayer player, int ticks) {
        Dance dance = dance(player);
        if (dance != null) dance.worked -= ticks;
    }

    static void safely(Runnable run) {
        try {
            run.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("A listener of the Turning failed", e);
        }
    }

    @SubscribeEvent
    public static void onTurningServerStops(ServerStoppingEvent event) {
        DANCES.clear();
    }
}
