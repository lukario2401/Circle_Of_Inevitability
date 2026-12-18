package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

/**
 * Where the glove's parts are joined: every hook between the soul list (HangedManSouls, part 1) and the servants
 * (HangedManServants, part 3), the soul screen and R (part 3) and the powers (part 4). connect() runs once, from
 * HangedMan's static block, so it is in place as soon as the item is registered.
 *
 * Who owns what:
 *  - HangedManSouls is the one list of souls; it calls Hooks.summon / dismiss / guard to move servants.
 *  - HangedManServants makes the servant mobs (summon), takes them away (dismiss), switches Attack/Guard (applyGuard)
 *    and counts a servant that vanished without dying back in (HangedManSouls.back). The core keeps the list, loses a
 *    soul when its servant dies and sends every servant back on logout, a new dimension or without the glove.
 *  - HangedManControls is R (casts the picked ability), the ability list (sneak + R, set in HangedMan) and the soul
 *    screen (sneak + right-click).
 */
public final class HangedManWiring {
    private static boolean connected;

    private HangedManWiring() {}

    /** Joins the parts. Safe to call more than once. */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;

        // ---- part 2: souls taken on a kill (instead of the characteristic) and dropped when a servant dies
        net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.addDeathRule(HangedManCapture::deathRule);
        // (end of part 2)

        // ---- part 3: servants
        HangedManSouls.Hooks.summon = HangedManServants::summon;
        HangedManSouls.Hooks.dismiss = HangedManServants::dismiss;
        HangedManSouls.Hooks.guard = HangedManServants::applyGuard;
        // (end of part 3: servants)

        // ---- part 3: soul screen and R (pressR, openScreen)
        HangedManSouls.Hooks.pressR = HangedManControls::pressR;
        HangedManSouls.Hooks.openScreen = HangedManControls::openScreen;
        // (end of part 3: screen)

        // ---- part 4: powers (isActive, castActive; the slotted souls come from HangedManSouls.slotted by default)
        HangedManPowers.hookIntoCore();
        // (end of part 4)
    }

    /** True once the parts are joined. For tests. */
    public static boolean connected() {
        return connected;
    }
}
