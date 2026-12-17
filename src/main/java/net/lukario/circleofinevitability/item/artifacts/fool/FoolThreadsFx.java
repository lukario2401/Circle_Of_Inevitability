package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * How the Fool's Spirit Body Threads look and sound (FoolMarionettes does what they do). Gray like the fog around the
 * mask, with a pale core so a thread shows against the sky and in a cave alike.
 *
 *  - every hit: a thread from your hand to the mob, more of them hanging down onto it from above (one per stack),
 *    pale motes and a chime that rises with each stack;
 *  - held: the hanging threads stay and grow paler as they tighten; from the third stack one runs to your hand;
 *  - someone else hurts it: one thread snaps; the hold slips: all of them snap;
 *  - it becomes yours: the threads pull in to a ring at its feet, a puff of gray fog, the marionette's control bar
 *    (status/Marionette) drops over it;
 *  - a marionette's hit took another: a taut thread jumps from the marionette to it;
 *  - held marionettes: now and then a faint thread from your hand to each, so you can see whose they are.
 */
final class FoolThreadsFx {

    /** Where the hanging threads start: this high above the top of the mob, spread this wide. */
    static final double HANG_HEIGHT = 2.6, HANG_SPREAD = .55;
    /** How long one drawing of the threads lasts (they are drawn again every second while held). */
    static final int HELD_TICKS = 26;
    /** How long the thread from your hand shows after a hit. */
    static final int HIT_TICKS = 14;
    /** How long the link to a held marionette shows. */
    static final int LINK_TICKS = 30;
    static final int CLAIM_RING = 0xC0C8C4D8;

    /** Loose threads: dark gray with a pale core. */
    static final SlashFx THREAD = SlashFx.line("slash/smooth")
            .translucent().color(0xB0302C38).core(0xC8D8D4E4)
            .width(.05f).taper(SlashFx.Taper.UNIFORM);
    /** Taut threads (from the third stack): paler and a little thicker. */
    static final SlashFx TAUT_THREAD = SlashFx.line("slash/smooth")
            .translucent().color(0xC0484452).core(0xF0F4F2FF)
            .width(.065f).taper(SlashFx.Taper.UNIFORM);
    /** The link to a held marionette: barely there. */
    static final SlashFx LINK_THREAD = SlashFx.line("slash/smooth")
            .translucent().color(0x60383440).core(0x90E0DCEC)
            .width(.035f).taper(SlashFx.Taper.UNIFORM);

