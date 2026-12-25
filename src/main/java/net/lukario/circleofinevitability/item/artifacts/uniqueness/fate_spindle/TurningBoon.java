package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/** The Turning in the tooltip, unsealed only: one line for the whole, which also carries its second, and one for each woman's gift. */
public final class TurningBoon implements UniquenessBoon {

    /** The line of the whole, and the one that ticks. */
    static final TurningBoon ALL = new TurningBoon();

    private TurningBoon() {}

    @Override
    public int minLevel() {
        return FateSpindle.UNSEALED;
    }

    @Override
    public Component describe() {
        return Component.literal("The Turning: the three women lead in turn. Whoever leads does so until her work is done, and then the next"
                + " steps forward. Each full round makes their gifts " + percent(SpindleTuning.ROUND_STRONGER) + "% stronger, up to "
                + SpindleTuning.ROUNDS_MOST + " rounds, until the fight ends.");
    }

    @Override
    public void second(Wielder wielder) {
        Turning.second(wielder.player());
    }

    @Override
    public void idle(Wielder wielder) {
        Turning.ended(wielder.player());
    }

    /** One woman's gift and work, in words. What it does is in GathererRiver, WeaverStitches and JudgesHand. */
    record Gift(Turning.Lady lady) implements UniquenessBoon {
        @Override
        public int minLevel() {
            return FateSpindle.UNSEALED;
        }

        @Override
        public Component describe() {
            return Component.literal(lady.title() + switch (lady) {
                case GATHERER -> ": a small River of Fate runs round you, " + (int) SpindleTuning.RIVER_RADIUS + " blocks wide each way. Foes give up a thread every "
                        + SpindleTuning.RIVER_GATHER_TICKS / 20 + " s and drift toward where you look, friends and you heal. Her work: "
                        + SpindleTuning.GATHERER_WORK + " threads gathered.";
                case WEAVER -> ": your blows and shots sew. Each has a " + percent(SpindleTuning.SEW_CHANCE)
                        + "% chance to lay a random weave on its target. Her work: " + SpindleTuning.WEAVER_WORK + " weaves come true on foes.";
                case JUDGE -> ": while you hold the spindle her blade is in your hand for free. Each blow goes " + percent(SpindleTuning.HAND_PAST_ARMOUR)
                        + "% past armour, cuts one blessing or ward, and ends what is left below " + percent(SpindleTuning.ENDS_BELOW) + "% of its health (bosses "
                        + percent(SpindleTuning.ENDS_BOSS_BELOW) + "%). Her work: "
                        + SpindleTuning.JUDGE_WORK + " judged (a kill, or " + percent(SpindleTuning.JUDGE_BOSS_SHARE) + "% of a boss's health).";
            });
        }
    }

    private static int percent(float share) {
        return Math.round(share * 100);
    }
}
