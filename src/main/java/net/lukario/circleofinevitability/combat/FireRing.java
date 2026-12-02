package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A ring of fire that bursts up out of the ground round a spot and stands there: anyone in the flames is burned and
 * thrown back the way they came (inside stays inside, outside stays outside). Wall of Fire is built on it.
 *
 *   FireRing.at(center, 4.5)          // the middle of the ring on the ground, and its radius
 *           .ticks(160)               // how long it stands
 *           .damage(6f)               // each time someone is caught in the flames (every 4 ticks)
 *           .from(player.position())  // optional: the flames rise round the ring starting from this side
 *           .open(player, sl, "my_fire_ring");   // a second ring under the same name puts out the first
 *
 * More: .rim(1.3) how far either side of the ring the flames reach; .height(3.4f) how tall they stand; .burn(60) fire
 * ticks it sets; .tint(argb) colours the flames (0xFFFFFFFF = orange fire, 0xFFA0C8FF pale blue...); .embers(particle)
 * the sparks that rise from it; .push(0.6, 0.2) how hard it throws people back; .rise(8) ticks the rise takes to go
 * round the ring; .onBurn((enemy) -> ...) runs for everyone it catches (a slow, a mark...).
 */
public final class FireRing {

    @FunctionalInterface
    public interface Burned {
        void run(LivingEntity enemy);
    }

    private final Vec3 center;
    private final double radius;
    private int ticks = 160;
    private float damage = 6f;
    private double rim = 1.3;
    private float height = 3.4f;
    private int burn = 60;
    private int tint = 0xFFFFFFFF;
    private ParticleOptions embers = ParticleTypes.FLAME;
    private double push = 0.6, lift = 0.2;
    private int rise = 8;
    private Vec3 from;
    private Burned onBurn;

    private FireRing(Vec3 center, double radius) {
        this.center = center;
        this.radius = Math.max(1.0, radius);
    }

    public static FireRing at(Vec3 center, double radius) { return new FireRing(center, radius); }

    public FireRing ticks(int ticks) { this.ticks = Math.max(1, ticks); return this; }
    public FireRing damage(float damage) { this.damage = damage; return this; }
    public FireRing rim(double blocks) { this.rim = Math.max(0.3, blocks); return this; }
    public FireRing height(float blocks) { this.height = blocks; return this; }
    public FireRing burn(int fireTicks) { this.burn = fireTicks; return this; }
    public FireRing tint(int argb) { this.tint = argb; return this; }
    public FireRing embers(ParticleOptions particle) { this.embers = particle; return this; }
    public FireRing push(double strength, double lift) { this.push = strength; this.lift = lift; return this; }
    public FireRing rise(int ticks) { this.rise = Math.max(0, ticks); return this; }
    public FireRing from(Vec3 side) { this.from = side; return this; }
    public FireRing onBurn(Burned action) { this.onBurn = action; return this; }

    /** Raises the ring. 'name' is the Zone's name: a caster's second ring of the same name replaces the first. */
    public void open(LivingEntity caster, ServerLevel sl, String name) {
        raise(sl);
        if (Zone.isOpen(caster, name)) Zone.close(caster, name);
        Zone.at(center, radius + rim + 0.5)
                .height(Math.max(2, (int) Math.ceil(height)))
                .lasts(ticks)
                .every(4)
                .onInside((enemy, ticksInside) -> {
                    Vec3 flat = enemy.position().subtract(center).multiply(1, 0, 1);
                    double d = flat.length();
                    if (Math.abs(d - radius) > rim) return;
                    Spells.strike(caster, enemy, damage);
                    enemy.setRemainingFireTicks(Math.max(enemy.getRemainingFireTicks(), burn));
                    ParticleShapes.burst(sl, embers, enemy.getBoundingBox().getCenter(), 6, 0.1, 0.2);
                    Vec3 out = d < 0.01 ? new Vec3(1, 0, 0) : flat.normalize();
                    // inside the ring: thrown back in; outside: thrown back out
                    Vec3 pushFrom = d < radius ? enemy.position().add(out) : enemy.position().subtract(out);
                    Spells.push(enemy, pushFrom, push, lift);
                    if (onBurn != null) onBurn.run(enemy);
                })
                .onPulse(ticksLeft -> {
                    for (int i = 0; i < 8; i++) {
                        double a = sl.getRandom().nextDouble() * Math.PI * 2;
                        ParticleShapes.spawn(sl, embers, center.add(Math.cos(a) * radius, 1 + sl.getRandom().nextDouble() * height * 0.6,
                                Math.sin(a) * radius), new Vec3(0, 0.1, 0));
                    }
                    if (ticksLeft % 20 == 0) Spells.sound(sl, center, SoundEvents.FIRE_AMBIENT, 1f, 0.8f);
                })
                .open(caster, sl, name);
    }

    /** The flames: two rows (a tall inner one and a lower outer one) that rise round the ring from the 'from' side. */
    private void raise(ServerLevel sl) {
        Vec3 near = from == null ? Vec3.ZERO : from.subtract(center).multiply(1, 0, 1);
        double start = near.lengthSqr() < 1.0E-4 ? 0 : Math.atan2(near.z, near.x);
        int count = (int) Math.ceil(Math.PI * 2 * radius / 1.1);
        for (int i = 0; i < count; i++) {
            int step = i <= count / 2 ? i : count - i;             // both halves of the ring rise together
            double a = start + i * Math.PI * 2 / count;
            int delay = step * rise / Math.max(1, count / 2);
            int lasts = Math.max(10, ticks - delay);
            Vec3 inner = center.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            Vec3 outer = center.add(Math.cos(a + 0.12) * (radius + 0.5), 0, Math.sin(a + 0.12) * (radius + 0.5));
            Runnable up = () -> {
                WeatherFx.risenFlame(sl, inner, 1.5f, height, lasts, tint);
                WeatherFx.risenFlame(sl, outer, 1.2f, height * 0.65f, lasts, tint & 0xFFFFC890 | (tint & 0xFF000000));
                ParticleShapes.burst(sl, embers, inner.add(0, 0.3, 0), 3, 0.1, 0.2);
            };
            if (delay <= 0) up.run();
            else Later.run(sl, delay, up);
        }
    }
}
