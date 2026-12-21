package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Feud;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistTuning.*;

/**
 * Brokering conflicts (system 4 of the Chaos Mist, part 8). The Broker strikes a "deal" between two creatures that
 * have nothing to do with each other, and they fight it out.
 *
 *   double-tap R on mob A      A is picked (it glows, you hear a low chime), the offer stands BROKER_PICK_SECONDS (5 s)
 *   double-tap R on mob B      the deal is struck: A and B fight each other, and only each other, for BROKER_SECONDS (20 s)
 *   double-tap R on nothing    with a pick waiting: the offer is withdrawn; else nothing happens and you are told so
 *
 * Price: free when both are guilty toward you (part 4's Guilt), otherwise BROKER_COST Gray (15), paid when the deal is
 * struck. A boss (Spells.isBoss) costs BROKER_BOSS_COST_TIMES as much and fights for BROKER_BOSS_TIME_SHARE of the time.
 * Carried rather than held (dormant): the fight lasts ChaosMist.power as long (half).
 *
 * Gray afterwards (times ChaosMist.rate): a deal kept to its end pays GRAY_PER_BROKERED (6); one that ends in a death pays
 * GRAY_PER_BROKERED + BROKER_GRAY_KILL, and the one left standing is marked guilty toward you (BROKER_KILLER_GUILT
 * stacks), so the next deal with it can be free; one where they ran apart pays BROKER_GRAY_APART. Nothing is paid back
 * and nothing paid out when you meddle (hit one of the two yourself: the deal is off), cancel it from the Ledger, stop
 * carrying the Mist, die, leave the world, or walk off further than BROKER_LEASH blocks from both.
 *
 * Who can be picked: any mob ChaosMistKeys aims at (BROKER_RANGE blocks, under the crosshair),
 * not a player, not your own side (Spells.isFriend: your pets, marionettes, summons), not a marionette, not one already
 * in a feud. The two must be within BROKER_APART blocks of each other; at most BROKER_MAX_ACTIVE deals at once.
 *
 * For the other parts:
 *   BrokeredConflicts.active(player)          the running deals (part 7's Ledger), oldest first
 *   BrokeredConflicts.of(entity)              the deal a mob is in, or null (part 9: lines between the two)
 *   BrokeredConflicts.pending(player)         the mob picked first and waiting for its partner, or null
 *   BrokeredConflicts.cancel(player, id)      the Ledger's cancel: a fair end, no Gray either way
 *   BrokeredConflicts.onStart(...) / onEnd(...) / onPick(...) / onFail(...)   listeners (sounds, lines, the ledger)
 *   BrokeredConflictsPacket                   what the holder's client knows (client/chaos_mist/ClientBrokeredConflicts)
 *
 * The fight itself is the shared helper status/Feud (built on Taunt): it also walks mobs that cannot fight (a cow) over
 * and makes them hit. Deals live in memory: a restart ends them without pay.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BrokeredConflicts {

    /** A deal struck between two creatures. 'free' when both were guilty; 'paid' the Gray it cost. */
    public record Conflict(UUID id, UUID owner, UUID a, UUID b, String aName, String bName, int aId, int bId,
                           long start, long end, boolean free, double paid, Feud feud) {
        /** Ticks it still runs. */
        public int ticksLeft() { return feud.ticksLeft(); }
        /** Ticks it was struck for. */
        public int length() { return (int) (end - start); }
        /** True if 'entity' is one of the two. */
        public boolean involves(Entity entity) { return entity.getUUID().equals(a) || entity.getUUID().equals(b); }
    }

    /** How a deal ended. Only KILLED, KEPT and APART pay Gray. */
    public enum Outcome {
        /** One of them killed the other. */ KILLED,
        /** It ran its full time. */ KEPT,
        /** They ran too far apart. */ APART,
        /** One of them was removed, unloaded or taken over by something else. */ GONE,
        /** The holder hit one of them. */ MEDDLED,
        /** Cancelled from the Ledger (a fair end). */ CANCELLED,
        /** The holder died, left the world or logged out, stopped carrying the Mist, or walked off. */ OWNER_LEFT;

        /** True for the endings that pay Gray. */
        public boolean pays() { return this == KILLED || this == KEPT || this == APART; }
    }

    /** Why a pick or a deal was refused. */
    public enum Fail {
        /** Nothing under the crosshair. */ NO_TARGET,
        /** A player (no AI to steer). */ PLAYER,
        /** Your own pet, marionette, summon or team mate. */ ALLY,
        /** Already in a deal or a feud, or a marionette. */ BUSY,
        /** The same mob twice. */ SAME,
        /** The first pick is gone (dead, unloaded, out of sight range). */ FIRST_GONE,
        /** The two are too far apart. */ TOO_FAR,
        /** BROKER_MAX_ACTIVE deals already running. */ TOO_MANY,
        /** Not enough Gray. */ NO_GRAY,
        /** The pick waited too long. */ EXPIRED,
        /** No Mist on them. */ NO_MIST,
        /** They could not be set on each other (Feud refused). */ REFUSED
    }

    @FunctionalInterface public interface PickListener { void picked(ServerPlayer player, Mob first); }
    @FunctionalInterface public interface StartListener { void started(ServerPlayer player, Conflict conflict); }
    @FunctionalInterface public interface EndListener {
        /** 'player' may be null (offline); 'survivor' only for KILLED; 'gray' what it paid (0 if nothing). */
        void ended(@Nullable ServerPlayer player, Conflict conflict, Outcome how, @Nullable LivingEntity survivor, double gray);
    }
    @FunctionalInterface public interface FailListener { void failed(ServerPlayer player, Fail why, @Nullable LivingEntity at); }

    private static final List<PickListener> PICKS = new CopyOnWriteArrayList<>();
    private static final List<StartListener> STARTS = new CopyOnWriteArrayList<>();
    private static final List<EndListener> ENDS = new CopyOnWriteArrayList<>();
    private static final List<FailListener> FAILS = new CopyOnWriteArrayList<>();

    /** The first pick waiting for its partner. */
    private record Pick(UUID mob, long at) {}

    private static final Map<UUID, Pick> PENDING =
            PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    /** Owner -> their running deals, oldest first. Ended by hand (they must be told, so no PlayerMap). */
    private static final Map<UUID, List<Conflict>> ACTIVE = new HashMap<>();

    private BrokeredConflicts() {}

    // =========================
    // Listeners
    // =========================

    public static void onPick(PickListener l) { PICKS.add(l); }
    public static void onStart(StartListener l) { STARTS.add(l); }
    public static void onEnd(EndListener l) { ENDS.add(l); }
    public static void onFail(FailListener l) { FAILS.add(l); }

    // =========================
    // R (from ChaosMistKeys)
    // =========================

    /**
     * Double-tap R on 'aimed' (ChaosMistKeys.Hooks.broker): with no pick waiting it becomes the first party; with one
     * waiting (within BROKER_PICK_SECONDS) it becomes the second and the deal is struck. True if a pick or a deal was made.
     */
    public static boolean onDoubleTap(ServerPlayer player, LivingEntity aimed) {
        if (!ChaosMist.carries(player)) return fail(player, Fail.NO_MIST, null);
        Mob first = pending(player);
        if (first == null) return pickFirst(player, aimed);
        if (aimed == first) return fail(player, Fail.SAME, aimed);
        return broker(player, first, aimed) != null;
    }

    /**
     * Double-tap R on nothing (ChaosMistKeys.Hooks.brokerNothing): a waiting pick is withdrawn. True if there was one
     * (false lets ChaosMistKeys tell the holder to look at a creature).
     */
    public static boolean withdraw(ServerPlayer player) {
        Mob first = pending(player);
        if (PENDING.remove(player.getUUID()) == null) return false;
        if (first != null) {
            first.removeEffect(MobEffects.GLOWING);
            say(player, "The offer to " + name(first) + " is withdrawn.");
            BrokerFx.withdrawn(player, first);
        } else say(player, "The offer is withdrawn.");
        sync(player);
        return true;
    }

    /** Picks 'mob' as the first party. False (and the holder is told why) if it cannot be picked. */
    public static boolean pickFirst(ServerPlayer player, LivingEntity target) {
        Fail why = refusal(player, target);
        if (why != null) return fail(player, why, target);
        if (count(player) >= BROKER_MAX_ACTIVE) return fail(player, Fail.TOO_MANY, target);
        Mob mob = (Mob) target;
        long now = player.level().getGameTime();
        Pick pick = new Pick(mob.getUUID(), now);
        PENDING.put(player.getUUID(), pick);
        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, pickTicks(), 0, false, false));
        boolean guilty = Guilt.isGuilty(mob, player);
        say(player, name(mob) + (guilty ? " (guilty)" : "") + " is listening. Double-tap R on another within "
                + BROKER_PICK_SECONDS + " s to strike a deal.");
        BrokerFx.picked(player, mob);
        for (PickListener l : PICKS) l.picked(player, mob);
        Later.run(player.level(), pickTicks() + 1, () -> {
            if (PENDING.remove(player.getUUID(), pick) && !player.isRemoved()) {
                Mob gone = player.level().getEntity(pick.mob()) instanceof Mob m ? m : null;
                fail(player, Fail.EXPIRED, gone);
                sync(player);
            }
        });
        sync(player);
        return true;
    }

    /**
     * Strikes a deal between 'first' and 'second' for the holder: checks, pays, sets them on each other. Null (and the
     * holder is told why) if it cannot be struck. Clears the waiting pick either way.
     */
    public static @Nullable Conflict broker(ServerPlayer player, LivingEntity first, LivingEntity second) {
        PENDING.remove(player.getUUID());
        if (!ChaosMist.carries(player)) return failNull(player, Fail.NO_MIST, null);
        if (first == second) return failNull(player, Fail.SAME, second);
        if (!first.isAlive() || first.isRemoved() || first.level() != player.level()) return failNull(player, Fail.FIRST_GONE, first);
        Fail whyFirst = refusal(player, first), whySecond = refusal(player, second);
        if (whyFirst != null) return failNull(player, whyFirst == Fail.NO_TARGET ? Fail.FIRST_GONE : whyFirst, first);
        if (whySecond != null) return failNull(player, whySecond, second);
        if (count(player) >= BROKER_MAX_ACTIVE) return failNull(player, Fail.TOO_MANY, second);
        if (first.distanceToSqr(second) > BROKER_APART * BROKER_APART) return failNull(player, Fail.TOO_FAR, second);

        Mob a = (Mob) first, b = (Mob) second;
        boolean free = isFree(player, a, b);
        double price = free ? 0 : price(a, b);
        if (price > 0 && !GrayBar.has(player, price)) {
            fail(player, Fail.NO_GRAY, second, "this deal costs " + fmt(price) + " Gray; you have "
                    + fmt(GrayBar.get(player)) + ". Two guilty ones deal for free.");
            sync(player);
            return null;
        }

        int ticks = length(player, a, b);
        UUID owner = player.getUUID();
        Conflict[] made = new Conflict[1];
        Feud feud = Feud.start(a, b, ticks, BROKER_APART, (f, how, winner) -> {
            if (made[0] != null) ended(owner, made[0], outcomeOf(how), winner);
        });
        if (feud == null) return failNull(player, Fail.REFUSED, second);
        if (price > 0) GrayBar.spend(player, price);
        long now = player.level().getGameTime();
        Conflict conflict = new Conflict(UUID.randomUUID(), owner, a.getUUID(), b.getUUID(), name(a), name(b), a.getId(),
                b.getId(), now, now + ticks, free, price, feud);
        made[0] = conflict;
        ACTIVE.computeIfAbsent(owner, k -> new ArrayList<>()).add(conflict);
        a.removeEffect(MobEffects.GLOWING);

        say(player, "Deal struck: " + conflict.aName() + " and " + conflict.bName() + " fight for " + ticks / 20 + " s"
                + (free ? " (both guilty: free)." : " (" + fmt(price) + " Gray)."));
        BrokerFx.struck(player, a, b);
        for (StartListener l : STARTS) l.started(player, conflict);
        sync(player);
        return conflict;
    }

    // =========================
    // Reading
    // =========================

    /** The holder's running deals, oldest first (a copy). */
    public static List<Conflict> active(Player player) {
        List<Conflict> list = ACTIVE.get(player.getUUID());
        return list == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(list));
    }

    /** How many deals the holder has running. */
    public static int count(Player player) {
        List<Conflict> list = ACTIVE.get(player.getUUID());
        return list == null ? 0 : list.size();
    }

    /** The deal 'entity' is in (any holder's), or null. */
    public static @Nullable Conflict of(@Nullable Entity entity) {
        if (entity == null) return null;
        for (List<Conflict> list : ACTIVE.values())
            for (Conflict c : list) if (c.involves(entity)) return c;
        return null;
    }

    /** The deal with this id, or null. */
    public static @Nullable Conflict byId(Player player, UUID id) {
        for (Conflict c : active(player)) if (c.id().equals(id)) return c;
        return null;
    }

    /** The mob the holder picked first and that waits for its partner (alive, same world), or null. */
    public static @Nullable Mob pending(ServerPlayer player) {
        Pick pick = PENDING.get(player.getUUID());
        if (pick == null) return null;
        if (player.level().getGameTime() - pick.at() > pickTicks()) {
            PENDING.remove(player.getUUID());
            return null;
        }
        return player.level().getEntity(pick.mob()) instanceof Mob mob && mob.isAlive() ? mob : null;
    }

    /** Ticks left for the waiting pick to find a partner (0: none waiting). */
    public static int pendingTicksLeft(ServerPlayer player) {
        Pick pick = PENDING.get(player.getUUID());
        return pick == null ? 0 : (int) Math.max(0, pickTicks() - (player.level().getGameTime() - pick.at()));
    }

    /**
     * The holder's deals as Gray Ledger lines (GrayLedger.addSource, part 7): "A vs B", what it cost and what it pays,
     * with its time. A waiting pick is listed too. No button: a deal lasts seconds, and cancel(...) is there for code.
     */
    public static List<GrayLedger.Line> ledgerLines(ServerPlayer player) {
        List<GrayLedger.Line> lines = new ArrayList<>();
        Mob first = pending(player);
        if (first != null)
            lines.add(GrayLedger.Line.of(GrayLedger.Section.CONFLICTS, "broker-pick", name(first) + " is listening",
                    "Double-tap R on another to strike the deal", pendingTicksLeft(player), pickTicks()));
        for (Conflict c : active(player)) {
            String cost = c.free() ? "Free (both guilty)" : "Paid " + fmt(c.paid()) + " Gray";
            String pays = "pays " + fmt(GRAY_PER_BROKERED) + " Gray kept, " + fmt(GRAY_PER_BROKERED + BROKER_GRAY_KILL)
                    + " for a kill; hitting either voids it";
            lines.add(GrayLedger.Line.of(GrayLedger.Section.CONFLICTS, "broker:" + c.id(), c.aName() + " vs " + c.bName(),
                    cost + " · " + pays, c.ticksLeft(), c.length()));
        }
        return lines;
    }

    /** True if a deal between these two would cost the holder nothing (both guilty toward them). */
    public static boolean isFree(Player player, LivingEntity a, LivingEntity b) {
        return Guilt.isGuilty(a, player) && Guilt.isGuilty(b, player);
    }

    /** What a deal between these two costs when it is not free: BROKER_COST, more with a boss in it. */
    public static double price(LivingEntity a, LivingEntity b) {
        boolean boss = Spells.isBoss(a) || Spells.isBoss(b);
        return BROKER_COST * (boss ? BROKER_BOSS_COST_TIMES : 1);
    }

    /** How long a deal between these two lasts for the holder (ticks). */
    public static int length(Player player, LivingEntity a, LivingEntity b) {
        double seconds = BROKER_SECONDS * ChaosMist.power(player);
        if (Spells.isBoss(a) || Spells.isBoss(b)) seconds *= BROKER_BOSS_TIME_SHARE;
        return Math.max(20, (int) Math.round(seconds * 20));
    }

    /** What it pays when it ends this way, before ChaosMist.rate. */
    public static double payout(Outcome how) {
        return switch (how) {
            case KILLED -> GRAY_PER_BROKERED + BROKER_GRAY_KILL;
            case KEPT -> GRAY_PER_BROKERED;
            case APART -> BROKER_GRAY_APART;
            default -> 0;
        };
    }

    /** Why 'target' cannot be a party to a deal of this holder's, or null if it can. */
    public static @Nullable Fail refusal(ServerPlayer player, @Nullable LivingEntity target) {
        if (target == null || !target.isAlive() || target.isRemoved()) return Fail.NO_TARGET;
        if (target instanceof Player) return Fail.PLAYER;
        if (!(target instanceof Mob mob)) return Fail.NO_TARGET;
        if (Spells.isFriend(player, mob)) return Fail.ALLY;
        if (Marionette.isMarionette(mob) || Feud.of(mob) != null || of(mob) != null) return Fail.BUSY;
        return null;
    }

    // =========================
    // Ending
    // =========================

    /** The Ledger's cancel: ends the deal now as a fair end (no Gray either way). False if there is no such deal. */
    public static boolean cancel(ServerPlayer player, UUID id) {
        Conflict c = byId(player, id);
        if (c == null) return false;
        end(c, Outcome.CANCELLED);
        return true;
    }

    /** Ends every deal of the holder's this way. */
    public static void endAll(Player player, Outcome how) {
        for (Conflict c : active(player)) end(c, how);
        PENDING.remove(player.getUUID());
    }

    /** Ends one deal this way (its feud ends; the listeners hear 'how'). */
    public static void end(Conflict conflict, Outcome how) {
        if (conflict.feud().over()) {
            ended(conflict.owner(), conflict, how, null);   // its feud ended without us hearing (should not happen)
            return;
        }
        OVERRIDE.put(conflict.id(), how);
        conflict.feud().end(Feud.End.CANCELLED);
    }

    /** A cancel from our own code carries the real reason through the feud's listener. */
    private static final Map<UUID, Outcome> OVERRIDE = new HashMap<>();

    private static Outcome outcomeOf(Feud.End how) {
        return switch (how) {
            case TIME -> Outcome.KEPT;
            case DIED -> Outcome.KILLED;
            case APART -> Outcome.APART;
            case GONE -> Outcome.GONE;
            case CANCELLED -> Outcome.CANCELLED;
        };
    }

    private static void ended(UUID owner, Conflict conflict, Outcome how, @Nullable LivingEntity winner) {
        Outcome real = OVERRIDE.remove(conflict.id());
        if (real != null) how = real;
        List<Conflict> list = ACTIVE.get(owner);
        if (list == null || !list.remove(conflict)) return;   // told once only
        if (list.isEmpty()) ACTIVE.remove(owner);
        if (how == Outcome.KILLED && winner == null) how = Outcome.KEPT;   // both died at once: kept, nobody to blame

        MinecraftServer server = conflict.feud().level().getServer();
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        double gray = 0;
        if (player != null && how.pays() && ChaosMist.carries(player)) {
            gray = GrayBar.add(player, payout(how));          // add() scales by ChaosMist.rate itself
        }
        if (player != null && how == Outcome.KILLED && winner != null && BROKER_KILLER_GUILT > 0)
            Guilt.mark(winner, player, BROKER_KILLER_GUILT);
        if (player != null) {
            say(player, endMessage(conflict, how, winner, gray));
            BrokerFx.ended(player, conflict, how, winner);
            sync(player);
        }
        for (EndListener l : ENDS) {
            try {
                l.ended(player, conflict, how, winner, gray);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A brokered conflict's end listener failed", e);
            }
        }
    }

    private static String endMessage(Conflict c, Outcome how, @Nullable LivingEntity winner, double gray) {
        String pair = c.aName() + " and " + c.bName();
        String pay = gray > 0 ? " +" + fmt(gray) + " Gray." : "";
        return switch (how) {
            case KILLED -> "Deal closed: " + (winner == null ? "one" : name(winner)) + " won the fight between " + pair
                    + "." + pay + (BROKER_KILLER_GUILT > 0 && winner != null ? " The winner is guilty." : "");
            case KEPT -> "Deal kept: " + pair + " fought it out." + pay;
            case APART -> "Deal lapsed: " + pair + " drifted apart." + pay;
            case GONE -> "Deal void: " + pair + " can no longer fight.";
            case MEDDLED -> "You meddled in the deal between " + pair + ". It is off, and nothing is paid.";
            case CANCELLED -> "Deal between " + pair + " cancelled.";
            case OWNER_LEFT -> "The deal between " + pair + " fell apart without its broker.";
        };
    }

    // =========================
    // Internals
    // =========================

    private static int pickTicks() {
        return Math.max(1, BROKER_PICK_SECONDS * 20);
    }

    private static boolean fail(ServerPlayer player, Fail why, @Nullable LivingEntity at) {
        String text = switch (why) {
            case NO_TARGET -> "no one to deal with there.";
            case PLAYER -> "players make their own deals.";
            case ALLY -> "" + (at == null ? "they are" : name(at) + " is") + " on your side.";
            case BUSY -> "" + (at == null ? "it" : name(at)) + " is already bound to a deal.";
            case SAME -> "a deal needs two parties. Double-tap R on another.";
            case FIRST_GONE -> "the first party is gone.";
            case TOO_FAR -> "the two are too far apart (" + (int) BROKER_APART + " blocks at most).";
            case TOO_MANY -> "" + BROKER_MAX_ACTIVE + " deals are running already.";
            case NO_GRAY -> "not enough Gray (" + fmt(BROKER_COST) + " a deal; you have " + fmt(GrayBar.get(player)) + ").";
            case EXPIRED -> "" + (at == null ? "the offer" : name(at) + " stopped listening") + ". No deal.";
            case NO_MIST -> "the Mist Sphere is not on you.";
            case REFUSED -> "they will not fight each other.";
        };
        return fail(player, why, at, text);
    }

    private static boolean fail(ServerPlayer player, Fail why, @Nullable LivingEntity at, String text) {
        say(player, text);
        BrokerFx.failed(player, at);
        for (FailListener l : FAILS) l.failed(player, why, at);
        return false;
    }

    private static @Nullable Conflict failNull(ServerPlayer player, Fail why, @Nullable LivingEntity at) {
        fail(player, why, at);
        sync(player);
        return null;
    }

    private static void say(ServerPlayer player, String text) {
        ChaosMistKeys.say(player, text);
    }

    static String name(LivingEntity e) {
        return e.getDisplayName().getString();
    }

    private static String fmt(double v) {
        return Math.abs(v - Math.rint(v)) < 1e-6 ? String.valueOf((long) Math.rint(v)) : String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    /** Tells the holder's client what it needs to draw (BrokeredConflictsPacket), and an open Ledger the news. */
    static void sync(ServerPlayer player) {
        BrokeredConflictsPacket.send(player);
        GrayLedger.changed(player);
    }

    // =========================
    // Events
    // =========================

    /** The holder hitting one of their own parties is meddling: the deal is off. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBrokerDamage(LivingDamageEvent event) {
        if (ACTIVE.isEmpty()) return;
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (event.getAmount() <= 0) return;
        for (Conflict c : active(player)) if (c.involves(victim)) end(c, Outcome.MEDDLED);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBrokerOwnerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !ACTIVE.isEmpty()) endAll(player, Outcome.OWNER_LEFT);
    }

    @SubscribeEvent
    public static void onBrokerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        endAll(event.getEntity(), Outcome.OWNER_LEFT);
    }

    @SubscribeEvent
    public static void onBrokerChangeWorld(PlayerEvent.PlayerChangedDimensionEvent event) {
        endAll(event.getEntity(), Outcome.OWNER_LEFT);
    }

    /** Twice a second: deals of a holder who put the Mist away or walked off end; the client hears the times. */
    @SubscribeEvent
    public static void onBrokerServerTick(TickEvent.ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        MinecraftServer server = event.server();
        if (server.getTickCount() % 10 != 0) return;
        for (UUID owner : new ArrayList<>(ACTIVE.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(owner);
            List<Conflict> list = ACTIVE.get(owner);
            if (list == null) continue;
            if (player == null) {
                for (Conflict c : new ArrayList<>(list)) end(c, Outcome.OWNER_LEFT);
                continue;
            }
            if (!ChaosMist.carries(player)) {
                endAll(player, Outcome.OWNER_LEFT);
                continue;
            }
            for (Conflict c : new ArrayList<>(list)) {
                Mob a = c.feud().mobA(), b = c.feud().mobB();
                if (a == null || b == null) continue;                       // the feud ends it on its next tick
                double leash = BROKER_LEASH * BROKER_LEASH;
                if (player.level() != a.level() || player.distanceToSqr(a) > leash && player.distanceToSqr(b) > leash)
                    end(c, Outcome.OWNER_LEFT);
            }
            if (server.getTickCount() % 20 == 0) sync(player);
        }
    }
}
