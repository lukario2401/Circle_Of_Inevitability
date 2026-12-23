package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Release! (Words of Order). While you are held (a root that stops you moving, attacking or using your powers) or
 * silenced, and an enemy is within RELEASE_ENEMY_RANGE, you speak yourself free. The Word is judged against the
 * strongest enemy near (the smallest gap): obeyed, every root and silence on you ends at once; strained, they end
 * after RELEASE_STRAIN_DELAY_TICKS; defied, they hold. Once every RELEASE_COOLDOWN_SECONDS (longer while carried).
 * Checked once a second from WordsOfOrderBoon.second, so it answers within a second of being held.
 *
 * With no enemy near it never speaks: a root you chose (your own channelled power) is left alone.
 */
public final class WordRelease {

    private WordRelease() {}

    /** True when the player is held in a way Release answers. */
    public static boolean held(ServerPlayer player) {
        return Silence.isSilenced(player) || Root.has(player, RootRestriction.MOVE)
                || Root.has(player, RootRestriction.ATTACK) || Root.has(player, RootRestriction.ABILITIES);
    }

    /** The strongest enemy near: the one with the smallest gap (a higher Sequence than you first), or null. */
    public static @Nullable LivingEntity strongestNear(ServerLevel sl, ServerPlayer player) {
        LivingEntity best = null;
        int bestGap = Integer.MAX_VALUE;
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), ChaosMistTuning.RELEASE_ENEMY_RANGE)) {
            if (enemy == player || !enemy.isAlive()) continue;
            int gap = WordsOfOrder.gap(player, enemy);
            if (gap < bestGap) {
                bestGap = gap;
                best = enemy;
            }
        }
        return best;
    }

    /** Speaks it if the player is held, an enemy is near and it is ready. True if it was spoken. */
    public static boolean tryNow(ServerLevel sl, ServerPlayer player) {
        if (!WordsOfOrder.canSpeak(player) || !held(player) || !WordsOfOrder.ready(player, WordsOfOrder.Word.RELEASE)) return false;
        LivingEntity strongest = strongestNear(sl, player);
        if (strongest == null) return false;
        speak(sl, player, strongest);
        return true;
    }

    /** Speaks it now, judged against 'strongest' (no checks). The answer. */
    public static Command.Heard speak(ServerLevel sl, ServerPlayer player, LivingEntity strongest) {
        WordsOfOrder.cooldown(player, WordsOfOrder.Word.RELEASE, ChaosMistTuning.RELEASE_COOLDOWN_SECONDS);
        Command.Heard heard = WordsOfOrder.hear(player, WordsOfOrder.gap(player, strongest), strongest);
        JusticiarPathwayFx.speak(sl, player, JusticiarPathwayFx.Word.RELEASE);
        if (heard.obeyed()) free(sl, player);
        else if (heard.strained()) Later.run(sl, ChaosMistTuning.RELEASE_STRAIN_DELAY_TICKS, () -> {
            if (player.isAlive()) free(sl, player);
        });
        else WordsOfOrder.defiedFx(sl, player);
        ChaosMistKeys.say(player, switch (heard.answer()) {
            case OBEYS -> "Release! Nothing holds you.";
            case STRAINS -> "Release! What holds you gives way slowly.";
            case DEFIES -> "Release! " + strongest.getDisplayName().getString() + "'s hold is stronger than your word.";
        });
        WordsOfOrder.spoken(player, WordsOfOrder.Word.RELEASE, player, heard);
        return heard;
    }

    /** Every root and silence on the player ends. */
    static void free(ServerLevel sl, ServerPlayer player) {
        Root.remove(player);
        Silence.lift(player);
        Spells.sound(sl, player.position(), ModSounds.ORDER_RELEASE.get(), 1f, 1f);
        sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 12, .4, .5, .4, .04);
    }
}
