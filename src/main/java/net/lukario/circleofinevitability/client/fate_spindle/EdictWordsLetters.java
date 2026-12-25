package net.lukario.circleofinevitability.client.fate_spindle;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

/**
 * A hand of single strokes, as a needle would sew it: every letter is one or a few lines, none of them has a width of its own. An x is
 * 10 high, a capital 15, a tail goes down to -5.
 *
 * A letter is written "how far on it moves | stroke ; stroke": a stroke is s (bent softly through its points) or l (straight from point to
 * point), then x y x y ... So a new letter is one more line. Accents are taken off and put back as a small mark. Plain Java.
 */
final class EdictWordsLetters {

    /** width: how far on the next letter begins. strokes: x y x y ..., already smooth. */
    record Letter(float width, float[][] strokes) {}

    static final float HIGH = 15, LOW = -5;
    /** Between two points of a soft stroke so many more are put. */
    private static final int FINE = 4;

    private static final Map<Character, Letter> LETTERS = new HashMap<>();

    private static void letter(char c, String how) {
        int bar = how.indexOf('|');
        String[] parts = how.substring(bar + 1).isBlank() ? new String[0] : how.substring(bar + 1).split(";");
        float[][] strokes = new float[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            String[] words = parts[i].trim().split("\\s+");
            float[] at = new float[words.length - 1];
            for (int j = 0; j < at.length; j++) at[j] = Float.parseFloat(words[j + 1]);
            strokes[i] = words[0].equals("s") ? soft(at) : at;
        }
        LETTERS.put(c, new Letter(Float.parseFloat(how.substring(0, bar).trim()), strokes));
    }

    /** A curve through all the points (Catmull-Rom). */
    private static float[] soft(float[] p) {
        int n = p.length / 2;
        float[] out = new float[((n - 1) * FINE + 1) * 2];
        for (int i = 0, o = 0; i < n; i++) {
            int a = Math.max(0, i - 1) * 2, b = i * 2, c = Math.min(n - 1, i + 1) * 2, d = Math.min(n - 1, i + 2) * 2;
            for (int k = 0; k < (i < n - 1 ? FINE : 1); k++) {
                float t = k / (float) FINE, tt = t * t, ttt = tt * t;
                for (int xy = 0; xy < 2; xy++)
                    out[o++] = .5f * (2 * p[b + xy] + (p[c + xy] - p[a + xy]) * t + (2 * p[a + xy] - 5 * p[b + xy] + 4 * p[c + xy] - p[d + xy]) * tt + (3 * p[b + xy] - p[a + xy] - 3 * p[c + xy] + p[d + xy]) * ttt);
            }
        }
        return out;
    }

