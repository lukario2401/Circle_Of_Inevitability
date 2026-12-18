package net.lukario.circleofinevitability.client.hanged_man;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManSoulsPacket;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The local player's Hanged Man souls as the server last sent them (HangedManSoulsPacket): the soul screen, the slot
 * HUD near the hotbar and the glove's glow read this. Never changed here: every change goes to the server and comes
 * back as a new packet.
 */
public final class HangedManClientSouls {
    private static List<HangedManSoulsPacket.Entry> souls = List.of();
    private static int[] slots = {-1, -1, -1};
    private static int selected;
    /** Bumped on every update, so a screen can tell its list is stale. */
    private static int version;

    private HangedManClientSouls() {}

    /** From the packet only. */
    public static void set(List<HangedManSoulsPacket.Entry> newSouls, int[] newSlots, int newSelected) {
        souls = List.copyOf(newSouls);
        slots = newSlots.clone();
        selected = newSelected;
        version++;
    }

    /** Every soul, oldest first. */
    public static List<HangedManSoulsPacket.Entry> souls() {
        return souls;
    }

    /** How many souls the glove holds. */
    public static int count() {
        return souls.size();
    }

    /** Each slot's index into souls() (-1: empty). */
    public static int[] slots() {
        return slots.clone();
    }

    /** The soul in this slot, or null. */
    public static HangedManSoulsPacket.@Nullable Entry slot(int slot) {
        if (slot < 0 || slot >= slots.length) return null;
        int index = slots[slot];
        return index >= 0 && index < souls.size() ? souls.get(index) : null;
    }

    /** The slot R uses. */
    public static int selected() {
        return selected;
    }

    /** Changes with every update from the server. */
    public static int version() {
        return version;
    }
}
