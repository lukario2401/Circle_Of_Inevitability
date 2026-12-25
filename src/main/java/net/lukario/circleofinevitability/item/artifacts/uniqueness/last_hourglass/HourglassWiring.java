package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.UseWard;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;

/**
 * Where the parts of The Last Hourglass are joined. connect() runs once, from LastHourglass's static block, so every
 * hook is in place as soon as the item is registered. Each part adds its lines in its own section only (small edits,
 * pull first): its boons (glass.boon(...)), its downsides (glass.drawback(...)) and its hooks and listeners.
 *
 * An unsealed-only boon or downside answers LastHourglass.UNSEALED from minLevel(). The order of the sections is the
 * order in which boons hear a blow. Saves from death are not boons here: SavedByTheGlass keeps their order (part 6).
 *
 * Who owns what: /mnt/project-files/second-law/CONTRACT.md, "Split".
 */
public final class HourglassWiring {
    private static boolean connected;

    private HourglassWiring() {}

    /** Joins the parts. Safe to call more than once. */
    public static synchronized void connect() {
        Uniqueness glass = LastHourglass.UNIQUENESS;                // (loads it first when called from elsewhere)
        if (connected) return;
        connected = true;

        // ---- part 1: core, modes, foes (declared in LastHourglass itself)
        // (end of part 1)

        // ---- part 2: Living Sand, Changing Sand
        glass.boon(new LivingSand.Boon());
        LivingSand.connect();
        glass.boon(new ChangingSand.Boon());
        ChangingSand.connect();
        // (end of part 2)

        // ---- part 3: the Hours, Long Fight, No Outcome, River's Pace, Obsolete
        LastHourglass.onEnd(Hours::ended);                          // the Hours listen for blows themselves; this ends them
        NoOutcome noOutcome = new NoOutcome();
        Obsolete obsolete = new Obsolete();
        glass.boon(new LongFight()).boon(noOutcome).boon(new RiversPace()).boon(obsolete);
        LastHourglass.onEnd(LongFight::ended);
        Hours.onReset(LongFight::reset);
        RiversPace.connect();
        UseWard.add(obsolete);                                      // first: what is obsolete needs no luck
        UseWard.add(noOutcome);
        LastHourglass.onEnd((player, why) -> Obsolete.forget(player));
        Hours.onReset(Obsolete::forget);
        // (end of part 3)

        // ---- part 4: Entropy, One Way (enemies), HourglassRot, Ash Desert
        glass.boon(HourglassEntropy.BOON).boon(HourglassOneWay.BOON).boon(AshDesert.BOON);
        HourglassHolders.connect();                          // who has it on them, for the next two
        HourglassEntropy.connect();                          // every cast near (blows by its own event)
        HourglassOneWay.connect();                           // a combat/OneWay rule for the enemies near a holder
        AshDesert.connect();                                 // ends with the unsealed half
        // (end of part 4)

        // ---- part 5: Pending Approval, Passed Down, Equilibrium, Great Equilibrium
        glass.boon(new FiledHits.PendingApprovalBoon());     // (FiledHits hears each blow by itself)
        glass.boon(new FiledHits.PassedDownBoon());
        glass.boon(Equilibrium.BOON);
        glass.boon(new Equilibrium.GreatBoon());
        Equilibrium.connect();                               // below 40% health (a HealthDrop listener)
        // (end of part 5)

        // ---- part 6: Sand Selves, One Virus (the boons are only their tooltip lines: SavedByTheGlass holds the order)
        glass.boon(SandSelves.BOON).boon(OneVirus.BOON);
        LivingSand.onInfected(SandSelves::infected);
        LastHourglass.onEnd((player, why) -> SandSelves.end(player));
        // (end of part 6)

        // ---- part 7: Outbreak, Collapse, Hollow Leader, Sand Husks
        glass.boon(Outbreak.BOON).boon(Collapse.BOON);
        glass.boon(HollowLeader.BOON).boon(SandHusks.BOON);         // unsealed only
        HollowLeader.connect();
        SandHusks.connect();
        // (end of part 7)

        // ---- part 8: Small and Great Ragnarok, Certain Death
        glass.boon(new HourglassRagnarok.SmallRagnarok())           // below 25% health with 5 enemies near
                .boon(new HourglassRagnarok.GreatRagnarok())        // unsealed, at Midnight: the great one instead
                .boon(new HourglassCertainDeath.CertainDeath());    // unsealed, at Midnight: its events are its own
        HourglassRagnarok.connect();                                // HealthDrop, onEnd, never at once with the Pathway's own
        // (end of part 8)

        // ---- part 9: looks and sounds (server-side listeners)
        // what the model in the hand shows, for every client
        HourglassLook.Hooks.UNSEALED = player -> LastHourglass.unsealed(player) || HourglassFx.isSealing(player);
        HourglassLook.Hooks.SEALING = HourglassFx::isSealing;
        HourglassLook.Hooks.HOUR = player -> Hours.of(player).ordinal();
        HourglassLook.Hooks.RUNNING = HourglassRagnarok::running;
        HourglassSky.Hooks.UNSEALED = LastHourglass::unsealed;      // no sky of the Hours without the open glass
        LastHourglass.onEnd((player, why) -> {
            if (why != LastHourglass.End.SEALED) HourglassFx.ended(player);     // sealed: HourglassFx.sealed sees to it
        });
        // (end of part 9)

        // ---- part 10: downsides and unsealed prices (their hooks and listeners: HourglassPrices)
        HourglassPrices.connect(glass);
        // (end of part 10)
    }

    /** True once the parts are joined. For tests. */
    public static boolean connected() {
        return connected;
    }
}
