package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Which gates of the ladder stand open for someone (Heaven). A player of this Pathway opens them one by one in Midoro's
 * Worship, in an order of their own, and keeps them through death. Whoever only borrows a power of this Pathway, and every
 * Beyonder mob, has the first of an order made from its UUID: as many as its Sequence has room for.
 */
public final class Gates {

    /** How many of the seven can stand open, by Sequence (0 to 9). The Formless Door needs no room. */
    private static final int[] ROOM = {7, 7, 7, 7, 7, 6, 5, 4, 3, 2};
    /** How many closed ones an ascent offers. From Sequence 4 all of them. */
    static final int OFFERED = 3;
    private static final String KEY = "everlasting_gates", ASCENTS = "everlasting_ascents";

    /** Insights lent to a friend: by who has them, the gate and until when (game time). */
    private static final Map<UUID, Map<Heaven, Long>> LENT = new HashMap<>();

    private Gates() {}

    /** How many of the seven gates this Sequence has room for. */
    public static int room(int sequence) {
        return ROOM[Math.clamp(sequence, 0, 9)];
    }

    /** The open gates, the lowest rung first. */
    public static List<Heaven> open(LivingEntity who) {
        if (who instanceof Player player && Everlasting.PATHWAY.equals(SoulCore.getPathway(player))) return saved(player);
        List<Heaven> first = order(who.getUUID()).subList(0, room(Everlasting.sequenceOf(who)));
        List<Heaven> open = new ArrayList<>();
        for (Heaven heaven : Heaven.all()) {
            if (first.contains(heaven) || heaven == Heaven.FORMLESS && Everlasting.sequenceOf(who) <= heaven.sequence()) open.add(heaven);
        }
        return open;
    }

    public static boolean isOpen(LivingEntity who, Heaven heaven) {
        return open(who).contains(heaven);
    }

    /** Has this gate's insight now: it is open, or a friend shared it. */
    public static boolean hasInsight(LivingEntity who, Heaven heaven) {
        Long until = LENT.getOrDefault(who.getUUID(), Map.of()).get(heaven);
        if (until != null && who.level().getGameTime() < until) return true;
        return Everlasting.isEverlasting(who, Everlasting.INITIATOR) && isOpen(who, heaven);
    }

    /** A friend has this gate's insight for a while. */
    public static void lend(LivingEntity friend, Heaven heaven, int ticks) {
        LENT.computeIfAbsent(friend.getUUID(), id -> new HashMap<>()).merge(heaven, friend.level().getGameTime() + ticks, Math::max);
    }

    static void forgetLent(Entity who) {
        LENT.remove(who.getUUID());
    }

    // =========================
    // Opening and closing
    // =========================

    /** Opens a gate for good. False: no room, not yet, or it is open already. */
    public static boolean open(Player player, Heaven heaven) {
        List<Heaven> open = saved(player);
        int sequence = Everlasting.sequenceOf(player);
        if (open.contains(heaven) || sequence > heaven.sequence()) return false;
        if (heaven != Heaven.FORMLESS && roomLeft(player) <= 0) return false;
        open.add(heaven);
        save(player, open);
        return true;
    }

    public static boolean close(Player player, Heaven heaven) {
        List<Heaven> open = saved(player);
        if (!open.remove(heaven)) return false;
        save(player, open);
        return true;
    }

    /** How many more of the seven can be opened now. */
    public static int roomLeft(Player player) {
        return room(Everlasting.sequenceOf(player)) - (int) saved(player).stream().filter(heaven -> heaven != Heaven.FORMLESS).count();
    }

    /** What the next ascent offers: closed gates in this player's own order, other ones after every ascent. */
    public static List<Heaven> offered(Player player) {
        int sequence = Everlasting.sequenceOf(player);
        List<Heaven> open = saved(player), offered = new ArrayList<>();
        List<Heaven> order = order(new UUID(player.getUUID().getMostSignificantBits() + data(player).getIntOr(ASCENTS, 0), player.getUUID().getLeastSignificantBits()));
        for (Heaven heaven : order) {
            if (!open.contains(heaven) && (sequence <= Everlasting.PHILOSOPHER || offered.size() < OFFERED)) offered.add(heaven);
        }
        if (sequence <= Heaven.FORMLESS.sequence() && !open.contains(Heaven.FORMLESS)) offered.add(Heaven.FORMLESS);
        return offered;
    }

    /** One more ascent: other gates are offered next time. */
    static void ascended(Player player) {
        data(player).putInt(ASCENTS, data(player).getIntOr(ASCENTS, 0) + 1);
    }

    /** The seven in the order of whoever has this id. */
    static List<Heaven> order(UUID id) {
        List<Heaven> order = new ArrayList<>(Heaven.all());
        order.remove(Heaven.FORMLESS);
        Collections.shuffle(order, new Random(id.getMostSignificantBits() * 31 + id.getLeastSignificantBits()));
        return order;
    }

    // =========================
    // Saved
    // =========================

    private static List<Heaven> saved(Player player) {
        List<String> ids = Arrays.asList(data(player).getStringOr(KEY, "").split(","));
        List<Heaven> open = new ArrayList<>();
        for (Heaven heaven : Heaven.all()) if (ids.contains(heaven.id) && Everlasting.sequenceOf(player) <= heaven.sequence()) open.add(heaven);
        return open;
    }

    private static void save(Player player, List<Heaven> open) {
        data(player).putString(KEY, String.join(",", open.stream().map(heaven -> heaven.id).toList()));
    }

    /** The part of a player's data that outlives death. */
    private static CompoundTag data(Player player) {
        CompoundTag all = player.getPersistentData();
        CompoundTag kept = all.getCompoundOrEmpty(net.minecraft.server.level.ServerPlayer.PERSISTED_NBT_TAG);
        all.put(net.minecraft.server.level.ServerPlayer.PERSISTED_NBT_TAG, kept);
        return kept;
    }
}
