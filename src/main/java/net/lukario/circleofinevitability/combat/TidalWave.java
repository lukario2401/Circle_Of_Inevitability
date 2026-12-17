package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A wall of water rolling out over the ground, catching everyone in front of it (once each) and carrying them along
 * on its crest. Tidal Hurricane is built on it.
 *
 *   TidalWave.from(start, Spells.flatLook(player))   // where it rises and the way it rolls (flat)
 *           .length(28).halfWidth(6)                 // how far it rolls, and how far it reaches to either side
 *           .damage(40f)
 *           .roll(player, sl);                       // returns the ticks it takes
 *
 * More: .speed(1.0) blocks per tick; .slow(80) ticks of Slowness on everyone caught; .height(4.5f) how tall it
 * towers; .second(true) a smaller wave follows the first; .tint(argb) its colour; .foam(particle) the foam at its
 * foot; .douses(false) leaves the fire on those it catches; .onHit(enemy -> ...) more on each.
 */
public final class TidalWave {

    @FunctionalInterface
    public interface Hit {
        void run(LivingEntity enemy);
    }

    private final Vec3 start, dir;
    private double length = 20, halfWidth = 4, speed = 1.0;
    private float damage = 20f, height = 4.5f;
    private int slow = 80, tint = 0xF0D8F0FF;
    private boolean second = true, douses = true;
    private ParticleOptions foam = ParticleTypes.SPLASH;
    private Hit onHit;

    private TidalWave(Vec3 start, Vec3 direction) {
        this.start = start;
        Vec3 flat = new Vec3(direction.x, 0, direction.z);
        this.dir = flat.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    public static TidalWave from(Vec3 start, Vec3 direction) { return new TidalWave(start, direction); }

    public TidalWave length(double blocks) { this.length = Math.max(2, blocks); return this; }
    public TidalWave halfWidth(double blocks) { this.halfWidth = Math.max(0.5, blocks); return this; }
    public TidalWave speed(double blocksPerTick) { this.speed = Math.max(0.2, blocksPerTick); return this; }
    public TidalWave damage(float damage) { this.damage = damage; return this; }
    public TidalWave height(float blocks) { this.height = blocks; return this; }
    public TidalWave slow(int ticks) { this.slow = Math.max(0, ticks); return this; }
    public TidalWave second(boolean on) { this.second = on; return this; }
    public TidalWave tint(int argb) { this.tint = argb; return this; }
    public TidalWave foam(ParticleOptions particle) { this.foam = particle; return this; }
    public TidalWave douses(boolean on) { this.douses = on; return this; }
    public TidalWave onHit(Hit action) { this.onHit = action; return this; }

    /** Sends it rolling. Returns the ticks it takes to roll its whole length. */
    public int roll(LivingEntity caster, ServerLevel sl) {
        float yaw = Spells.yawOf(dir);
        int ticks = (int) Math.ceil(length / speed);
        float width = (float) (halfWidth * 2 + 1);
        WeatherFx.wave(sl, start, yaw, width, height, (float) length, ticks, tint);
        if (second) {
            Vec3 behind = start.subtract(dir.scale(2));
            Later.run(sl, 5, () -> WeatherFx.wave(sl, behind, yaw, width * 0.7f, height * 0.7f, (float) length, ticks, tint));
        }
        Set<UUID> hit = new HashSet<>();
        Later.repeat(sl, 1, Integer.MAX_VALUE, tick -> step(caster, sl, tick, hit));   // stops once it has rolled its length
        return ticks;
    }

    /** The front of the wave, a step a tick: whoever it reaches is struck once and then carried. */
    private boolean step(LivingEntity caster, ServerLevel sl, int tick, Set<UUID> hit) {
        double travelled = tick * speed;
        if (travelled > length || !Spells.casterStillHere(caster, sl)) return false;
        Vec3 front = start.add(dir.scale(travelled));
        Vec3 across = new Vec3(-dir.z, 0, dir.x);
        double tall = 1.5 + Math.min(1.0, travelled / 8) * (height - 1.5);     // it builds up as it goes
        if (tick % 2 == 0) {
            for (double s = -halfWidth; s <= halfWidth; s += 2.0) {
                Vec3 at = front.add(across.scale(s));
                ParticleShapes.spawn(sl, foam, at.add(0, 0.3, 0), dir.scale(0.2));
            }
        }
        if (tick % 5 == 0) Spells.sound(sl, front, SoundEvents.GENERIC_SPLASH, 1.0f, 0.5f);
        for (LivingEntity enemy : Spells.enemiesAround(caster, sl, front, halfWidth + 1)) {
            Vec3 rel = enemy.position().subtract(front);
            double along = rel.dot(dir), side = rel.dot(across);
            if (along < -1.5 || along > 1.5 || Math.abs(side) > halfWidth || rel.y > tall + 1) continue;
            if (!hit.add(enemy.getUUID())) {                     // already caught: keep it carried on the crest
                Spells.push(enemy, enemy.position().subtract(dir), 0.35, 0.02);
                continue;
            }
            Spells.strike(caster, enemy, damage);
            if (douses) enemy.clearFire();
            if (slow > 0) enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, slow, 1));
            Spells.push(enemy, enemy.position().subtract(dir), 1.2, 0.4);
            if (onHit != null) onHit.run(enemy);
        }
        return true;
    }
}
