package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.apocalypse.DemonessFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.star_dragon.StarDragonFx;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The look and sound of the Conqueror's wheel abilities (ConquerorHunt ... ConquerorConquest): the particles, models
 * and helpers they share. The older abilities keep theirs in pathway_fx/ConquerorFx.
 *
 * Sounds: say(sl, at, "heavy_blast", ...) plays ModSounds.conqueror("heavy_blast"), made by
 * tools/model_gen/conqueror/sounds.py. Models: tools/model_gen/conqueror_models.py.
 * The fire has three colours by rank: orange (9-3), pale blue (the Knight's sword, the sky's lightning) and violet
 * (Sequence 1 and 0: "their flames now burn in a pure violet").
 */
final class ConquerorLooks {

    private ConquerorLooks() {}

    // ---------------- particles ----------------

    /** Licks of flame that rise and fade. */
    static final ParticleFx FLAME = ParticleFx.of("fx/flare")
            .color(0xFFFFB040).endColor(0x00C01808)
            .size(0.22f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(14, 8).gravity(-0.03f).friction(0.9f).glow().randomRotation();
    /** White-hot flame (compressed, the blazing spear). */
    static final ParticleFx WHITE_FLAME = ParticleFx.of("fx/flare")
            .color(0xFFFFFFF0).endColor(0x00FFB060)
            .size(0.2f).endSize(0.04f).sizeRandom(0.4f)
            .lifetime(12, 6).gravity(-0.02f).friction(0.88f).glow().randomRotation();
    /** Violet flame (Sequence 1 and 0). */
    static final ParticleFx VIOLET_FLAME = ParticleFx.of("fx/flare")
            .color(0xFFE0B0FF).endColor(0x006020A0)
            .size(0.26f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(16, 8).gravity(-0.03f).friction(0.9f).glow().randomRotation();
    /** Pale blue flame (Flame Sword in the Ground). */
    static final ParticleFx PALE_FLAME = ParticleFx.of("fx/flare")
            .color(0xFFE0F0FF).endColor(0x002060C0)
            .size(0.24f).endSize(0.05f).sizeRandom(0.4f)
            .lifetime(16, 8).gravity(-0.03f).friction(0.9f).glow().randomRotation();
    /** Embers thrown out of fire: they arc and fall. */
    static final ParticleFx EMBER = ParticleFx.of("fx/spark")
            .color(0xFFFFD070).endColor(0x00C02808)
            .size(0.08f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(20, 12).gravity(0.03f).friction(0.94f).glow();
    static final ParticleFx VIOLET_EMBER = EMBER.color(0xFFF0D0FF).endColor(0x006020A0);
    /** Dark smoke after a blast. */
    static final ParticleFx SMOKE = ParticleFx.of("fx/smoke")
            .color(0xB0302624).endColor(0x00141010)
            .size(0.6f).endSize(1.8f).sizeRandom(0.3f)
            .lifetime(36, 16).gravity(-0.015f).friction(0.92f).spin(1.2f).randomRotation();
    /** Heat shimmer: a faint orange haze. */
    static final ParticleFx HEAT = ParticleFx.of("fx/glow")
            .color(0x50FF7020).endColor(0x00FF3000)
            .size(0.5f).endSize(1.2f).sizeRandom(0.3f)
            .lifetime(12, 6).friction(0.9f).glow();
    /** Green drops of poison. */
    static final ParticleFx POISON = ParticleFx.of("fx/droplet")
            .color(0xFF8CE050).endColor(0x00305A1E)
            .size(0.08f).endSize(0.04f).sizeRandom(0.4f)
            .lifetime(22, 10).gravity(0.05f).friction(0.95f);
    /** Poison fumes. */
    static final ParticleFx FUMES = ParticleFx.of("fx/smoke")
            .color(0x7060A040).endColor(0x00203010)
            .size(0.25f).endSize(0.7f).sizeRandom(0.3f)
            .lifetime(24, 10).gravity(-0.01f).friction(0.92f).randomRotation();
    /** Strips of linen and herb leaves (Field Dressing). */
    static final ParticleFx LINEN = ParticleFx.of("fx/bandage")
            .color(0xFFF0E8D0).endColor(0x00D0C0A0)
            .size(0.14f).endSize(0.1f).sizeRandom(0.3f)
            .lifetime(22, 8).gravity(-0.01f).friction(0.9f).spin(6f).randomRotation();
    static final ParticleFx LEAF = ParticleFx.of("fx/leaf")
            .color(0xFF6AB85A).endColor(0x00306A28)
            .size(0.12f).endSize(0.06f).sizeRandom(0.4f)
            .lifetime(26, 10).gravity(0.015f).friction(0.92f).spin(5f).randomRotation();
    /** White sparks of struck steel. */
    static final ParticleFx STEEL_SPARK = ParticleFx.of("fx/spark")
            .color(0xFFFFFFFF).endColor(0x00FFC060)
            .size(0.1f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(10, 6).gravity(0.03f).friction(0.86f).glow();
    /** A red rune of insight (Weakness Investigation). */
    static final ParticleFx RUNE = ParticleFx.of("fx/rune_0", "fx/rune_1", "fx/rune_2")
            .color(0xFFFF4A3A).endColor(0x00801010)
            .size(0.18f).endSize(0.12f)
            .lifetime(24, 8).gravity(-0.01f).friction(0.9f).glow();
    /** Lightning sparks. */
    static final ParticleFx BOLT_SPARK = ParticleFx.of("fx/spark")
            .color(0xFFF0F4FF).endColor(0x006080FF)
            .size(0.12f).endSize(0.03f).sizeRandom(0.5f)
            .lifetime(8, 6).friction(0.8f).glow();
    /** Spray and foam of the wave. */
    static final ParticleFx SPRAY = ParticleFx.of("fx/droplet")
            .color(0xFFC0E4FF).endColor(0x004070C0)
            .size(0.1f).endSize(0.05f).sizeRandom(0.5f)
            .lifetime(18, 10).gravity(0.06f).friction(0.95f);
    static final ParticleFx FOAM = ParticleFx.of("fx/smoke")
            .color(0xC0E8F4FF).endColor(0x0080B0E0)
            .size(0.5f).endSize(1.2f).sizeRandom(0.3f)
            .lifetime(16, 8).friction(0.9f).randomRotation();
    /** Crimson motes of war (the sacrifices). */
    static final ParticleFx WAR_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFFF3030).endColor(0x00600008)
            .size(0.07f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(30, 14).gravity(-0.025f).friction(0.95f).glow();

    // ---------------- models ----------------

    /** The head of a fire serpent, its snout its front (modelAlong). Wall of Fire. */
    static final ModelFx SERPENT = ModelFx.of("conqueror/flame_serpent")
            .pivot(8, 8, 8).glow().unshaded().seeThrough().aura(0xC0FF5A1A, 0.12f, 3);
    /** A great sword of pale flame, 3 blocks, point up, pivot the end of its grip. Tint it. */
    static final ModelFx FLAME_SWORD = ModelFx.of("conqueror/flame_sword")
            .pivot(8, -16, 8).glow().unshaded().seeThrough();
    /** A burning stone, its front its top (modelAlong / a Shot). */
    static final ModelFx METEOR = ModelFx.of("conqueror/meteor")
            .pivot(8, 8, 8).glow().aura(0xC0FF6A1A, 0.15f, 3).spin(18f);

    /** The Spear of Destruction: black iron, a broad barbed head of violet fire, 3 blocks, tip up (a Shot). */
    static final ModelFx DESTRUCTION_SPEAR = ModelFx.of("conqueror/destruction_spear")
            .pivot(8, 8, 8).glow().unshaded().seeThrough().aura(0xB0A050FF, 0.14f, 3);
    /** A flat storm cloud lit from below, 1 block wide at scale 1, pivot the middle of its underside. Tint it. */
    static final ModelFx WAR_CLOUD = ModelFx.of("conqueror/war_cloud")
            .pivot(8, 0, 8).glow().unshaded().seeThrough();
    /** A jagged bolt of lightning, 3 blocks tall at scale 1, pivot its lower end (the strike point). */
    static final ModelFx WAR_BOLT = ModelFx.of("conqueror/war_bolt")
            .pivot(8, -16, 8).glow().unshaded().seeThrough().aura(0xC0D8E8FF, 0.12f, 2);
    /** The flame of a risen fire wall (the same flame the Attendant of Mysteries steps out of), 1 wide, 2 tall. */
    static final ModelFx WALL_FLAME = SpellFx.FLAMES;

    /** A funnel of wind, 2 blocks tall and wide at the top (shared with the Demoness). Tint it. */
    static final ModelFx TORNADO = DemonessFx.TORNADO;
    /** A rolling crest of water, 1 block at scale 1, its curl rolling forward (shared with the Star Dragon). */
    static final ModelFx WAVE = StarDragonFx.WAVE;

    // ---------------- helpers ----------------

    /** A Conqueror sound (tools/model_gen/conqueror/sounds.py). */
    static void say(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        Spells.sound(sl, at, ModSounds.conqueror(name), volume, pitch);
    }

    /** A fiery blast's look: a flash of flame, embers thrown out, smoke rolling after. 'fire' picks the colour. */
    static void blast(ServerLevel sl, Vec3 at, double radius, ParticleFx fire, ParticleFx ember) {
        int n = (int) (12 + radius * 8);
        ParticleShapes.burst(sl, fire, at, n, 0.05, 0.08 + radius * 0.06);
        ParticleShapes.burst(sl, ember, at, n / 2, 0.15, 0.2 + radius * 0.06);
        ParticleShapes.ring(sl, SMOKE, at.add(0, 0.2, 0), radius * 0.5, (int) (8 + radius * 3), 0.05 + radius * 0.02);
        ParticleShapes.burst(sl, HEAT, at, 6, 0.02, 0.05);
    }

    /** A column of flame rising from the ground: 'height' blocks, 'width' across. */
    static void pillar(ServerLevel sl, Vec3 ground, double height, double width, ParticleFx fire) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < (int) (height * 5); i++) {
            double y = random.nextDouble() * height;
            Vec3 at = ground.add((random.nextDouble() - 0.5) * width, y, (random.nextDouble() - 0.5) * width);
            ParticleShapes.spawn(sl, fire, at, new Vec3(0, 0.05 + random.nextDouble() * 0.1, 0));
        }
    }

    /** A bolt of lightning striking 'ground' from 'height' blocks up, gone in a few ticks. */
    static void boltDown(ServerLevel sl, Vec3 ground, double height, int argb) {
        float s = (float) (height / 3.0);
        ModelFx bolt = WAR_BOLT.scale(s * 0.6f, s, s * 0.6f).color(argb).lifetime(8).fade(0, 6);
        ParticleShapes.model(sl, bolt, ground, sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /** A bolt of lightning drawn from 'from' to 'to' (a branch of a lightning tree, a chain). */
    static void boltBetween(ServerLevel sl, Vec3 from, Vec3 to, int argb, int ticks) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 0.1) return;
        float s = (float) (len / 3.0);
        ParticleShapes.modelAlong(sl, WAR_BOLT.scale(Math.max(0.4f, s * 0.5f), s, Math.max(0.4f, s * 0.5f)).color(argb)
                .lifetime(ticks).fade(0, Math.min(ticks, 6)), from, d);
    }

    /** A storm cloud 'width' blocks across hanging at 'center' for 'ticks', swelling in and thinning out. */
    static void cloud(ServerLevel sl, Vec3 center, double width, int ticks, int argb, float spin) {
        float w = (float) width;
        ModelFx cloud = WAR_CLOUD.scale(w, w * 0.35f, w).color(argb).lifetime(ticks).fade(4, 20).spin(spin)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(12, ModelFx.pose().scale(1f).alpha(1f), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, cloud, center, sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /** One flame of a risen fire wall at 'ground': it bursts up out of the earth, burns 'ticks', and sinks. */
    static void risenFlame(ServerLevel sl, Vec3 ground, float width, float height, int ticks, int argb) {
        ModelFx fire = WALL_FLAME.scale(width, height / 2f, width).color(argb).lifetime(ticks).fade(0, 14).spin(2.5f)
                .key(0, ModelFx.pose().scale(0.15f).up(-1.2f))
                .key(7, ModelFx.pose().scale(1f).up(0f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.model(sl, fire, ground, sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    /** Ticks from a hailstone appearing high up to it hitting the ground. */
    static final int HAIL_FALLS = DemonessFx.HAIL_FALLS;

    /** One hailstone model dropping onto 'spot' (it shatters into flakes when it lands, HAIL_FALLS later). */
    static void hailstone(ServerLevel sl, Vec3 spot) {
        DemonessFx.hailstone(sl, spot);
    }

    /**
     * A whirlwind at 'ground' 'height' blocks tall for 'ticks': two funnels turning against each other, 'outer' and
     * 'inner' their tints. It grows out of the ground and blows apart at the end.
     */
    static void whirlwind(ServerLevel sl, Vec3 ground, float height, int ticks, int outer, int inner) {
        float s = height / 2f;
        ModelFx a = TORNADO.scale(s).color(outer).lifetime(ticks).fade(4, 12).spin(30f)
                .key(0, ModelFx.pose().scale(0.15f))
                .key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .during(ticks - 10, ticks, ModelFx.pose().scale(1.35f).alpha(0f), ModelFx.Ease.IN);
        ModelFx b = TORNADO.scale(s * 0.7f, s * 1.05f, s * 0.7f).color(inner).lifetime(ticks).fade(4, 12).spin(-40f)
                .key(0, ModelFx.pose().scale(0.15f))
                .key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, a, ground, 0f, 0f, 0f);
        ParticleShapes.model(sl, b, ground, 0f, 0f, 0f);
    }

    /** A flat ring of wind blasting outward from 'ground' to 'radius' (a gale, a cyclone breaking). */
    static void gale(ServerLevel sl, Vec3 ground, double radius, int argb) {
        float r = (float) radius;
        ModelFx burst = TORNADO.scale(r * 0.25f, 0.6f, r * 0.25f).color(argb).lifetime(14).fade(0, 10).spin(60f)
                .key(0, ModelFx.pose().scale(0.2f))
                .key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, burst, ground, 0f, 0f, 0f);
        SpellFx.shockRing(sl, ground.add(0, 0.2, 0), radius, argb & 0xD0FFFFFF, 12, 0);
    }
}
