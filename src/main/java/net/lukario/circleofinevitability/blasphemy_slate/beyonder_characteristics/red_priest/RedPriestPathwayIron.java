package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.FlameRings;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SkyStrike;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;


import static net.lukario.circleofinevitability.particles.fx.ModelFx.pose;

/**
 * The Iron-blooded Knight (Sequence 4), wheel 4 (Iron and Blood):
 *
 *   Remote Bombardment         flames called down on a spot far away, out of sight of the enemy; reaches further at
 *                              every Sequence (BOMBARD_RANGE: index = Sequence).
 *   Flame Sword in the Ground  a sword of pale fire driven into the ground at your feet sends rings of flame outward.
 */
public final class RedPriestPathwayIron {

    static final int KNIGHT = 4;

    // Remote Bombardment
    static final int BOMBARD_COST = 7000;
    //                                      Seq:  0    1    2    3    4
    static final int[] BOMBARD_RANGE =          {320, 320, 320, 192, 128};
    static final double BOMBARD_RADIUS = 6.0, BOMBARD_HEIGHT = 40, BOMBARD_SPEED = 2.0;
    static final int BOMBARD_WARNING = 60;                  // ticks the circle glows before the fire lands
    static final float BOMBARD_DAMAGE = 120f;

    // Flame Sword in the Ground
    static final int SWORD_COST = 9000;
    static final double[] SWORD_RINGS = {3, 6, 9, 12};
    static final int SWORD_LANDS = 10, SWORD_RING_EVERY = 8;
    static final float SWORD_DAMAGE = 40f;

    private static final ModelFx PALE_SWORD = RedPriestPathwayLooks.FLAME_SWORD.color(0xFFB8DCFF).aura(0xA080B8FF, 0.16f, 3);

    private RedPriestPathwayIron() {}

    static int range(ServerPlayer player) {
        return BOMBARD_RANGE[Math.min(KNIGHT, RedPriestPathwayHunt.seq(player))];
    }

    // =========================
    // Remote Bombardment
    // =========================

    static Result remoteBombardment(ServerPlayer player, ServerLevel sl) {
        int range = range(player);
        LivingEntity target = Spells.aimEnemy(player, sl, range);
        Vec3 ground = target != null ? Spells.groundUnder(player, sl, target) : Spells.aimGround(player, sl, range);
        if (ground == null) {
            player.sendOverlayMessage(Component.literal("No ground within " + range + " blocks to bombard."));
            return Result.REFUSED;
        }
        RedPriestPathwayLooks.say(sl, player.position(), "bombard_call", 1.2f, 1f);
        RedPriestPathwayLooks.say(sl, ground, "bombard_call", 1.5f, 0.8f);
        for (int t = 0; t < BOMBARD_WARNING; t += 10) {     // smoke and embers gather over the mark
            Later.run(sl, t, () -> ParticleShapes.ring(sl, RedPriestPathwayLooks.SMOKE, ground.add(0, 0.3, 0), BOMBARD_RADIUS, 12, -0.04));
        }
        int flight = (int) Math.ceil(BOMBARD_HEIGHT / BOMBARD_SPEED);
        Later.run(sl, Math.max(1, BOMBARD_WARNING - flight), () -> RedPriestPathwayLooks.say(sl, ground, "bombard_fall", 2f, 1f));
        SkyStrike.at(ground).radius(BOMBARD_RADIUS).warning(BOMBARD_WARNING).height(BOMBARD_HEIGHT).speed(BOMBARD_SPEED)
                .size(2.4f).trail(RedPriestPathway.FIREBALL_STREAK).tint(0xC0FF4A1A)
                .blast((caster, level, at) -> {
                    RedPriestPathway.fireBlast(caster, level, at, BOMBARD_RADIUS, BOMBARD_DAMAGE);
                    SpellFx.shockRing(level, at.add(0, -0.3, 0), BOMBARD_RADIUS * 1.5, 0xD0FF6A1A, 14, 0);
                    level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                    RedPriestPathwayLooks.say(level, at, "heavy_blast", 3f, 0.8f);
                    RedPriestPathwayLooks.blast(level, at, BOMBARD_RADIUS, RedPriestPathwayLooks.FLAME, RedPriestPathwayLooks.EMBER);
                    RedPriestPathwayLooks.pillar(level, at, 7, 3, RedPriestPathwayLooks.FLAME);
                })
                .call(player, sl);
        player.sendOverlayMessage(Component.literal("Bombardment called down " + Math.round(ground.distanceTo(player.position())) + " blocks away."));
        return Result.DONE;
    }

    // =========================
    // Flame Sword in the Ground
    // =========================

    static Result flameSword(ServerPlayer player, ServerLevel sl) {
        Vec3 feet = player.position();
        int last = SWORD_LANDS + SWORD_RINGS.length * SWORD_RING_EVERY;
        ModelFx sword = PALE_SWORD.lifetime(last + 20).fade(2, 10)
                .key(0, pose().up(7f).pitch(180f).alpha(0f))
                .key(4, pose().up(6f).pitch(180f).alpha(1f), Ease.OUT)
                .key(SWORD_LANDS, pose().up(2.4f).pitch(180f), Ease.IN);
        ParticleShapes.model(sl, sword, feet, player.getYRot(), 0f, 0f);
        RedPriestPathwayLooks.say(sl, feet, "sword_plunge", 1.5f, 1f);
        Later.run(sl, SWORD_LANDS, () -> {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, feet.x, feet.y + 0.2, feet.z, 30, 0.4, 0.1, 0.4, 0.1);
            ParticleShapes.burst(sl, RedPriestPathwayLooks.PALE_FLAME, feet.add(0, 0.3, 0), 30, 0.1, 0.35);
            ParticleShapes.burst(sl, RedPriestPathwayLooks.STEEL_SPARK, feet.add(0, 0.3, 0), 20, 0.2, 0.4);
            SpellFx.shockRing(sl, feet.add(0, 0.05, 0), 2.0, 0xF0E8F4FF, 8, 0);
        });
        FlameRings.at(feet).radii(SWORD_RINGS).delay(SWORD_LANDS).every(SWORD_RING_EVERY).damage(SWORD_DAMAGE)
                .burn(RedPriestPathway.BLAST_BURN_TICKS).tint(0xD0A8D4FF).flameTint(0xFFB8DCFF)
                .onRing((level, radius) -> RedPriestPathwayLooks.say(level, feet, "pale_ring", 1.2f, 1.2f - (float) (radius / 30)))
                .onHit(enemy -> ParticleShapes.burst(sl, RedPriestPathwayLooks.PALE_FLAME, enemy.getBoundingBox().getCenter(), 10, 0.05, 0.2))
                .spread(player, sl);
        return Result.DONE;
    }
}
