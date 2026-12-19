package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * How the R wheel's choices look and sound (part 9): a thread of motes from the die to whoever gets a bar, and a chime
 * when Fortune or Misfortune is cashed in. Server side; particles go to everyone near.
 */
final class WheelOfFortuneWheelFx {

    private WheelOfFortuneWheelFx() {}

    /** The motes of a bar: gold for Luck, violet for Hex, white for Fortune, dark for Misfortune. */
    static SimpleParticleType mote(FortuneBars.Bar bar) {
        return switch (bar) {
            case LUCK -> ParticleTypes.HAPPY_VILLAGER;
            case HEX -> ParticleTypes.WITCH;
            case FORTUNE -> ParticleTypes.END_ROD;
            case MISFORTUNE -> ParticleTypes.SQUID_INK;
            default -> ParticleTypes.ENCHANT;
        };
    }

    /** A thread of the bar's motes from the die to 'target'. */
    static void give(ServerPlayer player, LivingEntity target, FortuneBars.Bar bar) {
        ServerLevel sl = player.level();
        Vec3 from = WheelOfFortune.diePos(player), to = target.getBoundingBox().getCenter();
        Vec3 step = to.subtract(from);
        int n = Math.max(4, Math.min(24, (int) (step.length() * 2)));
        SimpleParticleType mote = mote(bar);
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(step.scale(i / (double) n));
            sl.sendParticles(mote, at.x, at.y, at.z, 1, .03, .03, .03, 0);
        }
        sl.sendParticles(mote, to.x, to.y, to.z, 8, target.getBbWidth() * .4, target.getBbHeight() * .3, target.getBbWidth() * .4, .02);
        boolean good = bar == FortuneBars.Bar.LUCK || bar == FortuneBars.Bar.FORTUNE;
        Spells.sound(sl, to, good ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.EVOKER_CAST_SPELL, .7f, good ? 1.4f : .8f);
    }

    /** A chime at the die: bright for Fortune ('fortune'), low for Misfortune. */
    static void cash(ServerPlayer player, boolean fortune) {
        ServerLevel sl = player.level();
        Vec3 at = WheelOfFortune.diePos(player);
        sl.sendParticles(fortune ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.SMOKE, at.x, at.y + .1, at.z, 12, .15, .15, .15, .05);
        Spells.sound(sl, at, fortune ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.EVOKER_CAST_SPELL, .9f, fortune ? 1.8f : .6f);
    }

    /** Frenzy switched: a burst of sparks and a quick rattle ('on'), or a soft settle. */
    static void frenzy(ServerPlayer player, boolean on) {
        ServerLevel sl = player.level();
        Vec3 at = WheelOfFortune.diePos(player);
        sl.sendParticles(on ? ParticleTypes.CRIT : ParticleTypes.ENCHANT, at.x, at.y + .1, at.z, on ? 16 : 8, .15, .15, .15, on ? .3 : .05);
        Spells.sound(sl, at, SoundEvents.BONE_BLOCK_BREAK, .8f, on ? 2f : 1f);
    }
}
