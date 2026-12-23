package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Forgotten;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.List;

/**
 * Halt! (Words of Order). When HALT_MIN_HUNTERS or more mobs hunting you (their target is you) stand within
 * HALT_RADIUS, the Broker says one word and each of them hears it: those who obey are held still (no moving, attacking
 * or casting) for HALT_TICKS at the Word's strength; those who strain are held half as long; those who defy keep
 * coming (a red seal flashes over them). Once every HALT_COOLDOWN_SECONDS (longer while carried). Checked once a
 * second from WordsOfOrderBoon.second.
 */
public final class WordHalt {

    private WordHalt() {}

    /** Who would hear it now: the hunters within reach, closest first. */
    public static List<LivingEntity> hunters(ServerLevel sl, ServerPlayer player) {
        List<LivingEntity> out = new ArrayList<>();
        for (Mob mob : Forgotten.huntersOf(sl, player, ChaosMistTuning.HALT_RADIUS))
            if (WordsOfOrder.speakable(player, mob)) out.add(mob);
        out.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        return out;
    }

    /** Speaks it if the player is surrounded and it is ready. True if it was spoken. */
    public static boolean tryNow(ServerLevel sl, ServerPlayer player) {
        if (!WordsOfOrder.canSpeak(player) || !WordsOfOrder.ready(player, WordsOfOrder.Word.HALT)) return false;
        List<LivingEntity> hunters = hunters(sl, player);
        if (hunters.size() < ChaosMistTuning.HALT_MIN_HUNTERS) return false;
        speak(sl, player, hunters);
        return true;
    }

    /** Speaks it at these, now (no checks of how many, or of the wait). Returns how many heeded it. */
    public static int speak(ServerLevel sl, ServerPlayer player, List<LivingEntity> hearers) {
        WordsOfOrder.cooldown(player, WordsOfOrder.Word.HALT, ChaosMistTuning.HALT_COOLDOWN_SECONDS);
        JusticiarPathwayFx.speak(sl, player, JusticiarPathwayFx.Word.HALT);
        int heeded = 0;
        Command.Heard last = null;
        for (LivingEntity hearer : hearers) {
            Command.Heard heard = WordsOfOrder.hear(player, hearer);
            last = heard;
            if (heard.heeds()) {
                int ticks = heard.ticks(ChaosMistTuning.HALT_TICKS);
                Root.apply(hearer, ticks, RootRestriction.EVERYTHING);
                JusticiarPathwayFx.halted(sl, hearer, ticks, "chaos_mist_halt_" + hearer.getId());
                heeded++;
            } else {
                WordsOfOrder.defiedFx(sl, hearer);
            }
            WordsOfOrder.spoken(player, WordsOfOrder.Word.HALT, hearer, heard);
        }
        if (hearers.size() == 1 && last != null) WordsOfOrder.tell(player, WordsOfOrder.Word.HALT, hearers.getFirst(), last);
        else ChaosMistKeys.say(player, "Halt! " + heeded + " of " + hearers.size() + " stand still.");
        return heeded;
    }
}
