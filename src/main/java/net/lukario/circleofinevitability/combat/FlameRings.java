package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Rings of fire spreading out from a spot one after another, like ripples: each ring burns and throws out everyone
 * between it and the ring before (everyone is hit once, by the first ring that reaches them). Flame Sword in the
 * Ground is built on it.
 *
 *   FlameRings.at(feet)
 *           .radii(3, 6, 9, 12)       // where each ring stands, inside out
 *           .delay(10).every(8)       // the first ring after 10 ticks, then one every 8
 *           .damage(40f)
 *           .spread(player, sl);
 *
 * More: .tint(argb) the shock rings' colour; .flameTint(argb) the risen flames' tint; .flame(particle) the fire along
 * each ring (soul fire by default); .burn(ticks) fire ticks set; .push(0.8, 0.3) how hard it throws;
 * .onRing((sl, radius) -> ...) runs as each ring goes out (a sound...); .onHit((enemy) -> ...) for each enemy hit.
 */
public final class FlameRings {

    @FunctionalInterface
    public interface Ring {
        void run(ServerLevel sl, double radius);
    }

    @FunctionalInterface
    public interface Hit {
        void run(LivingEntity enemy);
    }

    private final Vec3 center;
    private double[] radii = {3, 6, 9};
    private int delay = 0, every = 8, burn = 80;
    private float damage = 20f;
    private int tint = 0xD0A8D4FF, flameTint = 0xFFB8DCFF;
    private ParticleOptions flame = ParticleTypes.SOUL_FIRE_FLAME;
    private double push = 0.8, lift = 0.3;
    private Ring onRing;
    private Hit onHit;

    private FlameRings(Vec3 center) {
        this.center = center;
    }

    public static FlameRings at(Vec3 center) { return new FlameRings(center); }

    public FlameRings radii(double... radii) { this.radii = radii.clone(); return this; }
    public FlameRings delay(int ticks) { this.delay = Math.max(0, ticks); return this; }
    public FlameRings every(int ticks) { this.every = Math.max(1, ticks); return this; }
    public FlameRings damage(float damage) { this.damage = damage; return this; }
    public FlameRings burn(int fireTicks) { this.burn = fireTicks; return this; }
    public FlameRings tint(int argb) { this.tint = argb; return this; }
    public FlameRings flameTint(int argb) { this.flameTint = argb; return this; }
    public FlameRings flame(ParticleOptions particle) { this.flame = particle; return this; }
    public FlameRings push(double strength, double lift) { this.push = strength; this.lift = lift; return this; }
    public FlameRings onRing(Ring action) { this.onRing = action; return this; }
    public FlameRings onHit(Hit action) { this.onHit = action; return this; }

    /** Sends the rings out. Returns the tick the last one goes out. */
    public int spread(LivingEntity caster, ServerLevel sl) {
        Set<UUID> hit = new HashSet<>();
        for (int i = 0; i < radii.length; i++) {
            double inner = i == 0 ? 0 : radii[i - 1], outer = radii[i];
            int when = delay + i * every;
            if (when <= 0) ring(caster, sl, inner, outer, hit);
            else Later.run(sl, when, () -> ring(caster, sl, inner, outer, hit));
        }
        return delay + (radii.length - 1) * every;
    }

    private void ring(LivingEntity caster, ServerLevel sl, double inner, double outer, Set<UUID> hit) {
        if (!Spells.casterStillHere(caster, sl)) return;
        SpellFx.shockRing(sl, center.add(0, 0.1, 0), outer, tint, 10, 0);
        int points = (int) (outer * 8);
        for (int p = 0; p < points; p++) {
            double a = p * Math.PI * 2 / points;
            sl.sendParticles(flame, center.x + Math.cos(a) * outer, center.y + 0.2, center.z + Math.sin(a) * outer,
                    2, 0.1, 0.3, 0.1, 0.02);
        }
        for (int p = 0; p < points; p += 4) {                   // low flames burst up along the ring
            double a = p * Math.PI * 2 / points;
            WeatherFx.risenFlame(sl, center.add(Math.cos(a) * outer, 0, Math.sin(a) * outer), 0.8f, 1.6f, 14, flameTint);
        }
        if (onRing != null) onRing.run(sl, outer);
        for (LivingEntity enemy : Spells.enemiesAround(caster, sl, center, outer + 0.8)) {
            double d = enemy.position().subtract(center).multiply(1, 0, 1).length();
            if (d < inner - 0.8 || !hit.add(enemy.getUUID())) continue;
            Spells.strike(caster, enemy, damage);
            ParticleShapes.burst(sl, flame, enemy.getBoundingBox().getCenter(), 10, 0.05, 0.2);
            enemy.setRemainingFireTicks(Math.max(enemy.getRemainingFireTicks(), burn));
            Spells.push(enemy, center, push, lift);
            if (onHit != null) onHit.run(enemy);
        }
    }
}
