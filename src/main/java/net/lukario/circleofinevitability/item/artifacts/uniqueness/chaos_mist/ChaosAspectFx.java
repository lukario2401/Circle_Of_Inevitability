package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The looks and sounds of round 2 part B (Disorder, Scrambled Powers, Both Outcomes, Loophole, Chaotic Collapse,
 * Indictment, Accomplices). Built from part 9's particles and sounds in ChaosMistFx (no new assets): white mist and
 * ripples for chaos and uncertainty, the scales and the verdict for accusation. Server side; every call is safe with
 * a null or a client entity.
 */
public final class ChaosAspectFx {
    private ChaosAspectFx() {}

    /** A grayer mist than the sphere's own, for disorder. */
    public static final ParticleFx DISORDER_MIST = ParticleFx.of("fx/dark_mist_0", "fx/dark_mist_1", "fx/dark_mist_2")
            .color(0xB8B8BCC8).endColor(0x00B8BCC8).size(.22f).endSize(.5f).sizeRandom(.4f)
            .lifetime(20, 10).friction(.9f).gravity(-.006f).randomRotation().spin(6f);

    private static ServerLevel level(LivingEntity e) {
        return e != null && e.level() instanceof ServerLevel sl ? sl : null;
    }

    /** Disorder: a swirl of gray mist round its head. */
    public static void disordered(LivingEntity target, DisorderAura.Kind kind) {
        ServerLevel sl = level(target);
        if (sl == null) return;
        Vec3 top = SpellFx.topOf(target, sl);
        if (top == null) return;
        ParticleShapes.ring(sl, DISORDER_MIST, top, .5, 10, .02);
        ParticleShapes.burst(sl, ChaosMistFx.RIPPLE, top, 1, .01, .02);
        ChaosMistFx.sound(sl, top, "uncertain", .5f, kind == DisorderAura.Kind.STUMBLE ? .8f : 1.2f);
    }

    /** A disordered mob turns on its neighbour: a smear of mist from one to the other. */
    public static void turned(LivingEntity from, LivingEntity onto) {
        ServerLevel sl = level(from);
        if (sl == null || onto == null) return;
        Vec3 a = SpellFx.middleOf(from, sl), b = SpellFx.middleOf(onto, sl);
        if (a == null || b == null) return;
        ParticleShapes.slashBetween(sl, ChaosMistFx.BLAME_LINE.lifetime(10), a, b);
    }

    /** Scrambled Powers: its power comes apart in sparks and smoke. */
    public static void scrambled(LivingEntity target) {
        ServerLevel sl = level(target);
        if (sl == null) return;
        Vec3 at = SpellFx.middleOf(target, sl);
        if (at == null) return;
        ParticleShapes.burst(sl, ChaosMistFx.FIZZ, at, 10, .02, .08);
        ParticleShapes.burst(sl, ChaosMistFx.SHARD, at, 6, .05, .12);
        ChaosMistFx.sound(sl, at, "fizzle", .8f, .7f);
    }

    /** Both Outcomes: the hit that also happened lands, with a ripple. */
    public static void echo(LivingEntity target) {
        ServerLevel sl = level(target);
        if (sl == null) return;
        Vec3 at = SpellFx.middleOf(target, sl);
        if (at == null) return;
        ParticleShapes.burst(sl, ChaosMistFx.RIPPLE, at, 2, .01, .03);
        ParticleShapes.burst(sl, ChaosMistFx.WISP, at, 6, .02, .05);
        ChaosMistFx.sound(sl, at, "uncertain", .6f, 1.5f);
    }

    /** Loophole: an effect meant for the holder slides off them onto the one who sent it. */
    public static void loophole(Player holder, LivingEntity onto) {
        if (!(holder.level() instanceof ServerLevel sl) || onto == null) return;
        Vec3 a = SpellFx.middleOf(holder, sl), b = SpellFx.middleOf(onto, sl);
        if (a == null || b == null) return;
        ParticleShapes.slashBetween(sl, ChaosMistFx.BLAME_LINE.lifetime(8), a, b);
        ParticleShapes.burst(sl, ChaosMistFx.PAPER, a, 4, .02, .05);
        ChaosMistFx.sound(sl, b, "blame", .8f, 1.3f);
    }

    /** Chaotic Collapse: the dead one bursts into chaos mist. */
    public static void collapse(ServerLevel sl, Vec3 at, double radius) {
        if (sl == null || at == null) return;
        ParticleShapes.ring(sl, DISORDER_MIST, at, .6, 24, radius / 10);
        ParticleShapes.burst(sl, ChaosMistFx.WHITE_MIST, at, 14, .03, .1);
        ChaosMistFx.sound(sl, at, "backfire", 1f, .8f);
    }

    /** Indictment: the verdict over its head, and the scales. */
    public static void indicted(LivingEntity target) {
        ServerLevel sl = level(target);
        if (sl == null) return;
        Vec3 top = SpellFx.topOf(target, sl);
        if (top == null) return;
        ParticleShapes.burst(sl, ChaosMistFx.VERDICT, top.add(0, .4, 0), 5, .01, .03);
        ParticleShapes.burst(sl, ChaosMistFx.SCALE, top, 3, .01, .03);
        ChaosMistFx.sound(sl, top, "accuse", 1.2f, .7f);
    }

    /** Someone in the crowd turns on the indicted. */
    public static void crowd(LivingEntity mob, LivingEntity indicted) {
        ServerLevel sl = level(mob);
        if (sl == null || indicted == null) return;
        Vec3 a = SpellFx.topOf(mob, sl), b = SpellFx.topOf(indicted, sl);
        if (a == null || b == null) return;
        ParticleShapes.slashBetween(sl, ChaosMistFx.BROKER_LINE.lifetime(10), a, b);
    }

    /** Cross-examination: it stops to answer. */
    public static void crossExamined(LivingEntity target) {
        ServerLevel sl = level(target);
        if (sl == null) return;
        Vec3 top = SpellFx.topOf(target, sl);
        if (top == null) return;
        ParticleShapes.burst(sl, ChaosMistFx.SCALE, top, 2, .01, .02);
        ChaosMistFx.sound(sl, top, "accuse", .6f, 1.4f);
    }

    /** Accomplices: the dead one's guilt passes along a line of mist to the one it lands on. */
    public static void accomplice(ServerLevel sl, Vec3 from, LivingEntity onto) {
        if (sl == null || from == null || onto == null) return;
        Vec3 b = SpellFx.middleOf(onto, sl);
        if (b == null) return;
        ParticleShapes.slashBetween(sl, ChaosMistFx.BLAME_LINE.lifetime(12), from, b);
        ParticleShapes.burst(sl, ChaosMistFx.VERDICT, b, 2, .01, .02);
    }
}
