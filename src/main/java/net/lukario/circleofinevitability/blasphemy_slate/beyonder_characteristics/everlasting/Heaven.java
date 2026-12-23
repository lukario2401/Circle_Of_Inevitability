package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One gate of the ladder an Initiator climbs in Midoro's Worship, and the heaven behind it. Everything the Pathway sings,
 * says and whispers later comes from the gates that stand open (Gates): each has an insight (a passive), a Word (key 1), a
 * melody (key 4) and a living Secret (key 5). The same gate's melody or Word wakes its Secret.
 *
 * Another gate is one chain here, plus what its four gifts do: its insight in EverlastingInsights, its Word in
 * EverlastingWords, its melody in EverlastingSongs, its Secret in EverlastingSecrets (each has a table by gate), and its
 * pictures (tools/model_gen/everlasting: gate_ID, vision_ID, word_ID, song_ID, secret_ID).
 */
public final class Heaven {

    private static final List<Heaven> ALL = new ArrayList<>();

    public static final Heaven LEAD = gate("lead", "Gate of Lead", "Saturn", 0x6C7686)
            .insight("Knocked back half as far, and 2 armour toughness.")
            .word("Leaden Word").melody("Dirge").secret("The Weight")
            .vision("A field of bells hangs mouth down over a grey sea.", "Each one is rung once for everything that was ever put down.");
    public static final Heaven TIN = gate("tin", "Gate of Tin", "Venus", 0xE9A6BE)
            .insight("Healing you receive is 15% stronger, and neutral creatures stay calm.")
            .word("Sweet Word").melody("Serenade").secret("The Beloved")
            .vision("A garden where every flower turns to look at you.", "One of them knows your name and will not say from whom.");
    public static final Heaven BRONZE = gate("bronze", "Gate of Bronze", "Jupiter", 0xC08A4A)
            .insight("You and friends within 12 blocks take 8% less damage.")
            .word("Thunderous Word").melody("Anthem").secret("The Judge")
            .vision("An empty throne above the storm.", "The thunder is only the sound of it being kept free.");
    public static final Heaven IRON = gate("iron", "Gate of Iron", "Mercury", 0x9FD0E0)
            .insight("You are 10% faster on foot.")
            .word("Quicksilver Word").melody("Capriccio").secret("The Thief of Words")
            .vision("A post office without walls, and the letters sort themselves.", "One is addressed to you, in your own hand, from later.");
    public static final Heaven MIXED = gate("mixed", "Gate of Mixed Metal", "Mars", 0xB4483C)
            .insight("Your plain blows do 12% more.")
            .word("Cutting Word").melody("War Song").secret("The Butcher")
            .vision("Two armies stand in red rain and have forgotten which is which.", "They wait for somebody to say it.");
    public static final Heaven SILVER = gate("silver", "Gate of Silver", "Moon", 0xDCE6F5)
            .insight("You see in the dark, and no power of sleep or dreams takes you.")
            .word("Hushed Word").melody("Lullaby").secret("The Dreamer")
            .vision("A house with every lamp out and someone awake in each room.", "They are all dreaming the same thing. It is you, asleep.");
    public static final Heaven GOLD = gate("gold", "Gate of Gold", "Sun", 0xF2C14A)
            .insight("Nothing blinds you, and spirituality returns 20% faster under the open sky by day.")
            .word("Radiant Word").melody("Aria of the Rising Sun").secret("The Second Sun")
            .vision("A sun that rises every time someone thinks of it.", "It has not gone down for a very long time.");
    /** Behind the seven: only from Sequence 3. */
    public static final Heaven FORMLESS = gate("formless", "The Formless Door", "", 0xFFFFFF)
            .from(3)
            .insight("No knowledge can hurt you: no Madness. You see what hides within 24 blocks.")
            .word("Unspoken Word").melody("The Unsung").secret("The Door")
            .vision("There is no door. There is only the place where one would be, and it is open.", "Something on the other side stops talking.");

    public final String id, name, planet;
    /** 0xRRGGBB, the metal it is made of. */
    public final int rgb;
    /** The Sequence it can be opened from. */
    private int sequence = 9;
    private String insight = "", word = "", melody = "", secret = "";
    private List<String> vision = List.of();

    private Heaven(String id, String name, String planet, int rgb) {
        this.id = id;
        this.name = name;
        this.planet = planet;
        this.rgb = rgb;
    }

    private static Heaven gate(String id, String name, String planet, int rgb) {
        Heaven heaven = new Heaven(id, name, planet, rgb);
        ALL.add(heaven);
        return heaven;
    }

    private Heaven from(int sequence) { this.sequence = sequence; return this; }
    private Heaven insight(String text) { insight = text; return this; }
    private Heaven word(String name) { word = name; return this; }
    private Heaven melody(String name) { melody = name; return this; }
    private Heaven secret(String name) { secret = name; return this; }
    private Heaven vision(String... lines) { vision = List.of(lines); return this; }

    /** Every gate, the lowest rung first. */
    public static List<Heaven> all() { return List.copyOf(ALL); }

    public static @Nullable Heaven byId(String id) {
        for (Heaven heaven : ALL) if (heaven.id.equals(id)) return heaven;
        return null;
    }

    public int sequence() { return sequence; }
    public String insight() { return insight; }
    public String word() { return word; }
    public String melody() { return melody; }
    public String secret() { return secret; }
    /** What is seen when it opens: two lines. */
    public List<String> vision() { return vision; }
    /** The melody and the Secret of every gate but the last come with their key; those of the last with the gate itself. */
    public int sequenceOr(int key) { return Math.min(key, sequence); }

    /** Pictures under textures/gui: the gate on the ladder (closed, open) and what is behind it. */
    public String closedPicture() { return EverlastingFx.SMALL + "gate_" + id; }
    public String openPicture() { return EverlastingFx.SMALL + "gate_" + id + "_open"; }
    public String visionPicture() { return EverlastingFx.SMALL + "vision_" + id; }

    @Override public String toString() { return id; }
}
