package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;

/**
 * Where the parts of The Fate Spindle are joined. connect() runs once, from FateSpindle's static block, so every hook is
 * in place as soon as the item is registered. Each part adds its lines in its own section only (small edits, pull
 * first): its boons (spindle.boon(...)), its downsides (spindle.drawback(...)), its hooks and listeners. What R casts goes
 * in SpindlePowers instead.
 *
 * An unsealed-only boon or downside answers FateSpindle.UNSEALED from minLevel(). The order of the sections is the order in
 * which boons hear a blow. Saves from death are not boons here: SpindleSaves keeps their order (part 6).
 * connect() runs while items register: do not touch registries, items or sounds in it (use them when something happens).
 *
 * Who owns what: /mnt/project-files/eternal-edict/CONTRACT.md, "Split".
 */
public final class SpindleWiring {
    private static boolean connected;

    private SpindleWiring() {}

    /** Joins the parts. Safe to call more than once. */
    public static synchronized void connect() {
        Uniqueness spindle = FateSpindle.UNIQUENESS;                // (loads it first when called from elsewhere)
        if (connected) return;
        connected = true;

        // ---- part 1: core and modes (declared in FateSpindle itself)
        // (end of part 1)

        // ---- part 2: threads, Fate Sensation, Danger Premonition, Read Ahead, Fated Meeting
        SpindleThreads.connect();                                   // the cap of a bearer outside the Pathway, and onGathered
        spindle.boon(new SpindleSenses.FateSensation()).boon(new SpindleSenses.DangerPremonition());        // both by their own tick
        spindle.boon(SpindleReadAhead.BOON).boon(SpindleMeeting.BOON);                                      // unsealed only
        FateSpindle.onEnd((player, why) -> {
            SpindleMeeting.ended(player);                           // unsealed only: for every reason
            if (why == FateSpindle.End.SEALED) {
                SpindleThreads.fit(player);                         // a closed eye holds fewer threads
                return;
            }
            SpindlePrying.ended(player);
            SpindleSenses.ended(player);
            SpindleThreads.gone(player);
        });
        // (end of part 2)

        // ---- part 3: weaves, web, tangle, scars
        Tangle.connect();                                           // a power that one of the tied casts
        FateSpindle.onEnd((player, why) -> {
            Tangle.end(player);                                     // these two belong to the open eye
            ScarThePast.end(player);
            if (why == FateSpindle.End.SEALED) return;
            WebOfFate.end(player);
            SpindleWeaves.clear(player);
        });
        // (end of part 3)

        // ---- part 4: the Turning
        spindle.boon(TurningBoon.ALL);                              // and its second
        for (Turning.Lady lady : Turning.Lady.values()) spindle.boon(new TurningBoon.Gift(lady));
        GathererRiver.connect();                                    // her river, and every thread of a foe as her work
        WeaverStitches.connect();                                   // every weave that comes true on a foe as her work
        JudgesHand.connect();
        FateSpindle.onEnd((player, why) -> Turning.ended(player));  // for every reason: she belongs to the open eye
        // (end of part 4)

        // ---- part 5: the Edicts
        spindle.drawback(Edicts.PRICE);                             // the law binds its writer
        EdictRules.connect();                                       // laws end with the open eye, whatever closes it
        EdictDesk.connect();                                        // the page shows what changes, and shuts when the open eye does
        // (end of part 5)

        // ---- part 6: saves from death (the boons are only their tooltip lines: SpindleSaves holds the order)
        spindle.boon(EternalLife.BOON).boon(FalseDeaths.PREPARED);
        FateSpindle.onEnd((player, why) -> TheFork.end(player));    // for every reason: it is unsealed only
        FateSpindle.onEnd(FalseDeaths::end);                        // (Eternal Life goes on through logout and other worlds)
        Spells.addUnchoosableCheck((chooser, target) -> EternalLife.isAway(target));
        // (end of part 6)

        // ---- part 7: music and bending
        SpindleMusic.connect(spindle);                              // a held R is one press, the silence after the Words, and every end
        // (end of part 7)

        // ---- part 8: judgement
        // (the free blade's blows come from JudgesHand, its line from TurningBoon; the rest hears its own events)
        SpindleLastEdict.connect();                                 // undone when the spindle stops working, or by Eternal Life
        // (end of part 8)

        // ---- part 9: looks and sounds (server-side listeners)
        // what the model in the hand shows, for every client
        FateSpindleLook.Hooks.UNSEALED = player -> FateSpindle.unsealed(player) || FateSpindleFx.isSealing(player);
        FateSpindleLook.Hooks.SEALING = FateSpindleFx::isSealing;
        FateSpindleLook.Hooks.PLAYING = FateSpindleFx::isPlaying;
        FateSpindleLook.Hooks.LEADS = player -> {
            Turning.Lady lady = Turning.leads(player);
            return lady == null ? FateSpindleLook.NOBODY : lady.ordinal();
        };
        FateSpindle.onEnd((player, why) -> {
            if (why != FateSpindle.End.SEALED) FateSpindleFx.ended(player);     // sealed: FateSpindleFx.sealed sees to it
        });
        // (end of part 9)

        // ---- part 10: downsides and prices (their hooks and listeners: SpindlePrices)
        SpindlePrices.connect(spindle);
        // (end of part 10)
    }

    /** True once the parts are joined. For tests. */
    public static boolean connected() {
        return connected;
    }
}
