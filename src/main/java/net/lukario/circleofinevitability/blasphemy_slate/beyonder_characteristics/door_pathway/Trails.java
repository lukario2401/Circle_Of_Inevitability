package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A line of stars on the ground that leads somebody somewhere, for them alone. */
final class Trails {

    static final int LASTS = 2400, EVERY = 40;
    static final double LONG = 32, THERE = 8;

    private record Way(ServerLevel sl, Vec3 to, long until) {}

    private static final Map<UUID, Way> WAYS = new HashMap<>();

    private Trails() {}

    static void leads(ServerPlayer player, ServerLevel sl, Vec3 to) { WAYS.put(player.getUUID(), new Way(sl, to, player.level().getGameTime() + LASTS)); }

    static void tick(ServerPlayer player) {
        Way way = WAYS.get(player.getUUID());
        if (way == null || player.tickCount % EVERY != 0) return;
        if (way.until <= player.level().getGameTime()) {
            WAYS.remove(player.getUUID());
            return;
        }
        if (player.level() != way.sl) return;
        Vec3 from = player.position().add(0, .1, 0), to = way.to.subtract(from);
        if (to.horizontalDistance() < THERE) {
            PositionFx.trailEnd(Eyes.only(player), new Vec3(way.to.x, Math.abs(to.y) < 24 ? way.to.y : player.getY(), way.to.z), 60, "door_trail_end_" + player.getId());
            WAYS.remove(player.getUUID());
            net.lukario.circleofinevitability.advancing.Acting.did(player, "ball_found");
            return;
        }
        Vec3 flat = to.multiply(1, 0, 1).normalize();
        PositionFx.trail(Eyes.only(player), from.add(flat.scale(1.5)), from.add(flat.scale(Math.min(LONG, to.horizontalDistance()))), EVERY, "door_trail_" + player.getId());
    }

    static void forget(UUID who) { WAYS.remove(who); }
}
