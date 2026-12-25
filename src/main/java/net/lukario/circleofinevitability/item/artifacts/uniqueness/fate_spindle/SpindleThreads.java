package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.status.FateThreads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The threads of fate the spindle's bearer holds (part 2): the one purse every other part fills and spends. It is a thin
 * layer over status/FateThreads, so an Eternal Edict player's own abilities and the spindle work with the same threads.
 *
 *   int now = SpindleThreads.gather(player, foe, 1);          // up to 1 more; how many are held after it. Draws the thread
 *   SpindleThreads.count(player, foe);                        // 0 .. cap(player)
 *   int used = SpindleThreads.spend(player, foe, 2);          // up to 2; how many it took
 *   if (SpindleThreads.spendAll(player, foe, 5)) ...          // all 5 or none
 *   SpindleThreads.held(player);                              // the loaded creatures of this world they hold, most threads first
 *   SpindleThreads.onGathered((player, foe, gained) -> ...);  // once, in SpindleWiring: every real gain, whatever gathered it
 *
 * The cap: 5 threads of one creature sealed, 9 unsealed, half of it (rounded up) dormant. A bearer of the pathway whose own
 * cap is higher keeps that. When the spindle goes, whoever is not of the pathway lets go of everything; a sealed spindle and
 * a pathway bearer who put it away keep what their cap still allows.
 */
public final class SpindleThreads {
    /** How many threads of one creature the awake spindle holds. */
    public static final int CAP_SEALED = 5, CAP_UNSEALED = 9;

    /** The Sequence the pathway begins at: from here on its Beyonders hold threads of their own. */
    private static final int LOWEST_SEQUENCE = 9;

    /** 'gained': threads that were really added (never 0). */
    @FunctionalInterface
    public interface Gathered {
        void gathered(ServerPlayer player, LivingEntity foe, int gained);
    }

    private static final List<Gathered> GATHERED = new CopyOnWriteArrayList<>();
    private static boolean connected;

    private SpindleThreads() {}

    /** Joins it to FateThreads. SpindleWiring calls it; safe to call more than once. */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;
        FateThreads.addCapRule(who -> who instanceof Player player ? capOf(FateSpindle.power(player), FateSpindle.unsealed(player), FateSpindle.awake(player)) : 0);
        FateThreads.addListener((holder, foe, before, now) -> {
            if (now <= before || !(holder instanceof ServerPlayer player) || FateSpindle.power(player) <= 0) return;
            for (Gathered listener : GATHERED) {
                try {
                    listener.gathered(player, foe, now - before);
                } catch (RuntimeException e) {
                    CircleOfInevitability.LOGGER.error("The Fate Spindle: a part failed on a gathered thread", e);
                }
            }
        });
    }

    /** What the spindle alone can hold of one creature; 0 when it isn't there, so other rules decide. */
    static int capOf(float power, boolean unsealed, boolean awake) {
        if (power <= 0) return 0;
        int full = unsealed ? CAP_UNSEALED : CAP_SEALED;
        return awake ? full : (full + 1) / 2;
    }

    /** How many threads of one creature they can hold now: the spindle's hold, or their Pathway's own if that is more. */
    public static int cap(Player player) {
        return FateThreads.cap(player);
    }

    /** Takes up to 'amount' more threads of the foe and shows it. Returns how many are held now. Nothing without the spindle. */
    public static int gather(@Nullable ServerPlayer player, @Nullable LivingEntity foe, int amount) {
        if (player == null || foe == null || FateSpindle.power(player) <= 0) return count(player, foe);
        int before = FateThreads.count(player, foe), now = FateThreads.gather(player, foe, amount);
        if (now > before) FateSpindleFx.threadGathered(player, foe, now, cap(player));
        return now;
    }

    public static int count(@Nullable Player player, @Nullable LivingEntity foe) {
        return player == null || foe == null ? 0 : FateThreads.count(player, foe);
    }

    /** Uses up to 'amount' threads of the foe and shows it. Returns how many were used. */
    public static int spend(@Nullable ServerPlayer player, @Nullable LivingEntity foe, int amount) {
        if (player == null || foe == null) return 0;
        int used = FateThreads.spend(player, foe, amount);
        if (used > 0) FateSpindleFx.threadsSpent(player, foe, used);
        return used;
    }

    /** Uses exactly 'amount' threads, or none of them: false when fewer are held. */
    public static boolean spendAll(@Nullable ServerPlayer player, @Nullable LivingEntity foe, int amount) {
        return count(player, foe) >= amount && spend(player, foe, amount) == amount;
    }

    /** The loaded creatures of their world they hold threads of, most threads first. */
    public static List<LivingEntity> held(@Nullable ServerPlayer player) {
        return player != null && player.level() instanceof ServerLevel sl ? FateThreads.targets(player, sl) : List.of();
    }

    /** Once, in SpindleWiring: told of every thread a bearer gains, by the spindle or by their own Pathway. A full hold gains none. */
    public static void onGathered(Gathered listener) {
        GATHERED.add(listener);
    }

    // =========================
    // When the spindle stops working
    // =========================

    /** The spindle left them (put away, death, logout, another world): without the Pathway nothing holds the threads any more. */
    public static void gone(ServerPlayer player) {
        if (EternalEdict.isEternalEdict(player, LOWEST_SEQUENCE)) fit(player);
        else FateThreads.drop(player);
    }

    /** Lets go of what is past their cap now: sealed again, or the pathway's own smaller hold is left. */
    public static void fit(ServerPlayer player) {
        int most = cap(player);
        for (LivingEntity foe : held(player)) {
            int over = count(player, foe) - most;
            if (over > 0) FateThreads.spend(player, foe, over);
        }
    }
}
