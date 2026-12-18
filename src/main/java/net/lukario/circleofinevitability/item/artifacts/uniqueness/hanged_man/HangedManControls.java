package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The glove's controls (luka, 2026-12-18), and the soul screen's buttons (part 3). HangedManWiring plugs pressR,
 * openScreen and openAbilityList into HangedManSouls.Hooks / the Uniqueness.
 *
 *   R                     casts the picked ability (the selected slot's soul, the ability chosen for it) at once
 *   sneak + R             the ability list: every ability of every slotted soul, slot by slot; pick one and R
 *                         casts it from that slot (one soul in three slots can lend three different abilities)
 *                         (also from the multi-Uniqueness chooser)
 *   sneak + right-click   the soul screen (client/hanged_man/HangedManScreen): put souls in slots, release, recall
 *
 * The screen sends HangedManActionPacket; act(...) checks and does it, and HangedManSouls syncs the result back.
 */
public final class HangedManControls {

    /** The id of the sneak + R ability list. */
    public static final String LIST_ID = "hanged_man_abilities";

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

    /** R (not sneaking): casts the picked ability straight away. */
    public static boolean pressR(ServerPlayer player, ServerLevel level) {
        return HangedManSouls.useSelected(player);
    }

    /** One row of the ability list: the slot, the soul in it and one of its abilities. */
    public record Pick(int slot, UUID soul, String ability) {}

    /** Every ability of every slotted soul, slot by slot, in key order: the rows of the sneak + R list. */
    public static List<Pick> picks(ServerPlayer player) {
        List<Pick> picks = new ArrayList<>();
        HangedManSoul[] slots = HangedManSouls.slots(player);
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) continue;
            for (PathwayAbilities.Ability a : HangedManPowers.abilitiesOf(HangedManPowers.toSoul(slots[i], i)))
                picks.add(new Pick(i, slots[i].id(), a.name()));
        }
        return picks;
    }

    /** Picks one row: R now uses that slot and casts that ability for its soul. False if the soul left the slot. */
    public static boolean pick(ServerPlayer player, Pick pick) {
        HangedManSoul soul = HangedManSouls.slot(player, pick.slot());
        if (soul == null || !soul.id().equals(pick.soul())) return false;
        HangedManSouls.setChoice(player, pick.slot(), pick.ability());
        HangedManSouls.select(player, pick.slot());
        return true;
    }

    /** Sneak + R: the ability list (always a list: three souls can bring many abilities). */
    public static void openAbilityList(ServerPlayer player, ItemStack stack) {
        List<Pick> picks = picks(player);
        if (picks.isEmpty()) {
            player.sendOverlayMessage(Component.literal(HangedMan.NAME + ": no slotted soul has an ability to lend. "
                    + "Sneak + right-click the glove to put souls in its slots."));
            return;
        }
        HangedManSoul selected = HangedManSouls.selectedSoul(player);
        PathwayAbilities.Ability current = selected == null ? null
                : HangedManPowers.abilityOf(HangedManPowers.toSoul(player, selected, HangedManSouls.selected(player)));
        AbilityList list = AbilityList.create(LIST_ID)
                .title(HangedMan.NAME + " · pick the ability R casts")
                .hint("Sneak + right-click the glove to change which souls are in its slots.");
        for (Pick pick : picks) {
            HangedManSoul soul = HangedManSouls.slot(player, pick.slot());
            PathwayAbilities.Ability ability = abilityNamed(soul, pick);
            int chosenSlot = HangedManSouls.selected(player);
            boolean on = pick.slot() == chosenSlot && selected != null && current != null && current.name().equals(pick.ability());
            String detail = "Slot " + (pick.slot() + 1) + " · " + soul.name() + " · " + soul.pathway()
                    + (ability != null ? " Sequence " + ability.sequence() : "") + (on ? " · R casts this" : "");
            list.row(icon(soul.pathway(), pick.ability()), pick.ability(), detail).marked(on);
            list.description(soul.name() + "'s soul (" + soul.pathway() + ", Sequence " + soul.sequence() + ") lends "
                    + pick.ability() + ". It has its own wait of "
                    + HangedManPowers.cooldownOf(HangedManPowers.toSoul(soul, pick.slot())) / 20 + " s after a cast.");
        }
        list.onPick((picker, chosen) -> {
            Pick pick = picks.get(chosen.getFirst());
            if (!pick(picker, pick)) {
                picker.sendOverlayMessage(Component.literal("That soul is no longer in its slot."));
                return;
            }
            picker.sendOverlayMessage(Component.literal(HangedMan.NAME + ": R casts " + pick.ability() + "."));
        }).open(player);
    }

    private static PathwayAbilities.@Nullable Ability abilityNamed(HangedManSoul soul, Pick pick) {
        for (PathwayAbilities.Ability a : HangedManPowers.abilitiesOf(HangedManPowers.toSoul(soul, pick.slot())))
            if (a.name().equals(pick.ability())) return a;
        return null;
    }

    /** The ability's own menu picture when the mod has one, else the glove's soul. */
    private static String icon(String pathway, String ability) {
        String slug = pathway.toLowerCase(Locale.ROOT).replace(' ', '_');
        String own = "ability_menus/" + slug + "/" + ability.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        String found = UniquenessItem.icon(own);
        return found.equals(own) ? own : UniquenessItem.icon("hanged_man/soul");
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

    /** Sneak + right-click: the souls are already on the client (HangedManSoulsPacket); this opens the screen over them. */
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
