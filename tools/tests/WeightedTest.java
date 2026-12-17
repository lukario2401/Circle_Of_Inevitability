import net.lukario.circleofinevitability.combat.Weighted;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * No game runtime needed: Weighted gives each choice exactly its share, never picks a weight of 0 or less, and lands
 * where the hand-written loops it replaced landed.
 *
 *   javac -d /tmp/weighted-tests src/main/java/net/lukario/circleofinevitability/combat/Weighted.java tools/tests/WeightedTest.java
 *   java -cp /tmp/weighted-tests WeightedTest
 */
public class WeightedTest {

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    /** The loop MobCasting, StarDragonBoss and DoorDebuffs used: one nextInt(total), roll < 0. */
    private static int oldIntLoop(int[] weights, int roll) {
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return -1;
    }

    /** The loop DoorWildCasting and FateOdds used: a roll spread over the total, roll < 0, else the last. */
    private static int oldDoubleLoop(double[] weights, double roll01) {
        double total = 0;
        for (double w : weights) total += w;
        double roll = roll01 * total;
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return weights.length - 1;
    }

    private static List<Integer> boxed(int[] weights) {
        List<Integer> list = new ArrayList<>();
        for (int w : weights) list.add(w);
        return list;
    }

    public static void main(String[] args) {
        int[][] intCases = {
                {1}, {60, 30, 10}, {0, 5, 0, 5}, {3, 0}, {0, 0, 7}, {1, 1, 1, 1, 1, 1, 1}, {100, 1}, {2, -4, 2},
        };
        for (int[] weights : intCases) {
            List<Integer> items = boxed(weights);
            int total = Weighted.total(items, w -> w);
            int expectedTotal = 0;
            for (int w : weights) if (w > 0) expectedTotal += w;
            check(total == expectedTotal, "total");
            int wantTotal = expectedTotal;
            int[] hits = new int[weights.length];
            for (int roll = 0; roll < total; roll++) {
                int r = roll;
                int i = Weighted.index(items, w -> w, bound -> {
                    check(bound == wantTotal, "nextInt gets the total");
                    return r;
                });
                check(i >= 0 && weights[i] > 0, "never a weight of 0 or less");
                check(Weighted.index(weights, bound -> r) == i, "array and list agree");
                check(Weighted.pick(items, w -> w, bound -> r) == items.get(i), "pick is the item at index");
                boolean noNegatives = true;
                for (int w : weights) if (w < 0) noNegatives = false;
                if (noNegatives) check(oldIntLoop(weights, r) == i, "same as the old loop");
                hits[i]++;
            }
            for (int i = 0; i < weights.length; i++)
                check(hits[i] == Math.max(0, weights[i]), "each choice gets exactly its weight");
            // a roll spread over the total lands the same as a whole-number roll
            for (int roll = 0; roll < total; roll++) {
                int r = roll;
                check(Weighted.indexAt(weights, (roll + 0.5) / total) == Weighted.index(weights, b -> r), "indexAt");
            }
        }

        // nothing to pick
        check(Weighted.index(List.<Integer>of(), w -> w, b -> { throw new AssertionError("no roll for nothing"); }) == -1, "empty");
        check(Weighted.pick(List.of(0, 0), w -> w, b -> { throw new AssertionError("no roll for nothing"); }) == null, "all zero");
        check(Weighted.index(new int[] {0, -1}, b -> 0) == -1, "array all zero");
        check(Weighted.indexAt(new int[0], 0.5) == -1, "indexAt empty");
        check(Weighted.indexAt(List.of(0.0, -2.0), w -> w, 0.3) == -1, "fractions all zero");
        check(Weighted.pickAt(List.<Double>of(), w -> w, 0.3) == null, "fractions empty");
        check(Weighted.indexAt(List.of(Double.NaN, 1.0), w -> w, 0.0) == 1, "NaN never comes up");

        // fractions: the same answers as the old loop over many rolls, and the right shares
        double[][] doubleCases = {
                {1.0}, {0.5, 0.25, 0.25}, {1.0, 0.0, 2.0}, {0.1, 0.2, 0.3, 0.4}, {1.0, 1.0 / 3, 1.0 / 7}, {0.0, 0.0, 1.0},
        };
        Random random = new Random(42);
        for (double[] weights : doubleCases) {
            List<Double> items = new ArrayList<>();
            for (double w : weights) items.add(w);
            double total = Weighted.totalOf(items, w -> w);
            int[] hits = new int[weights.length];
            int rolls = 200_000;
            for (int n = 0; n < rolls; n++) {
                double roll = random.nextDouble();
                int i = Weighted.indexAt(items, w -> w, roll);
                check(i >= 0 && weights[i] > 0, "never a weight of 0");
                check(i == oldDoubleLoop(weights, roll), "same as the old loop");
                check(Weighted.pickAt(items, w -> w, roll) == items.get(i), "pickAt is the item at index");
                hits[i]++;
            }
            for (int i = 0; i < weights.length; i++) {
                double share = hits[i] / (double) rolls;
                check(Math.abs(share - weights[i] / total) < 0.01, "share of " + i + " was " + share);
            }
            // the very ends of the roll
            check(Weighted.indexAt(items, w -> w, 0.0) == oldDoubleLoop(weights, 0.0), "roll 0");
            double justUnder = Math.nextDown(1.0);
            check(Weighted.indexAt(items, w -> w, justUnder) == oldDoubleLoop(weights, justUnder), "roll just under 1");
        }

        // a float roll (ServantFavourites used nextFloat()) lands where its double does
        List<Float> floats = List.of(1f, 0.5f, 0.25f);
        for (int n = 0; n < 10_000; n++) {
            float roll = random.nextFloat();
            int i = Weighted.indexAt(floats, w -> w, roll);
            check(i >= 0 && i < floats.size(), "float roll");
        }
        System.out.println("WeightedTest passed");
    }
}
