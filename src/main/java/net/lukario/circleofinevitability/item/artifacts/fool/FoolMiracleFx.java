package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** What the Fool's Wishes and Miracles look and sound like. Server side only: particles and sounds sent to everyone near. */
final class FoolMiracleFx {
    /** How many motes rise from a fallen foe when a Wish is gathered. */
    static final int WISH_MOTES = 6;
    /** The burst of a Miracle: how many motes, and how far they spread. */
    static final int MIRACLE_MOTES = 60;
    static final double MIRACLE_SPREAD = 1.2;

    private FoolMiracleFx() {}

    /** A Wish rises from where the foe fell. 'full' once enough are gathered for a Miracle: the chime rings brighter. */
    static void wished(ServerLevel level, Vec3 at, ServerPlayer player, boolean full) {
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + .8, at.z, WISH_MOTES, .3, .5, .3, .02);
        Spells.sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, full ? .9f : .4f, full ? 1.6f : 1.1f);
    }

    /** The Miracle itself: a burst of light around the player and a totem's sound. */
    static void miracle(ServerLevel level, ServerPlayer player) {
        Vec3 at = player.position();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y + 1, at.z, MIRACLE_MOTES, MIRACLE_SPREAD, MIRACLE_SPREAD, MIRACLE_SPREAD, .4);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1, at.z, MIRACLE_MOTES / 2, MIRACLE_SPREAD, MIRACLE_SPREAD, MIRACLE_SPREAD, .1);
        Spells.sound(level, at, SoundEvents.TOTEM_USE, 1f, 1.2f);
        Spells.sound(level, at, SoundEvents.BELL_RESONATE, .7f, 1.4f);
    }
}
