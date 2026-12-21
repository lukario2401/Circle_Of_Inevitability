package net.lukario.circleofinevitability.combat;

import net.minecraft.util.RandomSource;

/**
 * A spoken order and how its target hears it: OBEYS (it lands in full), STRAINS (it lands weaker and shorter) or
 * DEFIES (it does not land at all). Who defies is decided by the Sequence gap between the one who speaks and the one
 * who hears: a higher Sequence (a stronger Beyonder, a lower number) shrugs a word off more often, a lower one hardly
 * ever does. The Mist Sphere's Words of Order (Halt!, Silence!, Exile!, Guilty!, Release!, the Edict of Peace) are
 * built on it; any power that speaks an order can be.
 *
 *   Command.Odds odds = Command.Odds.of(.25, .15, 0, .9);   // 25% defiance at an even gap, 15% less per Sequence ahead
 *   int gap = SequenceGap.of(player, target);                // > 0: the speaker is the stronger Sequence
 *   Command.Heard heard = Command.give(gap, SequenceGap.scale(gap), odds, player.getRandom());
 *   if (heard.defied()) return;                              // it did not land: say so
 *   Root.apply(target, heard.ticks(60), RootRestriction.EVERYTHING);   // 60 ticks obeyed, less when it strains
 *
 * The chances (gap g, defiance d = clamp(base - perSequence * g, min, max)):
 *   DEFIES   with chance d
 *   STRAINS  with chance min(d, 1 - d) (as wide as the defiance itself, never more than what is left)
 *   OBEYS    the rest
 * So at d = 0 every word is obeyed; at d = .5 half defy and half strain; past that, nobody obeys in full.
 *
 * 'strength' is the speaker's multiplier for what an obeyed word does (the gap's scale, the item's power): Heard keeps
 * it as given when obeyed and times STRAIN_SHARE when strained, 0 when defied. ticks(base) and amount(base) apply it.
 *
 * Decide a word once per hearing: keep the Heard rather than asking again each tick (a mob would get a fresh roll
 * every tick otherwise). give(gap, strength, odds, roll) takes a fixed roll in [0, 1) for game tests.
 */
public final class Command {

    /** What a strained word keeps of its strength (and time). */
    public static double STRAIN_SHARE = .5;

    private Command() {}

    /** How a target heard a word. */
    public enum Answer {
        OBEYS, STRAINS, DEFIES;

        /** It landed, in full or weaker. */
        public boolean heeds() {
            return this != DEFIES;
        }
    }

    /**
     * How often a word is defied: 'base' at an even gap, 'perSequence' less for each Sequence the speaker stands above
     * the hearer (and more for each it stands below), never under 'min' nor over 'max' (0..1).
     */
    public record Odds(double base, double perSequence, double min, double max) {
        public static Odds of(double base, double perSequence, double min, double max) {
            return new Odds(base, perSequence, min, max);
        }

        /** The chance to defy at this gap (> 0: the speaker is the stronger Sequence). */
        public double defy(int gap) {
            return Math.clamp(base - perSequence * gap, Math.max(0, min), Math.min(1, max));
        }

        /** The chance to strain (land weaker) at this gap. */
        public double strain(int gap) {
            double d = defy(gap);
            return Math.min(d, 1 - d);
        }

        /** The chance to obey in full at this gap. */
        public double obey(int gap) {
            return Math.max(0, 1 - defy(gap) - strain(gap));
        }
    }

    /** One word as it was heard: the answer, the gap it was judged at, and the strength it lands with (0 defied). */
    public record Heard(Answer answer, int gap, double strength) {
        public boolean obeyed() {
            return answer == Answer.OBEYS;
        }

        public boolean strained() {
            return answer == Answer.STRAINS;
        }

        public boolean defied() {
            return answer == Answer.DEFIES;
        }

        /** True when it landed at all. */
        public boolean heeds() {
            return answer.heeds();
        }

        /** 'base' ticks at the word's strength (0 when defied; at least 1 tick when it landed). */
        public int ticks(int base) {
            if (!heeds() || base <= 0) return 0;
            return Math.max(1, (int) Math.round(base * strength));
        }

        /** 'base' (damage, distance, a share) at the word's strength (0 when defied). */
        public double amount(double base) {
            return heeds() ? base * strength : 0;
        }

        /** "obeys", "strains against it", "defies it": for a line over the hotbar. */
        public String words() {
            return switch (answer) {
                case OBEYS -> "obeys";
                case STRAINS -> "strains against it";
                case DEFIES -> "defies it";
            };
        }
    }

    /** Speaks a word at this gap with this strength; the roll is drawn from 'random'. */
    public static Heard give(int gap, double strength, Odds odds, RandomSource random) {
        return give(gap, strength, odds, random.nextDouble());
    }

    /** Speaks a word at this gap with this strength and a fixed roll in [0, 1) (game tests). */
    public static Heard give(int gap, double strength, Odds odds, double roll) {
        Answer answer = answer(gap, odds, roll);
        double s = Math.max(0, strength);
        return new Heard(answer, gap, switch (answer) {
            case OBEYS -> s;
            case STRAINS -> s * STRAIN_SHARE;
            case DEFIES -> 0;
        });
    }

    /** The answer a roll in [0, 1) gives at this gap: under the defiance it defies, then strains, then obeys. */
    public static Answer answer(int gap, Odds odds, double roll) {
        double d = odds.defy(gap);
        if (roll < d) return Answer.DEFIES;
        if (roll < d + odds.strain(gap)) return Answer.STRAINS;
        return Answer.OBEYS;
    }
}
