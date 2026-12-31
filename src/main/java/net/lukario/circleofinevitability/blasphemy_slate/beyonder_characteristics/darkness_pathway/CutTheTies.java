package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Seeker;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Connection;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ShulkerBullet;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Cut the Ties: everything mystical that leads to somebody breaks, and for two minutes nothing finds them. At Sequence 0 nothing can be tied to you at all. */
final class CutTheTies {

    static final double REACH = 16;
    static final int FREE = 2400, HORROR = 80, SEEKS_AGAIN = 200;

    private record Free(LivingEntity by, int sequence, long until) {}
    private static final Map<UUID, Free> ALL = new HashMap<>();
    /** You look for the ties yourself: that finds them, and is nobody's bad luck. */
    private static boolean looks;
    private static final Map<UUID, Long> SOUGHT = new HashMap<>();

    static {
        Information.addMisreading((reader, target) -> {
            if (looks || !isFree(target)) return false;
            sought(reader, target);
            return true;
        });
        Seeker.addLost(CutTheTies::isFree);
    }

    private CutTheTies() {}

    private static boolean tied(ServerPlayer other, LivingEntity who) {
        looks = true;
        try {
            return Connection.has(other, who, Connection.KEEP_TICKS);
        } finally {
            looks = false;
        }
    }

    static void init() {}

    /** Nobody finds them. */
    static boolean isFree(Entity one) {
        if (one instanceof ServerPlayer player && DarknessPathway.isDarkness(player, 0)) return true;
        return !ALL.isEmpty() && ALL.get(one.getUUID()) instanceof Free free && free.until > now(one);
    }

    private static long now(Entity one) { return one.level() instanceof ServerLevel sl ? sl.getServer().overworld().getGameTime() : 0; }

    /** From Sequence 1 on whoever looks for them has bad luck each time. */
    private static void sought(Entity reader, Entity target) {
        if (!(reader instanceof LivingEntity one) || !(target instanceof LivingEntity) || reader == target) return;
        Free free = ALL.get(target.getUUID());
        LivingEntity by = free != null ? free.by : (LivingEntity) target;
        if (by instanceof ServerPlayer player && Spells.isEnemy(player, one)) net.lukario.circleofinevitability.advancing.Acting.did(player, "searched_in_vain");
        if ((free == null ? DarknessPathway.sequenceOf(by) : free.sequence) > 1 || Spells.isFriend(by, one) || SOUGHT.getOrDefault(reader.getUUID(), 0L) > now(reader)) return;
        SOUGHT.put(reader.getUUID(), now(reader) + SEEKS_AGAIN);
        Curse.gives(by, one, 2, Misfortune.MAX_LEVEL);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, REACH), who = friend != null ? friend : player;
        cuts(player, sl, who);
        return AbilityWheel.Result.DONE;
    }

    static void cuts(LivingEntity you, ServerLevel sl, LivingEntity who) {
        int sequence = DarknessPathway.sequenceOf(you);
        ConcealmentFx.cutsTies(Eyes.all(sl), who);
        Later.run(sl, ConcealmentFx.TIES_CUT, () -> {
            if (!who.isAlive()) return;
            Set<LivingEntity> held = new LinkedHashSet<>();
            for (ServerPlayer other : sl.getServer().getPlayerList().getPlayers()) {
                if (other == who || Spells.isFriend(you, other) || !tied(other, who)) continue;
                held.add(other);
                Connection.clear(other, who);
                Marks.clearFrom(who, other);
            }
            for (LivingEntity one : Spells.enemiesAround(you, sl, who.position(), 64)) Marks.clearFrom(who, one);
            Unbound.breakControl(who);
            Cleansing.cleanseStatuses(who);
            for (ShulkerBullet shot : sl.getEntitiesOfClass(ShulkerBullet.class, who.getBoundingBox().inflate(32))) shot.discard();
            ALL.put(who.getUUID(), new Free(you, sequence, now(who) + FREE));
            for (LivingEntity one : held) {
                if (sequence <= 3) Moods.horror(you, one, HORROR);
                if (sequence > 2 || !(you instanceof ServerPlayer player)) continue;
                player.sendSystemMessage(Component.literal("The tie leads to " + one.getName().getString() + ", at " + one.blockPosition().toShortString() + (one.level() == sl ? "" : " in another world") + "."));
                if (one.level() == sl) for (int i = 0; i < 6; i++) Later.run(sl, i * 10, () -> ConcealmentFx.tie(Eyes.only(player), who.getBoundingBox().getCenter(), one.getBoundingBox().getCenter()));
            }
        });
    }

    /** At Sequence 0 nothing can be tied to you any more. */
    static void second(ServerPlayer player) {
        if (player.tickCount % 100 != 0 || !DarknessPathway.isDarkness(player, 0)) return;
        for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers()) if (other != player && tied(other, player)) Connection.clear(other, player);
    }

    static void sweep() { ALL.values().removeIf(free -> free.until <= now(free.by)); }

    static void stops() {
        ALL.clear();
        SOUGHT.clear();
    }
}
