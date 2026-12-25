package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * The public door to this Pathway's time and age, for The Last Hourglass and whoever else borrows them: the same Old Age and
 * the same broken pace of The River's Pace as keys 7 of a Second Law Beyonder, at no cost and with no Sequence asked for.
 *
 *   SecondLawGlass.oldAge(player, foe);                       // it grows old, by this one's doing (SecondLawAges)
 *   Tempo.apply(foe, NAME, SecondLawGlass.brokenSpeed(random), 25);   // time jumps for it: another speed each second (SecondLawTime)
 */
public final class SecondLawGlass {
    private SecondLawGlass() {}

    /**
     * It grows old from now on, for oldAgeTicks(). False if it does already or nothing of 'by' decays it. All the Pathway's own
     * rules hold: a boss loses half as much and does not drop dead, Rot comes slower to a stronger Sequence.
     */
    public static boolean oldAge(LivingEntity by, LivingEntity foe) {
        return foe.level() instanceof ServerLevel sl && SecondLawAges.oldAge(by, foe, sl);
    }

    public static int oldAgeTicks() {
        return SecondLawAges.OLD_AGE_SECONDS * 20;
    }

    public static boolean isAging(LivingEntity one) {
        return SecondLawAges.isAging(one);
    }

    /** The Old Age 'by' laid on it ends now and its years are back (the Rot stays). */
    public static void endOldAge(LivingEntity foe, LivingEntity by) {
        SecondLawAges.endOldAge(foe, by);
    }

    /** A speed for one second of broken time: from a third to double. */
    public static double brokenSpeed(RandomSource random) {
        return SecondLawTime.BROKEN_LEAST + random.nextDouble() * (SecondLawTime.BROKEN_MOST - SecondLawTime.BROKEN_LEAST);
    }

    /** It loses its footing in broken time: what it draws, winds up or blocks with breaks off, and for a moment it can do nothing. */
    public static void slips(LivingEntity one) {
        SecondLawTime.slips(one);
    }

    /** How late (ticks) a cast comes in broken time. */
    public static int castLate(RandomSource random) {
        return random.nextInt(SecondLawTime.CAST_LATE + 1);
    }

    /** Nothing slows a God of Decay. */
    public static boolean isUnslowed(LivingEntity one) {
        return SecondLaw.isSecondLaw(one, SecondLaw.GOD_OF_DECAY);
    }
}
