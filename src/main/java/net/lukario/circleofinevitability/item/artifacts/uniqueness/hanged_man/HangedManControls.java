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
 *   R                     fires every picked ability at once (up to 3); slotted souls' passives work by themselves
 *   sneak + R             the ability list: every ability of the slotted souls; tick up to 3, confirm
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

    /** R (not sneaking): every picked ability fires at once; passives work without it. */
    public static boolean pressR(ServerPlayer player, ServerLevel level) {
        return HangedManPowers.castPicks(player);
    }

    /** One row of the ability list: the slot its soul sits in (its first), the soul and one of its abilities. */
    public record Pick(int slot, UUID soul, String ability) {
        public HangedManSouls.Pick toPick() { return new HangedManSouls.Pick(soul, ability); }
    }

    /** Every ability of every slotted soul (a soul in two slots once), slot by slot, in key order: the list's rows. */
    public static List<Pick> picks(ServerPlayer player) {
        List<Pick> picks = new ArrayList<>();
        java.util.Set<UUID> seen = new java.util.HashSet<>();
        HangedManSoul[] slots = HangedManSouls.slots(player);
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null || !seen.add(slots[i].id())) continue;
            for (PathwayAbilities.Ability a : HangedManPowers.abilitiesOf(HangedManPowers.toSoul(slots[i], i)))
                picks.add(new Pick(i, slots[i].id(), a.name()));
        }
        return picks;
    }

    /** Makes these rows the abilities R fires (up to MAX_PICKS); rows whose soul left its slots are skipped. */
    public static void choose(ServerPlayer player, List<Pick> rows) {
        List<HangedManSouls.Pick> chosen = new ArrayList<>();
        for (Pick row : rows) if (HangedManSouls.isSlotted(player, row.soul())) chosen.add(row.toPick());
        HangedManSouls.setPicks(player, chosen);
    }

    /** Sneak + R: the abilities of the slotted souls; tick up to 3 and confirm, R fires them all. */
    public static void openAbilityList(ServerPlayer player, ItemStack stack) {
        List<Pick> rows = picks(player);
        if (rows.isEmpty()) {
            player.sendOverlayMessage(Component.literal(HangedMan.NAME + ": no slotted soul has an ability to lend. "
                    + "Sneak + right-click the glove to put souls in its slots."));
            return;
        }
        List<HangedManSouls.Pick> now = HangedManSouls.picks(player);
        AbilityList list = AbilityList.create(LIST_ID)
                .title(HangedMan.NAME + " · pick up to " + HangedManSouls.MAX_PICKS + " abilities: R fires them all")
                .hint("Click to tick, then confirm. Gold: what R fires now. Sneak + right-click the glove to change the slotted souls.")
                .maxPicks(HangedManSouls.MAX_PICKS)
                .confirmLabel("R fires these");
        for (Pick row : rows) {
            HangedManSoul soul = HangedManSouls.slot(player, row.slot());
            PathwayAbilities.Ability ability = abilityNamed(soul, row);
            boolean on = now.contains(row.toPick());
            String detail = "Slot " + (row.slot() + 1) + " · " + soul.name() + " · " + soul.pathway()
                    + (ability != null ? " Sequence " + ability.sequence() : "") + (on ? " · R fires this" : "");
            list.row(icon(soul.pathway(), row.ability()), row.ability(), detail).marked(on);
            list.description(soul.name() + "'s soul (" + soul.pathway() + ", Sequence " + soul.sequence() + ") lends "
                    + row.ability() + ". Its own wait after a cast: "
                    + HangedManPowers.cooldownOf(HangedManPowers.toSoul(soul, row.slot())) / 20 + " s.");
        }
        list.onPick((picker, chosen) -> {
            List<Pick> picked = new ArrayList<>();
            for (int index : chosen) if (index >= 0 && index < rows.size()) picked.add(rows.get(index));
            choose(picker, picked);
            List<String> names = new ArrayList<>();
            for (HangedManSouls.Pick pick : HangedManSouls.picks(picker)) names.add(pick.ability());
            picker.sendOverlayMessage(Component.literal(names.isEmpty() ? HangedMan.NAME + ": R fires nothing."
                    : HangedMan.NAME + ": R fires " + String.join(", ", names) + "."));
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
