package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Your teeth: one spirit in each. Saved with the player, through death too. Room: 4 at Sequence 5 (5 once the potion is digested), 32 at 4, and no
 * limit from 3 on.
 *
 *   Teeth.add(player, SpiritsFx.Spirit.WRAITH)      // false: no room
 *   Teeth.has(player, spirit)     Teeth.count(player, spirit)     Teeth.total(player)     Teeth.all(player)
 *   Teeth.take(player, spirit)                      // gone, the tooth grows back empty
 *   Teeth.lend(player, spirit)                      // gone until the next dusk
 */
final class Teeth {

    static final int NO_LIMIT = 9999, SHOWN = 120;
    private static final String TEETH = "darkness_teeth", LENT = "darkness_teeth_lent";
    private static final Map<UUID, Long> SHOWS = new HashMap<>();

    private Teeth() {}

    static int room(Player player) {
        int sequence = DarknessPathway.sequenceOf(player);
        return sequence <= 3 ? NO_LIMIT : sequence == 4 ? 32 : SoulCore.getDigestion(player) >= 100 ? 5 : 4;
    }

    private static CompoundTag tag(Player player, String which) {
        CompoundTag kept = Kept.of(player), tag = kept.getCompoundOrEmpty(which);
        kept.put(which, tag);
        return tag;
    }

    static int count(Player player, SpiritsFx.Spirit spirit) { return Kept.of(player).getCompoundOrEmpty(TEETH).getIntOr(spirit.id, 0); }

    static boolean has(Player player, SpiritsFx.Spirit spirit) { return count(player, spirit) > 0; }

    static Map<SpiritsFx.Spirit, Integer> all(Player player) {
        Map<SpiritsFx.Spirit, Integer> all = new EnumMap<>(SpiritsFx.Spirit.class);
        for (SpiritsFx.Spirit spirit : SpiritsFx.Spirit.values()) if (has(player, spirit)) all.put(spirit, count(player, spirit));
        return all;
    }

    static int total(Player player) { return all(player).values().stream().mapToInt(Integer::intValue).sum(); }

    static boolean add(Player player, SpiritsFx.Spirit spirit) {
        if (total(player) >= room(player)) return false;
        tag(player, TEETH).putInt(spirit.id, count(player, spirit) + 1);
        if (player instanceof ServerPlayer you) {
            net.lukario.circleofinevitability.advancing.Acting.first(you, "new_spirit", spirit.id);
            if (spirit.from < 5) net.lukario.circleofinevitability.advancing.Acting.first(you, "new_strong_spirit", spirit.id);
        }
        shows(player);
        return true;
    }

    static boolean take(Player player, SpiritsFx.Spirit spirit) {
        int now = count(player, spirit);
        if (now <= 0) return false;
        if (now == 1) tag(player, TEETH).remove(spirit.id);
        else tag(player, TEETH).putInt(spirit.id, now - 1);
        shows(player);
        return true;
    }

    /** It is not lost: at the next dusk it is back. */
    static boolean lend(Player player, SpiritsFx.Spirit spirit) {
        if (!take(player, spirit)) return false;
        CompoundTag lent = tag(player, LENT);
        lent.putInt(spirit.id, lent.getIntOr(spirit.id, 0) + 1);
        long now = player.level().getServer().overworld().getGameTime();
        if (!lent.contains("back")) lent.putLong("back", now + Math.max(1, Math.floorMod(13000 - Night.time(player.level().getServer().overworld()), 24000L)));
        return true;
    }

    static void second(ServerPlayer player) {
        CompoundTag lent = Kept.of(player).getCompoundOrEmpty(LENT);
        if (!lent.isEmpty() && player.level().getServer().overworld().getGameTime() >= lent.getLongOr("back", 0)) {
            Kept.of(player).remove(LENT);
            for (SpiritsFx.Spirit spirit : SpiritsFx.Spirit.values()) for (int i = lent.getIntOr(spirit.id, 0); i > 0; i--) add(player, spirit);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("It is dusk, and what burst is back in your teeth."));
        }
        Long until = SHOWS.get(player.getUUID());
        if (until != null && until <= player.level().getGameTime()) {
            SHOWS.remove(player.getUUID());
            DarknessHud.hideTeeth(player);
        }
    }

    /** The row over your hearts, for a moment. */
    static void shows(Player player) {
        if (!(player instanceof ServerPlayer one)) return;
        SHOWS.put(player.getUUID(), player.level().getGameTime() + SHOWN);
        DarknessHud.teeth(one, total(player), room(player));
    }

    static void forget(UUID who) { SHOWS.remove(who); }

    static void stops() { SHOWS.clear(); }
}
