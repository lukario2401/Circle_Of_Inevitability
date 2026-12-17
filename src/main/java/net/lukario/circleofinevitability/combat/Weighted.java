package net.lukario.circleofinevitability.combat;

import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

/**
 * A random pick where some choices are more likely than others ("weight 60 against a total of 100 = 60%").
 *
 *   MobAbility cast = Weighted.pick(choices, MobAbility::weight, random::nextInt);        // null if none can come
 *   int i = Weighted.index(choices, MobAbility::weight, random::nextInt);                  // its place, or -1
 *   int tier = Weighted.index(new int[] {60, 30, 10}, random::nextInt);                     // 0, 1 or 2
 *   Seen s = Weighted.pickAt(seen, one -> WEIGHTS[sequence(one)], random.nextDouble());   // weights with fractions
 *
 * A weight of 0 or less never comes up. With whole-number weights it rolls once (nextInt of the total); with
 * fractions it takes a roll from 0 to just under 1 and walks the list. Plain Java on purpose (no Minecraft classes),
 * so tests can run it without starting the game: pass random::nextInt from a RandomSource or a java.util.Random.
 */
public final class Weighted {

    private Weighted() {}

    // =========================
    // Whole-number weights
    // =========================

    /** The sum of the weights above 0. */
    public static <T> int total(List<T> items, ToIntFunction<? super T> weight) {
        int total = 0;
        for (T item : items) {
            int w = weight.applyAsInt(item);
            if (w > 0) total += w;
        }
        return total;
    }

    /** Where in 'items' the pick landed, or -1 when nothing has a weight above 0. 'nextInt' is called once at most. */
    public static <T> int index(List<T> items, ToIntFunction<? super T> weight, IntUnaryOperator nextInt) {
        int total = total(items, weight);
        if (total <= 0) return -1;
        int roll = nextInt.applyAsInt(total);
        for (int i = 0; i < items.size(); i++) {
            int w = weight.applyAsInt(items.get(i));
            if (w <= 0) continue;
            roll -= w;
            if (roll < 0) return i;
        }
        return -1;
    }

    /** One of 'items' by weight, or null when nothing has a weight above 0. */
    public static <T> T pick(List<T> items, ToIntFunction<? super T> weight, IntUnaryOperator nextInt) {
        int i = index(items, weight, nextInt);
        return i < 0 ? null : items.get(i);
    }

    /** The same for a plain array of weights: which of them came up, or -1 when none is above 0. */
    public static int index(int[] weights, IntUnaryOperator nextInt) {
        int total = 0;
        for (int w : weights) if (w > 0) total += w;
        if (total <= 0) return -1;
        int roll = nextInt.applyAsInt(total);
        for (int i = 0; i < weights.length; i++) {
            if (weights[i] <= 0) continue;
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return -1;
    }

    /**
     * Which of 'weights' a roll from 0 to just under 1 lands on (the roll is spread over the total), or -1 when none is
     * above 0. For a roll you already have, such as one a test passes in.
     */
    public static int indexAt(int[] weights, double roll01) {
        int total = 0;
        for (int w : weights) if (w > 0) total += w;
        if (total <= 0) return -1;
        double roll = roll01 * total;
        int last = -1;
        for (int i = 0; i < weights.length; i++) {
            if (weights[i] <= 0) continue;
            last = i;
            roll -= weights[i];
            if (roll < 0) return i;
        }
        return last;
    }

    // =========================
    // Weights with fractions
    // =========================

    /** The sum of the weights above 0. */
    public static <T> double totalOf(List<T> items, ToDoubleFunction<? super T> weight) {
        double total = 0;
        for (T item : items) {
            double w = weight.applyAsDouble(item);
            if (w > 0) total += w;
        }
        return total;
    }

    /**
     * Where in 'items' a roll from 0 to just under 1 lands, the roll spread over the total of the weights, or -1 when
     * nothing has a weight above 0. If rounding leaves a sliver at the end, the last item with a weight gets it.
     */
    public static <T> int indexAt(List<T> items, ToDoubleFunction<? super T> weight, double roll01) {
        double total = totalOf(items, weight);
        if (!(total > 0)) return -1;
        double roll = roll01 * total;
        int last = -1;
        for (int i = 0; i < items.size(); i++) {
            double w = weight.applyAsDouble(items.get(i));
            if (!(w > 0)) continue;
            last = i;
            roll -= w;
            if (roll < 0) return i;
        }
        return last;
    }

    /** One of 'items' for a roll from 0 to just under 1 (random.nextDouble()), or null when nothing has a weight. */
    public static <T> T pickAt(List<T> items, ToDoubleFunction<? super T> weight, double roll01) {
        int i = indexAt(items, weight, roll01);
        return i < 0 ? null : items.get(i);
    }
}
