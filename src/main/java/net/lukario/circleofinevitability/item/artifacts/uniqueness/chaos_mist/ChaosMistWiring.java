package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

/**
 * Where the Mist Sphere's parts are joined. connect() runs once, from ChaosMist's static block, so every hook is in place
 * as soon as the item is registered. Each part adds its lines in its own section only (small edits, pull first).
 *
 * Who owns what (see /mnt/project-files/chaos-mist/CONTRACT.md):
 *  1. core: ChaosMist (awake/dormant, power, rate), GrayBar (+ sync, idle drain), ChaosMistKeys (R routing and its
 *     Hooks), ChaosMistTuning, this class, the HUD (client/chaos_mist/GrayBarHud)
 *  2. Contracts, Under the Table, ItemWorth, Breach (downside 1), Swindlers (downside 2)
 *  3. Overseer's Protection, Pacifying Aura       4. Guilt (Accusation), ability backfire, Shifting Blame
 *  5. White Mist form, Uncertainty, crit fizzle (downside 3)                 6. Weave the Vortex
 *  7. the Gray Ledger screen, Debts and Favours  8. brokering conflicts      9. looks and sounds (client)
 *  10. hunger drain (downside 4), dormant rules, balance, broad tests
 *
 * The R hooks to set (ChaosMistKeys.Hooks): underTheTable (2), inVortex + blink + vortex (6), broker + brokerNothing (8),
 * openLedger (7); isEnemy / aimable may be narrowed or widened by any part.
 */
public final class ChaosMistWiring {
    private static boolean connected;

    private ChaosMistWiring() {}

    /** Joins the parts. Safe to call more than once. */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;

        // ---- part 1: core (GrayBar keeps its own events; nothing to set)
        // (end of part 1)

        // ---- part 2: contracts, Under the Table (ContractEvents keeps the deals in force by itself)
        ChaosMistKeys.Hooks.underTheTable = UnderTheTable::offer;
        // a mob you have a deal with (truce, bribe or hire) is no enemy: sneak + R opens the Ledger, the Vortex leaves it out
        var enemy = ChaosMistKeys.Hooks.isEnemy;
        ChaosMistKeys.Hooks.isEnemy = (player, e) -> !Contracts.isBound(player, e) && enemy.test(player, e);
        // (end of part 2)

        // ---- part 3: Overseer's Protection, Pacifying Aura
        // (end of part 3)

        // ---- part 4: Accusation, guilt, backfire, Shifting Blame
        // Accusation (whatever hits the holder is guilty, bonus damage on the guilty) and ShiftingBlame listen for their
        // own events; Accusation.Hooks default to ChaosMist.carries / power / rate and GrayBar.addExact.
        GuiltBackfire.hookIntoCasting();     // a guilty Beyonder mob's cast may turn on itself (MobCasting.addWatcher)
        // (end of part 4)

        // ---- part 5: White Mist form, Uncertainty, crit fizzle (their events are their own; these join them to the rest)
        ChaosMistVortex.Hooks.mistOn = (player, ticks) ->              // part 6's web: the White Mist look, no shelter
                MistForm.enter(player, ticks, MistForm.Options.of(MistForm.VORTEX).lookOnly());
        ChaosMistVortex.Hooks.mistOff = player -> MistForm.end(player, MistForm.VORTEX);
        ChaosMistHunger.Hooks.inMist = player -> MistForm.has(player, WhiteMist.SOURCE);   // downside 4: White Mist only
        // Uncertainty.Hooks.shift is left alone: Shifting Blame (part 4) rolls on every hit by itself already
        // (end of part 5)

        // ---- part 6: the Vortex (ChaosMistKeys.Hooks.inVortex / blink / vortex)
        ChaosMistKeys.Hooks.inVortex = VortexWeb::active;          // tap R blinks while your web stands
        ChaosMistKeys.Hooks.blink = ChaosMistVortex::blink;
        ChaosMistKeys.Hooks.vortex = ChaosMistVortex::weave;      // sneak + R with an enemy near
        ChaosMistVortex.Hooks.leaveOut = Contracts::isBound;      // never ties in a mob you have a deal with
        // part 5: the mist look while woven: ChaosMistVortex.Hooks.mistOn / mistOff (MistForm, set in part 5's section)
        // (end of part 6)

