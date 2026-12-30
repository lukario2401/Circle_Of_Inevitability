package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Everywhere: beside every enemy at once, and too many to be hit. */
final class Everywhere {

    static final int LASTS = 240, MOST = 24;
    static final double REACH = 96;
    static final float HALF = .5f, TENTH = .1f;
    private static final Map<UUID, Long> UNTIL = new HashMap<>();
    private static boolean busy;

    private Everywhere() {}

    static void init() {
        Casts.addListener((caster, sl, cast) -> {
            if (busy || !is(caster) || !cast.copyable() || Echo.isSkipped(cast)) return;
            LivingEntity aimed = Eye.of(caster).enemy(caster, REACH);                       // that one has had it already
            List<LivingEntity> all = Spells.enemiesAround(caster, sl, caster.position(), REACH);
            all.sort(java.util.Comparator.comparingDouble(one -> one.distanceToSqr(caster)));
            all.remove(aimed);
            Later.run(sl, 1, () -> {
                busy = true;
                try {
                    for (LivingEntity one : all.subList(0, Math.min(MOST, all.size()))) if (one.isAlive() && caster.isAlive() && caster.level() == sl) beside(caster, one, () -> Echo.weaker(caster, HALF, () -> Casts.recast(caster, cast)));
                } finally {
                    busy = false;
                }
            });
        });
    }

    private static void beside(ServerPlayer you, LivingEntity one, java.util.function.BooleanSupplier does) {
        Vec3 way = one.position().subtract(you.position()).multiply(1, 0, 1), spot = one.position().subtract((way.lengthSqr() < .01 ? Spells.flatLook(one) : way.normalize()).scale(2));
        Echo.standing(you, spot, one.getBoundingBox().getCenter().subtract(spot.add(0, you.getEyeHeight(), 0)).normalize(), does);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        UNTIL.put(player.getUUID(), sl.getGameTime() + LASTS);
        Eyes eyes = Eyes.all(sl);
        SpaceFx.everywhere(eyes, player, LASTS, Space.tag("everywhere", player));
        int left = MOST;
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), REACH)) if (left-- > 0) {
            SpaceFx.everywhereAt(eyes, one, LASTS, Space.tag("everywhere_at", one));
            DoorLocks.open(player, one, Authority.SPACE);
        }
        return AbilityWheel.Result.DONE;
    }

    static boolean is(LivingEntity one) { return !UNTIL.isEmpty() && UNTIL.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime(); }

    static void forget(UUID who) { UNTIL.remove(who); }

    static void stops() { UNTIL.clear(); }
}
