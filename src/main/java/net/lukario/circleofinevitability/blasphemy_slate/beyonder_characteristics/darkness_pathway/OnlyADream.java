package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * It Was Only a Dream: the last 30 seconds, undone for your side. Their health, effects and food are combat/Rewind moments. Of their things only what is gone
 * comes back (eaten, drunk, broken, a totem used up, dropped in death and still lying there): what somebody put into a chest or gave away is not doubled.
 */
final class OnlyADream {

    static final int SECONDS = 30, AGAIN = 6000;
    static final double REACH = 64;
    private static final Map<UUID, Long> RESTS = new HashMap<>();

    private record Used(ItemStack stack, long at) {}
    /** What each of them has used up lately. */
    private static final Map<UUID, List<Used>> USED = new HashMap<>();

    private record Dead(UUID who, ServerLevel level, Vec3 at, float yaw, long when, List<ItemEntity> dropped, Rewind.Moment then) {}
    private static final Map<UUID, Dead> DEAD = new HashMap<>();
    /** The last 30 seconds of each, one moment a second. */
    private static final Map<UUID, java.util.ArrayDeque<Rewind.Moment>> PAST = new HashMap<>();
    /** Whoever somebody at Sequence 0 watches over. */
    private static final java.util.Set<UUID> WATCHED = new java.util.HashSet<>();

    private OnlyADream() {}

    static String waits(ServerPlayer player) {
        long left = RESTS.getOrDefault(player.getUUID(), 0L) - player.level().getServer().overworld().getGameTime();
        return left <= 0 ? "" : "You can only wake from everything once every 5 minutes: " + left / 20 + " seconds left.";
    }

    /** Once a second for whoever holds the end of everything: what is now, for their side. */
    static void remembers(ServerPlayer you, ServerLevel sl) {
        for (LivingEntity one : side(you, sl)) {
            var past = PAST.computeIfAbsent(one.getUUID(), id -> new java.util.ArrayDeque<>());
            if (!past.isEmpty() && sl.getGameTime() - past.getLast().time() > 60) past.clear();                      // they were away: what lies before that does not count
            if (past.isEmpty() || past.getLast().time() < sl.getGameTime()) past.addLast(Rewind.now(one));
            while (past.size() > SECONDS) past.removeFirst();
            WATCHED.add(one.getUUID());
        }
    }

    private static List<LivingEntity> side(ServerPlayer you, ServerLevel sl) {
        List<LivingEntity> all = new ArrayList<>(Spells.alliesAround(you, sl, you.position(), REACH));
        all.removeIf(one -> !Spells.isFriend(you, one));
        if (!all.contains(you)) all.add(you);
        return all;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> side = side(player, sl);
        DreamsFx.onlyADream(Eyes.all(sl), side);
        RESTS.put(player.getUUID(), sl.getServer().overworld().getGameTime() + AGAIN);
        Map<LivingEntity, Rewind.Moment> then = new HashMap<>();
        for (LivingEntity one : side) if (oldest(one) instanceof Rewind.Moment moment) then.put(one, moment);
        Later.run(sl, DreamsFx.UNDONE, () -> undoes(player, side, then, sl.getServer()));
        return AbilityWheel.Result.DONE;
    }

    private static void undoes(ServerPlayer you, List<LivingEntity> side, Map<LivingEntity, Rewind.Moment> then, MinecraftServer server) {
        long now = server.overworld().getGameTime();
        for (LivingEntity one : side) {
            if (!one.isAlive() || one.isRemoved()) continue;
            if (then.get(one) instanceof Rewind.Moment moment) Rewind.put(one, moment);
            if (one instanceof ServerPlayer player) givesBack(player, now);
        }
        for (Dead dead : List.copyOf(DEAD.values())) {
            if (now - dead.when > SECONDS * 20) continue;
            ServerPlayer one = server.getPlayerList().getPlayer(dead.who);
            if (one == null || one != you && !Spells.isFriend(you, one)) continue;
            DEAD.remove(dead.who);
            if (!one.isAlive()) one = server.getPlayerList().respawn(one, false, Entity.RemovalReason.KILLED);
            one.teleportTo(dead.level, dead.at.x, dead.at.y, dead.at.z, java.util.Set.of(), dead.yaw, 0, true);
            if (dead.then != null) Rewind.put(one, dead.then);
            else one.setHealth(one.getMaxHealth());
            for (ItemEntity item : dead.dropped) if (item.isAlive()) {
                gives(one, item.getItem().copy());
                item.discard();
            }
            givesBack(one, now);
            DreamsFx.onlyADream(Eyes.all(dead.level), List.of(one));
        }
    }

    /** 30 seconds ago, or the oldest moment that is known. */
    private static Rewind.@Nullable Moment oldest(LivingEntity one) {
        var past = PAST.get(one.getUUID());
        return past == null ? null : past.peekFirst();
    }

    private static void givesBack(ServerPlayer player, long now) {
        List<Used> used = USED.remove(player.getUUID());
        if (used != null) for (Used one : used) if (now - one.at <= SECONDS * 20) gives(player, one.stack.copy());
    }

    private static void gives(ServerPlayer player, ItemStack stack) { if (!player.getInventory().add(stack)) player.drop(stack, false); }

    // ---------- what is gone ----------

    static void uses(LivingEntity who, ItemStack stack) {
        if (!(who instanceof ServerPlayer player) || stack.isEmpty() || !WATCHED.contains(player.getUUID()) || player.isCreative()) return;
        USED.computeIfAbsent(player.getUUID(), id -> new ArrayList<>()).add(new Used(stack.copyWithCount(1), player.level().getServer().overworld().getGameTime()));
    }

    static void dies(LivingEntity who, Collection<ItemEntity> drops) {
        if (!(who instanceof ServerPlayer player) || !WATCHED.contains(player.getUUID()) || !(player.level() instanceof ServerLevel sl)) return;
        DEAD.put(player.getUUID(), new Dead(player.getUUID(), sl, player.position(), player.getYRot(), sl.getServer().overworld().getGameTime(), List.copyOf(drops), oldest(player)));
    }

    static void sweep(long now) {
        USED.values().forEach(all -> all.removeIf(one -> now - one.at > SECONDS * 20));
        USED.values().removeIf(List::isEmpty);
        DEAD.values().removeIf(dead -> now - dead.when > SECONDS * 20);
        WATCHED.clear();
        PAST.values().removeIf(past -> past.isEmpty() || now - past.getLast().time() > SECONDS * 20);
    }

    static void stops() {
        PAST.clear();
        RESTS.clear();
        USED.clear();
        DEAD.clear();
        WATCHED.clear();
    }
}
