package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

/**
 * Where the die's parts are joined. connect() runs once, from WheelOfFortune's static block, so every hook is in place
 * as soon as the item is registered. Each part adds its lines in its own section only.
 *
 * Who owns what (see /mnt/project-files/wheel-of-fortune/CONTRACT.md):
 *  1. core: WheelOfFortune (awake/dormant, power, rate, roll, onRoll), WheelOfFortuneCore (the 10 s clock), this class
 *  2. fate/FortuneBars: the four bars, saving, sync, Luck/Misfortune compatibility
 *  3. every existing ability reading and filling the bars
 *  4. Luck and Hex in combat        5. Fortune at 100: encounters      6. Misfortune at 100: disasters
 *  7. the die's model and roll animation (client)     8. the HUD (client)     9. R: the wheel
 *  10. downsides, WheelOfFortuneTuning, broad tests
 */
public final class WheelOfFortuneWiring {
    private static boolean connected;

    private WheelOfFortuneWiring() {}

    /** Joins the parts. Safe to call more than once. */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;

        // ---- part 2: bars (FortuneBars listeners, if any)
        // (end of part 2)

        // ---- part 3: existing abilities
        // (end of part 3)

        // ---- part 4: Luck and Hex in combat
        // Nothing to set: WheelOfFortuneLuck listens for its own events (hurt, damage, death, drops, XP, arrows, ticks).
        // (end of part 4)

        // ---- part 5: Fortune at 100
        FortuneEncounters.hookIntoBars();     // Fortune reaching 100 on anyone: back to 0 and a fortuitous encounter
        // (end of part 5)

        // ---- part 6: Misfortune at 100
        FortuneDisasters.hookIntoBars();      // Luck 150+ doubles Misfortune gains; a full bar strikes a disaster
        // (end of part 6)

        // ---- part 7: roll animation (client side hooks register from the client; a server roll listener goes here)
        WheelOfFortune.onRoll((player, face, forced) -> WheelOfFortuneLook.paintAll(player));   // the die's colour, now
        // (end of part 7)

        // ---- part 8: HUD (roll popup listener, bar sync)
        WheelOfFortune.onRoll((player, face, forced) -> WheelRollPacket.send(player, face, forced));   // popup + animation
        // (end of part 8)

        // ---- part 9: R wheel (WheelOfFortuneWheel; sneak + R is the Uniqueness's picker, set in WheelOfFortune)
        WheelOfFortune.Hooks.pressR = WheelOfFortuneWheel::pressR;
        // (end of part 9)

        // ---- part 10: downsides
        // (end of part 10)

        // ---- 2026-12-19 (luka): the holder is spared their own Fortune and Misfortune: theirs to give away or cash in
        net.lukario.circleofinevitability.status.Misfortune.addSpared(e -> e instanceof net.minecraft.server.level.ServerPlayer p && WheelOfFortune.carries(p));
        net.lukario.circleofinevitability.status.GoodFortune.addSpared(e -> e instanceof net.minecraft.server.level.ServerPlayer p && WheelOfFortune.carries(p));
    }

    /** True once the parts are joined. For tests. */
    public static boolean connected() {
        return connected;
    }
}
