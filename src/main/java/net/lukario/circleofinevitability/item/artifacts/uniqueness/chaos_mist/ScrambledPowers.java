package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpirituality;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Disordered;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Scrambled Powers (round 2 part B, the Chaos aspect; the Chaos Hunter's touch). Each hit the holder lands on a
 * Beyonder (a Beyonder mob, or a player with a Pathway) may throw its powers into chaos: SCRAMBLE_CHANCE (15%) x the
 * Sequence gap's scale x power, doubled (SCRAMBLE_DISORDERED_MULT) on one already in Disorder. A scrambled Beyonder's
 * abilities are locked for SCRAMBLE_SECONDS (3 s, longer the bigger the gap; AbilityLock: it still fights with its
 * hands) and SCRAMBLE_SPIRITUALITY_SHARE (20%) of a mob's spirituality scatters. Each target can be scrambled at most
 * once every SCRAMBLE_TARGET_COOLDOWN_SECONDS (8 s). Pays GRAY_PER_SCRAMBLE.
 *
 *   ScrambledPowers.isBeyonder(e)              // a Beyonder mob or a player who walks a Pathway
 *   ScrambledPowers.scramble(player, target)   // the effect (no roll): true when it took hold
 */
public final class ScrambledPowers implements UniquenessBoon {

    public static final ScrambledPowers BOON = new ScrambledPowers();

    /** On the target: game time before which it cannot be scrambled again. */
    static final String REST = "circle_of_inevitability_chaos_mist_scramble_rest";

    private ScrambledPowers() {}

    @Override
    public Component describe() {
        return Component.literal("Scrambled Powers: your hits on a Beyonder may scramble its powers ("
                + WhiteMistBoon.percent(ChaosMistTuning.SCRAMBLE_CHANCE) + ", twice as likely in Disorder): its abilities lock for "
                + WhiteMistBoon.seconds(ChaosMistTuning.SCRAMBLE_SECONDS) + " and its spirituality scatters. Higher Sequences resist.");
    }

    @Override
    public void struck(Wielder w, LivingEntity victim) {
        tryScramble(w.player(), victim);
    }

    /** A Beyonder mob, or a player who walks a Pathway (SoulCore's Pathway set). */
    public static boolean isBeyonder(LivingEntity e) {
        if (e instanceof Player p) {
            String pathway = SoulCore.getPathway(p);
            return pathway != null && !pathway.isEmpty() && !"none".equals(pathway);
        }
        return BeyonderMobs.isBeyonder(e);
    }

    /** One roll for a hit on 'victim'. True when its powers were scrambled. */
    public static boolean tryScramble(ServerPlayer player, LivingEntity victim) {
        if (victim == null || victim == player || !victim.isAlive() || !isBeyonder(victim) || !MistOdds.holds(player)) return false;
        if (victim.getPersistentData().getLongOr(REST, 0L) > victim.level().getGameTime()) return false;
        double chance = MistOdds.chance(ChaosMistTuning.SCRAMBLE_CHANCE, player, victim);
        if (Disordered.isDisordered(victim)) chance = Math.min(ChaosMistTuning.ODDS_CHANCE_CAP, chance * ChaosMistTuning.SCRAMBLE_DISORDERED_MULT);
        if (!MistOdds.roll(chance)) return false;
        return scramble(player, victim);
    }

    /** Locks its abilities and scatters its spirituality now (no roll). False when the gap leaves it untouched. */
    public static boolean scramble(ServerPlayer player, LivingEntity victim) {
        int ticks = MistOdds.ticks(ChaosMistTuning.SCRAMBLE_SECONDS, player, victim);
        if (ticks <= 0 || !AbilityLock.apply(victim, ticks)) return false;
        victim.getPersistentData().putLong(REST, victim.level().getGameTime() + Math.max(0, ChaosMistTuning.SCRAMBLE_TARGET_COOLDOWN_SECONDS) * 20L);
        if (BeyonderMobs.isBeyonder(victim) && ChaosMistTuning.SCRAMBLE_SPIRITUALITY_SHARE > 0) {
            float now = MobSpirituality.get(victim);
            MobSpirituality.set(victim, (float) Math.max(0, now * (1 - Math.min(1, ChaosMistTuning.SCRAMBLE_SPIRITUALITY_SHARE))));
        }
        ChaosAspectFx.scrambled(victim);
        player.sendOverlayMessage(Component.literal(victim.getDisplayName().getString() + "'s powers come apart in the mist"));
        MistOdds.gray(player, ChaosMistTuning.GRAY_PER_SCRAMBLE);
        return true;
    }
}
