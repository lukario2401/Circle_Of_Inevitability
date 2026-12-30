package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Starry Sky: a dome (combat/Dome) that wears out. Whatever it stops costs it as much as it would have hurt; it tears at nothing left. */
final class StarrySky {

    static final GrowthList.Numbers RADIUS = GrowthList.from(1, 32, 64);
    static final int LASTS = 600, CRACKED = 30;
    static final float HOLDS = 400, MENDS = 20, LESS = .4f, SHOT = 8;
    private static final String NAME = "door_starry_sky";

    private static final class Sky {
        final LivingEntity owner;
        final ServerLevel sl;
        final double radius;
        final boolean walks;
        final long began;
        float left = HOLDS;

        Sky(LivingEntity owner, ServerLevel sl, double radius, boolean walks) {
            this.owner = owner;
            this.sl = sl;
            this.radius = radius;
            this.walks = walks;
            this.began = sl.getGameTime();
        }
    }

    private static final Map<UUID, Sky> SKIES = new HashMap<>();

    private StarrySky() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Dome.close(player, NAME);
        int sequence = DoorPathway.sequenceOf(player), ticks = DoorPathway.grownTime(player, 1, LASTS);
        double radius = RADIUS.at(sequence);
        Sky sky = new Sky(player, sl, radius, sequence == 0);
        String tag = Space.tag("sky", player);
        Vec3 at = player.position();
        SKIES.put(player.getUUID(), sky);
        SealsFx.starrySky(Eyes.all(sl), sky.walks ? player : null, at, radius, ticks, tag);
        Dome dome = Dome.at(at, radius).lasts(ticks).keepsEnemiesOut().stopsProjectiles().shields(LESS).onStopped((thing, spot) -> stopped(sky, thing, spot));
        if (sky.walks) dome.follows(player);
        dome.onEnd(() -> {
            SKIES.remove(player.getUUID(), sky);
            HudTimer.hide(player, NAME);
            SealsFx.skyTears(Eyes.all(sl), sky.walks ? player : null, middle(sky, at), radius, tag);
        }).raise(player, sl, NAME);
        HudTimer.show(player, NAME, "Starry Sky", ticks, 0xB9A7FF);
        return AbilityWheel.Result.DONE;
    }

    private static Vec3 middle(Sky sky, Vec3 or) { return sky.walks ? sky.owner.position() : or; }

    /** Something ended at the sky, or was put back outside. */
    private static void stopped(Sky sky, Entity thing, Vec3 at) {
        if (thing instanceof LivingEntity one) {
            if (sky.sl.getGameTime() - sky.began < 5) return;                                   // those it came down on
            var hits = one.getAttribute(Attributes.ATTACK_DAMAGE);
            wears(sky, at, hits == null ? 1 : (float) hits.getValue());
        } else {
            SealsFx.shotFalls(Eyes.all(sky.sl), at);
            wears(sky, at, thing instanceof AbstractArrow ? (float) Math.clamp(thing.getDeltaMovement().length() * 2.5, 2, 20) : SHOT);
        }
    }

    private static void wears(Sky sky, Vec3 at, float damage) {
        sky.left -= damage;
        Vec3 centre = Dome.center(sky.owner, NAME);
        if (centre == null) return;
        SealsFx.skyStruck(Eyes.all(sky.sl), centre, at, Math.max(0, sky.left / HOLDS), CRACKED, Space.tag("sky", sky.owner));
        if (sky.left <= 0) Dome.close(sky.owner, NAME);
    }

    static float left(LivingEntity owner) { return SKIES.get(owner.getUUID()) instanceof Sky sky ? sky.left : 0; }

    static void tick() { for (Sky sky : SKIES.values()) sky.left = Math.min(HOLDS, sky.left + MENDS / 20); }

    /** A blow from outside at somebody under the sky lands on the sky. */
    static boolean swallows(LivingEntity victim, LivingEntity attacker, float amount) {
        if (SKIES.isEmpty() || Spells.isPiercing(victim)) return false;
        for (Sky sky : List.copyOf(SKIES.values())) {
            if (sky.sl != victim.level() || !Dome.isInside(sky.owner, NAME, victim) || Dome.isInside(sky.owner, NAME, attacker)) continue;
            if (victim != sky.owner && !Spells.isFriend(sky.owner, victim) || !Spells.isEnemy(sky.owner, attacker)) continue;
            Vec3 centre = Dome.center(sky.owner, NAME), to = attacker.position().subtract(centre);
            wears(sky, centre.add(to.normalize().scale(sky.radius)).add(0, 1, 0), amount);
            return true;
        }
        return false;
    }

    /** The dome shelters friends; whoever holds it is under it too. */
    static float softens(LivingEntity victim, float amount) {
        return SKIES.containsKey(victim.getUUID()) && !Spells.isPiercing(victim) && Dome.isInside(victim, NAME, victim) ? amount * (1 - LESS) : amount;
    }

    static void forget(LivingEntity who) { Dome.close(who, NAME); }

    static void stops() { SKIES.clear(); }
}
