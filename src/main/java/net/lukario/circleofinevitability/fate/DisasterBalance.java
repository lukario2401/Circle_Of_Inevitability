package net.lukario.circleofinevitability.fate;

/**
 * Pure, bounded numbers for Misfortune's mishaps (status/Misfortune) and, mirrored, Fortune's good events
 * (status/GoodFortune). Levels run 0 to TOP (100). Up to 10 every number is exactly what it was when 10 was the top
 * curse (luka 2026-12-19: "10 is very very bad"); past 10 they keep growing, so more is even worse (or better).
 */
public final class DisasterBalance {
    /** The highest level; the old top curse is OLD_TOP. */
    public static final int TOP = 100, OLD_TOP = 10;

    private DisasterBalance() {}

    public static int bounded(int level) { return Math.clamp(level, 0, TOP); }

    /** 0 up to level 10, rising to 1 at level 100: how far past the old top. */
    public static float beyond(int level) {
        return Math.max(0, bounded(level) - OLD_TOP) / (float) (TOP - OLD_TOP);
    }

    /** The chance of a mishap (or a good event) at each roll. */
    public static float chance(int level, boolean mob) {
        int n = Math.min(OLD_TOP, bounded(level));
        float old = mob && n >= 7 ? Math.min(.9f, .5f + (n - 6) * .1f) : Math.min(.5f, n * .05f);
        return Math.min(.95f, old + (.95f - old) * beyond(level));
    }

    /** Ticks before the next roll after one came. */
    public static int recovery(int level, boolean mob) {
        int n = Math.min(OLD_TOP, bounded(level));
        int old = mob && n >= 7 ? Math.max(20, 60 - (n - 6) * 10) : 60;
        return Math.max(mob ? 10 : 20, Math.round(old - (old - (mob ? 10 : 20)) * beyond(level)));
    }

    /** How hard one mishap hits. */
    public static float damage(float maxHealth, int level, boolean catastrophe, boolean mob) {
        int n = Math.min(OLD_TOP, bounded(level));
        float b = beyond(level);
        if (!mob || n < 7) {
            float cap = (catastrophe ? 16f : 10f) * (1 + 1.5f * b), share = (catastrophe ? .3f : .15f) + .25f * b;
            return Math.min(cap, maxHealth * share);
        }
        float old = (12f + n * 2f + maxHealth * (.1f + (n - 6) * .05f)) * (catastrophe ? 1.5f : 1f);
        return Math.min(160f + 340f * b, old * (1 + 2f * b));
    }
}
