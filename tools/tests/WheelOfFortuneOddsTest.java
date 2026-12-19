import net.lukario.circleofinevitability.fate.FateOdds;
import net.lukario.circleofinevitability.fate.LuckMath;

/**
 * No game needed: how the Luck and Hex bars (0-200) bend the Wheel, Misfortune and lucky rolls.
 *
 *   javac -d /tmp/wof-tests src/main/java/net/lukario/circleofinevitability/fate/{FateOdds,LuckMath,LuckBalance}.java \
 *       src/main/java/net/lukario/circleofinevitability/combat/Weighted.java tools/tests/WheelOfFortuneOddsTest.java
 *   java -cp /tmp/wof-tests WheelOfFortuneOddsTest
 */
public class WheelOfFortuneOddsTest {
    private static void close(double actual, double expected, String what) {
        if (!Double.isFinite(actual) || Math.abs(actual - expected) > 1e-9) throw new AssertionError(what + ": " + actual + " != " + expected);
    }
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        // ramp: old numbers up to 100, a little more up to 200, never negative
        close(LuckMath.ramp(50, .002, .2, .3), .1, "ramp below 100");
        close(LuckMath.ramp(100, .002, .2, .3), .2, "ramp at 100");
        close(LuckMath.ramp(150, .002, .2, .3), .25, "ramp at 150");
        close(LuckMath.ramp(200, .002, .2, .3), .3, "ramp at 200");
        close(LuckMath.ramp(500, .002, .2, .3), .3, "ramp past 200");
        close(LuckMath.ramp(-20, .002, .2, .3), 0, "ramp negative");
        close(LuckMath.ramp(Double.NaN, .002, .2, .3), 0, "ramp NaN");

        // mishap odds: neutral at 0/0, x2 at full Hex, x0.5 at full Luck, always within [0.5, 2]
        close(LuckMath.mishapOdds(0, 0), 1, "neutral mishaps");
        close(LuckMath.mishapOdds(0, 200), 2, "full Hex doubles mishaps");
        close(LuckMath.mishapOdds(200, 0), .5, "full Luck halves mishaps");
        close(LuckMath.goodOdds(200, 0), 1.5, "full Luck");
        close(LuckMath.goodOdds(0, 200), .5, "full Hex");
        for (int l = 0; l <= 200; l += 10) for (int h = 0; h <= 200; h += 10) {
            double m = LuckMath.mishapOdds(l, h), g = LuckMath.goodOdds(l, h);
            check(m >= .5 && m <= 2 && g >= .5 && g <= 1.5, "odds out of range at " + l + "/" + h);
        }

        // skew: untouched up to 100 net, leans to the chosen end past it, stays in [0, 1)
        for (int r = 0; r < 100; r++) {
            double roll = r / 100d;
            close(LuckMath.skew(roll, 100, true), roll, "no skew at 100");
            close(LuckMath.skew(roll, -60, false), roll, "no skew at -60");
            double up = LuckMath.skew(roll, 200, true), down = LuckMath.skew(roll, -200, false);
            check(up >= roll && up < 1, "lucky skew moves up");
            check(down <= roll && down >= 0, "unlucky skew moves down");
        }

        // FateOdds with the 200 range: past 100 the Wheel always leaves Gold, and Netherite gets likelier
        for (int seq = 0; seq <= 9; seq++) {
            for (int sign : new int[]{-1, 1}) {
                for (int r = 0; r < 100; r++) {
                    int tier = FateOdds.outcome(seq, sign * 150, r / 100d, .5);
                    check(tier != 3 && (sign > 0 ? tier > 3 : tier < 3), "past 100 always leaves Gold on the right side");
                }
            }
            int best100 = 0, best200 = 0, worst100 = 0, worst200 = 0;
            for (int m = 0; m < 1000; m++) {
                double roll = m / 1000d;
                if (FateOdds.outcome(seq, 100, .5, roll) == 6) best100++;
                if (FateOdds.outcome(seq, 200, .5, roll) == 6) best200++;
                if (FateOdds.outcome(seq, -100, .5, roll) == 0) worst100++;
                if (FateOdds.outcome(seq, -200, .5, roll) == 0) worst200++;
            }
            check(best200 >= best100, "Luck 200 is at least as likely as 100 to hit Netherite (seq " + seq + ")");
            check(worst200 > worst100, "Hex 200 is likelier than 100 to hit Wood (seq " + seq + ")");
        }
        // roll costs: Gold free, the farther from Gold the dearer
        close(LuckMath.rollCost(3), 0, "Gold");
        close(LuckMath.rollCost(6), 3, "Netherite");
        close(LuckMath.rollCost(0), 3, "Wood");
        System.out.println("WheelOfFortuneOddsTest passed");
    }
}
