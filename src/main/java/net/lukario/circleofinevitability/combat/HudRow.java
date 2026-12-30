package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.network.CHudRowPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Arrays;
import java.util.List;

/**
 * A row of small pictures over the hotbar, above the hearts and the armour: seven stars for seven authorities, three broken chains out
 * of five, the last four powers somebody used. For whatever is better read as a row of signs than as a number (that is {@link HudCounter}).
 * <pre>
 * HudRow.show(player, "door_stars", 11, "door_pathway/star_door_bright", "door_pathway/star_space_pale", ...);
 * HudRow.hide(player, "door_stars");
 * </pre>
 * The first text is its name: showing a row of that name again replaces it, so call show whenever one of the pictures changes. The number
 * is how large each is drawn, in screen pixels (the hearts are 9). The pictures are under textures/gui/, without .png; "" leaves a gap.
 * "darkness_pathway/moon_7@16" is drawn 16 large whatever the size of the row: one great sign among small ones, all on one middle line.
 * Several rows stand one above the other, the oldest lowest. Only that player sees it; it stays until it is hidden or they log out.
 */
public final class HudRow {

    /** So many pictures fit in one row. */
    public static final int MOST = 32;

    private HudRow() {}

    public static void show(Player player, String name, int size, List<String> images) {
        if (player instanceof ServerPlayer you) PacketHandler.sendToPlayer(new CHudRowPacket(name, size, images.subList(0, Math.min(MOST, images.size()))), you);
    }

    public static void show(Player player, String name, int size, String... images) {
        show(player, name, size, Arrays.asList(images));
    }

    /** Takes the row off this player's screen. Does nothing if it is not there. */
    public static void hide(Player player, String name) {
        show(player, name, 0, List.of());
    }
}