        // ---- part 7: the Gray Ledger, Debts and Favours (ChaosMistKeys.Hooks.openLedger)
        ChaosMistKeys.Hooks.openLedger = GrayLedger::open;
        Favours.connect();                                   // below 40% health, mobs that owe you favours come
        LedgerLinks.connect();                               // deals leave favours and debts; contracts on the Ledger
        // (end of part 7)

        // ---- part 8: brokering (ChaosMistKeys.Hooks.broker / brokerNothing)
        ChaosMistKeys.Hooks.broker = BrokeredConflicts::onDoubleTap;      // pick A, then B: they fight (BrokeredConflicts)
        ChaosMistKeys.Hooks.brokerNothing = BrokeredConflicts::withdraw;  // on nothing: a waiting pick is withdrawn
        GrayLedger.addSource(BrokeredConflicts::ledgerLines);            // the Ledger's "Brokered conflicts" section
        // (end of part 8)

        // ---- round 2 part B: Chaos and Uncertainty, Accusation (the rest listen for their own events or are boons)
        Indictment.connect();                                // full guilt indicts (a Guilt.onChange listener)
        // a mind in the Mist's Disorder bends the order of things: +1 to combat/Disorder (what the Hand Of Order's
        // Sword of Judgment strikes hardest, and what Disorder Sense shows)
        net.lukario.circleofinevitability.combat.Disorder.addSource(e -> net.lukario.circleofinevitability.status.Disordered.isDisordered(e) ? 1 : 0);
        // (end of round 2 part B)

        // ---- part 9: looks and sounds (server side listeners, if any; client hooks register from the client)
        // every part's moments get their look and sound: contracts, guilt, backfires, Uncertainty, crit fizzles, the
        // Vortex (woven, ended, blinks, shared hits), white mist (MistForm's own puffs switched off), a full Gray bar;
        // the Ledger opening is heard here; parts 3 and 8 call ChaosMistFx themselves (bounce, barrier, pacified,
        // brokerMarked, brokered)
        ChaosMistFx.connect();
        var ledger = ChaosMistKeys.Hooks.openLedger;
        ChaosMistKeys.Hooks.openLedger = player -> {
            ChaosMistFx.ledger(player);
            ledger.accept(player);
        };
        // (end of part 9)

        // ---- part 10: downsides, dormant rules
        // downside 4 (Hungry Mist): the Vortex eats hunger while the web stands, and each blink in it
        ChaosMistHunger.Hooks.inVortex = VortexWeb::active;
        VortexWeb.onBlink((owner, from, to) -> {
            if (owner instanceof net.minecraft.server.level.ServerPlayer player) ChaosMistHunger.blinked(player);
        });
        // part 5: ChaosMistHunger.Hooks.inMist = the White Mist form (not the Vortex's mist look), set in part 5's section
        // downsides 1 and 2 live with the deals (part 2): their tooltip lines show once they first happen to you
        Contracts.onBroken((player, contract) -> reveal(player, DealsBindDrawback.class));
        Contracts.onSwindled((player, mob, tookEverything) -> reveal(player, SwindlersDrawback.class));
        // (end of part 10)

        // ---- round 2 part C: the Words of Order (no R hook: every Word is a passive or a trigger)
        // Silence! (a MobCasting blocker), Guilty! (Guilt.onChange), the Edict of Peace (HealthDrop), the Broken Word
        // (Contracts.onBroken). Halt!, Exile! and Release! ride on WordsOfOrderBoon's own hooks.
        WordsOfOrder.connect();
        // (end of round 2 part C)
    }

    /** Shows a downside's hidden tooltip line on the sphere the player carries (as Wielder.reveal does). */
    static void reveal(net.minecraft.server.level.ServerPlayer player, Class<?> downside) {
        net.minecraft.world.item.ItemStack stack = net.lukario.circleofinevitability.item.artifacts.SealedArtifacts.carried(player, ChaosMist.ID);
        if (!stack.isEmpty()) net.lukario.circleofinevitability.item.tooltip.HiddenTooltip.reveal(stack, downside.getSimpleName());
    }

    /** True once the parts are joined. For tests. */
    public static boolean connected() {
        return connected;
    }
}
