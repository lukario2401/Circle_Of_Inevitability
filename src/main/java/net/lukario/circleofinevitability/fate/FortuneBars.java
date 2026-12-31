package net.lukario.circleofinevitability.fate;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CFortuneBarsPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Luck;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The four fate bars every living thing carries (players and mobs alike), shared by every ability:
 *
 *   LUCK        0..300   good fortune; spent by Fate rolls, filled by blessings, kills, crits, the Wheel of Fortune die
 *   HEX         0..300   ill fortune (the old "negative luck"); filled by curses, big hits taken, the die's bad rolls
 *   FORTUNE     0..100   good fortune in levels (status/GoodFortune): every second it may bring a good event, each
 *                        event uses some up; 10 is a lot, more is even better (luka 2026-12-19)
 *   MISFORTUNE  0..100   THE Misfortune curse itself, in levels (status/Misfortune reads its level from here): 10 is the
 *                        old top curse, very bad, more is even worse; each mishap uses some up (luka 2026-12-19)
 *
 * Luck and Hex are separate: both can be high at once, they do not cancel. status/Luck keeps the old signed view
 * (Luck.balance = LUCK - HEX) so older callers still work.
 *
 *   FortuneBars.get(e, Bar.LUCK)                 FortuneBars.fraction(e, Bar.HEX)      // 0..1 of its max
 *   FortuneBars.add(e, Bar.FORTUNE, 5)          // fills (fill modifiers apply); a negative amount takes away
 *   FortuneBars.spend(e, Bar.LUCK, 10)          // takes up to 10, returns what it took
 *   FortuneBars.set(e, Bar.HEX, 0)              FortuneBars.clear(e)
 *   FortuneBars.transfer(from, to, Bar.LUCK, 30) // moves it, Luck.resistance(to) cuts what arrives; returns what arrived
 *   FortuneBars.addListener((e, bar, before, after) -> { if (FortuneBars.crossed(before, after, 100)) ... });
 *   FortuneBars.onReach(Bar.FORTUNE, 100, e -> ...)  // shorthand for that
 *   FortuneBars.addFillModifier((e, bar, amount) -> multiplier)  // e.g. dormant die = 0.25, Luck >= 150 doubles Misfortune
 *   FortuneBars.addRule((e, bar, before, after) -> after)       // the last word on every change: 'before' keeps the bar where it is
 *   FortuneBars.snapshot(e) / restore(e, snapshot)
 *
 * Server owned and saved in the entity's persistent data; kept through death (PlayerEvent.Clone copies them, so a
 * LivingDeathEvent listener can still change them first). A player's own bars are sent to their client
 * (client/ClientFortuneBars) at most once a tick. Calls on the client side read the saved value and change nothing.
 *
 * The guide with examples: docs/SPELL_KIT.md, "Fortune bars".
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FortuneBars {

    public enum Bar {
        LUCK(300), HEX(300), FORTUNE(100), MISFORTUNE(100);

        public final double max;

        Bar(double max) {
            this.max = max;
        }

        /** The saved key (lower case name). */
        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Runs whenever a bar changes on the server. 'before' and 'after' are already clamped. */
    @FunctionalInterface
    public interface BarListener {
        void changed(LivingEntity entity, Bar bar, double before, double after);
    }

    /** Scales an amount being added to a bar (only additions, never spending, set or transfer). 1 = unchanged. */
    @FunctionalInterface
    public interface FillModifier {
        double multiplier(LivingEntity entity, Bar bar, double amount);
    }

    /** What a bar really becomes when something would change it: 'after' lets it happen, 'before' forbids it, anything between is a part of it. */
    @FunctionalInterface
    public interface Rule {
        double becomes(LivingEntity entity, Bar bar, double before, double after);
    }

    /** All four at once, for saving and putting back (a rewind, a Circle). */
    public record Snapshot(double luck, double hex, double fortune, double misfortune) {
        public static final Snapshot EMPTY = new Snapshot(0, 0, 0, 0);

        public double get(Bar bar) {
            return switch (bar) {
                case LUCK -> luck;
                case HEX -> hex;
                case FORTUNE -> fortune;
                case MISFORTUNE -> misfortune;
            };
        }
    }

    /** How much of the MISFORTUNE bar one Misfortune level is: 1 (the bar IS the curse, in levels). */
    public static double MISFORTUNE_PER_LEVEL = 1;
    /** Saved bars before 2026-12-19 held Fortune and Misfortune ten times larger (0..100 for ten levels). */
    static final String LEVELS = "levels";

    static final String TAG = "circle_of_inevitability_fortune_bars";
    /** Where status/Luck kept its one signed number before the bars (-100..100). Read once, then moved. */
    static final String OLD_BALANCE = "snake_luck_balance";

    private static final List<BarListener> LISTENERS = new ArrayList<>();
    private static final List<FillModifier> MODIFIERS = new ArrayList<>();
    private static final List<Rule> RULES = new ArrayList<>();
    private static final Set<UUID> DIRTY = new HashSet<>();

    private FortuneBars() {}

    // =========================
    // Reading
    // =========================

    public static double get(LivingEntity entity, Bar bar) {
        if (entity == null) return 0;
        CompoundTag tag = read(entity);
        double value = tag.getDoubleOr(bar.key(), 0d);
        return Double.isFinite(value) ? clamp(bar, value) : 0;
    }

    /** 0..1 of the bar's max. */
    public static double fraction(LivingEntity entity, Bar bar) {
        return get(entity, bar) / bar.max;
    }

    public static boolean has(LivingEntity entity, Bar bar, double amount) {
        return get(entity, bar) >= amount;
    }

    /** LUCK - HEX (-300..300): the old signed luck. */
    public static double net(LivingEntity entity) {
        return get(entity, Bar.LUCK) - get(entity, Bar.HEX);
    }

    public static Snapshot snapshot(LivingEntity entity) {
        return new Snapshot(get(entity, Bar.LUCK), get(entity, Bar.HEX), get(entity, Bar.FORTUNE), get(entity, Bar.MISFORTUNE));
    }

    // =========================
    // Changing (server only)
    // =========================

    /** Sets it (clamped to 0..max). Fires listeners when it changed. */
    public static void set(LivingEntity entity, Bar bar, double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("A fortune bar must be finite");
        if (entity == null || entity.level().isClientSide()) return;
        double before = get(entity, bar);
        double after = ruled(entity, bar, before, clamp(bar, value));
        if (after == before) return;
        CompoundTag tag = read(entity);
        tag.putDouble(bar.key(), after);
        entity.getPersistentData().put(TAG, tag);
        if (entity instanceof ServerPlayer player) DIRTY.add(player.getUUID());
        fire(entity, bar, before, after);
    }

    /**
     * Fills it by 'amount' after the fill modifiers (a negative amount takes away, without modifiers). Returns how much
     * it really changed (signed).
     */
    public static double add(LivingEntity entity, Bar bar, double amount) {
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("A fortune bar must be finite");
        if (entity == null || entity.level().isClientSide() || amount == 0) return 0;
        if (amount > 0) amount *= fillMultiplier(entity, bar, amount);
        return change(entity, bar, amount);
    }

    /** Adds exactly 'amount' (signed), no fill modifiers. Returns the real change. */
    public static double addExact(LivingEntity entity, Bar bar, double amount) {
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("A fortune bar must be finite");
        if (entity == null || entity.level().isClientSide() || amount == 0) return 0;
        return change(entity, bar, amount);
    }

    /** Takes up to 'amount' away (never below 0). Returns what it took (>= 0). */
    public static double spend(LivingEntity entity, Bar bar, double amount) {
        if (!Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Spend a finite amount, 0 or more");
        if (entity == null || entity.level().isClientSide() || amount == 0) return 0;
        return -change(entity, bar, -amount);
    }

    /** Takes exactly 'amount' if it has it all; otherwise takes nothing. */
    public static boolean trySpend(LivingEntity entity, Bar bar, double amount) {
        if (entity == null || entity.level().isClientSide() || !has(entity, bar, amount)) return false;
        spend(entity, bar, amount);
        return true;
    }

    /** All four to 0. */
    public static void clear(LivingEntity entity) {
        restore(entity, Snapshot.EMPTY);
    }

    public static void restore(LivingEntity entity, Snapshot snapshot) {
        if (entity == null || entity.level().isClientSide() || snapshot == null) return;
        for (Bar bar : Bar.values()) set(entity, bar, snapshot.get(bar));
    }

    /**
     * Sets LUCK - HEX to 'net' the way the old signed reserve did: the opposite bar is spent first, then the rest fills
     * the side it points to. Luck 30 Hex 0 set to -20 = Luck 0 Hex 20; Luck 50 Hex 50 set to 0 changes nothing.
     */
    public static void setNet(LivingEntity entity, double net) {
        if (!Double.isFinite(net)) throw new IllegalArgumentException("A fortune bar must be finite");
        if (entity == null || entity.level().isClientSide()) return;
        double[] bars = netTo(get(entity, Bar.LUCK), get(entity, Bar.HEX), net);
        set(entity, Bar.LUCK, bars[0]);
        set(entity, Bar.HEX, bars[1]);
    }

    // =========================
    // Moving between creatures
    // =========================

    /** What transfer would deliver now (>= 0), without moving anything. */
    public static double transferable(LivingEntity from, LivingEntity to, Bar bar, double amount) {
        if (from == null || to == null || from == to || from.level() != to.level() || from.level().isClientSide()) return 0;
        if (!Double.isFinite(amount) || amount <= 0) return 0;
        double had = get(from, bar), has = get(to, bar);
        double moved = received(had, has, bar.max, amount, Luck.resistance(to));
        // what a rule holds back on either side does not move
        return Math.max(0, Math.min(had - ruled(from, bar, had, had - moved), ruled(to, bar, has, has + moved) - has));
    }

    /**
     * Moves up to 'amount' of 'bar' from one creature to another. The target's Luck.resistance cuts what arrives, and
     * it never overfills; 'from' loses exactly what arrived. Returns what arrived (>= 0). No fill modifiers.
     */
    public static double transfer(LivingEntity from, LivingEntity to, Bar bar, double amount) {
        double moved = transferable(from, to, bar, amount);
        if (moved <= 0) return 0;
        change(from, bar, -moved);
        change(to, bar, moved);
        return moved;
    }

    // =========================
    // Hooks
    // =========================

    public static void addListener(BarListener listener) {
        LISTENERS.add(listener);
    }

    /** Runs 'then' each time 'bar' rises from below 'level' to 'level' or more. */
    public static void onReach(Bar bar, double level, Consumer<LivingEntity> then) {
        addListener((entity, changed, before, after) -> {
            if (changed == bar && crossed(before, after, level)) then.accept(entity);
        });
    }

    public static void addFillModifier(FillModifier modifier) {
        MODIFIERS.add(modifier);
    }

    /**
     * One more rule with the last word on every change of a bar, whoever makes it (fill, spend, set, transfer): a luck that cannot get better,
     * a bar that cannot fall below something. Once, in a static block. The dead are not asked about: what empties a bar at death works.
     */
    public static void addRule(Rule rule) {
        RULES.add(rule);
    }

    private static double ruled(LivingEntity entity, Bar bar, double before, double after) {
        if (after == before || !entity.isAlive()) return after;
        for (Rule rule : RULES) {
            try {
                after = clamp(bar, rule.becomes(entity, bar, before, after));
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A fortune bar rule failed", e);
            }
        }
        return after;
    }

    /** The product of every fill modifier for this addition (1 when none). */
    public static double fillMultiplier(LivingEntity entity, Bar bar, double amount) {
        double multiplier = 1;
        for (FillModifier modifier : MODIFIERS) {
            try {
                double m = modifier.multiplier(entity, bar, amount);
                if (Double.isFinite(m) && m >= 0) multiplier *= m;
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A fortune bar fill modifier failed", e);
            }
        }
        return multiplier;
    }

    /** True when a value rose from below 'level' to 'level' or more. */
    public static boolean crossed(double before, double after, double level) {
        return before < level && after >= level;
    }

    /** True when a value fell from 'level' or more to below it. */
    public static boolean fellBelow(double before, double after, double level) {
        return before >= level && after < level;
    }

    /** Sends a player's bars to their client now (normally done for you at the end of the tick). */
    public static void sync(ServerPlayer player) {
        DIRTY.remove(player.getUUID());
        Snapshot s = snapshot(player);
        PacketHandler.sendToPlayer(new CFortuneBarsPacket((float) s.luck(), (float) s.hex(), (float) s.fortune(), (float) s.misfortune()), player);
    }

    // =========================
    // Pure rules (tested without a world)
    // =========================

    public static double clamp(Bar bar, double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("A fortune bar must be finite");
        return Math.max(0, Math.min(bar.max, value));
    }

    /** What arrives: what the giver has (up to 'requested'), cut by 'resistance' (0..1], capped by the room left. */
    public static double received(double giverHas, double targetHas, double max, double requested, double resistance) {
        if (!Double.isFinite(requested) || !Double.isFinite(resistance) || resistance <= 0 || resistance > 1)
            throw new IllegalArgumentException("Invalid fortune transfer");
        if (requested <= 0 || giverHas <= 0) return 0;
        double room = Math.max(0, max - targetHas);
        return Math.min(room, Math.min(giverHas, requested) * resistance);
    }

    /** {luck, hex} after moving LUCK - HEX to 'net' (spending the opposite bar first). */
    public static double[] netTo(double luck, double hex, double net) {
        double limit = Bar.LUCK.max;
        net = Math.max(-limit, Math.min(limit, net));
        double delta = net - (luck - hex);
        if (delta > 0) {
            double fromHex = Math.min(hex, delta);
            hex -= fromHex;
            luck += delta - fromHex;
        } else if (delta < 0) {
            double fromLuck = Math.min(luck, -delta);
            luck -= fromLuck;
            hex += -delta - fromLuck;
        }
        return new double[]{Math.max(0, Math.min(limit, luck)), Math.max(0, Math.min(Bar.HEX.max, hex))};
    }

    // =========================
    // Internals
    // =========================

    /** Adds 'amount' (signed, clamped); returns the real change. */
    private static double change(LivingEntity entity, Bar bar, double amount) {
        double before = get(entity, bar);
        set(entity, bar, before + amount);
        return get(entity, bar) - before;
    }

    /** The saved bars, moving the old signed luck in the first time (positive -> LUCK, negative -> HEX). */
    private static CompoundTag read(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        if (data.contains(TAG)) {
            CompoundTag saved = data.getCompoundOrEmpty(TAG);
            if (!saved.contains(LEVELS) && !entity.level().isClientSide()) {      // older save: Fortune / Misfortune in tenths
                for (Bar bar : new Bar[]{Bar.FORTUNE, Bar.MISFORTUNE})
                    if (saved.contains(bar.key())) saved.putDouble(bar.key(), saved.getDoubleOr(bar.key(), 0d) / 10);
                saved.putBoolean(LEVELS, true);
                data.put(TAG, saved);
            }
            return saved;
        }
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(LEVELS, true);
        if (data.contains(OLD_BALANCE)) {
            double old = data.getDoubleOr(OLD_BALANCE, 0d);
            if (Double.isFinite(old)) {
                if (old > 0) tag.putDouble(Bar.LUCK.key(), Math.min(Bar.LUCK.max, old));
                if (old < 0) tag.putDouble(Bar.HEX.key(), Math.min(Bar.HEX.max, -old));
            }
            if (!entity.level().isClientSide()) {
                data.put(TAG, tag);
                data.remove(OLD_BALANCE);
            }
        }
        return tag;
    }

    private static void fire(LivingEntity entity, Bar bar, double before, double after) {
        for (BarListener listener : List.copyOf(LISTENERS)) {
            try {
                listener.changed(entity, bar, before, after);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A fortune bar listener failed", e);
            }
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onFortuneBarsPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && DIRTY.contains(player.getUUID())) sync(player);
    }

    /** Kept through death and the End portal. A death listener may already have changed them on the old body. */
    @SubscribeEvent
    public static void onFortuneBarsClone(PlayerEvent.Clone event) {
        CompoundTag data = event.getOriginal().getPersistentData();
        if (data.contains(TAG)) event.getEntity().getPersistentData().put(TAG, data.getCompoundOrEmpty(TAG).copy());
        else if (data.contains(OLD_BALANCE))
            event.getEntity().getPersistentData().putDouble(OLD_BALANCE, data.getDoubleOr(OLD_BALANCE, 0d));
    }

    @SubscribeEvent
    public static void onFortuneBarsLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onFortuneBarsRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onFortuneBarsDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onFortuneBarsLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DIRTY.remove(event.getEntity().getUUID());
    }
}
