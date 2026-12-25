package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The Hours of The Last Hourglass, and the fight they are counted in (part 3). The one place that knows which Hour it
 * is and how long a holder has fought each foe; every other part asks it.
 *
 *   if (Hours.atLeast(player, Hours.Hour.DUSK)) ...               // unsealed, in hand, and this fight has come that far
 *   Hours.onTurn((player, hour) -> ...);                          // once, in HourglassWiring: Noon, Dusk or Midnight has just begun
 *   Hours.onReset(player -> ...);                                 // the count begins anew: what an Hour or a long fight left must go
 *   int ticks = Hours.foughtFor(player, foe);                     // how long they have fought this one (sealed too)
 *   long ticks = Hours.fightTicks(player);                        // how long this fight has lasted (sealed too)
 *   Hours.engage(player, foe);                                    // a blow of your servant's counts as yours
 *
 * THE FIGHT. Kept for whoever carries the hourglass: sealed or not, in hand or dormant. It begins with a blow between them
 * and a foe (HourglassFoes.isFoe) no further than HOURS_REACH away: their blow, shot or ability hurts it, or its own
 * hurts them. Every blow after that keeps it going, and so does a mob that hunts them: they are its target, within
 * HOURS_HUNT_RANGE and in sight (or right beside them). A hunter alone begins no fight. These never count:
 *   - harm with nobody behind it (a fall, fire, poison) and what they do to themselves or their own side;
 *   - an animal that does not fight back;
 *   - SLOW HARM, a disease at work in someone's body (slowHarm): someone sick who crept away keeps no fight going.
 * Rot that has come to 100 lands as real strikes (status/Rot) and does count, but only within reach, and it soon kills.
 *
 * TIME runs only while the fight does. Once FIGHT_MEMORY_SECONDS have gone by since the last contact every count stands still
 * (a zombie killed in passing never brings Noon), and HOURS_FORGET_SECONDS after it the fight is over and all begins
 * anew. In between nothing goes back. Each foe has a count of its own that runs the same way and is lost
 * after FOE_FORGET_SECONDS without contact, or when the foe dies, unloads or changes worlds.
 *
 * THE HOURS are counted apart, by the sand: it runs only while the glass is unsealed and in hand. Unsealed in the
 * middle of a fight, it starts at Morning; dormant, it stands still and of(...) says MORNING, and back in hand it goes on
 * where it stood; sealed, it is gone. No bar and no countdown: a line of chat, and HourglassFx, at each turn.
 *
 * ENDS cleanly with LastHourglass.onEnd (ended below): death, logout, a new world, put away; sealing ends the Hours
 * alone. A death that is prevented ends nothing. Nothing is saved. Server only: on the client of(...) is always
 * MORNING and every count 0, so a look that needs the Hour is told by HourglassFx.hourTurns and hoursEnd.
 *
 * HourglassFoes.inFight / fightTicks are the shorter kind of fight (over FIGHT_MEMORY_SECONDS after the last blow, slow harm
 * included); inFight here lasts until the count begins anew. Tests: HoursGameTests (last_hourglass_hours_*).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Hours {

    /** Every so many ticks: does anyone hunt them. */
    private static final int LOOK_EVERY = 10;

    /** The four Hours of a fight, in order. */
    public enum Hour {
        MORNING, NOON, DUSK, MIDNIGHT;

        /** The tick of running sand it begins at. */
        public int start() {
            return switch (this) {
                case MORNING -> 0;
                case NOON -> HourglassTuning.NOON_AT * 20;
                case DUSK -> HourglassTuning.DUSK_AT * 20;
                case MIDNIGHT -> HourglassTuning.MIDNIGHT_AT * 20;
            };
        }

        /** This Hour or a later one. */
        public boolean atLeast(Hour hour) {
            return ordinal() >= hour.ordinal();
        }

        /** The Hour it is after this many ticks of running sand. */
        public static Hour at(int ticks) {
            Hour now = MORNING;
            for (Hour hour : values()) if (ticks >= hour.start()) now = hour;
            return now;
        }
    }

    /** Told when a new Hour begins. */
    @FunctionalInterface
    public interface TurnListener {
        void turned(ServerPlayer player, Hour hour);
    }

    /** One foe of a fight: how long it has been fought, and how long ago the last contact was. */
    private static final class Foe {
        final LivingEntity body;
        int ticks, calm;

        Foe(LivingEntity body) {
            this.body = body;
        }

        boolean gone(ServerPlayer player) {
            return !body.isAlive() || body.isRemoved() || body.level() != player.level() || calm >= HourglassTuning.FOE_FORGET_SECONDS * 20;
        }
    }

    /** One holder's fight. All its counts are ticks. */
    private static final class Fight {
        final ServerPlayer player;
        final Map<UUID, Foe> foes = new HashMap<>();
        int ticks, calm, sand;
        Hour hour = Hour.MORNING;

        Fight(ServerPlayer player) {
            this.player = player;
        }
    }

    private static final Map<UUID, Fight> FIGHTS = new HashMap<>();
    private static final List<TurnListener> TURNS = new CopyOnWriteArrayList<>();
    private static final List<Consumer<ServerPlayer>> RESETS = new CopyOnWriteArrayList<>();
    /** The game time of the last tick counted: while the game is frozen no time passes here either. */
    private static long counted = Long.MIN_VALUE;

    private Hours() {}

    // =========================
    // Listeners
    // =========================

    /**
     * Noon, Dusk or Midnight has just begun for this holder: called once for each in a fight, in order, on the server, when
     * of(player) already gives the new Hour. MORNING is never reported; onReset says that a count begins anew.
     */
    public static void onTurn(TurnListener listener) {
        TURNS.add(listener);
    }

    /** Takes a listener off again (a game test's own). */
    public static void offTurn(TurnListener listener) {
        TURNS.remove(listener);
    }

    /**
     * The holder's fight is over (sealed or not, whichever Hour it was), or the glass was sealed in one: called once, when
     * the counts are already back at nothing. The player may be dead, leaving, or in another world by now: clean up, do
     * not cast. Not called when the hourglass goes without a fight having begun: LastHourglass.onEnd is for that.
     */
    public static void onReset(Consumer<ServerPlayer> listener) {
        RESETS.add(listener);
    }

    /** Takes a listener off again (a game test's own). */
    public static void offReset(Consumer<ServerPlayer> listener) {
        RESETS.remove(listener);
    }

    // =========================
    // Reading
    // =========================

    /** The Hour of this player's fight. MORNING when the hourglass is sealed or not in hand, out of a fight, and on the client. */
    public static Hour of(@Nullable Player player) {
        Fight fight = fight(player);
        return fight != null && fight.hour != Hour.MORNING && sandRuns(player) ? fight.hour : Hour.MORNING;
    }

    /** True from the beginning of 'hour' on. Always true for MORNING, so ask LastHourglass.unsealed for what only needs that. */
    public static boolean atLeast(@Nullable Player player, Hour hour) {
        return of(player).atLeast(hour);
    }

    /** Ticks this player has been fighting that foe, 0 when they are not (any more). Counted while sealed or asleep too. */
    public static int foughtFor(@Nullable Player player, @Nullable LivingEntity foe) {
        Fight fight = fight(player);
        if (fight == null || foe == null) return 0;
        Foe one = fight.foes.get(foe.getUUID());
        return one == null || one.body != foe ? 0 : one.ticks;
    }

    /** Ticks this fight has lasted, the pauses in it not counted; 0 out of a fight. Counted while sealed or asleep too. */
    public static long fightTicks(@Nullable Player player) {
        Fight fight = fight(player);
        return fight == null ? 0 : fight.ticks;
    }

    /**
     * True from the first blow until HOURS_FORGET_SECONDS after the last contact, when the count begins anew. For "blows
     * are being traded now" ask HourglassFoes.inFight.
     */
    public static boolean inFight(@Nullable Player player) {
        return fight(player) != null;
    }

    /** Ticks since the last contact with a foe; Integer.MAX_VALUE out of a fight. */
    public static int calmFor(@Nullable Player player) {
        Fight fight = fight(player);
        return fight == null ? Integer.MAX_VALUE : fight.calm;
    }

    /** Every living foe they are fighting now, the one fought longest first. */
    public static List<LivingEntity> foes(@Nullable ServerPlayer player) {
        Fight fight = fight(player);
        if (fight == null) return List.of();
        List<Foe> now = new ArrayList<>(fight.foes.values());
        now.removeIf(foe -> foe.gone(player));
        now.sort(Comparator.comparingInt((Foe foe) -> foe.ticks).reversed());
        List<LivingEntity> bodies = new ArrayList<>();
        for (Foe foe : now) bodies.add(foe.body);
        return bodies;
    }

    // =========================
    // Writing
    // =========================

    /**
     * A contact between this holder and 'foe', as if a blow had landed: for a servant of theirs that strikes it, or a
     * power that hurts without damage. Nothing if they do not carry the hourglass or it is no foe or too far away.
     */
    public static void engage(ServerPlayer player, LivingEntity foe) {
        if (!HourglassFoes.isFoe(player, foe)) return;
        HourglassFoes.fought(player);
        contact(player, foe);
    }

    /** The hourglass stopped working for them (LastHourglass.onEnd, joined in HourglassWiring): the fight is forgotten, or only its Hours when it was sealed. */
    static void ended(ServerPlayer player, LastHourglass.End why) {
        if (why != LastHourglass.End.SEALED) {
            Fight any = FIGHTS.get(player.getUUID());
            if (any != null) end(any, player, why != LastHourglass.End.LOGOUT);
            return;
        }
        Fight fight = fight(player);
        if (fight == null || fight.sand == 0) return;
        boolean turned = fight.hour != Hour.MORNING;
        fight.sand = 0;
        fight.hour = Hour.MORNING;
        tellReset(player, turned);
    }

    /**
     * This much time passes at once in the holder's fight, and in that with each of their foes: Hours that begin on the way
     * turn one after another. Without a fight one begins. For game tests (and a power that makes time jump).
     */
    public static void skip(ServerPlayer player, int ticks) {
        if (ticks <= 0 || !takesPart(player)) return;
        Fight fight = begin(player);
        fight.calm = 0;
        fight.ticks += ticks;
        for (Foe foe : fight.foes.values()) foe.ticks += ticks;
        if (!sandRuns(player)) return;
        fight.sand += ticks;
        turn(fight);
    }

    /** As if there had been no contact for this many ticks more: the fight may end by it. For game tests. */
    static void rest(ServerPlayer player, int ticks) {
        Fight fight = fight(player);
        if (fight == null || ticks <= 0) return;
        fight.calm += ticks;
        for (Foe foe : fight.foes.values()) foe.calm += ticks;
        fight.foes.values().removeIf(foe -> foe.gone(player));
        if (fight.calm >= HourglassTuning.HOURS_FORGET_SECONDS * 20) end(fight, player, true);
    }

    // =========================
    // Internals
    // =========================

    private static @Nullable Fight fight(@Nullable Player player) {
        if (player == null || player.level().isClientSide()) return null;
        Fight fight = FIGHTS.get(player.getUUID());
        return fight != null && fight.player == player ? fight : null;       // never an old body's
    }

    /** The sand runs: unsealed and in hand. */
    private static boolean sandRuns(Player player) {
        return LastHourglass.unsealed(player) && LastHourglass.awake(player);
    }

    private static boolean takesPart(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && LastHourglass.carries(player);
    }

    private static Fight begin(ServerPlayer player) {
        Fight fight = FIGHTS.get(player.getUUID());
        if (fight != null && fight.player != player) {
            end(fight, player, true);
            fight = null;
        }
        if (fight == null) {
            fight = new Fight(player);
            FIGHTS.put(player.getUUID(), fight);
        }
        return fight;
    }

    private static void contact(ServerPlayer player, LivingEntity foe) {
        if (!foe.isAlive() || foe.isRemoved() || foe.level() != player.level()
                || foe.distanceToSqr(player) > HourglassTuning.HOURS_REACH * HourglassTuning.HOURS_REACH || !takesPart(player)) return;
        Fight fight = begin(player);
        fight.calm = 0;
        Foe one = fight.foes.get(foe.getUUID());
        if (one == null || one.body != foe || one.gone(player)) {
            one = new Foe(foe);
            fight.foes.put(foe.getUUID(), one);
        }
        one.calm = 0;
    }

    /** One tick of a fight. */
    private static void step(Fight fight, boolean look) {
        ServerPlayer player = fight.player;
        if (!player.isAlive() || player.isRemoved() || player.isSpectator()) {
            // the End's way home gives them a new body without a death: tell whoever is there now
            ServerPlayer now = player.level().getServer().getPlayerList().getPlayer(player.getUUID());
            end(fight, now == null ? player : now, now != null);
            return;
        }
        if (look) lookForHunters(player);
        fight.foes.values().removeIf(foe -> foe.gone(player));
        int active = HourglassTuning.FIGHT_MEMORY_SECONDS * 20;
        for (Foe foe : fight.foes.values()) {
            if (foe.calm < active) foe.ticks++;
            foe.calm++;
        }
        boolean runs = fight.calm < active;
        if (++fight.calm >= HourglassTuning.HOURS_FORGET_SECONDS * 20) {
            end(fight, player, true);
            return;
        }
        if (!runs) return;
        fight.ticks++;
        if (!sandRuns(player)) return;
        fight.sand++;
        turn(fight);
    }

    /** Lets every Hour begin that the sand has come to. */
    private static void turn(Fight fight) {
        Hour due = Hour.at(fight.sand);
        while (fight.hour != due && due.atLeast(fight.hour)) {
            Hour hour = Hour.values()[fight.hour.ordinal() + 1];
            fight.hour = hour;
            ServerPlayer player = fight.player;
            safely(() -> Spells.tell(player, line(hour)));
            safely(() -> HourglassFx.hourTurns(player, hour.ordinal()));
            for (TurnListener listener : TURNS) safely(() -> listener.turned(player, hour));
            if (FIGHTS.get(player.getUUID()) != fight || fight.hour != hour) return;       // a listener ended it
        }
    }

    private static Component line(Hour hour) {
        return switch (hour) {
            case MORNING -> Component.literal("Morning.").withStyle(ChatFormatting.GRAY);
            case NOON -> Component.literal("Noon. The sand runs.").withStyle(ChatFormatting.GOLD);
            case DUSK -> Component.literal("Dusk. The sand runs thin.").withStyle(ChatFormatting.RED);
            case MIDNIGHT -> Component.literal("Midnight. There is no turning it over.").withStyle(ChatFormatting.DARK_PURPLE);
        };
    }

    /** Forgets a fight and says so: to its looks (unless they are leaving) and to every onReset listener. */
    private static void end(Fight fight, ServerPlayer player, boolean stays) {
        if (!FIGHTS.remove(fight.player.getUUID(), fight)) return;
        tellReset(player, stays && fight.hour != Hour.MORNING);
    }

    private static void tellReset(ServerPlayer player, boolean looks) {
        if (looks) safely(() -> HourglassFx.hoursEnd(player));
        for (Consumer<ServerPlayer> listener : RESETS) safely(() -> listener.accept(player));
    }

    private static void safely(Runnable run) {
        try {
            run.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("A listener of the Hours failed", e);
        }
    }

    /**
     * Harm at work in the victim's own body rather than a blow: nothing struck it directly although someone is to blame
     * (the Strain, a Second Law disease), or it is its own direct cause.
     */
    static boolean slowHarm(DamageSource source, LivingEntity victim) {
        return source.getDirectEntity() == null || source.getDirectEntity() == victim;
    }

    /** Whoever hunts them, near and in sight, keeps the fight going. */
    private static void lookForHunters(ServerPlayer player) {
        double close = HourglassTuning.HOURS_HUNT_CLOSE;
        for (Mob mob : LoseTrack.chasing(player, HourglassTuning.HOURS_HUNT_RANGE)) {
            if (HourglassFoes.isFoe(player, mob) && (mob.distanceToSqr(player) <= close * close || mob.hasLineOfSight(player)))
                contact(player, mob);
        }
    }

    // =========================
    // Events
    // =========================

    // The server's tick, not the players' own: a game test's player has a connection that never ticks it.
    @SubscribeEvent
    public static void onHoursTick(TickEvent.ServerTickEvent.Post event) {
        long now = event.server().overworld().getGameTime();
        if (now == counted) return;
        counted = now;
        boolean look = now % LOOK_EVERY == 0;
        for (Fight fight : List.copyOf(FIGHTS.values()))
            if (FIGHTS.get(fight.player.getUUID()) == fight) step(fight, look);
    }

    /** After everyone who might stop the blow, where HourglassFoes listens too. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHoursBlow(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (victim.level().isClientSide() || !(source.getEntity() instanceof LivingEntity attacker) || attacker == victim
                || slowHarm(source, victim) || HourglassFoes.isSlowDeath(source, victim)) return;
        if (attacker instanceof ServerPlayer player && HourglassFoes.isFoe(player, victim)) contact(player, victim);
        if (victim instanceof ServerPlayer player && HourglassFoes.isFoe(player, attacker)) contact(player, attacker);
    }

    @SubscribeEvent
    public static void onHoursServerStops(ServerStoppingEvent event) {
        FIGHTS.clear();
        counted = Long.MIN_VALUE;
    }
}
