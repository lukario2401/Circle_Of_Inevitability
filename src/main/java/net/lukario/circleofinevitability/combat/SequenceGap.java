package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * How far apart two beings stand in Sequence, for powers that should bite harder on the weak and be resisted by the
 * strong (the Mist Sphere's deals and Words of Order; luka, 2026-12-21: "higher the sequence difference better the terms
 * i get, and less they can resist").
 *
 *   int gap = SequenceGap.of(player, mob);   // > 0: the player is the stronger (lower-numbered) Sequence
 *   double x = SequenceGap.scale(gap);       // 1 at an even gap, more when ahead, less when behind
 *
 * Sequences run 9 (weakest) to 0 (strongest). Anyone with no Sequence (a plain mob, a player with no Pathway) counts as
 * NO_PATHWAY (10, one below the weakest Beyonder). gap = their Sequence - yours: a Sequence 5 player against a plain
 * zombie is +5, against a Sequence 3 Beyonder -2.
 *
 * scale(gap) = 1 + PER_SEQUENCE x gap, kept within MIN_SCALE..MAX_SCALE. The numbers are plain statics so a Uniqueness
 * can tune them in one place.
 *
 * (Written by Chaos Mist round 2 part C as the stub the plan names, the part that owns the deals had not pushed one
 * yet; the deal side may tune or extend it.)
 */
public final class SequenceGap {

    /** The Sequence of anyone who has none: one below the weakest Beyonder. */
    public static int NO_PATHWAY = 10;
    /** scale: this much more per Sequence ahead (less per Sequence behind)... */
    public static double PER_SEQUENCE = .15;
    /** ...never under this... */
    public static double MIN_SCALE = .4;
    /** ...nor over this. */
    public static double MAX_SCALE = 2;

    private SequenceGap() {}

    /** The Sequence of 'who': a player's (NO_PATHWAY with no Pathway), a Beyonder mob's, else NO_PATHWAY. */
    public static int sequenceOf(@Nullable LivingEntity who) {
        if (who instanceof Player player) {
            String pathway = SoulCore.getPathway(player);
            if (pathway == null || pathway.isEmpty() || pathway.equalsIgnoreCase("none")) return NO_PATHWAY;
            return SoulCore.getSequence(player);
        }
        if (who == null) return NO_PATHWAY;
        int own = BeyonderMobs.sequence(who);
        return own < 0 ? NO_PATHWAY : own;
    }

    /** Their Sequence minus yours: > 0 when 'you' are the stronger, < 0 when 'them' is. */
    public static int of(@Nullable LivingEntity you, @Nullable LivingEntity them) {
        return sequenceOf(them) - sequenceOf(you);
    }

    /** A strength multiplier for this gap: 1 even, up to MAX_SCALE ahead, down to MIN_SCALE behind. */
    public static double scale(int gap) {
        return Math.clamp(1 + PER_SEQUENCE * gap, MIN_SCALE, MAX_SCALE);
    }

    /** True when 'them' is a higher (stronger) Sequence than 'you'. */
    public static boolean stronger(@Nullable LivingEntity them, @Nullable LivingEntity you) {
        return of(you, them) < 0;
    }
}
