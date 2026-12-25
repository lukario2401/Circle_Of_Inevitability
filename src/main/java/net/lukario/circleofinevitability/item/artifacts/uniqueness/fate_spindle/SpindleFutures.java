package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBorrowed;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * New Fate (part 7, unsealed): three futures, drawn from the twelve of the Pathway's A New Fate (EternalEdictPast has their gifts and
 * prices; one more there is one more here), and the bearer lives the one they pick for 2 minutes. Closing the list costs
 * nothing and shuffles nothing: the same three lie there until one is taken.
 *
 * It ends when the time is over, when the eye closes, or when the spindle is gone from them. Only its own: a new fate that the
 * Pathway gave them (3 minutes) is not the spindle's to take, and neither of the two can be lived beside the other: the later one counts.
 */
public final class SpindleFutures {
    static final String LIST = "fate_spindle_new_fate";

    private static final PlayerMap<EternalEdictBorrowed.Lived> LIVES = PlayerMap.untilLogout();

    private SpindleFutures() {}

    /** R: the three futures lie open. done: runs when one is taken. */
    static void open(ServerPlayer player, ServerLevel sl, Runnable done) {
        List<EternalEdictBorrowed.Future> futures = EternalEdictBorrowed.futures(player);
        if (futures.isEmpty()) {
            SpindleMusic.refuse(player, "No other future lies open to you.");
            return;
        }
        EternalEdictBorrowed.Future now = EternalEdictBorrowed.livesNow(player);
        AbilityList list = AbilityList.create(LIST).title("Three futures")
                .hint(now != null ? "In place of " + now.name() + ". Closing costs nothing" : "It is yours for " + lasts(player) / 20 + " seconds. Closing costs nothing");
        for (EternalEdictBorrowed.Future future : futures)
            list.row(future.icon(), future.name(), "a gift and a price").description("Gift: " + future.gift() + " Price: " + future.price());
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) take(p, futures.get(picks.getFirst()).id(), done);
        }).open(player);
        FateSpindleFx.threeFates(player);
    }

    /** How long this bearer lives one (ticks). */
    static int lasts(ServerPlayer player) {
        return Math.round(SpindleTuning.NEW_FATE_TICKS * FateSpindle.power(player));
    }

    /** They live this one from now on. False when the open spindle is no longer in their hand. */
    static boolean take(ServerPlayer player, String future, Runnable done) {
        if (!player.isAlive() || !FateSpindle.awake(player) || !FateSpindle.unsealed(player))
            return SpindleMusic.refuse(player, "It takes the open spindle in your hand to turn to another future.");
        int ticks = lasts(player);
        EternalEdictBorrowed.Lived lived = EternalEdictBorrowed.live(player, future, ticks, () -> {
            LIVES.remove(player);
            FateSpindleFx.newFateEnds(player);
        });
        if (lived == null) return SpindleMusic.refuse(player, "That future is gone.");
        LIVES.put(player, lived);
        FateSpindleFx.newFate(player, lived.id(), ticks);
        done.run();
        return true;
    }

    /** True while they live a future that the spindle gave them. */
    static boolean lives(ServerPlayer player) {
        EternalEdictBorrowed.Lived lived = LIVES.get(player);
        return lived != null && lived.goesOn();
    }

    /** The spindle's own future is over; one from elsewhere goes on. */
    static void end(ServerPlayer player) {
        EternalEdictBorrowed.end(LIVES.get(player));
    }
}
