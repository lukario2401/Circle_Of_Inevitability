package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;

/**
 * The nine authorities of the Fool, one for each line of the emblem, in the order of the keys they are on. Each has a colour, a sign and a sound of its own: on the
 * emblem beside your hotbar, in the lists and on whatever it works on.
 *
 * The id is the last part of every name that belongs to it: the model sign_&lt;id&gt;, the sound a_&lt;id&gt;, the icon permission_&lt;id&gt;, the points
 * point_&lt;id&gt;_dark, _pale, _half, _full and _held.
 */
public enum Authority {
    DESTINY("destiny", "Destiny", 0xC9A227, 1, 9, -1),
    SPIRIT_WORLD("spirit_world", "The Spirit World", 0x4FB9C4, 1, 9, -1),
    FOOLING("fooling", "Fooling", 0xC9343A, 2, 8, -1),
    GRAFTING("grafting", "Grafting", 0xC08A5A, 3, 7, 1),
    SHAPESHIFTING("shapeshifting", "Shapeshifting", 0xE3BFA0, 4, 6, -1),
    PUPPETRY("puppetry", "Puppetry", 0x7D7592, 5, 5, -1),
    MYSTERIES("mysteries", "The Realm of Mysteries", 0x6C4B8E, 6, 4, 1),
    MIRACLES("miracles", "Miracles", 0xF4EFE0, 6, 2, 2),
    HISTORY("history", "History", 0xB9BCC4, 7, 3, -1);

    /** Everything is held in full from this Sequence on. */
    public static final int IN_FULL = 0;

    public final String id, title;
    /** 0xRRGGBB, for texts and icons. */
    public final int rgb;
    /** The key it is on, 1 to 7. */
    public final int key;
    /** You first meet it at this Sequence. */
    public final int opensAt;
    /** Held in part from this Sequence on, -1: never only in part. */
    public final int inPartFrom;

    Authority(String id, String title, int rgb, int key, int opensAt, int inPartFrom) {
        this.id = id;
        this.title = title;
        this.rgb = rgb;
        this.key = key;
        this.opensAt = opensAt;
        this.inPartFrom = inPartFrom;
    }

    /** Its Permission is held from this Sequence on, in part or in full. */
    public final int heldFrom() { return Math.max(inPartFrom, IN_FULL); }

    /** The server's own switch for its Permission (config foolPermission&lt;Name&gt;). */
    public boolean allowed = true;

    public String configName() {
        StringBuilder name = new StringBuilder("foolPermission");
        for (String word : id.split("_")) name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        return name.toString();
    }

    /** The colour with everything it needs for particles and lines (0xFFRRGGBB). */
    public int argb() {
        return 0xFF000000 | rgb;
    }

    public boolean openAt(int sequence) {
        return sequence <= opensAt;
    }

    /** Held, in part or in full. */
    public boolean heldAt(int sequence) {
        return sequence <= Math.max(inPartFrom, IN_FULL);
    }

    public boolean heldInFullAt(int sequence) {
        return sequence <= IN_FULL;
    }

    /** All that belong to a key (1 to 7): Destiny and the Spirit World share the first, Mysteries and Miracles the sixth. */
    public static List<Authority> ofKey(int key) {
        return Arrays.stream(values()).filter(one -> one.key == key).toList();
    }

    /** Its voice: a coin that doesn't fall, many that breathe in, a circus behind three walls, thread through cloth, something kneaded, wood on wood, cloth that falls, a music box backwards, one clear note. */
    public void sound(Eyes eyes, Vec3 at, float volume) {
        switch (this) {
            case DESTINY -> FoolSounds.play(eyes, at, "a_destiny", volume, 1f);
            case SPIRIT_WORLD -> FoolSounds.play(eyes, at, "a_spirit_world", volume, 1f);
            case FOOLING -> FoolSounds.play(eyes, at, "a_fooling", volume, 1f);
            case GRAFTING -> FoolSounds.play(eyes, at, "a_grafting", volume, 1f);
            case SHAPESHIFTING -> FoolSounds.play(eyes, at, "a_shapeshifting", volume, 1f);
            case PUPPETRY -> FoolSounds.play(eyes, at, "a_puppetry", volume, 1f);
            case MYSTERIES -> FoolSounds.play(eyes, at, "a_mysteries", volume, 1f);
            case MIRACLES -> FoolSounds.play(eyes, at, "a_miracles", volume, 1f);
            case HISTORY -> FoolSounds.play(eyes, at, "a_history", volume, 1f);
        }
    }
}
