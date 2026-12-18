package net.lukario.circleofinevitability.item.artifacts.door;

/**
 * One switch for the waits of the Key With No Door's own powers: Open a Door (DoorTeleport), Seal Away (DoorSeal),
 * Ambush Door (DoorAmbush), Swap Places (DoorSwap), Revolving Door (DoorRevolving) and the Threshold Wall
 * (DoorFracture). luka, 2026-12-18: "remove cds from key of stars uniqueness built in abilities", so ON is false and
 * every one of those casts again at once. The key's 0.2 s between any two casts (Uniqueness.cooldown) and the Spirit
 * World's 1 s toggle guard (DoorHidden.TOGGLE_GAP, so one press never does both) stay. Seen abilities have their own
 * switch (DoorSeen.RECOVERY_ON).
 *
 * To bring the waits back: set ON to true. Each power keeps its old wait as the number it passes to of(...), and its
 * description shows it again by itself (text(...)).
 */
public final class DoorRests {
    public static final boolean ON = false;

    private DoorRests() {}

    /** The wait to use: 'ticks' when waits are on, otherwise none. */
    public static int of(int ticks) {
        return ON ? ticks : 0;
    }

    /** The end of a power's description, such as " 8 s to open again.", or "" when it has no wait. */
    public static String text(int ticks, String what) {
        return ticks > 0 ? " " + ticks / 20 + " s to " + what + "." : "";
    }
}
