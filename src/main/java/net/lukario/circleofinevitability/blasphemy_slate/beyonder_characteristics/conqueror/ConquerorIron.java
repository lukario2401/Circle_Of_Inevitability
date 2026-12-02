package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Shot;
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

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static net.lukario.circleofinevitability.particles.fx.ModelFx.pose;

/**
 * The Iron-blooded Knight (Sequence 4), wheel 4 (Iron and Blood):
 *
 *   Remote Bombardment         flames called down on a spot far away, out of sight of the enemy; reaches further at
 *                              every Sequence (BOMBARD_RANGE: index = Sequence).
 *   Flame Sword in the Ground  a sword of pale fire driven into the ground at your feet sends rings of flame outward.
 */
public final class ConquerorIron {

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

    private static final Shot BOMBARD = Shot.of(ConquerorLooks.METEOR.scale(2.4f)).speed(BOMBARD_SPEED)
            .range(BOMBARD_HEIGHT + 8).width(1.0).trail(Conqueror.FIREBALL_STREAK);
    private static final ModelFx PALE_SWORD = ConquerorLooks.FLAME_SWORD.color(0xFFB8DCFF).aura(0xA080B8FF, 0.16f, 3);

    private ConquerorIron() {}

    static int range(ServerPlayer player) {
        return BOMBARD_RANGE[Math.min(KNIGHT, ConquerorHunt.seq(player))];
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
        SpellFx.warningCircle(sl, ground.add(0, 0.05, 0), BOMBARD_RADIUS, 0xC0FF4A1A, BOMBARD_WARNING);
        ConquerorLooks.say(sl, player.position(), "bombard_call", 1.2f, 1f);
        ConquerorLooks.say(sl, ground, "bombard_call", 1.5f, 0.8f);
        for (int t = 0; t < BOMBARD_WARNING; t += 10) {     // smoke and embers gather over the mark
            Later.run(sl, t, () -> ParticleShapes.ring(sl, ConquerorLooks.SMOKE, ground.add(0, 0.3, 0), BOMBARD_RADIUS, 12, -0.04));
        }
        int flight = (int) Math.ceil(BOMBARD_HEIGHT / BOMBARD_SPEED);
        Later.run(sl, Math.max(1, BOMBARD_WARNING - flight), () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            Vec3 from = skyAbove(player, sl, ground);
            ConquerorLooks.say(sl, ground, "bombard_fall", 2f, 1f);
            BOMBARD.onEnd((at, hitBlock) -> {
                        Conqueror.fireBlast(player, sl, at, BOMBARD_RADIUS, BOMBARD_DAMAGE);
                        SpellFx.shockRing(sl, at.add(0, -0.3, 0), BOMBARD_RADIUS * 1.5, 0xD0FF6A1A, 14, 0);
                        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                        ConquerorLooks.say(sl, at, "heavy_blast", 3f, 0.8f);
                        ConquerorLooks.blast(sl, at, BOMBARD_RADIUS, ConquerorLooks.FLAME, ConquerorLooks.EMBER);
                        ConquerorLooks.pillar(sl, at, 7, 3, ConquerorLooks.FLAME);
                    })
                    .fire(player, sl, from, new Vec3(0, -1, 0));
        });
        player.sendOverlayMessage(Component.literal("Bombardment called down " + Math.round(ground.distanceTo(player.position())) + " blocks away."));
        return Result.DONE;
    }

    /** The highest spot up to BOMBARD_HEIGHT over the ground with open air down to it (a roof stops it lower). */
    private static Vec3 skyAbove(ServerPlayer player, ServerLevel sl, Vec3 ground) {
        Vec3 low = ground.add(0, 1, 0);
        for (double h = BOMBARD_HEIGHT; h > 4; h -= 4) {
            Vec3 high = ground.add(0, h, 0);
            if (Spells.clearLine(player, sl, high, low)) return high;
        }
        return ground.add(0, 4, 0);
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
        ConquerorLooks.say(sl, feet, "sword_plunge", 1.5f, 1f);
        Set<UUID> hit = new HashSet<>();
        Later.run(sl, SWORD_LANDS, () -> {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, feet.x, feet.y + 0.2, feet.z, 30, 0.4, 0.1, 0.4, 0.1);
            ParticleShapes.burst(sl, ConquerorLooks.PALE_FLAME, feet.add(0, 0.3, 0), 30, 0.1, 0.35);
            ParticleShapes.burst(sl, ConquerorLooks.STEEL_SPARK, feet.add(0, 0.3, 0), 20, 0.2, 0.4);
            SpellFx.shockRing(sl, feet.add(0, 0.05, 0), 2.0, 0xF0E8F4FF, 8, 0);
        });
        for (int i = 0; i < SWORD_RINGS.length; i++) {
            double inner = i == 0 ? 0 : SWORD_RINGS[i - 1], outer = SWORD_RINGS[i];
            Later.run(sl, SWORD_LANDS + i * SWORD_RING_EVERY, () -> ring(player, sl, feet, inner, outer, hit));
        }
        return Result.DONE;
    }

    /** One ring of pale fire: everyone between 'inner' and 'outer' (once each per sword) is burned and thrown out. */
    private static void ring(ServerPlayer player, ServerLevel sl, Vec3 center, double inner, double outer, Set<UUID> hit) {
        if (!Spells.casterStillHere(player, sl)) return;
        SpellFx.shockRing(sl, center.add(0, 0.1, 0), outer, 0xD0A8D4FF, 10, 0);
        int points = (int) (outer * 8);
        for (int p = 0; p < points; p++) {
            double a = p * Math.PI * 2 / points;
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x + Math.cos(a) * outer, center.y + 0.2,
                    center.z + Math.sin(a) * outer, 2, 0.1, 0.3, 0.1, 0.02);
        }
        ConquerorLooks.say(sl, center, "pale_ring", 1.2f, 1.2f - (float) (outer / 30));
        for (int p = 0; p < points; p += 3) {
            double a = p * Math.PI * 2 / points;
            ConquerorLooks.pillar(sl, center.add(Math.cos(a) * outer, 0, Math.sin(a) * outer), 1.6, 0.5, ConquerorLooks.PALE_FLAME);
        }
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, center, outer + 0.8)) {
            double d = enemy.position().subtract(center).multiply(1, 0, 1).length();
            if (d < inner - 0.8 || !hit.add(enemy.getUUID())) continue;
            Spells.strike(player, enemy, SWORD_DAMAGE);
            ParticleShapes.burst(sl, ConquerorLooks.PALE_FLAME, enemy.getBoundingBox().getCenter(), 10, 0.05, 0.2);
            enemy.setRemainingFireTicks(Math.max(enemy.getRemainingFireTicks(), Conqueror.BLAST_BURN_TICKS));
            Spells.push(enemy, center, 0.8, 0.3);
        }
    }
}
