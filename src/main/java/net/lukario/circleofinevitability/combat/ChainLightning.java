package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Lightning that branches out from one place to every enemy around it: a bolt from a fork above 'center' to each of
 * them, nearest first. The branches of Lightning Tree are built on it.
 *
 *   List<LivingEntity> hit = ChainLightning.around(root, 14)   // the middle, and how far the branches reach
 *           .most(12)               // at most this many branches
 *           .damage(45f)
 *           .strike(player, sl);    // returns who it will hit (the bolts land over the next few ticks)
 *
 * More: .skipWithin(3) leaves out enemies this close to the middle (the trunk already hit them); .fork(6, 14) how high
 * over the middle the branches start (a random height between the two); .from(point) every branch starts at one
 * point instead (a hand, a staff's tip); .stagger(3) branches a tick apart in groups of this many; .stun(30) ticks of
 * heavy Slowness on each; .tint(argb) the bolts' colour; .onHit((enemy, at) -> ...) more on each.
 */
public final class ChainLightning {

    @FunctionalInterface
    public interface Hit {
        void run(LivingEntity enemy, Vec3 at);
    }

    private final Vec3 center;
    private final double reach;
    private int most = 8, stagger = 3, stun = 30, tint = 0xE0D8E4FF;
    private float damage = 20f;
    private double skipWithin = 0, forkLow = 6, forkHigh = 14;
    private Vec3 from;
    private Hit onHit;

    private ChainLightning(Vec3 center, double reach) {
        this.center = center;
        this.reach = reach;
    }

    public static ChainLightning around(Vec3 center, double reach) { return new ChainLightning(center, reach); }

    public ChainLightning most(int branches) { this.most = Math.max(1, branches); return this; }
    public ChainLightning damage(float damage) { this.damage = damage; return this; }
    public ChainLightning skipWithin(double blocks) { this.skipWithin = blocks; return this; }
    public ChainLightning fork(double low, double high) { this.forkLow = low; this.forkHigh = Math.max(low, high); return this; }
    public ChainLightning from(Vec3 point) { this.from = point; return this; }
    public ChainLightning stagger(int perTick) { this.stagger = Math.max(1, perTick); return this; }
    public ChainLightning stun(int ticks) { this.stun = Math.max(0, ticks); return this; }
    public ChainLightning tint(int argb) { this.tint = argb; return this; }
    public ChainLightning onHit(Hit action) { this.onHit = action; return this; }

    /** Sends the branches out. Returns the enemies they go to (each is struck a tick or few later). */
    public List<LivingEntity> strike(LivingEntity caster, ServerLevel sl) {
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity enemy : Spells.enemiesAround(caster, sl, center, reach)) {
            if (skipWithin > 0 && Spells.distanceToBody(enemy, center) <= skipWithin) continue;
            targets.add(enemy);
        }
        targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));
        if (targets.size() > most) targets = new ArrayList<>(targets.subList(0, most));
        int n = 0;
        for (LivingEntity enemy : targets) {
            n++;
            Vec3 start = from != null ? from : center.add(0, forkLow + sl.getRandom().nextDouble() * (forkHigh - forkLow), 0);
            Runnable bolt = () -> {
                if (!enemy.isAlive() || enemy.level() != sl) return;
                Vec3 to = enemy.getBoundingBox().getCenter();
                WeatherFx.boltBetween(sl, start, to, tint, 8);
                Spells.strike(caster, enemy, damage);
                if (stun > 0) enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, stun, 3));   // the shock locks them up
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 16, 0.3, 0.4, 0.3, 0.2);
                ParticleShapes.burst(sl, ParticleTypes.ELECTRIC_SPARK, to, 8, 0.15, 0.4);
                if (onHit != null) onHit.run(enemy, to);
            };
            Later.run(sl, 2 + n / stagger, bolt);
        }
        return targets;
    }
}
