package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Silence! (Words of Order). A Beyonder mob that is about to cast one of its powers at you, within SILENCE_RANGE, is
 * told to keep silent before the cast goes off: if it obeys or strains, the cast is refused (nothing is paid) and its
 * special attacks are locked (status/AbilityLock) for SILENCE_TICKS at the Word's strength; if it defies, the cast
 * goes on. Once every SILENCE_COOLDOWN_SECONDS (longer while carried), whatever the answer.
 *
 * Built as a MobCasting blocker, the one place every mob cast is asked "may it now?", so it works on every Pathway's
 * mob powers. The Word is spent only when the mob's target is the holder, so a mob's casts at others are its own.
 */
public final class WordSilence {

    private WordSilence() {}

    private static boolean connected;

    /** Adds the blocker. Safe to call more than once. */
    static synchronized void connect() {
        if (connected) return;
        connected = true;
        MobCasting.addBlocker(WordSilence::blocks);
    }

    /** The blocker: true when the Word stops this cast now. */
    static boolean blocks(Mob mob, MobAbility ability) {
        if (!(mob.level() instanceof ServerLevel sl) || !mob.isAlive()) return false;
        if (!(mob.getTarget() instanceof ServerPlayer player) || !WordsOfOrder.canSpeak(player)) return false;
        if (mob.distanceTo(player) > ChaosMistTuning.SILENCE_RANGE || !WordsOfOrder.speakable(player, mob)) return false;
        if (!WordsOfOrder.ready(player, WordsOfOrder.Word.SILENCE)) return false;
        return speak(sl, player, mob).heeds();
    }

    /** Speaks it at this mob now (no checks of range or the wait). The answer. */
    public static Command.Heard speak(ServerLevel sl, ServerPlayer player, LivingEntity mob) {
        WordsOfOrder.cooldown(player, WordsOfOrder.Word.SILENCE, ChaosMistTuning.SILENCE_COOLDOWN_SECONDS);
        Command.Heard heard = WordsOfOrder.hear(player, mob);
        if (heard.heeds()) {
            int ticks = heard.ticks(ChaosMistTuning.SILENCE_TICKS);
            AbilityLock.apply(mob, ticks);
            JusticiarPathwayFx.maintainSecrecy(sl, player, mob, ticks, "chaos_mist_silence_" + mob.getId());
        } else {
            JusticiarPathwayFx.speak(sl, player, JusticiarPathwayFx.Word.SILENCE, .5f, false);
            WordsOfOrder.defiedFx(sl, mob);
        }
        WordsOfOrder.tell(player, WordsOfOrder.Word.SILENCE, mob, heard);
        WordsOfOrder.spoken(player, WordsOfOrder.Word.SILENCE, mob, heard);
        return heard;
    }
}
