package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.lukario.circleofinevitability.item.spirit_forge.TemperColours;
import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.util.Mth;

import java.util.Map;

/**
 * The colours of one weapon in the strengths a look needs. 'rgb' is the vein of its Sequence (pale steel while it sleeps), 'accent' the colour of
 * its temper (the vein's again without one). Asleep everything is less than half as strong. Alphas are 0..255 as they are awake.
 */
public record Ink(int rgb, int accent, boolean awake, Shed shed) {

    /** What a sleeping blade leaves behind. */
    private static final int STEEL = 0xC6D2DE;

    /** What a tempered blade sheds along its stroke: a particle in its own colours, how many, and how fast they drift up (minus: down), blocks a tick. */
    record Shed(int accent, ParticleFx fx, int count, double up) {}

    /** One line for each temper, by the Pathway's name as in Tempers; the same particles as client/spirit_forge/TemperAuras, a little larger and shorter. */
    private static final Map<String, Shed> TEMPERS = Map.of(
            "Red Priest", new Shed(0xFF6A24, ParticleFx.of("fx/tail_devourer/ember").color(0xFFFFC878).endColor(0x40FF3A10).size(.07f).endSize(.02f).sizeRandom(.5f).lifetime(10, 8).gravity(-.05f).friction(.9f).glow(), 6, .03),
            "Sun", new Shed(0xFFD050, ParticleFx.of("fx/everlasting/mote").color(0xFFFFE890).endColor(0x00FFB020).size(.08f).endSize(.03f).sizeRandom(.4f).lifetime(12, 8).friction(.93f).glow(), 6, .012),
            "Darkness", new Shed(0x6A3CB4, ParticleFx.of("fx/tail_devourer/wisp_0", "fx/tail_devourer/wisp_1", "fx/tail_devourer/wisp_2").color(0xF09070F0).endColor(0x00402878).size(.09f).endSize(.16f).sizeRandom(.4f).lifetime(14, 8).gravity(.02f).friction(.92f).randomRotation(), 5, -.01),
            "Tyrant", new Shed(0x70C0FF, ParticleFx.of("fx/thunder_god/arc_0", "fx/thunder_god/arc_1", "fx/thunder_god/arc_2").color(0xFFE4F4FF).endColor(0x6070B8FF).size(.13f).sizeRandom(.4f).lifetime(4, 3).randomRotation().glow(), 5, 0),
            "Twilight Giant", new Shed(0xFF9838, ParticleFx.of("fx/chaos_primogenitor/glint").color(0xFFFFD890).endColor(0x80FF8A30).size(.13f).endSize(.04f).sizeRandom(.3f).lifetime(9, 6).gravity(.25f).friction(.95f).glow(), 5, .01),
            "Moon", new Shed(0xE0607C, ParticleFx.of("fx/crescent").color(0xFFFFE8EC).endColor(0x00E0607C).size(.065f).endSize(.045f).sizeRandom(.4f).lifetime(14, 8).friction(.93f).spin(5).randomRotation().glow(), 5, .008));

    /** True when this Pathway's temper has colours and particles here. */
    public static boolean knows(String pathway) { return shed(pathway) != null; }

    /** The temper's own line, or else motes in its colour (TemperColours). */
    private static Shed shed(String pathway) {
        Shed own = TEMPERS.get(pathway);
        if (own != null) return own;
        TemperColours.Look look = TemperColours.of(pathway);
        return look == null ? null : new Shed(look.colour(), ParticleFx.of("fx/everlasting/mote").color(0xFF000000 | look.colour()).endColor(look.colour())
                .size(.08f).endSize(.03f).sizeRandom(.4f).lifetime(12, 8).friction(.93f).glow(), 6, look.up());
    }

    public static Ink of(ForgedWeapon weapon, int vein, boolean awake) {
        if (!awake) return new Ink(STEEL, STEEL, false, null);
        Shed shed = weapon.temper().isPresent() ? shed(weapon.temper().get().pathway()) : null;
        return new Ink(vein, shed == null ? vein : shed.accent, true, shed);
    }

    private int alpha(int alpha) { return Math.min(255, awake ? alpha : alpha * 2 / 5) << 24; }

    public static int mix(int a, int b, float part) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= Math.round(Mth.lerp(part, a >> s & 255, b >> s & 255)) << s;
        return out;
    }

    public int of(int alpha) { return alpha(alpha) | rgb; }
    /** Nearly white, with a breath of the colour. */
    public int bright(int alpha) { return alpha(alpha) | mix(rgb, 0xFFFFFF, .6f); }
    public int deep(int alpha) { return alpha(alpha) | mix(rgb, 0x08060E, .55f); }
    /** Almost black. */
    public int night(int alpha) { return alpha(alpha) | mix(rgb, 0x05030A, .88f); }
    public int accent(int alpha) { return alpha(alpha) | accent; }

    // ---------- strokes

    /** Dark where it began, coloured, bright at its head, with a white line in it when core > 0. */
    public SlashFx on(SlashFx fx, int alpha, int core) {
        return fx.color(of(alpha)).tailColor(deep(alpha / 2)).headColor(bright(alpha)).core(core > 0 ? bright(core) : 0);
    }

    /** Bright all along. */
    public SlashFx thin(SlashFx fx, int alpha) { return fx.color(bright(alpha)).tailColor(of(alpha / 2)).headColor(bright(alpha)); }

    /** In full colour, also in daylight (see-through instead of glowing): the body of a stroke. */
    public SlashFx body(SlashFx fx, int alpha) { return fx.translucent().color(of(alpha)).tailColor(deep(alpha / 2)).headColor(of(alpha)); }

    /** One that takes light away. */
    public SlashFx dark(SlashFx fx, int alpha) { return fx.translucent().color(night(alpha)).tailColor(night(0)).headColor(alpha(alpha) | mix(rgb, 0x05030A, .7f)); }

    // ---------- particles (white and gray pictures)

    /** Bright, fading into the temper's colour (the vein's without one). */
    public ParticleFx lit(ParticleFx fx, int alpha) { return fx.color(bright(alpha)).endColor(accent(0)); }
    /** In the vein's own colour. */
    public ParticleFx in(ParticleFx fx, int alpha) { return fx.color(of(alpha)).endColor(accent(alpha / 4)); }
    public ParticleFx dark(ParticleFx fx, int alpha) { return fx.color(night(alpha)).endColor(night(0)); }
}
