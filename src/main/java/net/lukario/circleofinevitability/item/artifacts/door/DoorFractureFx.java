package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.door.DoorFracture.Fracture;
import net.lukario.circleofinevitability.item.artifacts.door.DoorFracture.Pane;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import java.util.concurrent.ThreadLocalRandom;

/**
 * How the Threshold Wall looks and sounds (DoorFracture). Everything is sent from the server with the mod's own
 * effects, so there is no renderer to keep in step:
 *   door/fracture_0..5   a pane of space cracked like struck glass, from frame 0 (a star-point) to 5 (the whole pane):
 *                        faint see-through facets between white-hot radial and ring cracks, the light splitting into
 *                        colour at their edges, some pieces fallen out (animated: the cracks pulse)
 *   door/fracture_void_0..5  the night behind it, only where the pieces fell out, each hole rimmed in white;
 *                        played a hair further from the bearer than the front layer
 *   door/fracture_impact a white star of fresh cracks where something struck it
 *   door/fracture_shard  one loose shard, for the edges and for the shattering
 * All painted by tools/model_gen/door/fracture.py.
 */
final class DoorFractureFx {
    private DoorFractureFx() {}

    // Colours (ARGB)
    static final int STARLIGHT = 0xFF9DB4FF;
    static final int STAR_WHITE = 0xFFE8EEFF;
    static final int VIOLET = 0xFFB89CFF;

    /** The pane: 1 block square, standing, facing +Z; pivot its middle. */
    static final ModelFx PANE = ModelFx.of("door/fracture").frames(6).pivot(8, 8, 8).glow().unshaded().seeThrough();
    static final ModelFx VOID = ModelFx.of("door/fracture_void").frames(6).pivot(8, 8, 8).glow().unshaded().seeThrough();
    /**
     * How far behind the front layer (away from the bearer) the void layer stands, in blocks: just enough that the
     * bearer sees the night through the holes and not the glass over it. Seen from outside it is a hair in front, so
     * door/fracture_void carries its own white rim round each hole.
     */
    private static final double VOID_DEPTH = 0.04;
    static final ModelFx IMPACT = ModelFx.of("door/fracture_impact").pivot(8, 8, 8).glow().unshaded().seeThrough();
    static final ModelFx SHARD = ModelFx.of("door/fracture_shard").pivot(8, 8, 8).glow().unshaded().seeThrough();

