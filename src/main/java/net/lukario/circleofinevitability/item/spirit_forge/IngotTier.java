package net.lukario.circleofinevitability.item.spirit_forge;

/**
 * What an ingot of each Sequence is worth, one line each: a sword's damage asleep, the spirit damage it adds awake, the
 * spirituality it drains each second awake, and what each hit costs on top. First guesses, for testing.
 */
public enum IngotTier {
    //   Sequence, metal,      asleep, spirit, drain/s, a hit
    SEQ_9(9, Metal.IRON,       6,      4,      4,       3),
    SEQ_8(8, Metal.IRON,       6,      6,      12,      8),
    SEQ_7(7, Metal.IRON,       6,      9,      36,      20),
    SEQ_6(6, Metal.DIAMOND,    7,      13,     135,     64),
    SEQ_5(5, Metal.DIAMOND,    7,      18,     415,     155),
    SEQ_4(4, Metal.DIAMOND,    7,      25,     970,     325),
    SEQ_3(3, Metal.NETHERITE,  8,      33,     2100,    600),
    SEQ_2(2, Metal.NETHERITE,  8,      43,     3400,    785),
    SEQ_1(1, Metal.NETHERITE,  8,      55,     5200,    860),
    SEQ_0(0, Metal.NETHERITE,  8,      70,     17700,   1000);

    public enum Metal { IRON, DIAMOND, NETHERITE }

    private final int sequence;
    private final Metal metal;
    private final float asleep, spirit, drainPerSecond, hitCost;

    IngotTier(int sequence, Metal metal, float asleep, float spirit, float drainPerSecond, float hitCost) {
        this.sequence = sequence; this.metal = metal; this.asleep = asleep; this.spirit = spirit;
        this.drainPerSecond = drainPerSecond; this.hitCost = hitCost;
    }

    public int sequence() { return sequence; }
    public Metal metal() { return metal; }
    public float asleep() { return asleep; }
    public float spirit() { return spirit; }
    public float drainPerSecond() { return drainPerSecond; }
    public float hitCost() { return hitCost; }

    /** 9 (weakest) .. 0; a number outside is the nearest. */
    public static IngotTier of(int sequence) { return values()[9 - Math.min(9, Math.max(0, sequence))]; }
}
