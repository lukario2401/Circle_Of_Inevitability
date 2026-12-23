package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.combat.HealthDrop;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Edict of Peace (Words of Order). When a blow takes you below EDICT_HEALTH_SHARE of your max health and you have
 * EDICT_GRAY Gray, the Broker spends it and proclaims an Edict where you stand: a Decree (status/Decree) of
 * EDICT_RADIUS blocks for EDICT_TICKS (times the sphere's power) that forbids No Raised Hand (DEFIANCE: no blow
 * against you or your side lands) and No Passage (no teleporting, flying, gliding inside).
 *
 * Each enemy hears the Edict once, the first time the Decree asks about it: those who obey are bound for all of it,
 * those who strain for the first half (Command.STRAIN_SHARE), those who defy not at all. A Violation (a blow that does
 * not land, a teleport refused) pushes the one who broke it away and marks it guilty toward you, harder each time.
 * Once every EDICT_COOLDOWN_SECONDS (longer while carried).
 */
public final class WordEdict {

    /** The Decree's name for its owner (one at a time). */
    public static final String DECREE = "chaos_mist_edict_of_peace";

    private WordEdict() {}

    private static boolean connected;

    static synchronized void connect() {
        if (connected) return;
        connected = true;
        HealthDrop.below(ChaosMistTuning.EDICT_HEALTH_SHARE, WordEdict::dropped);
    }

    static void dropped(LivingEntity victim, DamageSource source, @Nullable LivingEntity attacker) {
        if (!(victim instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        tryNow(sl, player);
    }

    /** Proclaims it if it is ready and the Gray is there. True if it was proclaimed. */
    public static boolean tryNow(ServerLevel sl, ServerPlayer player) {
        if (!WordsOfOrder.canSpeak(player) || !WordsOfOrder.ready(player, WordsOfOrder.Word.EDICT)) return false;
        if (Spells.enemiesAround(player, sl, player.position(), ChaosMistTuning.EDICT_RADIUS).isEmpty()) return false;
        if (!GrayBar.trySpend(player, ChaosMistTuning.EDICT_GRAY)) return false;
        proclaim(sl, player);
        return true;
    }

    /** The Edict now, round the player (no checks of health, Gray or the wait). */
    public static void proclaim(ServerLevel sl, ServerPlayer player) {
        WordsOfOrder.cooldown(player, WordsOfOrder.Word.EDICT, ChaosMistTuning.EDICT_COOLDOWN_SECONDS);
        int ticks = Math.max(20, (int) Math.round(ChaosMistTuning.EDICT_TICKS * ChaosMist.power(player)));
        double radius = ChaosMistTuning.EDICT_RADIUS;
        Vec3 center = player.position();
        long start = sl.getGameTime();
        String tag = "chaos_mist_edict_" + player.getId() + "_" + start;
        Map<UUID, Command.Heard> heard = new HashMap<>();

        JusticiarPathwayFx.decree(sl, player, center, radius, ticks, JusticiarPathwayFx.Rule.SEALED, tag);
        Decree.at(center, radius)
                .forbid(Decree.Rule.DEFIANCE, Decree.Rule.PASSAGE)
                .lasts(ticks)
                .binds(enemy -> bound(sl, player, enemy, heard, start, ticks))
                .onViolation((who, rule, count, level) -> violated(level, player, who, count))
                .onEnd(() -> JusticiarPathwayFx.decreeEnd(sl, center, radius, tag))
                .write(player, sl, DECREE);
        ChaosMistKeys.say(player, "Edict of Peace: no hand is raised against you here.");
    }

    /** Whether the Edict binds 'enemy' now: it hears it once, then the answer holds (a strained one for half the time). */
    static boolean bound(ServerLevel sl, ServerPlayer player, LivingEntity enemy, Map<UUID, Command.Heard> heard, long start, int ticks) {
        if (!player.isAlive() || Contracts.isBound(player, enemy)) return false;
        Command.Heard h = heard.get(enemy.getUUID());
        if (h == null) {
            h = WordsOfOrder.hear(player, enemy);
            heard.put(enemy.getUUID(), h);
            if (!h.heeds()) WordsOfOrder.defiedFx(sl, enemy);
            WordsOfOrder.spoken(player, WordsOfOrder.Word.EDICT, enemy, h);
        }
        if (!h.heeds()) return false;
        int boundFor = h.obeyed() ? ticks : (int) Math.round(ticks * Command.STRAIN_SHARE);
        return sl.getGameTime() - start < boundFor;
    }

    /** A Rule of the Edict broken: pushed away and marked guilty, harder each time. */
    static void violated(ServerLevel sl, ServerPlayer player, LivingEntity who, int count) {
        JusticiarPathwayFx.violation(sl, who, count);
        Spells.push(who, player.position(), ChaosMistTuning.EDICT_PUSH * Math.min(3, count), .3);
        Guilt.mark(who, player, Math.min(count, ChaosMistTuning.EDICT_GUILT_MAX));
    }
}