    static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE4E0F0).endColor(0x00585068)
            .size(.07f).endSize(.02f)
            .lifetime(16, 8).friction(.9f)
            .glow();
    static final ParticleFx SNAP = ParticleFx.of("fx/sliver")
            .color(0xFFE0DCEC).endColor(0x00606070)
            .size(.12f).endSize(.04f).sizeRandom(.4f)
            .lifetime(14, 8).gravity(.25f).friction(.9f)
            .glow().randomRotation();
    static final ParticleFx FOG = ParticleFx.of("fx/smoke")
            .color(0xA0BCC0CA).endColor(0x00808490)
            .size(.45f).endSize(1.2f).sizeRandom(.35f)
            .lifetime(28, 14).gravity(-.01f).friction(.9f)
            .spin(2f).randomRotation();

    private FoolThreadsFx() {}

    /** Where hanging thread 'i' of 'count' starts above the mob, turning slowly around it. */
    static Vec3 hangPoint(LivingEntity target, int i, int count, long time) {
        double turn = time * .02 + i * (Math.PI * 2 / Math.max(1, count));
        double spread = count == 1 ? 0 : HANG_SPREAD;
        return target.position().add(Math.cos(turn) * spread, target.getBbHeight() + HANG_HEIGHT, Math.sin(turn) * spread);
    }

    /** The threads hanging down onto the mob, one per stack, for 'ticks'. */
    static void hang(ServerLevel sl, LivingEntity target, int stacks, int ticks) {
        SlashFx line = stacks >= FoolMarionettes.TAUT_FROM ? TAUT_THREAD : THREAD;
        for (int i = 0; i < stacks; i++) {
            int index = i;
            // the top end moves with the mob, the bottom end is on it: both ends end the line when it dies
            SpellFx.tether(sl, line,
                    () -> SpellFx.middleOf(target, sl) == null ? null : hangPoint(target, index, stacks, sl.getGameTime()),
                    () -> index % 2 == 0 ? SpellFx.topOf(target, sl) : SpellFx.middleOf(target, sl), ticks);
        }
    }

    /** A hit tightened the threads. */
    static void tightened(ServerLevel sl, LivingEntity holder, LivingEntity target, int stacks) {
        SpellFx.tether(sl, stacks >= FoolMarionettes.TAUT_FROM ? TAUT_THREAD : THREAD,
                () -> SpellFx.handOf(holder, sl), () -> SpellFx.middleOf(target, sl), HIT_TICKS);
        hang(sl, target, stacks, HELD_TICKS);
        ParticleShapes.burst(sl, MOTE, target.getBoundingBox().getCenter(), 4 + stacks * 2, .03, .12);
        Spells.sound(sl, target.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .7f, .6f + stacks * .18f);
    }

    /** Once a second while held. */
    static void held(ServerLevel sl, LivingEntity holder, LivingEntity target, int stacks) {
        hang(sl, target, stacks, HELD_TICKS);
        if (stacks >= FoolMarionettes.TAUT_FROM)
            SpellFx.tether(sl, TAUT_THREAD, () -> SpellFx.handOf(holder, sl), () -> SpellFx.middleOf(target, sl), HELD_TICKS);
        ParticleShapes.burst(sl, MOTE, target.position().add(0, target.getBbHeight() + .2, 0), stacks, .01, .05);
    }

    /** Someone else hurt it: one thread snaps. */
    static void loosened(ServerLevel sl, LivingEntity target) {
        ParticleShapes.burst(sl, SNAP, target.position().add(0, target.getBbHeight() + .4, 0), 6, .03, .12);
        Spells.sound(sl, target.position(), SoundEvents.CHAIN_BREAK, .5f, 1.6f);
    }

    /** The hold slipped: every thread snaps. */
    static void slipped(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, SNAP, at, 14, .03, .16);
        Spells.sound(sl, at, SoundEvents.CHAIN_BREAK, .7f, .9f);
    }

    /** It became the holder's marionette. */
    static void claimed(ServerLevel sl, LivingEntity holder, Mob mob) {
        Vec3 feet = mob.position();
        SpellFx.closingRing(sl, feet, Math.max(1.5, mob.getBbWidth() * 2.5), CLAIM_RING, 10, 0);
        ParticleShapes.burst(sl, MOTE, mob.getBoundingBox().getCenter(), 24, .04, .22);
        ParticleShapes.burst(sl, FOG, feet.add(0, .4, 0), 10, .02, .08);
        SpellFx.tether(sl, TAUT_THREAD, () -> SpellFx.handOf(holder, sl), () -> SpellFx.topOf(mob, sl), LINK_TICKS);
        Spells.sound(sl, feet, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, .7f, 1.6f);
        Spells.sound(sl, feet, SoundEvents.AMETHYST_CLUSTER_BREAK, .6f, .7f);
    }

    /** One marionette's hit made 'mob' a marionette too: a taut thread jumps from it to the new one. */
    static void spread(ServerLevel sl, Mob from, Mob mob) {
        SpellFx.tether(sl, TAUT_THREAD, () -> SpellFx.middleOf(from, sl), () -> SpellFx.middleOf(mob, sl), LINK_TICKS);
        ParticleShapes.burst(sl, SNAP, mob.position().add(0, mob.getBbHeight() + .3, 0), 10, .03, .14);
        Spells.sound(sl, mob.position(), SoundEvents.CHAIN_PLACE, .8f, 1.3f);
    }

    /** The faint link from the holder's hand to a held marionette. */
    static void link(ServerLevel sl, LivingEntity holder, Mob mob) {
        SpellFx.tether(sl, LINK_THREAD, () -> SpellFx.handOf(holder, sl), () -> SpellFx.topOf(mob, sl), LINK_TICKS);
    }

    /** A marionette was let go (the mask came off). */
    static void released(ServerLevel sl, Mob mob) {
        ParticleShapes.burst(sl, FOG, mob.position().add(0, mob.getBbHeight() * .5, 0), 6, .02, .06);
    }
}