    static {
        letter(' ', "6|");
        letter('A', "13.5|s -.5 .6 1 .8 6 15 ; s 6 15 10.6 1.4 11.8 .3 12.8 .8 ; s 2.6 5.4 6 6 9.4 5.4");
        letter('B', "12|l .8 15 .8 0 ; s -.8 14 3 15.3 7.5 14.6 8.6 11.6 6.6 8.6 1 7.8 ; s 1 7.8 7 8 10 5.4 9.4 1.8 5.6 -.2 -.8 .3");
        letter('C', "12.5|s 10.2 12 8.8 14.4 6 15.2 2 12.6 .2 7.4 2 2.4 6 -.2 9 .8 10.8 3.2");
        letter('D', "13|l .8 15 .8 0 ; s -.8 14.3 4 15.2 9.2 12.6 11 7.6 9 2.2 4 -.1 -.8 .2");
        letter('E', "11.5|s 9 13 8.4 15 4 15 .8 15 ; l .8 15 .8 0 ; s .8 0 5 -.2 8.8 0 9.8 2.4 ; s .8 7.9 4 8.2 7.2 7.9");
        letter('F', "10.5|s 9.2 12.8 8.6 15 4 15 .8 15 ; s .8 15 .8 6 .4 1 -.8 -.4 ; s .8 7.9 4 8.2 7 7.9");
        letter('G', "13|s 10.2 12 8.8 14.4 6 15.2 2 12.6 .2 7.4 2 2.4 6 -.2 9.2 1.4 10.4 4.4 ; s 6 6.8 8.4 7 10.6 6.8 ; s 10.4 7 10.4 2 10.2 -3 8 -4.8");
        letter('H', "13|s -.6 14.4 .8 14.8 .8 8 .8 0 ; s 10.4 15 10.4 6 10.6 1 12.2 .4 ; s .8 7.8 5 8.4 10.4 7.8");
        letter('I', "5.5|l 1.6 15 1.6 0 ; s -.6 14.6 1.6 15 3.8 14.8 ; s -.6 .2 1.6 0 3.8 .3");
        letter('J', "9|s 2 14.6 5 15 7.6 14.8 ; s 5.4 15 5.6 6 4.8 0 2 -3.4 -.6 -2.4");
        letter('K', "11.8|s -.6 14.4 .8 14.8 .8 8 .8 0 ; s 9.4 15 6 11 .9 7.2 ; s 2.8 8.6 6.4 5 9.2 .8 11.4 .4");
        letter('L', "10.5|s -.6 14.4 .8 14.8 .8 8 .8 .4 ; s .8 .4 4 -.2 7.8 0 9.2 2.4");
        letter('M', "16.5|s -.8 .4 .4 1 2 15 ; l 2 15 7.4 3.4 12.8 15 ; s 12.8 15 13.8 4 14.4 .8 16 .5");
        letter('N', "13.5|s -.6 .2 .8 1 .8 8 .8 15 ; l .8 15 10.6 0 ; s 10.6 0 10.6 8 10.8 14 12.4 15.2");
        letter('O', "13.2|s 6 15.1 2 12.6 .1 7.5 2 2.4 6 -.1 10 2.4 11.8 7.5 10 12.6 6 15.1 4.6 14.6");
        letter('P', "11.5|l .8 15 .8 0 ; s -.8 14 3.4 15.3 8 14.2 9.6 11 7.6 7.6 3 6.8 .8 7.2");
        letter('Q', "13.2|s 6 15.1 2 12.6 .1 7.5 2 2.4 6 -.1 10 2.4 11.8 7.5 10 12.6 6 15.1 4.6 14.6 ; s 6.4 4 9 1.4 11 -2 13 -2.6");
        letter('R', "12|l .8 15 .8 0 ; s -.8 14 3.4 15.3 8 14.2 9.4 11.2 7.4 8 .8 7.4 ; s 4.6 7.6 8 3 9.8 .6 11.8 .5");
        letter('S', "11|s 9 12 7.8 14.6 4.8 15.2 1.6 13.4 1.4 10.4 4.8 7.9 8.4 6 9.2 2.8 6.6 0 2.8 .1 .2 3");
        letter('T', "11.5|s -.6 12.8 .4 14.8 5 14.9 9.8 15 11 16 ; s 5.2 15 5.2 6 5.4 1 7 .2");
        letter('U', "13|s -.6 14.6 .8 14.8 .8 6 2.2 1.4 5.4 -.1 9 1.6 10.4 5 ; s 10.4 15 10.4 5 10.8 1 12.4 .5");
        letter('V', "12|s -.8 14.6 .6 14.4 5.6 0 ; s 5.6 0 10.6 14 12.2 15.4");
        letter('W', "17|s -.8 14.6 .6 14.4 4.2 0 ; l 4.2 0 8 11.6 11.8 0 ; s 11.8 0 15.4 14 17 15.4");
        letter('X', "12|s -.6 14.8 1.4 14.4 9.4 .8 11.4 .3 ; s 10.6 15 5.6 7.5 .2 0");
        letter('Y', "12|s -.8 14.8 .8 14.4 5.4 7.4 ; s 10.8 15.2 5.4 7.4 5 2 3.4 -.6");
        letter('Z', "11.5|s 0 12.8 .8 14.9 5 14.9 9.4 15 ; l 9.4 15 .2 .2 ; s .2 .2 5 0 9.2 .1 10.2 2.4");

        letter('a', "10.6|s 8 8.6 5 10.1 1.6 8.8 .1 5 1.4 1.3 4.2 .1 7 2 8 5 ; s 8.1 10 8 5 8.2 1.4 9.4 .1 10.6 .8");
        letter('b', "10.2|s -.7 14 .6 15 .6 8 .6 1.2 ; s .6 7 3.4 10 7 9.2 8.8 5.4 7.4 1.2 4 -.1 .6 1.6");
        letter('c', "9|s 8 8 6.8 9.8 4.4 10 1.4 8.4 .1 5 1.3 1.4 4.4 0 7.2 1 8.4 2.6");
        letter('d', "10.6|s 8 8.4 5 10.1 1.6 8.8 .1 5 1.4 1.3 4.2 .1 7 2 8 5 ; s 6.6 15 8 15.2 8 6 8.2 1.4 9.4 .1 10.6 .8");
        letter('e', "9.2|s .3 5 4 5.6 7.8 6.6 6.8 9.4 4.4 10.1 1.4 8.4 .1 5 1.4 1.4 4.6 0 7.4 1 8.6 2.8");
        letter('f', "6.6|s 7.6 13.6 6.4 15.3 4 14.8 2.8 12 2.8 5 2.4 0 .6 -3.6 ; s -.8 9.4 2.8 10 6 9.8");
        letter('g', "10|s 8 8.6 5 10.1 1.6 8.8 .1 5 1.4 1.5 4.2 .3 7 2.2 8 5 ; s 8.1 10 8 2 7.2 -3 4 -5.1 .6 -4 .4 -2.2");
        letter('h', "10.6|s -.7 14 .6 15 .6 8 .6 0 ; s .6 6.6 3.4 9.8 6.4 9.6 7.6 7 7.6 3 8.2 .6 9.4 .1 10.6 .8");
        letter('i', "4.6|s -.7 9 .6 10 .7 5 1 1 2.4 .1 3.8 .8 ; s .5 13.2 1 14.2 1.4 13.4 .6 13");
        letter('j', "5.2|s .8 9 2.2 10 2.3 2 1.6 -3 -.8 -5 -2.6 -3.8 ; s 2 13.2 2.5 14.2 2.9 13.4 2.1 13");
        letter('k', "10|s -.7 14 .6 15 .6 8 .6 0 ; s 7.6 9.4 5.6 9.9 3 7 .7 5.2 ; s 2.8 6.4 5.4 4 7.2 .8 8.6 .1 10 .8");
        letter('l', "4.8|s -.7 14 .6 15 .7 8 .8 2 1.8 .2 3.4 .4 4.2 1.2");
        letter('m', "16.2|s -.7 9 .6 10 .6 5 .6 0 ; s .6 6.6 3 9.8 5.6 9.6 6.6 7 6.6 0 ; s 6.6 6.6 9 9.8 11.8 9.6 12.9 7 12.9 3 13.5 .6 14.8 .1 16 .8");
        letter('n', "10.6|s -.7 9 .6 10 .6 5 .6 0 ; s .6 6.6 3.4 9.8 6.4 9.6 7.6 7 7.6 3 8.2 .6 9.4 .1 10.6 .8");
        letter('o', "9.8|s 4.5 10.1 1.5 8.6 .1 5 1.5 1.4 4.5 -.1 7.5 1.4 8.9 5 7.5 8.6 4.5 10.1 3.4 9.4");
        letter('p', "10.2|s -.7 9 .6 10 .6 2 .6 -5 ; s .6 7 3.4 10 7 9.2 8.8 5.4 7.4 1.2 4 -.1 .6 1.6");
        letter('q', "10.2|s 8 8.6 5 10.1 1.6 8.8 .1 5 1.4 1.3 4.2 .1 7 2 8 5 ; s 8.1 10 8 2 8 -4 9.8 -5 10.6 -3.8");
        letter('r', "7.8|s -.7 9 .6 10 .6 5 .6 0 ; s .6 6 2.4 9 5 10.2 7 9.2");
        letter('s', "8|s 6.8 8.4 5.6 10 3.4 10.1 1 8.6 1.4 6.4 4.4 5 6.8 3.4 6.4 1 3.6 -.1 1 .5 -.4 2");
        letter('t', "6.6|s 2.4 14 2.4 8 2.4 3 3.2 .6 4.8 .1 6.4 1 ; s -.8 9.4 2.4 10 5.4 9.8");
        letter('u', "10.6|s -.7 9 .6 10 .6 5 1.2 1.4 3.6 .1 6.4 1.4 7.8 4.4 ; s 7.9 10 7.8 5 8.2 1.2 9.4 .1 10.6 .8");
        letter('v', "9.2|s -.7 9.2 .6 9.6 4 .1 ; s 4 .1 7.2 7.4 8 10.2 9.4 10");
        letter('w', "13.4|s -.7 9.2 .6 9.6 3.4 .1 ; l 3.4 .1 6.2 8 8.8 .1 ; s 8.8 .1 11.4 7.4 12.2 10.2 13.6 10");
        letter('x', "9.4|s -.6 9.6 1.2 9.4 7 .6 9 .4 ; s 8.2 10 4.4 5 .2 0");
        letter('y', "9.2|s -.7 9.2 .6 9.6 4.2 1 ; s 8.4 10 4.2 1 2.2 -3.6 -.2 -5 -1.4 -3.8");
        letter('z', "8.8|s .2 8.4 1 10 4 9.9 7.2 10 ; l 7.2 10 .4 .2 ; s .4 .2 4 0 7 .1 8 1.6");

        letter('0', "10|s 4.4 14.1 1.2 11.4 .3 7 1.2 2.6 4.4 -.1 7.6 2.6 8.5 7 7.6 11.4 4.4 14.1");
        letter('1', "7|s .4 11 2.4 12.4 3.6 14.2 ; l 3.6 14.2 3.6 0 ; s 1 .2 3.6 0 6 .2");
        letter('2', "9.6|s .6 11 1.8 13.6 4.4 14.2 7.4 12.4 7.2 9 .3 .2 ; s .3 .2 4 .2 7.6 0 8.6 1.8");
        letter('3', "9.6|s .8 12.4 3.6 14.2 7 13 7.2 9.8 3.2 7.8 7.6 6.4 8.2 2.8 5 0 .4 1.4");
        letter('4', "10|l 6 0 6 14.2 .2 4.4 9 4.4");
        letter('5', "9.6|l 7.6 14 1.6 14 1 8 ; s 1 8 4.4 9.2 7.8 7.2 8.2 3.6 5.4 .2 .4 1.2");
        letter('6', "9.8|s 7 13.6 3.4 11.6 .8 7 .9 3 3.6 0 7.2 1.6 8.2 5 5.6 8.4 2 7.2 .9 4.4");
        letter('7', "9|s .2 12.6 .8 14 4 14 8 14 ; s 8 14 5 8 3 0");
        letter('8', "9.6|s 4.4 7.6 1.4 9.6 1.6 13 4.4 14.2 7.2 13 7.4 9.6 4.4 7.6 .8 5 1.2 1.4 4.4 -.1 7.6 1.4 8 5 4.4 7.6");
        letter('9', "9.8|s 7.9 9.6 6.8 6.8 3.2 5.8 .6 8.6 1.4 12.6 5.2 14.1 7.9 11.2 7.9 7 5.4 2.4 1.8 .4");

        letter('.', "4.4|s 1 0 1.6 1 2.2 .2 1.2 -.2");
        letter(',', "4.4|s 1.4 1 2 0 1.6 -1.8 .4 -3");
        letter(':', "4.4|s 1 0 1.6 1 2.2 .2 1.2 -.2 ; s 1 7 1.6 8 2.2 7.2 1.2 6.8");
        letter(';', "4.4|s 1.4 1 2 0 1.6 -1.8 .4 -3 ; s 1 7 1.6 8 2.2 7.2 1.2 6.8");
        letter('!', "4.6|s 1.8 15 1.6 9 1.4 4 ; s .8 0 1.4 1 2 .2 1 -.2");
        letter('?', "8.6|s .6 12 2 14.6 4.8 15 6.8 12.8 6 9.6 3.4 7.4 3.2 4.2 ; s 2.6 0 3.2 1 3.8 .2 2.8 -.2");
        letter('\'', "3.6|s 1.4 15.4 1.6 13.6 .8 11.6");
        letter('"', "5.6|s 1.2 15.4 1.4 13.6 .8 11.6 ; s 3.6 15.4 3.8 13.6 3.2 11.6");
        letter('-', "7.4|s .4 5.4 3 6 5.8 5.6");
        letter('(', "5|s 4 16 1.4 12 .6 6.5 1.4 1 4 -3");
        letter(')', "5|s .4 16 3 12 3.8 6.5 3 1 .4 -3");
        letter('/', "7|l 6 15.4 .2 -1.6");
        letter('+', "9|l 4 9.6 4 1.6 ; l 0 5.6 8 5.6");
        letter('%', "12|l 10 14.4 1 -.2 ; s 2.4 14 .6 11.6 2.4 9.4 4.2 11.6 2.4 14 ; s 8.8 5 7 2.6 8.8 .4 10.6 2.6 8.8 5");
        letter('&', "12|s 11 5 8.4 1 4 -.1 .8 2 1.4 5.6 6 9.6 6.4 13 4 14.6 2 12.6 3.4 9 8 3 11.4 .2");
    }

