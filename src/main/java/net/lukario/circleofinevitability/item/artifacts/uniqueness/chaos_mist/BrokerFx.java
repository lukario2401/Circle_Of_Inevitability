package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Plain server-side looks and sounds for brokered conflicts (part 8), so a deal is felt even before part 9's models
 * and lines: a wisp of gray mist from the holder to a pick, a mist thread between the two parties when the deal is
 * struck, a bell when it closes. Part 9 draws the lasting lines from ClientBrokeredConflicts.
 */
final class BrokerFx {
    private BrokerFx() {}

    /** The first party picked: mist drifts from the holder to it, a low chime. */
    static void picked(ServerPlayer player, LivingEntity mob) {
        ServerLevel sl = player.level();
        thread(sl, player.getEyePosition().add(player.getLookAngle().scale(.6)), center(mob), ParticleTypes.CLOUD, 0);
        puff(sl, mob, ParticleTypes.ENCHANT, 14);
        Spells.sound(sl, center(mob), SoundEvents.AMETHYST_BLOCK_CHIME, .8f, .6f);
    }

    /** The deal struck: a thread of mist between the two, witch sparks on both, a spell cast. */
    static void struck(ServerPlayer player, LivingEntity a, LivingEntity b) {
        ServerLevel sl = player.level();
        thread(sl, center(a), center(b), ParticleTypes.CLOUD, .02);
        puff(sl, a, ParticleTypes.WITCH, 10);
        puff(sl, b, ParticleTypes.WITCH, 10);
        Spells.sound(sl, center(a).add(center(b)).scale(.5), SoundEvents.ILLUSIONER_CAST_SPELL, 1f, .7f);
    }

    /** The deal is over: a bell for a deal closed or kept, smoke for one broken. */
    static void ended(ServerPlayer player, BrokeredConflicts.Conflict conflict, BrokeredConflicts.Outcome how,
                      @Nullable LivingEntity winner) {
        ServerLevel sl = player.level();
        Vec3 at = winner != null ? center(winner) : player.getEyePosition();
        if (winner != null) puff(sl, winner, ParticleTypes.CRIT, 10);
        if (how.pays()) Spells.sound(sl, at, SoundEvents.BELL_BLOCK, .7f, 1.3f);
        else Spells.sound(sl, at, SoundEvents.EVOKER_CAST_SPELL, .5f, .5f);
    }

    /** An offer withdrawn: the mist on it fades. */
    static void withdrawn(ServerPlayer player, LivingEntity mob) {
        puff(player.level(), mob, ParticleTypes.SMOKE, 8);
    }

    /** A refusal: a short low note at the holder (and smoke on the one refused, if any). */
    static void failed(ServerPlayer player, @Nullable LivingEntity at) {
        ServerLevel sl = player.level();
        if (at != null) puff(sl, at, ParticleTypes.SMOKE, 6);
        Spells.sound(sl, player.getEyePosition(), SoundEvents.AMETHYST_BLOCK_CHIME, .4f, .3f);
    }

    private static Vec3 center(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    private static void puff(ServerLevel sl, LivingEntity e, SimpleParticleType type, int count) {
        Vec3 c = center(e);
        sl.sendParticles(type, c.x, c.y, c.z, count, e.getBbWidth() * .4, e.getBbHeight() * .3, e.getBbWidth() * .4, .02);
    }

    private static void thread(ServerLevel sl, Vec3 from, Vec3 to, SimpleParticleType type, double speed) {
        Vec3 step = to.subtract(from);
        int n = Math.max(4, Math.min(32, (int) (step.length() * 2)));
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(step.scale(i / (double) n));
            sl.sendParticles(type, at.x, at.y, at.z, 1, .03, .03, .03, speed);
        }
    }
}
