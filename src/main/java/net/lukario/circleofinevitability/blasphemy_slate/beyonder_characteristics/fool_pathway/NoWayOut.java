package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** No Way Out: the end of every way is tied to its beginning. */
final class NoWayOut {

    static final int TICKS = 600;
    static final double WIDE = 16, REACH = 48, NEAR = 8;

    private NoWayOut() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int ticks = FoolPathway.grownTime(player, 1, TICKS);
        if (FoolPathway.sequenceOf(player) == 0 && Spells.aimEnemy(player, sl, REACH) instanceof LivingEntity target) leadsToYou(player, sl, target, ticks);
        else closes(player, sl, Spells.groundAt(player, sl, player.position()), ticks);
        return AbilityWheel.Result.DONE;
    }

    static void closes(LivingEntity you, ServerLevel sl, Vec3 at, int ticks) {
        Eyes all = Eyes.all(sl);
        String tag = FoolPathway.tag("no_way_out", you);
        GraftFx.noWayOut(all, at, WIDE, ticks, tag);
        Enclosure.at(at, WIDE).height(24).lasts(ticks).keeps(one -> Spells.isEnemy(you, one) && !FoolMatchups.walksOut(you, one)).onLoop((one, from, to) -> {
            GraftFx.wayTurns(all, from, one.getYRot());
            GraftFx.wayTurns(all, to, one.getYRot());
        }).open(you, sl, "fool_no_way_out");
        Later.repeat(sl, 1, ticks, tick -> {                                                              // and so does every shot
            if (!Enclosure.isOpen(you, "fool_no_way_out")) return false;
            for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(WIDE + 2, 24, WIDE + 2), one -> one.isAlive() && one.getOwner() != you && !(one.getOwner() instanceof LivingEntity owner && Spells.isFriend(you, owner)))) {
                Vec3 off = shot.position().subtract(at), next = off.add(shot.getDeltaMovement());
                if (off.horizontalDistance() > WIDE || next.horizontalDistance() <= WIDE) continue;
                shot.setPos(at.x - off.x * .95, shot.getY(), at.z - off.z * .95);
                GraftFx.wayTurns(all, shot.position(), shot.getYRot());
            }
            return true;
        });
    }

    /** Sequence 0: tied to one enemy. Whichever way they go, they arrive at you. */
    private static void leadsToYou(ServerPlayer you, ServerLevel sl, LivingEntity target, int ticks) {
        GraftFx.tied(Eyes.all(sl), target.position().add(0, 1, 0), you.position().add(0, 1, 0), 60, FoolPathway.tag("all_ways", target));
        Later.repeat(sl, 5, ticks, tick -> {
            if (!target.isAlive() || !you.isAlive() || target.level() != you.level()) return false;
            if (target.distanceTo(you) <= NEAR) return true;
            Vec3 at = Teleport.standNear(target, sl, you.position().add(Spells.flatLook(you).scale(3)), 3);
            if (at == null) return true;
            GraftFx.wayTurns(Eyes.all(sl), target.position(), target.getYRot());
            if (target instanceof ServerPlayer player) player.connection.teleport(at.x, at.y, at.z, player.getYRot(), player.getXRot());
            else target.setPos(at);
            GraftFx.wayTurns(Eyes.all(sl), at, target.getYRot());
            return true;
        });
    }
}
