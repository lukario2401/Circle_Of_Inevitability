package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Something called down from the sky onto a spot: a glowing circle warns where it will land, then a burning stone
 * (or any model) falls and bursts. Remote Bombardment and Meteor Shower are built on it.
 *
 *   SkyStrike.at(ground)              // where it lands
 *           .radius(6).damage(120)    // the burst: full damage in the middle, half at the rim, thrown out, set alight
 *           .warning(60)              // ticks the circle glows first (0 = no circle, it starts falling at once)
 *           .call(player, sl);        // returns the ticks until it lands
 *
 * More: .height(40) how far up it falls from (a roof stops it lower); .speed(2.0) blocks per tick; .slant(dir) it
 * comes in along 'dir' instead of straight down (say from behind the caster); .size(2.4f) the stone's scale;
 * .model(ModelFx) another falling thing (its top is its front, like a Shot); .trail(SlashFx) its streak;
 * .tint(argb) the warning circle's colour; .blast((caster, sl, at) -> ...) replaces the burst with your own;
 * .onLand((caster, sl, at) -> ...) runs after the burst (more looks, a sound, a crater...).
 */
public final class SkyStrike {

    @FunctionalInterface
    public interface Land {
        void run(LivingEntity caster, ServerLevel sl, Vec3 at);
    }

    /** The burst's damage at the rim, as a share of the damage in the middle. */
    public static final float EDGE = 0.5f;

    private static final SlashFx STREAK = SlashFx.line("slash/smooth").color(0xC0FF7A2A).core(0xF0FFE0A0)
            .width(0.6f).taper(SlashFx.Taper.COMET);

    private final Vec3 ground;
    private double radius = 4, height = 32, speed = 2.0;
    private float damage = 40f, size = 1.6f;
    private int warning = 0, tint = 0xC0FF4A1A, burn = 80;
    private Vec3 slant = new Vec3(0, -1, 0);
    private ModelFx model = WeatherFx.METEOR;
    private SlashFx trail = STREAK;
    private Land blast, onLand;

    private SkyStrike(Vec3 ground) {
        this.ground = ground;
    }

    public static SkyStrike at(Vec3 ground) { return new SkyStrike(ground); }

    public SkyStrike radius(double blocks) { this.radius = Math.max(0.5, blocks); return this; }
    public SkyStrike damage(float damage) { this.damage = damage; return this; }
    public SkyStrike warning(int ticks) { this.warning = Math.max(0, ticks); return this; }
    public SkyStrike height(double blocks) { this.height = Math.max(4, blocks); return this; }
    public SkyStrike speed(double blocksPerTick) { this.speed = Math.max(0.2, blocksPerTick); return this; }
    public SkyStrike size(float scale) { this.size = scale; return this; }
    public SkyStrike burn(int fireTicks) { this.burn = fireTicks; return this; }
    public SkyStrike tint(int argb) { this.tint = argb; return this; }
    public SkyStrike model(ModelFx model) { this.model = model; return this; }
    public SkyStrike trail(SlashFx streak) { this.trail = streak; return this; }
    /** The way it falls (any length; it must point downward, it is made to). */
    public SkyStrike slant(Vec3 direction) {
        Vec3 d = direction.normalize();
        this.slant = d.y > -0.3 ? new Vec3(d.x, -1, d.z).normalize() : d;
        return this;
    }
    public SkyStrike blast(Land blast) { this.blast = blast; return this; }
    public SkyStrike onLand(Land after) { this.onLand = after; return this; }

    /** Calls it down. Returns the ticks until it lands. */
    public int call(LivingEntity caster, ServerLevel sl) {
        if (warning > 0) SpellFx.warningCircle(sl, ground.add(0, 0.05, 0), radius, tint, warning);
        int flight = (int) Math.ceil(height / speed);
        int launch = Math.max(0, warning - flight);
        Runnable fall = () -> {
            if (!Spells.casterStillHere(caster, sl)) return;
            Vec3 from = skyAbove(caster, sl);
            Shot.of(model.scale(size)).speed(speed).range(from.distanceTo(ground) + 8).width(Math.max(0.6, size * 0.4))
                    .trail(trail)
                    .onEnd((at, hitBlock) -> {
                        if (blast != null) blast.run(caster, sl, at);
                        else burst(caster, sl, at, radius, damage, burn);
                        if (onLand != null) onLand.run(caster, sl, at);
                    })
                    .fire(caster, sl, from, ground.subtract(from));
        };
        if (launch <= 0) fall.run();
        else Later.run(sl, launch, fall);
        return launch + flight;
    }

    /** The highest spot up to 'height' along the slant with open air down to the ground (a roof stops it lower). */
    private Vec3 skyAbove(LivingEntity caster, ServerLevel sl) {
        Vec3 low = ground.add(0, 1, 0);
        for (double h = height; h > 4; h -= 4) {
            Vec3 high = ground.subtract(slant.scale(h));
            if (Spells.clearLine(caster, sl, high, low)) return high;
        }
        return ground.add(0, 4, 0);
    }

    /**
     * The usual burst where something heavy and burning lands: 'damage' in the middle down to EDGE of it at the rim,
     * everyone thrown out and set alight, with a flash, a shock ring and a boom.
     */
    public static void burst(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, float damage, int burnTicks) {
        for (LivingEntity target : Spells.enemiesAround(caster, sl, at, radius)) {
            double near = 1.0 - Math.min(1.0, Spells.distanceToBody(target, at) / radius);
            Spells.strike(caster, target, (float) (damage * (EDGE + (1.0 - EDGE) * near)));
            Spells.push(target, at, 1.0, 0.4);
            target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), burnTicks));
        }
        SpellFx.fireBurst(sl, at, radius);
        SpellFx.shockRing(sl, at.add(0, -0.3, 0), radius * 1.4, 0xD0FF6A1A, 14, 0);
        if (radius >= 4) sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.8f);
    }
}
