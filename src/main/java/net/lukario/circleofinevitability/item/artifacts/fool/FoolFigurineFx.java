package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/**
 * How the Fool's Paper Figurine Substitute and Marionette Interchange look and sound. Uses the Fool pathway's own
 * paper figurine model and paper / thread particles (assets of attendant_of_mysteries), made here again so the
 * pathway's file stays as it is.
 */
public final class FoolFigurineFx {
    /** Ticks the torn figurine stays where the wearer stood. */
    public static final int FIGURINE_TICKS = 16;
    /** Paper scraps thrown when it tears. */
    public static final int SCRAPS = 34;
    /** Thread motes per block of the thread drawn between the two ends of a swap. */
    public static final double THREAD_PER_BLOCK = 3.0;
    /** Colour of the rings at both ends of a swap (ARGB). */
    public static final int SWAP_RING = 0xC0C8B0FF;

    static final ModelFx PAPER_FIGURINE = ModelFx.of("attendant_of_mysteries/paper_figurine")
            .glow().aura(0x50FFF2D0, 0.05f, 2);
    static final ParticleFx PAPER_SCRAP = ParticleFx.of("fx/paper")
            .color(0xFFFFF8E8).endColor(0x00E0D4B8)
            .size(0.1f).endSize(0.07f).sizeRandom(0.45f)
            .lifetime(24, 14).gravity(0.3f).friction(0.9f)
            .collide().spin(16f).randomRotation();
    static final ParticleFx THREAD_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFD8C8FF).endColor(0x00483070)
            .size(0.07f).endSize(0.02f)
            .lifetime(16, 8).friction(0.9f)
            .glow();

    private FoolFigurineFx() {}

    /** A paper doll stands where the wearer stood, takes the blow, is thrown on its back and tears into scraps. */
    public static void figurine(ServerLevel sl, Vec3 where, float facing) {
        ModelFx doll = PAPER_FIGURINE.scale(0.95f).lifetime(FIGURINE_TICKS).fade(0, 4)
                .key(0, ModelFx.pose().scale(1f).alpha(1f))
                .key(5, ModelFx.pose().pitch(0f))
                .key(FIGURINE_TICKS, ModelFx.pose().pitch(-80f).scale(0.75f), ModelFx.Ease.IN);
        ParticleShapes.model(sl, doll, where, facing, 0f, 0f);
        Spells.sound(sl, where, SoundEvents.BOOK_PAGE_TURN, 1.0f, 0.8f);
        Later.run(sl, 5, () -> {
            ParticleShapes.burst(sl, PAPER_SCRAP, where.add(0, 1.0, 0), SCRAPS, 0.06, 0.3);
            Spells.sound(sl, where, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.7f);
        });
    }

    /** Where the wearer comes back: a soft puff of paper. */
    public static void arrive(ServerLevel sl, Vec3 where) {
        ParticleShapes.burst(sl, PAPER_SCRAP, where.add(0, 1.0, 0), 10, 0.04, 0.25);
        Spells.sound(sl, where, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.7f, 1.3f);
    }

    /** The wearer and a marionette trade places: a thread between the two spots and a ring at each end. */
    public static void interchange(ServerLevel sl, Vec3 wearerWas, Vec3 puppetWas) {
        ParticleShapes.line(sl, THREAD_MOTE, wearerWas.add(0, 1.0, 0), puppetWas.add(0, 1.0, 0), THREAD_PER_BLOCK);
        for (Vec3 end : new Vec3[]{wearerWas, puppetWas}) {
            ParticleShapes.burst(sl, THREAD_MOTE, end.add(0, 1.0, 0), 16, 0.05, 0.2);
            SpellFx.shockRing(sl, end, 1.6, SWAP_RING, 7, 0);
        }
        Spells.sound(sl, wearerWas, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.5f);
    }
}
