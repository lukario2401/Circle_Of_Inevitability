package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Nine Planets: nine of you, nine gravities. */
final class Planets {

    static final int LASTS = 200;
    static final double PULLS = 20, CIRCLE = 5, FALLS = 12;
    static final float TEARS = 25, PLANET = 200;

    private record Nine(List<LivingEntity> images, long until) {}
    private static final Map<UUID, Nine> NINE = new HashMap<>();

    private Planets() {}

    private static String tag(LivingEntity image) { return Space.tag("planet", image); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        ends(player);
        int ticks = DoorPathway.grownTime(player, 1, LASTS);
        Eyes eyes = Eyes.all(sl);
        List<LivingEntity> images = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Vec3 spot = place(player, sl, i, 0);
            LivingEntity image = FalseBody.leave(player).stands().lasts(ticks).health(1).draws(24).most(24).at(sl, spot);
            if (image == null) continue;
            image.setYRot(player.getYRot());
            images.add(image);
            SpaceFx.planetBehind(eyes, image, i, ticks, tag(image));
        }
        Nine nine = new Nine(images, sl.getGameTime() + ticks);
        NINE.put(player.getUUID(), nine);
        SpaceFx.ninePlanets(eyes, player, CIRCLE + 2, ticks, Space.tag("nine", player));
        Set<LivingEntity> standing = new HashSet<>(images);
        double reach = DoorPathway.grownReach(player, 1, PULLS);
        Later.repeat(sl, 1, ticks, tick -> {
            if (!Spells.casterStillHere(player, sl) || NINE.get(player.getUUID()) != nine) return false;
            for (LivingEntity image : List.copyOf(standing)) if (!image.isAlive()) {
                standing.remove(image);
                SpaceFx.planetLost(eyes, image, tag(image));
            }
            if (tick % 2 == 0) for (int i = 0; i < images.size(); i++) if (images.get(i).isAlive()) {
                Vec3 to = place(player, sl, i, tick);
                images.get(i).teleportTo(to.x, to.y, to.z);
            }
            bends(player, sl, reach);
            if (tick % 5 == 0) for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), reach)) {
                Tempo.apply(one, "door_planets", .5, 10);
                Vec3 way = new Vec3(player.getRandom().nextDouble() - .5, .1, player.getRandom().nextDouble() - .5);
                Spells.pull(one, player.position().add(way.normalize().scale(CIRCLE)), .3, .05);
                if (tick % 20 == 10) {
                    DoorPathway.strike(player, one, Space.grown(player, 1, TEARS), true);
                    DoorLocks.open(player, one, Authority.SPACE);
                }
            }
            return true;
        }, () -> {
            if (NINE.get(player.getUUID()) != nine) return;
            ends(player);
            if (player.isAlive() && player.level() == sl && DoorPathway.isDoor(player, 0)) falls(player, sl);
        });
        return AbilityWheel.Result.DONE;
    }

    private static Vec3 place(ServerPlayer player, ServerLevel sl, int which, int tick) {
        Vec3 wanted = player.position().add(Vec3.directionFromRotation(0, which * 45 + tick * .8f).scale(CIRCLE));
        return Teleport.fits(player, sl, wanted) ? wanted : Teleport.standNear(player, sl, wanted, 2) instanceof Vec3 spot ? spot : player.position();
    }

    /** Arrows bend away from you. */
    private static void bends(ServerPlayer player, ServerLevel sl, double reach) {
        for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(Math.min(8, reach)), shot -> !(shot.getOwner() instanceof LivingEntity owner) || owner != player && !Spells.isFriend(player, owner))) {
            Vec3 out = shot.position().subtract(player.getBoundingBox().getCenter()), move = shot.getDeltaMovement();
            if (move.lengthSqr() < .01 || move.dot(out) >= 0) continue;
            Vec3 side = move.subtract(out.normalize().scale(move.dot(out.normalize())));     // what is left of its way goes round you
            shot.setDeltaMovement((side.lengthSqr() < .01 ? new Vec3(-out.z, .2, out.x) : side).normalize().scale(move.length()));
            shot.hurtMarked = true;
        }
    }

    /** A blow at the real one destroys one of the others. */
    static boolean takes(LivingEntity victim) {
        Nine nine = NINE.isEmpty() ? null : NINE.get(victim.getUUID());
        if (nine == null || nine.until <= victim.level().getGameTime()) return false;
        for (LivingEntity image : nine.images) if (image.isAlive()) {
            SpaceFx.planetLost(Eyes.all((ServerLevel) victim.level()), image, tag(image));
            FalseBody.end(image);
            return true;
        }
        return false;
    }

    private static void falls(ServerPlayer player, ServerLevel sl) {
        Vec3 ground = Eye.of(player).ground(player, 64), at = ground == null ? player.position().add(Spells.flatLook(player).scale(16)) : ground;
        SpaceFx.planetFalls(Eyes.all(sl), at, player.getRandom().nextInt(9), FALLS);
        Later.run(sl, SpaceFx.PLANET_STRIKES, () -> {
            if (player.isAlive()) for (LivingEntity one : Spells.enemiesAround(player, sl, at, FALLS)) DoorPathway.strike(player, one, PLANET, true);
        });
    }

    private static void ends(ServerPlayer player) {
        Nine nine = NINE.remove(player.getUUID());
        if (nine == null) return;
        for (LivingEntity image : nine.images) if (image.isAlive()) {
            Eyes.all((ServerLevel) image.level()).clear(image.position(), tag(image));
            FalseBody.end(image);
        }
        Eyes.all(player.level()).clear(player.position(), Space.tag("nine", player));
    }

    static void forget(ServerPlayer player) { ends(player); }

    static void stops() { NINE.clear(); }
}
