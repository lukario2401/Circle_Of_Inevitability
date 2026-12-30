package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.EatenBlocks;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Space Tearing and Collapse: the place itself is hurt. The blocks go and come back with combat/EatenBlocks. */
final class Rifts {

    static final float TOUCH = 70, DRAGS = 8, FALLS = 250, GONE = .3f;
    static final int GAPES = 80, LONG = 200, BLOCKS_BACK = 600, COLLAPSE_BACK = 1200;
    static final double REACH = 4, FAR = 32, WIDE = 4, WIDER = 5, CUT = 64, BALL = 16, AWAY = 96;

    private Rifts() {}

    static AbilityWheel.Result tears(ServerPlayer player, ServerLevel level) {
        int sequence = DoorPathway.sequenceOf(player);
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        LivingEntity target = eye.enemy(player, sequence <= 2 ? FAR : REACH);
        if (target == null && sequence > 0) return DoorPathway.refuse(player, sequence <= 2 ? "Look at an enemy within 32 blocks." : "You have to touch an enemy.");
        List<LivingEntity> cut = sequence == 0 ? cuts(player, sl, eye) : List.of();
        if (target == null) return AbilityWheel.Result.DONE;
        Vec3 at = target.position();
        double radius = sequence <= 2 ? WIDER : WIDE;
        int ticks = sequence <= 1 ? LONG : GAPES;
        SpaceFx.tears(Eyes.all(sl), at.add(0, 1.2, 0), player.getYRot() + 180, radius, ticks, Space.tag("rift", player));
        Later.run(sl, SpaceFx.TEARS, () -> {
            if (!cut.contains(target) && target.isAlive() && target.level() == sl) {
                DoorPathway.strikeTrue(player, target, Space.grown(player, 3, TOUCH));
                DoorLocks.open(player, target, Authority.SPACE);
            }
            EatenBlocks.sphere(player, sl, at, radius / 2, BLOCKS_BACK);
            gapes(player, sl, at.add(0, 1.2, 0), radius, ticks, sequence);
        });
        return AbilityWheel.Result.DONE;
    }

    private static void gapes(ServerPlayer player, ServerLevel sl, Vec3 start, double radius, int ticks, int sequence) {
        Vec3[] at = {start, start};
        String tag = Space.tag("rift", player);
        Eyes eyes = Eyes.all(sl);
        Later.repeat(sl, 1, ticks, tick -> {
            if (sequence <= 1 && Spells.casterStillHere(player, sl) && Eye.of(player).ground(player, 48) instanceof Vec3 look) {
                Vec3 way = look.add(0, 1.2, 0).subtract(at[0]);
                if (way.length() > .4) at[0] = at[0].add(way.normalize().scale(.35));
                if (tick % 10 == 0 && at[0].distanceTo(at[1]) > 1.5) {                       // it goes where you look, and eats its way
                    SpaceFx.tears(eyes, at[0], player.getYRot() + 180, radius, ticks - tick, tag);
                    EatenBlocks.sphere(player, sl, at[0].subtract(0, 1.2, 0), radius / 2, BLOCKS_BACK);
                    at[1] = at[0];
                }
            }
            if (tick % 4 == 0) SpaceFx.riftDrags(eyes, at[0], radius);
            for (LivingEntity one : Spells.enemiesAround(player, sl, at[0], radius)) {
                if (tick % 2 == 0) Spells.pull(one, at[0], .35, 0);
                if (tick % 20 == 10) DoorPathway.strike(player, one, Space.grown(player, 3, DRAGS), true);
            }
            return true;
        });
    }

    /** Sequence 0: 64 blocks through everything. */
    private static List<LivingEntity> cuts(ServerPlayer player, ServerLevel sl, Eye eye) {
        Vec3 from = eye.away() ? eye.at() : player.position().add(0, .1, 0), way = eye.look().multiply(1, 0, 1).normalize(), to = from.add(way.scale(CUT));
        SpaceFx.cut(Eyes.all(sl), from, way, CUT, GAPES, Space.tag("cut", player));
        List<LivingEntity> all = Spells.enemiesOnLine(player, sl, from.add(0, 1, 0), to.add(0, 1, 0), 3);
        for (LivingEntity one : all) {
            DoorPathway.strikeTrue(player, one, Space.grown(player, 3, TOUCH));
            DoorLocks.open(player, one, Authority.SPACE);
        }
        for (int i = 3; i < CUT; i += 3) {
            Vec3 at = from.add(way.scale(i));
            Later.run(sl, i / 6, () -> EatenBlocks.sphere(player, sl, at, 2, BLOCKS_BACK));
        }
        return all;
    }

    static AbilityWheel.Result collapse(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        LivingEntity aimed = eye.enemy(player, AWAY);
        Vec3 centre = aimed != null ? aimed.getBoundingBox().getCenter() : eye.point(player, AWAY);
        SpaceFx.collapse(Eyes.all(sl), centre, BALL);
        Later.run(sl, SpaceFx.COLLAPSES, () -> {
            if (!player.isAlive()) return;
            for (LivingEntity one : Spells.enemiesAround(player, sl, centre, BALL)) {
                DoorPathway.strike(player, one, FALLS, true);
                DoorLocks.open(player, one, Authority.SPACE);
                Later.run(sl, 1, () -> { if (one.isAlive() && !Executions.isBoss(one)) Executions.finish(player, one, GONE, 0); });
            }
            EatenBlocks.sphere(player, sl, centre, BALL, COLLAPSE_BACK);
        });
        return AbilityWheel.Result.DONE;
    }
}
