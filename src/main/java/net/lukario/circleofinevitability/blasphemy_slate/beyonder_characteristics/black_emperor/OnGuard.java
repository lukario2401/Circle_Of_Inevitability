package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Nobody falls for the same trick twice in a row: the Pathway has no cooldowns, but people learn. Whatever holds, silences or fools
 * somebody works on the same one again only 10 seconds after it has ended (players 15). Blows, gifts and Disorder always work.
 *
 *   if (OnGuard.against(target, "objection")) return OnGuard.refuse(player, target);
 *   OnGuard.fooled(target, "objection", hush);          // it lasts 'hush' ticks
 */
public final class OnGuard {

    static final int CREATURE = 200, PLAYER = 300;
    private static final Map<UUID, Map<String, Long>> UNTIL = new HashMap<>();

    private OnGuard() {}

    public static boolean against(LivingEntity who, String trick) {
        Map<String, Long> known = UNTIL.get(who.getUUID());
        return known != null && known.getOrDefault(trick, 0L) > who.level().getGameTime();
    }

    /** They have fallen for it now, for so many ticks. */
    public static void fooled(LivingEntity who, String trick, int ticks) {
        UNTIL.computeIfAbsent(who.getUUID(), id -> new HashMap<>()).put(trick, who.level().getGameTime() + ticks + (who instanceof Player ? PLAYER : CREATURE));
    }

    /** Shows the shut book over their head, to you alone. */
    static net.lukario.circleofinevitability.menu.AbilityWheel.Result refuse(ServerPlayer you, LivingEntity who) {
        BlackEmperorFx.onFor(you, BlackEmperorFx.still("on_guard", 0, 30), who, .5);
        return BlackEmperorPathway.refuse(you, who.getName().getString() + " will not fall for that again so soon.");
    }

    static void forget(LivingEntity who) { UNTIL.remove(who.getUUID()); }

    static void sweep(long now) {
        UNTIL.values().forEach(known -> known.values().removeIf(until -> until <= now));
        UNTIL.values().removeIf(Map::isEmpty);
    }

    static void stops() { UNTIL.clear(); }
}
