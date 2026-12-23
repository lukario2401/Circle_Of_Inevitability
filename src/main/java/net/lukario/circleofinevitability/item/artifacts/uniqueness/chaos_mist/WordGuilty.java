package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

/**
 * Guilty! (Words of Order): the Verdict. When a foe's guilt toward you (Guilt, the Accusation) reaches the most it can
 * carry (Guilt.maxStacks), the Broker pronounces it guilty, if it is within GUILTY_RANGE. If it obeys the Verdict, it
 * takes GUILTY_DAMAGE plus GUILTY_HEALTH_SHARE of its max health (magic, yours), at the Word's strength, is held for
 * GUILTY_STAGGER_TICKS, and its guilt is spent: every stack toward you is paid off and you get GUILTY_GRAY_PER_STACK
 * Gray each (x rate). If it strains, half of that. If it defies, nothing, and its guilt stays (its hits still do more).
 * Once every GUILTY_COOLDOWN_SECONDS (longer while carried).
 *
 * A Guilt.onChange listener; the Verdict falls GUILTY_DELAY_TICKS after the last stack (not inside Guilt's own call).
 */
public final class WordGuilty {

    private WordGuilty() {}

    private static boolean connected;

    static synchronized void connect() {
        if (connected) return;
        connected = true;
        Guilt.onChange(WordGuilty::changed);
    }

    /** Guilt rose: at the top, the Verdict is due. */
    static void changed(LivingEntity target, UUID accuser, int before, int after) {
        if (after <= before || after < Guilt.maxStacks()) return;
        if (!(target.level() instanceof ServerLevel sl) || sl.getServer() == null) return;
        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(accuser);
        if (player == null || player.level() != sl) return;
        if (!WordsOfOrder.canSpeak(player) || !WordsOfOrder.ready(player, WordsOfOrder.Word.GUILTY)) return;
        if (target.distanceTo(player) > ChaosMistTuning.GUILTY_RANGE || !WordsOfOrder.speakable(player, target)) return;
        WordsOfOrder.cooldown(player, WordsOfOrder.Word.GUILTY, ChaosMistTuning.GUILTY_COOLDOWN_SECONDS);
        Later.run(sl, ChaosMistTuning.GUILTY_DELAY_TICKS, () -> {
            // (join) asked again when it is due: a mob that made a deal with you meanwhile is left alone (no breach)
            if (player.isAlive() && WordsOfOrder.speakable(player, target)) pronounce(sl, player, target);
        });
    }

    /** The Verdict on 'target' now (no checks of its guilt or the wait). The answer. */
    public static Command.Heard pronounce(ServerLevel sl, ServerPlayer player, LivingEntity target) {
        JusticiarPathwayFx.speak(sl, player, JusticiarPathwayFx.Word.GUILTY);
        Command.Heard heard = WordsOfOrder.hear(player, target);
        if (heard.heeds()) {
            float damage = (float) heard.amount(ChaosMistTuning.GUILTY_DAMAGE + ChaosMistTuning.GUILTY_HEALTH_SHARE * target.getMaxHealth());
            int stagger = heard.ticks(ChaosMistTuning.GUILTY_STAGGER_TICKS);
            int stacks = Guilt.stacks(target, player);                  // read before the blow: a death clears it
            JusticiarPathwayFx.violation(sl, target, heard.obeyed() ? 3 : 2);
            target.invulnerableTime = 0;
            target.hurtServer(sl, sl.damageSources().indirectMagic(player, player), damage);
            if (target.isAlive()) {
                Root.apply(target, stagger, RootRestriction.EVERYTHING);
                JusticiarPathwayFx.halted(sl, target, stagger, "chaos_mist_guilty_" + target.getId());
            }
            if (stacks > 0) {
                if (target.isAlive()) Guilt.spend(target, player, stacks);
                GrayBar.add(player, ChaosMistTuning.GUILTY_GRAY_PER_STACK * stacks * (heard.obeyed() ? 1 : Command.STRAIN_SHARE));
            }
        } else {
            WordsOfOrder.defiedFx(sl, target);
        }
        WordsOfOrder.tell(player, WordsOfOrder.Word.GUILTY, target, heard);
        WordsOfOrder.spoken(player, WordsOfOrder.Word.GUILTY, target, heard);
        return heard;
    }
}
