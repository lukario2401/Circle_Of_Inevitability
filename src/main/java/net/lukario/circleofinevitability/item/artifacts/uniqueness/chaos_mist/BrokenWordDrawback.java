package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Broken Word (a downside of the Words of Order, round 2 part C, default chosen without asking): a Broker who
 * breaks a deal loses the weight of their word. A Breach (Contracts.onBroken: you struck a mob you had a deal with)
 * silences every Word of Order for BROKEN_WORD_SECONDS; a second breach while silenced starts the minute over. Kept in
 * the sphere's saved state, so a relog does not lift it. Its tooltip line shows once it first happens to you.
 */
public final class BrokenWordDrawback implements UniquenessDrawback {

    static final String UNTIL = "words_broken_until";

    private static boolean connected;

    static synchronized void connect() {
        if (connected) return;
        connected = true;
        Contracts.onBroken((player, contract) -> breakWord(player));
    }

    /** The Words fall silent for BROKEN_WORD_SECONDS from now. */
    public static void breakWord(ServerPlayer player) {
        WordsOfOrder.state(player).putLong(UNTIL, player.level().getGameTime() + ChaosMistTuning.BROKEN_WORD_SECONDS * 20L);
        ChaosMistKeys.say(player, "You broke your word: the Words of Order fall silent for "
                + ChaosMistTuning.BROKEN_WORD_SECONDS + " seconds.");
        ChaosMistWiring.reveal(player, BrokenWordDrawback.class);
    }

    /** True while the Broken Word is on the player. */
    public static boolean silenced(ServerPlayer player) {
        return ticksLeft(player) > 0;
    }

    public static int ticksLeft(ServerPlayer player) {
        return (int) Math.max(0L, WordsOfOrder.state(player).getLongOr(UNTIL, 0L) - player.level().getGameTime());
    }

    /** Lifts it (tests). */
    public static void mend(ServerPlayer player) {
        WordsOfOrder.state(player).remove(UNTIL);
    }

    @Override
    public Component describe() {
        return Component.literal("Broken Word: break a deal and your Words of Order fall silent for "
                + ChaosMistTuning.BROKEN_WORD_SECONDS + " seconds.");
    }
}