    private EdictWordsLetters() {}

    /** The letter, one that stands for it, or null. */
    static Letter of(char c) {
        Letter own = LETTERS.get(c);
        if (own != null) return own;
        return switch (c) {
            case '\u2018', '\u2019', '\u00B4', '`' -> LETTERS.get('\'');
            case '\u201C', '\u201D', '\u201E', '\u00AB', '\u00BB' -> LETTERS.get('"');
            case '\u2013', '\u2014', '\u2212', '_' -> LETTERS.get('-');
            case '[', '{', '<' -> LETTERS.get('(');
            case ']', '}', '>' -> LETTERS.get(')');
            default -> null;
        };
    }

    /** What is sewn for these words: accents apart from their letters, a letter it does not know as '\0'. */
    static String plain(String words) {
        String apart = Normalizer.normalize(words.replace("\u2026", "...").replace("\u00DF", "ss").replace('\n', ' '), Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < apart.length(); i++) {
            char c = apart.charAt(i);
            if (Character.getType(c) == Character.NON_SPACING_MARK) out.append('\u0301');
            else if (Character.isWhitespace(c)) out.append(' ');
            else out.append(of(c) == null ? '\0' : c);
        }
        return out.toString();
    }

    /** Can these words be sewn (nearly all of their letters are known)? If not, the game's own letters have to say them. */
    static boolean canSew(String words) {
        String plain = plain(words);
        long unknown = plain.chars().filter(c -> c == 0).count(), letters = plain.chars().filter(c -> c != ' ').count();
        return letters > 0 && unknown * 5 <= letters;
    }

    private static final Letter MARK = new Letter(0, new float[][]{{-6.2f, 11.6f, -4.4f, 13.6f}}), KNOT = new Letter(8, new float[][]{soft(new float[]{1, 2, 6, 8, 6, 2, 1, 8, 3.5f, 5})});

    /** For one character of plain(...). */
    static Letter sewn(char c) {
        return c == '\u0301' ? MARK : c == 0 ? KNOT : of(c);
    }
}
