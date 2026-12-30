package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.world.phys.Vec3;

/**
 * The seven authorities of the Door, in the order of their locks and stars. Each has a colour, a sign and a sound of its own, on the locks over an
 * enemy's head, on the stars over your hotbar and in the lists.
 *
 * The id is the last part of every name that belongs to it: the models lock_, opens_, permission_ and sign_&lt;id&gt;, the sound &lt;id&gt;, the icons
 * authority_ and permission_&lt;id&gt;, the stars star_&lt;id&gt;_dark, _pale and _bright.
 */
public enum Authority {
    DOOR("door", "Door", 0xD9A441, 1, 0),
    POSITION("position", "Position", 0x4FD1E8, 3, 1),
    REPLICATION("replication", "Replication", 0xF3E6C4, 4, 2),
    SPACE("space", "Space", 0x8E6BFF, 5, 2),
    CONCEALMENT("concealment", "Concealment", 0x4A4CA8, 6, 0),
    CONCEPTUALIZATION("conceptualization", "Conceptualization", 0xF08FC0, 6, 0),
    SEALS("seals", "Seals", 0xA9BBD6, 7, 1);

    public final String id, title;
    /** 0xRRGGBB, for texts and icons. */
    public final int rgb;
    /** The key it is on, 1 to 7. */
    public final int key;
    /** Held from this Sequence on. */
    public final int heldFrom;

    Authority(String id, String title, int rgb, int key, int heldFrom) {
        this.id = id;
        this.title = title;
        this.rgb = rgb;
        this.key = key;
        this.heldFrom = heldFrom;
    }

    /** The server's own switch for its Permission (config doorPermission&lt;Name&gt;). */
    public boolean allowed = true;

    public String configName() { return "doorPermission" + Character.toUpperCase(id.charAt(0)) + id.substring(1); }

    /** The colour with everything it needs for particles and lines (0xFFRRGGBB). */
    public int argb() {
        return 0xFF000000 | rgb;
    }

    public boolean heldAt(int sequence) {
        return sequence <= heldFrom;
    }

    /** Its voice: a key that turns, a note on glass, a page, a snap, a breath held back, a chord that falls apart, a lock. */
    public void sound(Eyes eyes, Vec3 at, float volume) {
        switch (this) {
            case DOOR -> DoorSounds.play(eyes, at, "door", volume, 1f);
            case POSITION -> DoorSounds.play(eyes, at, "position", volume, 1f);
            case REPLICATION -> DoorSounds.play(eyes, at, "replication", volume, 1f);
            case SPACE -> DoorSounds.play(eyes, at, "space", volume, 1f);
            case CONCEALMENT -> DoorSounds.play(eyes, at, "concealment", volume, 1f);
            case CONCEPTUALIZATION -> DoorSounds.play(eyes, at, "conceptualization", volume, 1f);
            case SEALS -> DoorSounds.play(eyes, at, "seals", volume, 1f);
        }
    }
}
