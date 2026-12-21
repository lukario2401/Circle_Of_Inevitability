package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The Mist Sphere's Gray bar, 0 to ChaosMistTuning.GRAY_MAX (100), one per player. It is the sphere's meter: deals,
 * deals kept, Accusations and brokered fights fill it; the Vortex and paid brokering spend it.
 *
 *   GrayBar.get(p)                  GrayBar.fraction(p)          // 0..1     GrayBar.full(p)
 *   GrayBar.add(p, 4)               // fills, scaled by ChaosMist.rate (1 held, 0.25 carried, 0 without the sphere);
 *                                   // resets the idle clock; returns what really went in
 *   GrayBar.addExact(p, 4)          // no rate, still resets the idle clock (a negative amount takes away)
 *   GrayBar.spend(p, 15)            // takes up to 15, returns what it took        GrayBar.trySpend(p, 100): all or nothing
 *   GrayBar.set(p, 0)
 *   GrayBar.addListener((p, before, after) -> { if (GrayBar.crossed(before, after, 100)) ... })
 *   GrayBar.onReach(100, p -> ...)
 *
 * Idle drain: after ChaosMistTuning.GRAY_IDLE_AFTER_SECONDS with nothing gained it loses GRAY_DRAIN_AMOUNT every
 * GRAY_DRAIN_EVERY_SECONDS (1 per 30 s by default), sphere on you or not.
 *
 * Server owned, saved in the player's persisted data (SealedArtifactItem.state(player, "chaos_mist")), so it survives
 * death and relog. The player's own value is sent to their client (ChaosMistGrayPacket, client/chaos_mist/ClientGrayBar)
 * at most once a tick after it changed, and on login, respawn and dimension change. Calls on the client do nothing.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GrayBar {

    /** Keys in the sphere's saved state. */
    static final String GRAY = "gray", LAST_GAIN = "gray_last_gain", LAST_DRAIN = "gray_last_drain";

    /** Runs whenever the bar changes on the server. 'before' and 'after' are already clamped. */
    @FunctionalInterface
    public interface Listener {
        void changed(ServerPlayer player, double before, double after);
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static final Set<UUID> DIRTY = new HashSet<>();

    private GrayBar() {}

    // =========================
    // Reading
    // =========================

    public static double max() {
        return Math.max(1, ChaosMistTuning.GRAY_MAX);
    }

    public static double get(ServerPlayer player) {
        if (player == null) return 0;
        double value = state(player).getDoubleOr(GRAY, 0d);
        return Double.isFinite(value) ? clamp(value) : 0;
    }

    /** 0..1 of the top. */
    public static double fraction(ServerPlayer player) {
        return get(player) / max();
    }

    public static boolean has(ServerPlayer player, double amount) {
        return get(player) >= amount;
    }

    /** True at the top (what the Vortex needs). */
    public static boolean full(ServerPlayer player) {
        return get(player) >= max();
    }

    // =========================
    // Changing (server only)
    // =========================

    /** Sets it (clamped). Fires the listeners when it changed. Does not touch the idle clock. */
    public static void set(ServerPlayer player, double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("The Gray bar must be finite");
        if (player == null || player.level().isClientSide()) return;
        double before = get(player), after = clamp(value);
        if (after == before) return;
        state(player).putDouble(GRAY, after);
        DIRTY.add(player.getUUID());
        for (Listener listener : LISTENERS) {
            try {
                listener.changed(player, before, after);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A Gray bar listener failed", e);
            }
        }
    }

    /**
     * Fills it by 'amount' times ChaosMist.rate(player) (nothing without the sphere on them) and resets the idle
     * clock. Returns what really went in. A negative amount does nothing (use spend).
     */
    public static double add(ServerPlayer player, double amount) {
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("The Gray bar must be finite");
        if (player == null || player.level().isClientSide() || amount <= 0) return 0;
        double scaled = amount * ChaosMist.rate(player);
        if (scaled <= 0) return 0;
        return addExact(player, scaled);
    }

    /** Adds exactly 'amount' (signed), no rate. A gain resets the idle clock. Returns the real change. */
    public static double addExact(ServerPlayer player, double amount) {
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("The Gray bar must be finite");
        if (player == null || player.level().isClientSide() || amount == 0) return 0;
        if (amount > 0) state(player).putLong(LAST_GAIN, player.level().getGameTime());
        double before = get(player);
        set(player, before + amount);
        return get(player) - before;
    }

    /** Takes up to 'amount' (never below 0). Returns what it took (>= 0). */
    public static double spend(ServerPlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0) throw new IllegalArgumentException("Spend a finite amount, 0 or more");
        if (player == null || player.level().isClientSide() || amount == 0) return 0;
        double before = get(player);
        set(player, before - amount);
        return before - get(player);
    }

    /** Takes exactly 'amount' if it is all there; otherwise takes nothing and returns false. */
    public static boolean trySpend(ServerPlayer player, double amount) {
        if (player == null || player.level().isClientSide() || !has(player, amount)) return false;
        spend(player, amount);
        return true;
    }

    // =========================
    // Hooks
    // =========================

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    /** Runs 'then' each time the bar rises from below 'level' to 'level' or more. */
    public static void onReach(double level, Consumer<ServerPlayer> then) {
        addListener((player, before, after) -> {
            if (crossed(before, after, level)) then.accept(player);
        });
    }

    /** True when a value rose from below 'level' to 'level' or more. */
    public static boolean crossed(double before, double after, double level) {
        return before < level && after >= level;
    }

    /** Ticks since the last gain (Long.MAX_VALUE if never). */
    public static long idleTicks(ServerPlayer player) {
        CompoundTag state = state(player);
        if (!state.contains(LAST_GAIN)) return Long.MAX_VALUE;
        return Math.max(0, player.level().getGameTime() - state.getLongOr(LAST_GAIN, 0L));
    }

    // =========================
    // Pure rules (tested without a world)
    // =========================

    public static double clamp(double value) {
        return Math.max(0, Math.min(max(), value));
    }

    /**
     * How much one idle check takes: GRAY_DRAIN_AMOUNT once the bar has been idle long enough and the last drain was at
     * least GRAY_DRAIN_EVERY_SECONDS ago, else 0. Ticks in, Gray out.
     */
    public static double drainDue(double gray, long idleTicks, long sinceLastDrainTicks) {
        if (gray <= 0) return 0;
        if (idleTicks < ChaosMistTuning.GRAY_IDLE_AFTER_SECONDS * 20L) return 0;
        if (sinceLastDrainTicks < ChaosMistTuning.GRAY_DRAIN_EVERY_SECONDS * 20L) return 0;
        return Math.min(gray, Math.max(0, ChaosMistTuning.GRAY_DRAIN_AMOUNT));
    }

    // =========================
    // Sync
    // =========================

    /** Sends the value to the player's own client now (normally done for you at the end of the tick). */
    public static void sync(ServerPlayer player) {
        DIRTY.remove(player.getUUID());
        if (player.connection != null) PacketHandler.sendToPlayer(new ChaosMistGrayPacket((float) get(player)), player);
    }

    /** Sends it only if it changed since the last send. */
    public static void syncIfDirty(ServerPlayer player) {
        if (DIRTY.contains(player.getUUID())) sync(player);
    }

    // =========================
    // Internals
    // =========================

    private static CompoundTag state(ServerPlayer player) {
        return SealedArtifactItem.state(player, ChaosMist.ID);
    }

    /** One idle check (every second): drains when due. Package-private for tests. */
    static void idleCheck(ServerPlayer player) {
        double gray = get(player);
        if (gray <= 0) return;
        CompoundTag state = state(player);
        long now = player.level().getGameTime();
        long sinceDrain = state.contains(LAST_DRAIN) ? now - state.getLongOr(LAST_DRAIN, 0L) : Long.MAX_VALUE;
        double take = drainDue(gray, idleTicks(player), sinceDrain);
        if (take <= 0) return;
        state.putLong(LAST_DRAIN, now);
        spend(player, take);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onGrayBarPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player)) return;
        if ((player.tickCount + player.getId()) % 20 == 0) idleCheck(player);
        if (DIRTY.contains(player.getUUID())) sync(player);
    }

    @SubscribeEvent
    public static void onGrayBarLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onGrayBarRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onGrayBarDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onGrayBarLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DIRTY.remove(event.getEntity().getUUID());
    }
}
