package net.lukario.circleofinevitability.item.spirit_forge;

import java.util.Map;

/**
 * The colour of every temper and whether what it sheds rises or sinks. The aura on the blade (client/spirit_forge/TemperAuras), the swings
 * (swing/Ink) and the basin read it here; a temper that has particles of its own in those files uses them instead. No imports from the game:
 * the preview tools compile this file by itself.
 */
public final class TemperColours {
    private TemperColours() {}

    /** @param up blocks a tick its motes rise (minus: sink) */
    public record Look(int colour, float up) {}

    private static final Map<String, Look> LOOKS = Map.ofEntries(
            Map.entry("Red Priest", new Look(0xFF7A3C, 0.02f)),
            Map.entry("Sun", new Look(0xFFD45A, 0.003f)),
            Map.entry("Darkness", new Look(0xA080FF, -0.007f)),
            Map.entry("Tyrant", new Look(0x7FC4FF, 0.04f)),
            Map.entry("Twilight Giant", new Look(0xFFA850, -0.004f)),
            Map.entry("Moon", new Look(0xF890A4, 0.007f)),
            Map.entry("Wanderer", new Look(0x9FB4FF, 0.006f)),
            Map.entry("Error", new Look(0x7CF0D0, 0.004f)),
            Map.entry("Justiciar", new Look(0xF4E6B0, 0.002f)),
            Map.entry("Fool", new Look(0xC8C8D8, 0.005f)),
            Map.entry("Miracle Invoker", new Look(0xFFF2A8, 0.01f)),
            Map.entry("Frenzied Mage", new Look(0xFF4A6A, 0.012f)),
            Map.entry("Ferry Man", new Look(0x5FA8A0, -0.006f)),
            Map.entry("Demoness", new Look(0xBFE8FF, -0.003f)),
            Map.entry("Profane Presbyter", new Look(0x9C6BD8, 0.004f)),
            Map.entry("Abyss", new Look(0xB02A38, 0.005f)),
            Map.entry("Mother", new Look(0x8CD86A, 0.003f)),
            Map.entry("Visionary", new Look(0xD9A0FF, 0.004f)),
            Map.entry("White Tower", new Look(0xE8F0FF, 0.004f)),
            Map.entry("Left Hand Of Decay", new Look(0x9A9A58, -0.005f)),
            Map.entry("Servant Of Concealment", new Look(0x6E6E96, -0.004f)),
            Map.entry("Chained", new Look(0x98A0A8, -0.01f)),
            Map.entry("Duke Of Entropy", new Look(0xC06040, 0.006f)),
            Map.entry("Hermit", new Look(0x70B0E8, 0.008f)),
            Map.entry("Paragon", new Look(0xE0B060, -0.008f)),
            Map.entry("Condenser", new Look(0x80A0C0, -0.012f)),
            Map.entry("Planeswalker", new Look(0x70E0F0, 0.004f)),
            Map.entry("Door", new Look(0x60D0FF, 0.006f)),
            Map.entry("Wheel Of Fortune", new Look(0xE8E8F0, 0.003f)),
            Map.entry("Sublunary Eye", new Look(0xF0C0D0, 0.003f)),
            Map.entry("Death", new Look(0x90B8A8, -0.006f)),
            Map.entry("Hanged Man", new Look(0xA03050, -0.007f)),
            Map.entry("Eternal Aeon", new Look(0xFFE0E8, 0.007f)),
            Map.entry("Chaos Mist", new Look(0xB8C8D0, 0.002f)),
            Map.entry("Eternal Edict", new Look(0xF0D878, 0.002f)),
            Map.entry("Second Law", new Look(0x8890A0, -0.005f)),
            Map.entry("Everlasting", new Look(0xFF9060, 0.014f)),
            Map.entry("Tail Devourer", new Look(0xD05070, -0.002f)),
            Map.entry("Chaos Primogenitor", new Look(0xC060E0, 0.008f)),
            Map.entry("Patriarch", new Look(0xF070A0, 0.003f)),
            Map.entry("Black Emperor", new Look(0x7048A8, 0.002f)));

    public static Look of(String pathway) { return LOOKS.get(pathway); }
}
