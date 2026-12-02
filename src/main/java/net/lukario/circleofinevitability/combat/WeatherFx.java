package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.apocalypse.DemonessFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.star_dragon.StarDragonFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Weather and fire drawn with models, for any pathway: storm clouds, lightning, whirlwinds, gales, hail, rolling
 * waves, falling stones and flames that burst up out of the ground. Only the look: nothing here hurts anyone (the
 * helpers that do are FireRing, SkyStrike, FlameRings, ChainLightning and TidalWave, which draw with these).
 *
 *   WeatherFx.cloud(sl, ground.add(0, 12, 0), 24, 100, 0xFF6A4650, 3f);   // a storm cloud 24 wide for 5 s, turning
 *   WeatherFx.boltDown(sl, target, 12, 0xFFFFF0F4);                       // lightning from 12 up onto 'target'
 *   WeatherFx.boltBetween(sl, from, to, 0xE0D8E4FF, 8);                   // a bolt from one point to another
 *   WeatherFx.whirlwind(sl, ground, 9f, 100, 0xFFC8A8B0, 0xFF8A3040);     // a tornado 9 tall for 5 s
 *   WeatherFx.gale(sl, ground, 10, 0xFFE0D0D4);                          // a ring of wind blasting outward
 *   WeatherFx.hailstone(sl, spot);                                        // one hailstone falling onto 'spot'
 *   WeatherFx.risenFlame(sl, ground, 1.5f, 3.4f, 160, 0xFFFFFFFF);        // a flame 3.4 tall bursts up for 8 s
 *   WeatherFx.wave(sl, start, yaw, 13f, 4.5f, 28f, 28, 0xF0D8F0FF);       // a wave rolls 28 blocks in 28 ticks
 *
 * Colours are ARGB tints over the model's own colours: 0xFFFFFFFF keeps them as they are.
 */
public final class WeatherFx {

    /** A flat storm cloud lit from below, 1 block wide at scale 1, pivot the middle of its underside. */
    public static final ModelFx CLOUD = ModelFx.of("conqueror/war_cloud").pivot(8, 0, 8).glow().unshaded().seeThrough();
    /** A jagged bolt of lightning, 3 blocks tall at scale 1, pivot its lower end (the strike point). */
    public static final ModelFx BOLT = ModelFx.of("conqueror/war_bolt").pivot(8, -16, 8).glow().unshaded().seeThrough()
            .aura(0xC0D8E8FF, 0.12f, 2);
    /** A funnel of wind, 2 blocks tall and wide at the top. */
    public static final ModelFx TORNADO = DemonessFx.TORNADO;
    /** A rolling crest of water, 1 block at scale 1, its curl rolling forward. */
    public static final ModelFx WAVE = StarDragonFx.WAVE;
    /** A burning stone, its front its top (a Shot). */
    public static final ModelFx METEOR = ModelFx.of("conqueror/meteor").pivot(8, 8, 8).glow().aura(0xC0FF6A1A, 0.15f, 3).spin(18f);
    /** A flame 1 wide and 2 tall (the one the Attendant of Mysteries steps out of). */
    public static final ModelFx FLAME = SpellFx.FLAMES;

    /** Ticks from a hailstone appearing high up to it hitting the ground. */
    public static final int HAIL_FALLS = DemonessFx.HAIL_FALLS;

    private WeatherFx() {}

