package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

/**
 * Every number of The Fate Spindle in one place, one section for each part (docs/FATE_SPINDLE_TUNING.md, part 10, lists
 * them for players). Plain statics, not final, so a game test or a quick balance experiment can change one and put it
 * back. Read them where they are used, times FateSpindle.power(player) where strength matters.
 * Each part owns its section and adds what it needs.
 */
public final class SpindleTuning {
    private SpindleTuning() {}

    // =========================
    // Part 1: core
    // =========================

    /** Effects at full strength in either hand, half anywhere else on you... */
    public static float AWAKE_POWER = 1f, CARRIED_POWER = .5f;
    /** ...and this many times as much for a Beyonder of the Eternal Edict Pathway. */
    public static float OWN_POWER = 1.5f;
    /** Seconds after the last blow before the eye can be closed again. */
    public static int SEAL_CALM_SECONDS = 30;
    // (end of part 1)

    // =========================
    // Part 2: threads and sight
    // =========================
    // (end of part 2)

    // =========================
    // Part 3: weaving
    // =========================
    // (end of part 3)

    // =========================
    // Part 4: the Turning
    // =========================
    // (end of part 4)

    // =========================
    // Part 5: the Edicts
    // =========================
    // (end of part 5)

    // =========================
    // Part 6: escaping death
    // =========================
    // (end of part 6)

    // =========================
    // Part 7: music and bending
    // =========================
    // (end of part 7)

    // =========================
    // Part 8: judgement
    // =========================
    // (end of part 8)

    // =========================
    // Part 10: downsides and prices
    // =========================
    // (end of part 10)
}
