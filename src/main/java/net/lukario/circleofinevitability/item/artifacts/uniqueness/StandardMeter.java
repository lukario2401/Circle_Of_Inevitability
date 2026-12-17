package net.lukario.circleofinevitability.item.artifacts.uniqueness;

/**
 * The meter that The Red Priest, The Justiciar, The Black Emperor and The Death Lantern share, in one call:
 *
 *   Uniqueness.create("my_one", "My Uniqueness")
 *           .standardMeter("Law", new String[]{"Statute", "Verdict", "Sentence", "Absolute"},
 *                   0xC9A24B, 0xF0D68C, 0xE07050, 0xFFF3D0)
 *
 * is the same as
 *
 *           .meter("Law")
 *           .level("Statute", 0, 0xC9A24B).level("Verdict", 25, 0xF0D68C)
 *           .level("Sentence", 50, 0xE07050).level("Absolute", 75, 0xFFF3D0)
 *           .gate(sequence -> sequence == 0 ? 3 : sequence <= 2 ? 2 : 0)
 *           .noReturnFrom(3)
 *           .corruption(1 / 8.0, sequence -> sequence == 0 ? .5 : sequence <= 2 ? .25 : sequence <= 4 ? .1 : .05, .5)
 *           .cooldown(4)
 *
 * Anything else (protection, might, its own powers, hiddenMeter...) is still declared as before, and any of the calls
 * above can still be made after it to change one part (a later .cooldown(8) wins, for example).
 */
public final class StandardMeter {
    /** The four level indexes. */
    public static final int FIRST = 0, SECOND = 1, THIRD = 2, LAST = 3;
    /** Where each level starts (corruption 0..100). */
    private static final double[] FROM = {0, 25, 50, 75};
    public static final double GAIN_PER_SECOND = 1 / 8.0, FADES_PER_SECOND = .5;
    /** Ticks between casts (0.2 s). */
    public static final int COOLDOWN = 4;

    private StandardMeter() {}

    /** Where level 'index' starts (0, 25, 50, 75). */
    public static double from(int index) {
        return FROM[Math.clamp(index, 0, FROM.length - 1)];
    }

    /** The level index an ability of this Sequence needs: the last for Sequence 0, the third for 1-2, else the first. */
    public static int gate(int sequence) {
        return sequence == 0 ? LAST : sequence <= 2 ? THIRD : FIRST;
    }

    /** What one cast adds to the meter, by the ability's Sequence. */
    public static double perCast(int sequence) {
        return sequence == 0 ? .5 : sequence <= 2 ? .25 : sequence <= 4 ? .1 : .05;
    }

    /** Declares the standard meter on 'uniqueness' (Uniqueness.standardMeter calls this). */
    static Uniqueness apply(Uniqueness uniqueness, String meter, String[] levelNames, int[] rgbs) {
        if (levelNames.length != FROM.length || rgbs.length != FROM.length)
            throw new IllegalArgumentException("The standard meter has " + FROM.length + " levels: give " + FROM.length
                    + " names and " + FROM.length + " colours (" + uniqueness.id() + ")");
        if (!uniqueness.levels().isEmpty())
            throw new IllegalStateException("Declare the standard meter before any other level (" + uniqueness.id() + ")");
        uniqueness.meter(meter);
        for (int i = 0; i < FROM.length; i++) uniqueness.level(levelNames[i], FROM[i], rgbs[i]);
        return uniqueness
                .gate(StandardMeter::gate)
                .noReturnFrom(LAST)
                .corruption(GAIN_PER_SECOND, StandardMeter::perCast, FADES_PER_SECOND)
                .cooldown(COOLDOWN);
    }
}