    /** A storm cloud 'width' blocks across hanging at 'center' for 'ticks', swelling in and thinning out. */
    public static void cloud(ServerLevel sl, Vec3 center, double width, int ticks, int argb, float spin) {
        float w = (float) width;
        ModelFx cloud = CLOUD.scale(w, w * 0.35f, w).color(argb).lifetime(ticks).fade(4, 20).spin(spin)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(12, ModelFx.pose().scale(1f).alpha(1f), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, cloud, center, sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /** A bolt of lightning striking 'ground' from 'height' blocks up, gone in a few ticks. */
    public static void boltDown(ServerLevel sl, Vec3 ground, double height, int argb) {
        float s = (float) (height / 3.0);
        ModelFx bolt = BOLT.scale(s * 0.6f, s, s * 0.6f).color(argb).lifetime(8).fade(0, 6);
        ParticleShapes.model(sl, bolt, ground, sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /** A bolt of lightning drawn from 'from' to 'to', there for 'ticks'. */
    public static void boltBetween(ServerLevel sl, Vec3 from, Vec3 to, int argb, int ticks) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 0.1) return;
        float s = (float) (len / 3.0), w = Math.max(0.4f, s * 0.5f);
        ParticleShapes.modelAlong(sl, BOLT.scale(w, s, w).color(argb).lifetime(ticks).fade(0, Math.min(ticks, 6)), from, d);
    }

    /**
     * A whirlwind at 'ground' 'height' blocks tall for 'ticks': two funnels turning against each other, 'outer' and
     * 'inner' their tints. It grows out of the ground and blows apart at the end.
     */
    public static void whirlwind(ServerLevel sl, Vec3 ground, float height, int ticks, int outer, int inner) {
        float s = height / 2f;
        ModelFx a = TORNADO.scale(s).color(outer).lifetime(ticks).fade(4, 12).spin(30f)
                .key(0, ModelFx.pose().scale(0.15f))
                .key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .during(Math.max(0, ticks - 10), ticks, ModelFx.pose().scale(1.35f).alpha(0f), ModelFx.Ease.IN);
        ModelFx b = TORNADO.scale(s * 0.7f, s * 1.05f, s * 0.7f).color(inner).lifetime(ticks).fade(4, 12).spin(-40f)
                .key(0, ModelFx.pose().scale(0.15f))
                .key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, a, ground, 0f, 0f, 0f);
        ParticleShapes.model(sl, b, ground, 0f, 0f, 0f);
    }

    /** A flat ring of wind blasting outward from 'ground' to 'radius'. */
    public static void gale(ServerLevel sl, Vec3 ground, double radius, int argb) {
        float r = (float) radius;
        ModelFx burst = TORNADO.scale(r * 0.25f, 0.6f, r * 0.25f).color(argb).lifetime(14).fade(0, 10).spin(60f)
                .key(0, ModelFx.pose().scale(0.2f))
                .key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, burst, ground, 0f, 0f, 0f);
        SpellFx.shockRing(sl, ground.add(0, 0.2, 0), radius, argb & 0xD0FFFFFF, 12, 0);
    }

    /** One hailstone dropping onto 'spot' (it shatters into flakes when it lands, HAIL_FALLS later). */
    public static void hailstone(ServerLevel sl, Vec3 spot) {
        DemonessFx.hailstone(sl, spot);
    }

    /** One flame at 'ground': it bursts up out of the earth, burns 'ticks', and sinks. 'width' across, 'height' tall. */
    public static void risenFlame(ServerLevel sl, Vec3 ground, float width, float height, int ticks, int argb) {
        ModelFx fire = FLAME.scale(width, height / 2f, width).color(argb).lifetime(ticks).fade(0, 14).spin(2.5f)
                .key(0, ModelFx.pose().scale(0.15f).up(-1.2f))
                .key(7, ModelFx.pose().scale(1f).up(0f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.model(sl, fire, ground, sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /**
     * A wave 'width' wide and 'height' tall rising at 'start' and rolling 'reach' blocks the way 'yaw' faces over
     * 'ticks' ticks, then breaking.
     */
    public static void wave(ServerLevel sl, Vec3 start, float yaw, float width, float height, float reach, int ticks, int argb) {
        int t = Math.max(9, ticks);
        ModelFx wave = WAVE.scale(width, height, Math.max(1.5f, height * 0.78f)).color(argb).lifetime(t + 10).fade(0, 10)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(8, ModelFx.pose().scale(1f).alpha(1f).forward(reach * 8 / t), ModelFx.Ease.OUT_BACK)
                .key(t, ModelFx.pose().forward(reach), ModelFx.Ease.LINEAR)
                .key(t + 10, ModelFx.pose().forward(reach + 2f).scale(0.6f).alpha(0f), ModelFx.Ease.IN);
        ParticleShapes.model(sl, wave, start, yaw, 0f, 0f);
    }
}
