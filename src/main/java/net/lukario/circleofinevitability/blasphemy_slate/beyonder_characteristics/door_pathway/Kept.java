package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/** What a Door Beyonder keeps through death and logout: one tag on the player, shared by the book, the Coordinates and what somebody last chose. */
final class Kept {

    private Kept() {}

    /** Change it freely: it is the saved one. */
    static CompoundTag of(Player player) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        return kept;
    }

    /** What they chose last in the list of an ability, "" at first. */
    static String chosen(Player player, String ability) { return of(player).getStringOr("door_chosen_" + ability, ""); }

    static void choose(Player player, String ability, String what) { of(player).putString("door_chosen_" + ability, what); }

    /** Several at once. */
    static List<String> chosenAll(Player player, String ability) {
        String all = chosen(player, ability);
        return all.isEmpty() ? List.of() : List.of(all.split("\\|"));
    }

    static void chooseAll(Player player, String ability, List<String> what) { choose(player, ability, String.join("|", what)); }

    /** A count under a name, such as how often a power was seen. */
    static int count(Player player, String list, String name) { return of(player).getCompoundOrEmpty(list).getIntOr(name, 0); }

    static int count(Player player, String list, String name, int more) {
        CompoundTag kept = of(player), counts = kept.getCompoundOrEmpty(list);
        int now = counts.getIntOr(name, 0) + more;
        counts.putInt(name, now);
        kept.put(list, counts);
        return now;
    }
}
