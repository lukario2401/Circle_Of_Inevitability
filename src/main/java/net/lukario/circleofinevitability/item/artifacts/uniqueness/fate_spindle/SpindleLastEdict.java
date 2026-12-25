package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement.End;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictVoice;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * The Last Edict of The Fate Spindle (part 8, unsealed, on R): the end of one creature is named, and after 30 seconds it comes. It is
 * the Eternal Edict of the Pathway spoken with another voice (EternalEdictVoice): the lists, the choice of an end, the timers, the word to a player
 * whose end is named, the waiting for one who can't be found and the looks are the Pathway's own. Different here:
 *
 *   - whoever is named must be held by LAST_EDICT_THREADS threads, and those are the price: they are used up when the end is named
 *   - it can be spoken once in LAST_EDICT_EVERY_SECONDS (saved: a relog and a death do not shorten it, and taking it back gives nothing back)
 *   - it dies: combat/Executions.end. A boss loses LAST_EDICT_BOSS_SHARE of its health and never its last point; a player can still be saved
 *   - it sleeps, leaves or serves half again as long for a Beyonder of the Pathway, and less long the higher its Sequence stands above theirs
 *   - besides their death and their word, the spindle being sealed or put away and their leaving the world undo it
 *
 * Nobody is held by this and the Pathway's own Eternal Edict at once, whoever spoke them: the second is refused.
 * R while it is on its way opens the list to take the word back. An end once named comes in full, also when the spindle sleeps by then.
 *
 *   SpindleLastEdict.VOICE.isSpoken(player)       // one is on its way
 *   SpindleLastEdict.VOICE.takeBack(player, "")   // undone
 */
public final class SpindleLastEdict {

    /** When it may be spoken again (game time), in the spindle's saved state. */
    private static final String READY = "last_edict_ready";
    /** Tells the spindle that the cast went off, once an end is named (UniquePower.choosing). */
    private static final PlayerMap<Runnable> DONE = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    public static final EternalEdictVoice VOICE = new EternalEdictVoice("fate_spindle_last_edict") {
        @Override
        protected int threads() {
            return SpindleTuning.LAST_EDICT_THREADS;
        }

        @Override
        protected @Nullable String refuses(ServerPlayer player) {
            int left = waitLeft(player);
            return left <= 0 ? null : "The Last Edict recovers in " + (left + 19) / 20 + " s.";
        }

        @Override
        protected boolean pays(ServerPlayer player, LivingEntity target, End end) {
            String why = !FateSpindle.awake(player) || !FateSpindle.unsealed(player) ? "The end can only be named with the open spindle in your hand." : refuses(player);
            if (why == null && !SpindleThreads.spendAll(player, target, threads())) why = "You hold too few threads of it now.";
            if (why != null) {
                Spells.tell(player, Component.literal(why));
                return false;
            }
            FateSpindle.UNIQUENESS.state(player).putLong(READY, player.level().getGameTime() + SpindleTuning.LAST_EDICT_EVERY_SECONDS * 20L);
            Runnable done = DONE.remove(player);
            if (done != null) done.run();
            return true;
        }

        @Override
        protected String describe(ServerPlayer player, End end) {
            float strength = strength(player);
            return switch (end) {
                case DEATH -> "A death that nothing softens. A boss loses " + SpindleBlade.percent(SpindleTuning.LAST_EDICT_BOSS_SHARE) + " of its health and never dies of it; one of a stronger Sequence loses "
                        + "a part of its health instead. A player may still be saved by what saves from death.";
                case SLEEP -> "It sleeps for " + seconds(60 * strength) + ", whatever is done to it (a boss " + seconds(10 * strength) + "). A player wakes at the third blow.";
                case EXILE -> "It is out of the world for " + seconds(60 * strength) + " (bosses and players shorter), and comes back where it stood.";
                case SERVICE -> "It fights at your side for " + seconds(180 * strength) + " (a boss half as long). A player cannot harm you for " + seconds(60 * strength) + ".";
                case FORGIVEN -> "Healed and cleansed. There is peace between you for a day, until one of you strikes the other.";
            };
        }

        @Override
        protected boolean kills(ServerPlayer player, LivingEntity target) {
            return Executions.end(player, target, SpindleTuning.LAST_EDICT_BOSS_SHARE) != Executions.Outcome.SPARED;
        }

        @Override
        protected int lasts(ServerPlayer player, LivingEntity target, int ticks) {
            return Math.max(20, Math.round(ticks * strength(player) * Executions.resisted(player, target)));
        }

        @Override
        protected String undoes() {
            return "Only their death, their word or the loss of their spindle undoes it.";
        }

        @Override
        protected void named(ServerPlayer player, LivingEntity target, End end, int ticks) {
            if (end != End.FORGIVEN) SpindleFoes.fought(player);        // it is an attack: the eye can't be closed on it at once
            FateSpindleFx.lastEdictNamed(player, target, look(end), ticks);
        }

        @Override
        protected void comes(ServerPlayer player, LivingEntity target, End end) {
            FateSpindleFx.lastEdictComes(player, target, look(end));
        }

        @Override
        protected void undone(ServerPlayer player, @Nullable LivingEntity target) {
            if (target != null) FateSpindleFx.lastEdictUndone(target);
        }
    };

    private SpindleLastEdict() {}

    /** Once, from SpindleWiring. */
    static void connect() {
        FateSpindle.onEnd((player, why) -> VOICE.takeBack(player, switch (why) {
            case SEALED -> "The eye closes, and the end you named fades.";
            case PUT_AWAY -> "Without the spindle the end you named fades.";
            case DIMENSION -> "You have left that world, and the end you named fades.";
            case DEATH, LOGOUT -> null;                         // (the Pathway has seen to it by now)
        }));
        // they died, though they return for it: the word goes with them. The other two saves are no death
        SpindleSaves.onSaved((player, how, from) -> {
            if (how == SpindleSaves.Save.ETERNAL_LIFE) VOICE.takeBack(player, "You have died, and the end you named with you.");
        });
    }

    /** R: the list. 'done' runs when an end was named. */
    static void open(ServerPlayer player, ServerLevel sl, Runnable done) {
        DONE.put(player, done);
        if (!VOICE.open(player, sl)) FateSpindleFx.fails(player);
    }

    /** Ticks until it may be spoken again (0: it may). */
    static int waitLeft(ServerPlayer player) {
        long left = FateSpindle.UNIQUENESS.state(player).getLongOr(READY, 0L) - player.level().getGameTime();
        return left <= 0 || left > SpindleTuning.LAST_EDICT_EVERY_SECONDS * 20L ? 0 : (int) left;       // more: another world's clock
    }

    /** It may be spoken again now. For the tests. */
    static void forgetWait(ServerPlayer player) {
        FateSpindle.UNIQUENESS.state(player).remove(READY);
    }

    /** How strong the word of this bearer is, held or not. */
    private static float strength(ServerPlayer player) {
        return FateSpindle.isOfItsPathway(player) ? SpindleTuning.OWN_POWER : 1f;
    }

    private static String seconds(float seconds) {
        return Math.round(seconds) + " s";
    }

    /** The names FateSpindleFx knows the ends by. */
    private static String look(End end) {
        return switch (end) {
            case DEATH -> "dies";
            case SLEEP -> "sleeps";
            case EXILE -> "leaves";
            case SERVICE -> "serves";
            case FORGIVEN -> "forgiven";
        };
    }
}
