package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.combat.KeyTaps;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Everything on R (luka, 2026-12-18), and the soul screen's buttons (part 3). HangedManWiring plugs pressR and
 * openScreen into HangedManSouls.Hooks.
 *
 *   R             the selected slot's active power
 *   R, R quickly  the next slot (KeyTaps, 8 ticks). With one slot or none filled, R casts at once: there is
 *                 nothing to move to, so it never waits
 *   sneak + R     the soul screen (client/hanged_man/HangedManScreen), also from the multi-Uniqueness chooser
 *
 * The screen sends HangedManActionPacket; act(...) checks and does it, and HangedManSouls syncs the result back.
 */
public final class HangedManControls {

    /** The KeyTaps key for R on the glove. */
    public static final String R_KEY = "hanged_man_r";

    /** What the soul screen can ask for. */
    public enum Action {
        /** Put soul in slot arg (0..2). */ SLOT,
        /** Empty slot arg. */ CLEAR_SLOT,
        /** R uses slot arg. */ SELECT,
        /** Let the soul out as a servant. */ RELEASE,
        /** Send its servant back in. */ RECALL,
        /** Its servant guards (arg 1) or attacks (arg 0). */ GUARD,
        /** Every servant back in. */ RECALL_ALL,
        /** Let out every slotted soul that is in. */ RELEASE_SLOTTED
    }

    private HangedManControls() {}

    // =========================
    // R
    // =========================

    /** R (not sneaking): a tap uses the selected slot, a quick second tap moves to the next slot. */
    public static boolean pressR(ServerPlayer player, ServerLevel level) {
        if (filledSlots(player) <= 1) return HangedManSouls.useSelected(player);
        KeyTaps.tap(player, R_KEY, KeyTaps.WINDOW,
                () -> HangedManSouls.useSelected(player),
                () -> nextSlot(player));
        return true;
    }

    /** Moves R on to the next slot and says which soul is there. */
    public static int nextSlot(ServerPlayer player) {
        int slot = HangedManSouls.selectNext(player);
        HangedManSoul soul = HangedManSouls.slot(player, slot);
        player.sendOverlayMessage(Component.literal("Slot " + (slot + 1) + ": " + (soul == null ? "empty" : soul.name())));
        return slot;
    }

    /** How many of the slots hold a soul. */
    public static int filledSlots(ServerPlayer player) {
        int filled = 0;
        for (HangedManSoul soul : HangedManSouls.slots(player)) if (soul != null) filled++;
        return filled;
    }

    // =========================
    // The soul screen
    // =========================

    /** Sneak + R: the souls are already on the client (HangedManSoulsPacket); this opens the screen over them. */
    public static void openScreen(ServerPlayer player) {
        HangedManSouls.sync(player);
        if (player.connection != null) PacketHandler.sendToPlayer(new HangedManOpenScreenPacket(), player);
    }

    /**
     * One button on the soul screen. Only while the player carries the glove. True if something changed (the screen
     * updates from the sync that follows either way).
     */
    public static boolean act(ServerPlayer player, Action action, @Nullable UUID soul, int arg) {
        if (action == null || !HangedMan.carries(player)) return false;
        return switch (action) {
            case SLOT -> soul != null && HangedManSouls.setSlot(player, arg, soul);
            case CLEAR_SLOT -> HangedManSouls.clearSlot(player, arg);
            case SELECT -> {
                if (arg < 0 || arg >= HangedManSouls.SLOTS) yield false;
                HangedManSouls.select(player, arg);
                yield true;
            }
            case RELEASE -> {
                boolean ok = soul != null && HangedManSouls.release(player, soul);
                if (!ok && soul != null) refuseRelease(player, soul);
                yield ok;
            }
            case RECALL -> soul != null && HangedManSouls.recall(player, soul);
            case GUARD -> soul != null && HangedManSouls.setGuard(player, soul, arg != 0);
            case RECALL_ALL -> HangedManSouls.recallAll(player) > 0;
            case RELEASE_SLOTTED -> {
                int let = 0;
                for (HangedManSoul one : HangedManSouls.slots(player))
                    if (one != null && one.in() && HangedManSouls.release(player, one.id())) let++;
                yield let > 0;
            }
        };
    }

    /** Why a soul did not come out, in a line over the hotbar. */
    private static void refuseRelease(ServerPlayer player, UUID id) {
        HangedManSoul soul = HangedManSouls.soul(player, id);
        String why = soul == null ? "That soul is gone."
                : soul.out() ? soul.name() + " is already out."
                : HangedManSouls.out(player).size() >= HangedManSouls.MAX_OUT ? "Too many servants are out."
                : soul.entityType() == null ? soul.name() + " can no longer take shape."
                : "There is no room for " + soul.name() + " here.";
        player.sendOverlayMessage(Component.literal(why));
    }
}
