package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.particles.fx.LiveMesh;

import static net.lukario.circleofinevitability.client.fate_spindle.LadiesAtlas.*;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.MOONLIT;
import static net.lukario.circleofinevitability.client.fate_spindle.LadiesFigure.RIVER;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.clamp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.cos;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.lerp;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.mix;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.sin;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.smooth;
import static net.lukario.circleofinevitability.particles.fx.LiveMesh.tint;

/**
 * The law answers: threads out of its words lash out at whoever broke it, wind round them, are drawn tight and let go. One is red.
 * Plain Java, no game classes: SpindleBearers draws it in the game, tools/model_gen/fate_spindle/ladies_preview.py without it.
 */
final class EdictWordsLash {

    /** Ticks: until it strikes, until it is drawn tight, until it is gone. */
    static final float STRIKES = 5, TIGHT = 11, GONE = 26;
    private static final int THREADS = 3, KNOTS = 18, ROUNDS = 3;
    private static final int RED = 0xB03A4A, BRIGHT_RED = 0xD8707C;

    private EdictWordsLash() {}

    /**
     * Draws it, t ticks after the law was broken. All places are camera-relative: (fx, fy, fz) the middle of the words; (x, y, z) the feet of who broke it, tall and wide.
     * own: it is the viewer, in their own eyes: it stays below their view. world: how light it is there.
     */
    static void draw(LiveMesh soft, LiveMesh glow, float t, float fx, float fy, float fz, float x, float y, float z, float tall, float wide, float seed, boolean own, float world) {
        if (t < 0 || t >= GONE) return;
        float out = clamp(t / STRIKES), slack = smooth(TIGHT, TIGHT + 8, t), fade = smooth(GONE, GONE - 9, t), light = lerp(world, .62f, 1);
        float high = tall * (own ? .30f : .58f), dx = x - fx, dy = y + high - fy, dz = z - fz, far = (float) Math.sqrt(dx * dx + dz * dz);
        // to one side of the straight way, so that it is seen as a throw and passes nobody's eyes
        float sx = far < .01f ? 1 : -dz / far, sz = far < .01f ? 0 : dx / far, bow = Math.min(1.4f, .35f + .10f * far) * (own ? 1.5f : 1);
        for (int i = 0; i < THREADS; i++) {
            float own_ = i * 2.4f + seed, side = i % 2 == 0 ? 1 : -1, bent = bow * side * (1 - .28f * i) * (1 - .55f * smooth(STRIKES, TIGHT, t));
            int colour = i == 0 ? RED : i == 1 ? mix(MOONLIT, 0xFFFFFF, .4f) : mix(RIVER, MOONLIT, .5f);
            for (int pass = 0; pass < 2; pass++) {
                if (pass == 1 && i != 0) break;
                LiveMesh m = pass == 0 ? soft : glow;
                m.strand(KNOTS);
                for (int j = 0; j < KNOTS; j++) {
                    float part = j / (KNOTS - 1f), q = part * out, arch = 4 * q * (1 - q), shake = (1 - clamp((t - STRIKES) / 6)) * .10f * q;
                    float a = fade * (1 - .85f * slack) * smooth(0, .10f, part) * (own ? .7f : 1);
                    m.knot(j, fx + dx * q + sx * (bent * arch + shake * sin(t * 1.7f - q * 9 + own_)), fy + dy * q + .30f * arch - slack * .8f * arch + shake * cos(t * 1.9f - q * 8 + own_),
                            fz + dz * q + sz * (bent * arch + shake * sin(t * 1.7f - q * 9 + own_)), (own ? .5f : 1) * (pass == 0 ? (i == 0 ? .042f : .024f) : .19f),
                            tint(pass == 0 ? colour : BRIGHT_RED, pass == 0 ? light : 1, a * (pass == 0 ? 1 : .34f)));
                }
                sew(m, pass == 0 ? STRAND : SOFT);
            }
        }
        if (t < STRIKES) return;
        // round them, one turn after another, wide and then tight
        float wound = smooth(STRIKES, TIGHT, t), tight = smooth(STRIKES + 1, TIGHT + 1, t), falls = slack * slack;
        for (int i = 0; i < ROUNDS; i++) {
            float at = tall * (own ? .16f + .12f * i : .34f + .16f * i) * (1 - .35f * falls), r = lerp(tight, wide * .5f + .55f, wide * .5f + .20f) + .14f * falls, shown = clamp(wound * 1.5f - i * .25f);
            if (shown <= 0) continue;
            int colour = i == 1 ? RED : i == 0 ? MOONLIT : mix(RIVER, 0xFFFFFF, .35f);
            for (int pass = 0; pass < 2; pass++) {
                if (pass == 1 && i != 1) break;
                LiveMesh m = pass == 0 ? soft : glow;
                m.strand(26);
                for (int j = 0; j < 26; j++) {
                    float q = j / 25f * shown, a = seed + i * 2.1f + q * 1.6f * TAU * (i % 2 == 0 ? 1 : -1);
                    m.knot(j, x + sin(a) * r, y + at + .10f * tall * (q - .5f) + .05f * sin(a * 2 + i), z + cos(a) * r, pass == 0 ? (i == 1 ? .040f : .026f) : .16f,
                            tint(pass == 0 ? colour : BRIGHT_RED, pass == 0 ? light : 1, fade * smooth(0, .06f, j / 25f) * smooth(1, .94f, j / 25f) * (pass == 0 ? 1 : .30f)));
                }
                sew(m, pass == 0 ? STRAND : SOFT);
            }
        }
        float flash = smooth(STRIKES + 6, STRIKES, t);
        LadiesAtlas.behind(glow, x, y + high, z, wide * .4f, wide * 1.6f + 1.2f, MOON, tint(BRIGHT_RED, 1, .55f * flash));
    }

    private static final float TAU = (float) (Math.PI * 2);

}
