package net.lukario.circleofinevitability.item.spirit_forge.station;

import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.item.spirit_forge.SmithHelp;

import java.util.function.IntUnaryOperator;

/**
 * The awakening: the altar plays a row of runes, the smith repeats it, and it grows by one rune each round. Plain numbers, one tick at
 * a time. Mistakes are counted by whoever keeps the blade, for they stay on it. 'help'
 * is what the smith's pathway is worth (SmithHelp), 0 for none. Whoever stands above the ingot is shown fewer runes, of any pathway.
 */
public final class RuneGame {

    public enum Event { NONE, LIT, RIGHT, WRONG, ROUND, DONE }

    public boolean running, showing;
    private int[] row = {};
    /** Runes of this round, of them right so far, ticks since something happened, and how many of the whole row were ever paid for. */
    public int length, done, wait;
    private int paid;
    /** The rune that is lit, or -1, and the ticks it stays so. */
    public int lit = -1;
    private int litFor;
    private int next;

    /**
     * The longest row a smith of that Sequence is shown over an ingot of this one. Every weighted step the smith stands above the ingot
     * takes a rune off it; for Sequence 0 above a weaker ingot there is only ever one.
     */
    public static int lastLength(int sequence, int smith) {
        int full = Math.round(ForgeTuning.at(sequence, ForgeTuning.LAST_ROW_WEAK, ForgeTuning.LAST_ROW_STRONG));
        double lead = SequenceGap.weighted(smith, sequence);
        if (lead <= 0) return full;
        return smith <= 0 ? 1 : Math.max(1, full - (int) Math.round(lead));
    }
    /** The row the first round has, when the longest one is that long. */
    public static int firstLength(int longest) { return Math.min(ForgeTuning.FIRST_ROW, longest); }
    public static int beat(int sequence, float help) { return Math.round(ForgeTuning.at(sequence, ForgeTuning.BEAT_WEAK, ForgeTuning.BEAT_STRONG) * SmithHelp.beat(help)); }
    /** Every rune of every round. */
    public static int runesInAll(int longest) {
        int all = 0;
        for (int length = firstLength(longest); length <= longest; length++) all += length;
        return all;
    }
    /** The longest row of the game that runs, 0 while none does. */
    public int longest() { return row.length; }
    /** So many wrong runes, and the spirit strikes back. */
    public static int mostWrong(float help) { return ForgeTuning.WRONG_RUNES + SmithHelp.extraMistakes(help); }
    /** With as many wrong runes as make the spirit strike back it is the least there is. */
    public static float score(int wrong, float help) {
        return wrong >= mostWrong(help) ? ForgeTuning.AWAKEN_LEAST : Math.max(ForgeTuning.AWAKEN_LEAST, 1 - ForgeTuning.WRONG_COSTS * SmithHelp.wrongCosts(help) * wrong);
    }

    /** @param random gives a number from 0 up to, not including, what it is asked */
    public void start(int sequence, int smith, IntUnaryOperator random) {
        running = true;
        row = new int[lastLength(sequence, smith)];
        for (int i = 0; i < row.length; i++) {
            row[i] = random.applyAsInt(ForgeTuning.RUNES);
            // never three of the same one after the other: nobody could count them
            if (i > 1 && row[i] == row[i - 1] && row[i] == row[i - 2]) row[i] = (row[i] + 1 + random.applyAsInt(ForgeTuning.RUNES - 1)) % ForgeTuning.RUNES;
        }
        length = firstLength(row.length);
        paid = 0;
        show();
    }

    public void stop() {
        running = showing = false;
        lit = -1;
        length = done = 0;
        row = new int[0];
    }

    /** The row from its beginning, after a breath. */
    private void show() {
        showing = true;
        next = done = 0;
        wait = -ForgeTuning.BREATH;
        lit = -1;
    }

    public Event tick(int sequence, float help) {
        if (!running) return Event.NONE;
        if (lit >= 0 && --litFor <= 0) lit = -1;
        wait++;
        if (!showing) {
            if (wait >= ForgeTuning.IDLE) show();
            return Event.NONE;
        }
        int beat = beat(sequence, help);
        if (wait < 0) return Event.NONE;
        if (next >= length) {
            if (wait >= beat) { showing = false; wait = 0; }
            return Event.NONE;
        }
        if (next > 0 && wait < beat) return Event.NONE;
        light(row[next++], beat * 7 / 10);
        wait = 0;
        return Event.LIT;
    }

    private void light(int rune, int ticks) { lit = rune; litFor = Math.max(3, ticks); }

    /** The smith may press now. */
    public boolean listens() { return running && !showing && wait >= ForgeTuning.PRESS_REST; }
    /** This rune would be right, and nobody has paid for it yet (a row played again costs nothing twice). */
    public boolean costs(int rune) { return listens() && row[done] == rune && paid < done + before(); }
    private int before() {
        int all = 1;
        for (int i = ForgeTuning.FIRST_ROW; i < length; i++) all += i;
        return all;
    }

    /** ROUND: the last rune of this round was right. DONE: of all rounds. After WRONG the same round is shown again. */
    public Event press(int rune) {
        if (!listens() || rune < 0 || rune >= ForgeTuning.RUNES) return Event.NONE;
        if (row[done] != rune) {
            show();
            return Event.WRONG;
        }
        paid = Math.max(paid, done + before());
        light(rune, 6);
        wait = 0;
        if (++done < length) return Event.RIGHT;
        if (length >= row.length) {
            running = false;
            return Event.DONE;
        }
        length++;
        show();
        light(rune, 6);
        return Event.ROUND;
    }

    /** What comes next; for tests only. */
    public int answer() { return listens() ? row[done] : -1; }
}