    /** The pane is painted with a ragged margin: this much bigger than the space it guards. */
    private static final float OVERSIZE = 1.25f;
    /** Cracks left on the panes by hits, at most (the rest only flash). */
    private static final int MAX_IMPACTS = 12;

    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(STAR_WHITE).endColor(0x009DB4FF)
            .size(0.07f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(-0.005f).friction(0.92f).glow();
    private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFFFFF).endColor(0x009DB4FF)
            .size(0.13f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(14, 8).gravity(0f).friction(0.86f).glow().spin(12f).randomRotation();
    private static final ParticleFx SPLINTER = ParticleFx.of("fx/splinter")
            .color(0xFFC8D4FF).endColor(0x002A2F6E)
            .size(0.16f).endSize(0.06f).sizeRandom(0.5f)
            .lifetime(22, 10).gravity(0.03f).friction(0.94f).glow().spin(18f).randomRotation();
    private static final ParticleFx SLIVER = ParticleFx.of("fx/sliver")
            .color(VIOLET).endColor(0x002A2F6E)
            .size(0.1f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(16, 6).gravity(0f).friction(0.9f).glow().randomRotation();

    /** The seam of light a pane shuts along. */
    private static final SlashFx SEAM = SlashFx.line("slash/edge")
            .color(0xF09DB4FF).core(0xFFFFFFFF).width(0.35f).lifetime(10).sweep(3);
    /** The force springing back at someone beyond the wall. */
    private static final SlashFx SNAP = SlashFx.line("slash/crystal")
            .color(0xE0B89CFF).core(0xFFFFFFFF).width(0.4f).lifetime(8).sweep(2);

    // =========================
    // Opening
    // =========================

    /** Space cracks: every pane spreads from a star-point to its whole size in GROW ticks. */
    static void open(Fracture f) {
        ServerLevel sl = f.level;
        int life = f.life() + 4;                                               // DoorFracture seals it before this runs out
        int i = 0;
        for (Pane pane : f.panes) {
            int delay = f.shape == DoorFracture.Shape.WALL ? (i == 0 ? 0 : 1) : i % 2;   // the middle first, then the wings
            for (boolean back : new boolean[]{true, false}) {
                ModelFx fx = sized(back ? VOID : PANE, pane).tag(f.tag).lifetime(life).delay(delay).fade(1, 0)
                        .key(0, ModelFx.pose().frame(0).scale(0.35f).alpha(0.4f))
                        .key(DoorFracture.GROW, ModelFx.pose().frame(5).scale(1f).alpha(1f), Ease.OUT_BACK);
                ParticleShapes.model(sl, fx, layer(pane, back), yaw(pane, i), 0f, roll(i));
            }
            // the first crack bursts out of its middle
            ParticleShapes.burst(sl, TWINKLE, pane.center(), 6, 0.04, 0.14);
            ParticleShapes.burst(sl, SLIVER, pane.center(), 4, 0.03, 0.1);
            i++;
        }
        Vec3 mid = f.middle();
        sound(sl, mid, ModSounds.STARS_SPACE_TEARING, 0.9f, wobble(1.15f));
        Spells.sound(sl, mid, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8f, wobble(0.75f));
        Later.run(sl, 3, () -> Spells.sound(sl, mid, SoundEvents.GLASS_BREAK, 0.45f, wobble(1.6f)));
    }

    /** A layer's model sized to a pane. */
    private static ModelFx sized(ModelFx layer, Pane pane) {
        return layer.scale((float) (pane.halfWidth() * 2 * OVERSIZE), (float) (pane.halfHeight() * 2 * OVERSIZE), 1f);
    }

    /**
     * Each pane is the same picture shown one of four ways (upside down, and/or from its other face, which mirrors
     * it), so neighbouring panes never look alike. Both layers of a pane use the same way.
     */
    private static float roll(int index) {
        return (index % 2) * 180f;
    }

    private static float yaw(Pane pane, int index) {
        return pane.yaw() + ((index / 2) % 2) * 180f;
    }

        /** Where a layer stands: the front at the pane, the void a little further out from the bearer. */
    private static Vec3 layer(Pane pane, boolean back) {
        return back ? pane.center().add(pane.normal().scale(VOID_DEPTH)) : pane.center();
    }

    // =========================
    // While it stands
    // =========================

    /** Starlight seeps from the seams, and now and then a loose shard drifts off an edge. */
    static void idle(Fracture f, int age) {
        ServerLevel sl = f.level;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (age % 3 == 0) {
            for (Pane pane : f.panes) {
                Vec3 at = onPane(pane, 0.9);
                Vec3 drift = pane.normal().scale((r.nextBoolean() ? 1 : -1) * 0.015).add(0, 0.01, 0);
                ParticleShapes.spawn(sl, r.nextInt(3) == 0 ? TWINKLE : MOTE, at, drift);
            }
        }
        if (age % 9 == 4) {
            Pane pane = f.panes.get(r.nextInt(f.panes.size()));
            double s = r.nextBoolean() ? 1 : -1;
            Vec3 edge = pane.center().add(pane.right().scale(s * pane.halfWidth() * 0.95))
                    .add(0, (r.nextDouble() * 2 - 1) * pane.halfHeight() * 0.8, 0);
            ModelFx shard = SHARD.scale(0.3f + r.nextFloat() * 0.2f).lifetime(24).fade(3, 8)
                    .key(0, ModelFx.pose().scale(0.6f))
                    .key(24, ModelFx.pose().right((float) (s * 0.5)).up(-0.4f).roll(r.nextFloat() * 120 - 60).scale(0.9f), Ease.OUT);
            ParticleShapes.model(sl, shard, edge, pane.yaw(), 0f, 0f);
        }
    }

    /** A random point on a pane ('reach' = how far toward its edges). */
    private static Vec3 onPane(Pane pane, double reach) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return pane.center()
                .add(pane.right().scale((r.nextDouble() * 2 - 1) * pane.halfWidth() * reach))
                .add(0, (r.nextDouble() * 2 - 1) * pane.halfHeight() * reach, 0);
    }

    /** Something hit it: a fresh star of cracks where it struck, a flash of starlight, the ring of struck glass. */
    static void block(Fracture f, Pane pane, Vec3 at, boolean hit) {
        ServerLevel sl = f.level;
        if (pane == null) return;
        Vec3 on = pane.center().add(at.subtract(pane.center()).subtract(pane.normal().scale(at.subtract(pane.center()).dot(pane.normal()))));
        int left = (int) Math.max(1, f.ends - sl.getGameTime() + 4);
        if (f.impacts < MAX_IMPACTS) {
            f.impacts++;
            ModelFx crack = IMPACT.tag(f.tag).lifetime(left).fade(0, 0).scale(1.1f)
                    .key(0, ModelFx.pose().scale(0.2f))
                    .key(3, ModelFx.pose().scale(1f), Ease.OUT_BACK);
            ParticleShapes.model(sl, crack, on, pane.yaw(), 0f, ThreadLocalRandom.current().nextFloat() * 360f);
        }
        ParticleShapes.burst(sl, TWINKLE, on, hit ? 7 : 4, 0.04, 0.16);
        ParticleShapes.burst(sl, SPLINTER, on, hit ? 4 : 2, 0.04, 0.12);
        sound(sl, on, ModSounds.STARS_INTERFERENCE_REFLECT, hit ? 0.8f : 0.5f, wobble(hit ? 1.3f : 0.9f));
        Spells.sound(sl, on, SoundEvents.AMETHYST_BLOCK_HIT, 0.7f, wobble(1.4f));
    }

    /** It will seal soon: the seams flicker and the space strains. */
    static void warn(Fracture f) {
        ServerLevel sl = f.level;
        for (Pane pane : f.panes) {
            ParticleShapes.burst(sl, SLIVER, pane.center(), 3, 0.02, 0.06);
        }
        sound(sl, f.middle(), ModSounds.STARS_TEARING_WARN, 0.7f, wobble(1.2f));
    }

    // =========================
    // Closing
    // =========================

    /** It seals: each pane's cracks draw back into a seam of light, which shuts. */
    static void seal(Fracture f) {
        ServerLevel sl = f.level;
        clear(f);
        for (Pane pane : f.panes) {
            for (boolean back : new boolean[]{true, false}) {
                ModelFx closing = sized(back ? VOID : PANE, pane).lifetime(9).fade(0, 3)
                        .key(0, ModelFx.pose().frame(5).scale(1f))
                        .key(7, ModelFx.pose().frame(0).scale(0.15f).alpha(0.8f), Ease.IN);
                int k = f.panes.indexOf(pane);
                ParticleShapes.model(sl, closing, layer(pane, back), yaw(pane, k), 0f, roll(k));
            }
            Vec3 a = pane.center().add(pane.right().scale(-pane.halfWidth()));
            Vec3 b = pane.center().add(pane.right().scale(pane.halfWidth()));
            Later.run(sl, 6, () -> {
                ParticleShapes.slashBetween(sl, SEAM, a, b);
                ParticleShapes.burst(sl, MOTE, pane.center(), 5, 0.02, 0.08);
            });
        }
        Vec3 mid = f.middle();
        Later.run(sl, 6, () -> sound(sl, mid, ModSounds.STARS_CONCEALMENT_SHUT, 0.9f, wobble(1.05f)));
    }

    /** It shatters: every pane breaks into shards that scatter outward and fall. */
    static void shatter(Fracture f) {
        ServerLevel sl = f.level;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        clear(f);
        for (Pane pane : f.panes) {
            int shards = (int) Math.round(4 + pane.halfWidth() * 3);
            for (int i = 0; i < shards; i++) {
                Vec3 at = onPane(pane, 0.85);
                float out = 0.8f + r.nextFloat() * 1.4f, side = (float) (r.nextGaussian() * 0.5);
                int life = 16 + r.nextInt(10);
                ModelFx shard = SHARD.scale(0.35f + r.nextFloat() * 0.35f).lifetime(life).fade(0, 6)
                        .key(0, ModelFx.pose())
                        .key(life / 2, ModelFx.pose().forward(out * 0.7f).right(side * 0.7f).up(0.15f)
                                .roll(r.nextFloat() * 180f - 90f), Ease.OUT)
                        .key(life, ModelFx.pose().forward(out).right(side).up(-1.2f)
                                .roll(r.nextFloat() * 360f - 180f).pitch(r.nextFloat() * 120f - 60f), Ease.IN);
                ParticleShapes.model(sl, shard, at, pane.yaw(), 0f, r.nextFloat() * 360f);
            }
            ParticleShapes.burst(sl, SPLINTER, pane.center(), 14, 0.08, 0.3);
            ParticleShapes.burst(sl, TWINKLE, pane.center(), 10, 0.05, 0.2);
        }
        Vec3 mid = f.middle();
        sound(sl, mid, ModSounds.STARS_FRAGMENTATION_COLLAPSE, 1.0f, wobble(1.1f));
        Spells.sound(sl, mid, SoundEvents.GLASS_BREAK, 1.0f, wobble(0.7f));
        Later.run(sl, 2, () -> Spells.sound(sl, mid, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.9f, wobble(0.6f)));
    }

    /** The force it held springs back at someone beyond it. */
    static void snap(Fracture f, Pane pane, LivingEntity target) {
        ServerLevel sl = f.level;
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0);
        Vec3 from = pane.center().add(to.subtract(pane.center()).normalize().scale(0.3));
        ParticleShapes.slashBetween(sl, SNAP, from, to);
        ParticleShapes.burst(sl, SPLINTER, to, 5, 0.05, 0.15);
        Spells.sound(sl, to, SoundEvents.AMETHYST_BLOCK_BREAK, 0.8f, wobble(1.2f));
    }

    /** Takes every pane and crack of this fracture away at once. */
    static void clear(Fracture f) {
        ParticleShapes.clearModels(f.level, f.middle(), f.tag);
    }

    // =========================
    // Shared pieces
    // =========================

    private static void sound(ServerLevel sl, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        Spells.sound(sl, at, sound.get(), volume, pitch);
    }

    private static float wobble(float pitch) {
        return pitch * (0.95f + ThreadLocalRandom.current().nextFloat() * 0.1f);
    }
}
