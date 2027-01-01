package net.lukario.circleofinevitability.item.spirit_forge;

/**
 * How hot metal looks: one scale from 0 (cold) to 1 (white hot) for the crucible, the billet, the blade and everything that is said about them.
 * Server and client, no game classes.
 *
 *   Heat.colour(.55f)          // 0xRRGGBB
 *   Heat.of(.55f)              // Heat.ORANGE
 */
public enum Heat {
    //     from this heat on
    DARK(0),
    RED(.25f),
    ORANGE(.5f),
    WHITE(.8f);

    /** The colours along the scale; in between they mix. Each is brighter than the one before. */
    private static final float[] AT =  {0,        .3f,      .6f,      .8f,      1};
    private static final int[] COLOUR = {0x241815, 0xB5200F, 0xFF7A18, 0xFFC84A, 0xFFF6DC};

    private final float from;

    Heat(float from) { this.from = from; }

    /** The least heat that is called this. */
    public float from() { return from; }

    /** What this heat is called. */
    public static Heat of(float heat) {
        Heat out = DARK;
        for (Heat one : values()) if (heat >= one.from) out = one;
        return out;
    }

    /** The colour of metal this hot (RGB). A number outside 0..1 is the nearest. */
    public static int colour(float heat) {
        if (!(heat > 0)) return COLOUR[0];
        for (int i = 1; i < AT.length; i++)
            if (heat < AT[i]) return SpiritForgeLook.mix(COLOUR[i - 1], COLOUR[i], (heat - AT[i - 1]) / (AT[i] - AT[i - 1]));
        return COLOUR[COLOUR.length - 1];
    }

    /** How much light of its own it gives (0..15): none while dark, all of it when white. */
    public static int light(float heat) {
        return Math.round(15 * Math.clamp((heat - .1f) / .6f, 0, 1));
    }
}
