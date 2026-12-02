package net.lukario.circleofinevitability.combat;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Paying for an ability with experience levels, and a wait of its own between two payments (health is paid with
 * Spells.payBloodFraction).
 * Sacrifice to the Essence of War is built on it.
 *
 *   int left = Offering.waitLeft(player, "my_offering_ready", 20 * 60 * 5);
 *   if (left > 0) { tell the player "ready in " + Offering.seconds(left); refuse; }
 *   if (!Offering.levels(player, 10, "The altar wants 10 levels of experience.")) refuse;   // takes them (free in creative)
 *   Offering.startWait(player, "my_offering_ready", 20 * 60 * 5);
 *
 * The wait is saved on the player in game time, so it survives a relog. A wait longer than 'longest' (a clock carried
 * over from another world) counts as over.
 */
public final class Offering {

    private Offering() {}

    /**
     * Takes 'levels' experience levels. A player in creative pays nothing. Without enough, 'refusal' is shown over
     * the hotbar and nothing is taken. True: paid (or free).
     */
    public static boolean levels(ServerPlayer player, int levels, String refusal) {
        if (player.getAbilities().instabuild) return true;
        if (player.experienceLevel < levels) {
            if (refusal != null && !refusal.isEmpty()) player.sendOverlayMessage(Component.literal(refusal));
            return false;
        }
        player.giveExperienceLevels(-levels);
        return true;
    }

    /** Ticks until 'key' is ready again (0: ready now). */
    public static int waitLeft(Player player, String key, int longest) {
        long left = player.getPersistentData().getLongOr(key, 0L) - player.level().getGameTime();
        if (left <= 0 || left > longest + 20L) return 0;
        return (int) left;
    }

    public static void startWait(Player player, String key, int ticks) {
        player.getPersistentData().putLong(key, player.level().getGameTime() + ticks);
    }

    /** "12s", rounded up. */
    public static String seconds(int ticks) {
        return (int) Math.ceil(ticks / 20.0) + "s";
    }
}
