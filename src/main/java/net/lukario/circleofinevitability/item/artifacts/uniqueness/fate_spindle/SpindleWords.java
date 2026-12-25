package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.LatentFates;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Words of Fate (part 7): the bearer tells one creature how it ends. It freezes in fear for 5 seconds (half as long on a boss,
 * less on a player and on a stronger Sequence): no step, no jump, no blow, no teleport.
 *
 * Then the bearer is silent for 20 seconds. That is status/Silence, so no ability of any Pathway and no artifact answers them; and
 * it is the spindle's own rule as well (silenced), so whoever cannot be silenced, or has it lifted, still gets nothing from the
 * spindle until the time is over. It hangs on the player and not on the item: putting the spindle away, or a relog, changes nothing. Only
 * death ends it.
 *
 *   SpindleWords.silenced(player)          // the spindle does not answer them now
 *   SpindleWords.silenceLeft(player)       // ticks
 */
public final class SpindleWords {
    /** On the player: until when they are silent. */
    private static final String SILENCED = "circle_of_inevitability_fate_spindle_silenced";
    private static final String TIMER = "fate_spindle_silenced";

    private static final String[] WORDS = {"You were always going to stop here.", "I have read your last page.", "Your thread ends in my hand.",
            "You will not take another step.", "It has already happened to you.", "Look behind you. That is how it ends."};

    private SpindleWords() {}

    // =========================
    // Speaking
    // =========================

    /** R: the one they look at. */
    static boolean cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity foe = Spells.aimEnemy(player, sl, SpindleTuning.WORDS_RANGE);
        if (foe == null) return SpindleMusic.refuse(player, "Look at the creature whose fate you want to speak.");
        if (LatentFates.isImmune(player, foe, sl)) return SpindleMusic.refuse(player, "No words settle the fate of " + SpindleMusic.name(foe) + ".");
        return SpindleMusic.as(player, "words_of_fate", "Words of Fate", () -> {
            speak(player, foe, sl);
            return true;
        });
    }

    /** How long this one stands frozen (ticks). */
    static int holds(ServerPlayer player, LivingEntity foe) {
        return Spells.holdLength(foe, Math.max(1, Math.round(SpindleTuning.WORDS_HOLD * FateSpindle.power(player) * Executions.resisted(player, foe))));
    }

    static void speak(ServerPlayer player, LivingEntity foe, ServerLevel sl) {
        int ticks = holds(player, foe);
        SpokenWords.say(player, WORDS[player.getRandom().nextInt(WORDS.length)], SpindleMusic.SILVER, 60, 1.4f);
        FateSpindleFx.wordOfFate(player, foe, ticks);
        Root.apply(foe, ticks, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.TELEPORT);
        Fear.apply(foe, player, ticks);
        SpindleMusic.fights(player, foe);
        SpindleMusic.say(player, SpindleMusic.capital(SpindleMusic.name(foe)) + " knows how it ends.");
        silence(player, sl, SpindleTuning.WORDS_SILENCE);
    }

    // =========================
    // The silence after it
    // =========================

    /** No word and no power for so long. A longer silence that holds already stays. */
    static void silence(ServerPlayer player, ServerLevel sl, int ticks) {
        Silence.apply(player, ticks);
        Timers.extend(player, SILENCED, ticks);
        HudTimer.show(player, TIMER, "Silent", silenceLeft(player), SpindleMusic.SILVER);
        FateSpindleFx.silenced(player, ticks);
        Later.run(sl.getServer().overworld(), ticks + 1, () -> {
            if (player.isAlive() && !player.hasDisconnected() && !silenced(player)) FateSpindleFx.silenceEnds(player);
        });
    }

    /** They spoke, and the spindle does not answer them yet. */
    public static boolean silenced(@Nullable Player player) {
        return silenceLeft(player) > 0;
    }

    /** Ticks until it answers them again (0: it does). */
    public static int silenceLeft(@Nullable Player player) {
        return player == null ? 0 : Timers.left(player, SILENCED);
    }

    /** Why nothing answers them now, or null when it is not this silence. For R and for a locked item. */
    static @Nullable Component refusal(ServerPlayer player) {
        int left = silenceLeft(player);
        return left <= 0 ? null : Component.literal("You gave your voice for those words. " + CastCheck.seconds(left) + " s of silence left.").withStyle(ChatFormatting.GRAY);
    }

    /** Death ends it, and the body they come back in was never silent: its clock goes from the screen too. */
    static void died(ServerPlayer player) {
        HudTimer.hide(player, TIMER);
    }

    /** For tests: they can speak again. */
    static void forget(ServerPlayer player) {
        Timers.clear(player, SILENCED);
        Silence.lift(player);
        HudTimer.hide(player, TIMER);
    }
}
