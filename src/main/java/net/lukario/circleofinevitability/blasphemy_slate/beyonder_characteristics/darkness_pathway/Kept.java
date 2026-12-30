package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** What a Darkness Beyonder keeps through death and logout: what they chose last in a list. */
final class Kept {

    private Kept() {}

    /** Change it freely: it is the saved one. */
    static CompoundTag of(Player player) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        return kept;
    }

    static String chosen(Player player, String ability, String first) { return of(player).getStringOr("darkness_chosen_" + ability, first); }

    static void choose(Player player, String ability, String what) { of(player).putString("darkness_chosen_" + ability, what); }
}
