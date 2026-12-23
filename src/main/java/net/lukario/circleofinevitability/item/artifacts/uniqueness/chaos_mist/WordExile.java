package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Exile! (Words of Order). When the same foe lands EXILE_HITS blows on you within EXILE_WINDOW_SECONDS, the Broker
 * sends it away: if it obeys, an invisible force throws it from you (EXILE_PUSH blocks a tick sideways and EXILE_LIFT
 * up, at the Word's strength) and it is slowed for EXILE_SLOW_TICKS; if it strains, half as far; if it defies, it
 * stays. Once every EXILE_COOLDOWN_SECONDS (longer while carried); its count starts over either way.
 *
 * Counted from WordsOfOrderBoon.taken (every blow the holder takes, before it lands). Only kept in memory: a restart
 * forgets the count.
 */
public final class WordExile {

    private WordExile() {}

    /** One holder's count: who has been striking them, how many times, since when. */
    private static final class Streak {
        UUID attacker;
        int hits;
        long since;
    }

    private static final Map<UUID, Streak> STREAKS = new HashMap<>();

    /** One blow taken from 'attacker'. True if it was the one that set off the Word. */
    public static boolean struck(ServerLevel sl, ServerPlayer player, LivingEntity attacker) {
        if (!WordsOfOrder.speakable(player, attacker)) return false;
        long now = sl.getGameTime();
        Streak s = STREAKS.computeIfAbsent(player.getUUID(), id -> new Streak());
        if (!attacker.getUUID().equals(s.attacker) || now - s.since > ChaosMistTuning.EXILE_WINDOW_SECONDS * 20L) {
            s.attacker = attacker.getUUID();
            s.hits = 0;
            s.since = now;
        }
        s.hits++;
        if (s.hits < ChaosMistTuning.EXILE_HITS) return false;
        if (!WordsOfOrder.canSpeak(player) || !WordsOfOrder.ready(player, WordsOfOrder.Word.EXILE)) return false;
        STREAKS.remove(player.getUUID());
        speak(sl, player, attacker);
        return true;
    }

    /** How many blows in a row 'attacker' has on the player now (0 when another struck last, or the window closed). */
    public static int hits(ServerPlayer player, LivingEntity attacker) {
        Streak s = STREAKS.get(player.getUUID());
        if (s == null || !attacker.getUUID().equals(s.attacker)) return 0;
        return player.level().getGameTime() - s.since > ChaosMistTuning.EXILE_WINDOW_SECONDS * 20L ? 0 : s.hits;
    }

    /** Forgets the player's count (tests, logout). */
    public static void forget(ServerPlayer player) {
        STREAKS.remove(player.getUUID());
    }

    /** Speaks it at 'target' now (no checks of the count or the wait). The answer. */
    public static Command.Heard speak(ServerLevel sl, ServerPlayer player, LivingEntity target) {
        WordsOfOrder.cooldown(player, WordsOfOrder.Word.EXILE, ChaosMistTuning.EXILE_COOLDOWN_SECONDS);
        Command.Heard heard = WordsOfOrder.hear(player, target);
        if (heard.heeds()) {
            Vec3 away = target.position().subtract(player.position());
            Vec3 flat = new Vec3(away.x, 0, away.z);
            Vec3 direction = flat.lengthSqr() < 1.0E-4 ? Spells.flatLook(player) : flat.normalize();
            double push = heard.amount(ChaosMistTuning.EXILE_PUSH);
            JusticiarPathwayFx.exile(sl, player, target, target.position().add(direction.scale(push * ChaosMistTuning.EXILE_SHOWN_PER_PUSH)));
            Vec3 from = player.position();
            Later.run(sl, JusticiarPathwayFx.EXILE_LANDS, () -> {
                if (!target.isAlive() || target.level() != sl) return;
                Spells.push(target, from, push, ChaosMistTuning.EXILE_LIFT);
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, heard.ticks(ChaosMistTuning.EXILE_SLOW_TICKS), 1), player);
            });
        } else {
            JusticiarPathwayFx.speak(sl, player, JusticiarPathwayFx.Word.EXILE);
            WordsOfOrder.defiedFx(sl, target);
        }
        WordsOfOrder.tell(player, WordsOfOrder.Word.EXILE, target, heard);
        WordsOfOrder.spoken(player, WordsOfOrder.Word.EXILE, target, heard);
        return heard;
    }
}
