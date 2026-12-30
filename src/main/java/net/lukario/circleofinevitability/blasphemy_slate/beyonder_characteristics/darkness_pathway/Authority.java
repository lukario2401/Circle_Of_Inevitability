package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.world.phys.Vec3;

/**
 * The five authorities of Darkness, in the order of their points on the sacred emblem. Each has a colour, a sign and a sound of its own, on the emblem over
 * your hotbar, in the lists and on whatever it works on.
 *
 * The id is the last part of every name that belongs to it: the model sign_&lt;id&gt;, the sound a_&lt;id&gt;, the icon permission_&lt;id&gt;, the points
 * point_&lt;id&gt;_dark, _pale, _half, _full and _held.
 */
public enum Authority {
    DARKNESS("darkness", "Darkness", 0xE61D37, 1, 9, 1),
    SPIRIT("spirit", "Spirit Body and Spirituality", 0xE4DCEB, 4, 6, 0),
    CONCEALMENT("concealment", "Concealment", 0x8B8E98, 5, 4, 2),
    MISFORTUNE("misfortune", "Misfortune and Catastrophe", 0x8E3A5C, 6, 4, 1),
    HORROR("horror", "Horror", 0xFF6B5E, 7, 3, 3);

    /** Everything is held in full from this Sequence on. */
    public static final int IN_FULL = 0;

    public final String id, title;
    /** 0xRRGGBB, for texts and icons. */
    public final int rgb;
    /** The key it is on, 1 to 7. */
    public final int key;
    /** Its key opens at this Sequence. */
    public final int opensAt;
    /** Held in part from this Sequence on; one that is 0 is never held in part. */
    public final int heldFrom;

    Authority(String id, String title, int rgb, int key, int opensAt, int heldFrom) {
        this.id = id;
        this.title = title;
        this.rgb = rgb;
        this.key = key;
        this.opensAt = opensAt;
        this.heldFrom = heldFrom;
    }

    /** The server's own switch for its Permission (config darknessPermission&lt;Name&gt;). */
    public boolean allowed = true;

    public String configName() { return "darknessPermission" + Character.toUpperCase(id.charAt(0)) + id.substring(1); }

    /** The colour with everything it needs for particles and lines (0xFFRRGGBB). */
    public int argb() {
        return 0xFF000000 | rgb;
    }

    /** Held, in part or in full. */
    public boolean heldAt(int sequence) {
        return sequence <= heldFrom;
    }

    public boolean heldInFullAt(int sequence) {
        return sequence <= IN_FULL;
    }

    /** Its voice: a far bell under water, somebody humming next door, rubber on paper, a thread that snaps, breathing right behind you. */
    public void sound(Eyes eyes, Vec3 at, float volume) {
        switch (this) {
            case DARKNESS -> DarknessSounds.play(eyes, at, "a_darkness", volume, 1f);
            case SPIRIT -> DarknessSounds.play(eyes, at, "a_spirit", volume, 1f);
            case CONCEALMENT -> DarknessSounds.play(eyes, at, "a_concealment", volume, 1f);
            case MISFORTUNE -> DarknessSounds.play(eyes, at, "a_misfortune", volume, 1f);
            case HORROR -> DarknessSounds.play(eyes, at, "a_horror", volume, 1f);
        }
    }
}
