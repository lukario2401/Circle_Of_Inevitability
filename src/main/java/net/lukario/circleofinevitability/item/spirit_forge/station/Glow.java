package net.lukario.circleofinevitability.item.spirit_forge.station;

/** How hot metal looks, and how it cools: no ticking, the heat of any moment follows from the last time it was written. */
public enum Glow {
    WHITE("white", 0xFFF3D0), ORANGE("orange", 0xFF9A3C), RED("red", 0xC9361E), DARK("dark", 0x6A6570);

    private final String id;
    private final int colour;
    Glow(String id, int colour) { this.id = id; this.colour = colour; }
    public String id() { return id; }
    /** RGB, for pictures that are tinted by it. */
    public int colour() { return colour; }

    public static Glow of(float heat) {
        return heat >= ForgeTuning.WHITE ? WHITE : heat >= ForgeTuning.ORANGE ? ORANGE : heat >= ForgeTuning.RED ? RED : DARK;
    }

    /** What is left of 'heat' after so many ticks. A clock that was set back cools nothing. */
    public static float cooled(float heat, long ticks, float halfLife) {
        if (heat <= 0 || ticks <= 0) return Math.max(0, heat);
        return (float) (heat * Math.pow(.5, ticks / (double) Math.max(1, halfLife)));
    }
}
