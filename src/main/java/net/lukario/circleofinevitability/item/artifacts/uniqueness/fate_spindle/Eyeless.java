package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/**
 * Eyeless (part 10, unsealed): the Weaver has no eyes, and while she leads the bearer sees with hers. Past 16 blocks (dormant: 32) the
 * world is dark, and whoever lives there is an outline and nothing more, up to 48 blocks.
 *
 * It is a SightLimit with outlines, set again each second and at once when she steps forward or back (Turning.onTurn, onGone:
 * sealed, put away, death, logout, another world). A Blind Musician's darkness is nearer and holds while it lasts; then this one shows
 * again. An Eternal Edict Beyonder of Sequence 2, whose threads show them the living anyway, still loses the land beyond.
 */
public final class Eyeless implements UniquenessDrawback {

    public static final Eyeless PRICE = new Eyeless();

    /** The SightLimit's name. */
    static final String LIMIT = "fate_spindle_eyeless";
    private static final int RGB = 0x0A0C14;
    /** Longer than the second until it is set again (and the two of a bearer who holds half their prices off). */
    private static final int LASTS = 50;

    private Eyeless() {}

    /** Once, from SpindlePrices. */
    static void connect() {
        Turning.onTurn((player, before, now, round) -> look(player, SpindlePrices.wielder(player)));
        Turning.onGone(Eyeless::opens);
    }

    @Override public int minLevel() { return FateSpindle.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("Eyeless: while the Weaver leads you see no further than " + Math.round(SpindleTuning.EYELESS_SEES)
                + " blocks (twice that while you do not hold the spindle). Whoever lives beyond is only an outline.");
    }

    @Override
    public void second(Wielder w) {
        look(w.player(), w);
    }

    /** Through whose eyes they see now. 'w': the spindle on them, or null. */
    static void look(ServerPlayer player, @Nullable Wielder w) {
        if (w == null || !UniquenessItem.active(PRICE, w) || !Turning.leads(player, Turning.Lady.WEAVER)) {
            opens(player);
            return;
        }
        if (!SightLimit.isOn(player, LIMIT)) {
            w.reveal(PRICE);
            FateSpindleFx.eyeless(player, true);
        }
        SightLimit.set(player, LIMIT, SpindleTuning.EYELESS_SEES / SpindlePrices.share(player), RGB, LASTS, SpindleTuning.EYELESS_OUTLINES);
    }

    /** Their own eyes again. */
    static void opens(ServerPlayer player) {
        if (!SightLimit.isOn(player, LIMIT)) return;
        SightLimit.lift(player, LIMIT);
        FateSpindleFx.eyeless(player, false);
    }
}
