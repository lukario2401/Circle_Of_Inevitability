package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Fleeing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * The Fool's Gray Fog (Sequence 3): when the wearer runs from a fight, thick gray fog rolls out behind them for a few
 * seconds, and what hunted them loses track of them and leaves them be for a while (unless it runs into them or they
 * hit it). A mob that walks into the fog after them loses them again.
 * This is the triggered fog; the faint fog always around the wearer is part 2's look and has nothing to do with it.
 *
 * Built on combat/Fleeing (is the wearer running from a fight right now) and combat/LoseTrack (a mob forgets them). Wired on the mask in Fool (part 8's lines).
 */
public final class FoolGrayFog implements UniquenessBoon {

    /** The Sequence this power belongs to (Fool.gate: Odd and up). */
    public static final int SEQUENCE = 3;
    /** The wait before it rolls out again (ticks): 40 s. */
    public static final int COOLDOWN_TICKS = 20 * 40;
    /** How long the fog keeps rolling out behind them (ticks): 6 s. */
    public static final int FOG_TICKS = 20 * 6;
    /** Ticks between two puffs of the trail. */
    public static final int TRAIL_EVERY = 2;
    /** Hunters this close when it rolls out lose them. */
    public static final double LOSE_RANGE = 24;
    /** A hunter inside the fog (this close to where it rolled out, or to the trail behind them) loses them again. */
    public static final double FOG_RADIUS = 4;
    /** How long a hunter that lost them will not pick them again (ticks): 8 s. */
    public static final int IGNORE_TICKS = 20 * 8;
    /** ...unless it comes this close to them with them in sight. */
    public static final double RECOGNIZE = 2.5;
    /** How far behind them the trail is laid. */
    public static final double TRAIL_BEHIND = 1.5;

    static final String READY = "fool_gray_fog_ready";

    /** Thick, slow fog (heavier than the look's mist). */
    public static final ParticleFx FOG = ParticleFx.of("fx/smoke")
            .color(0xD0B8BCC4).endColor(0x0070747C)
            .size(0.9f).endSize(2.2f).sizeRandom(0.5f)
            .lifetime(60, 25).gravity(-0.002f).friction(0.85f)
            .spin(1.2f).randomRotation();

    public static final FoolGrayFog BOON = new FoolGrayFog();

    private FoolGrayFog() {}

    @Override
    public Component describe() {
        return Component.literal("Gray Fog: when you run from a fight, fog rolls out behind you and what hunted you loses "
                + "track of you. Once every " + COOLDOWN_TICKS / 20 + " s.");
    }

    @Override
    public int minLevel() {
        return Fool.gate(SEQUENCE);
    }

    @Override
    public void second(Wielder w) {
        if (!Fleeing.fleeing(w.player())) return;
        if (!w.ready(READY, COOLDOWN_TICKS)) return;
        release(w.player());
    }

    /** Rolls the fog out behind 'player' now: hunters within LOSE_RANGE lose them, the fog lasts FOG_TICKS. Returns how many lost them. */
    public static int release(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl)) return 0;
        Vec3 cloud = player.position();
        int lost = 0;
        for (Mob hunter : Fleeing.hunters(player, LOSE_RANGE)) {
            lose(hunter, player);
            lost++;
        }
        ParticleShapes.burst(sl, FOG, cloud.add(0, 1, 0), 40, .04, .16);
        Spells.sound(sl, cloud, SoundEvents.ILLUSIONER_CAST_SPELL, 1f, .6f);
        Spells.sound(sl, cloud, SoundEvents.BREEZE_JUMP, .5f, .5f);

        Later.repeat(sl, TRAIL_EVERY, FOG_TICKS, tick -> {
            if (!player.isAlive() || player.level() != sl) return false;
            Vec3 run = Fleeing.runDirection(player);
            if (run == Vec3.ZERO) run = Spells.flatLook(player);
            Vec3 trail = player.position().subtract(run.scale(TRAIL_BEHIND));
            sl.sendParticles(FOG, trail.x, trail.y + .9, trail.z, 3, .6, .5, .6, .01);
            if (tick % 10 == 0) sl.sendParticles(FOG, cloud.x, cloud.y + 1, cloud.z, 4, 1.5, .6, 1.5, .01);
            if (tick % 10 == 0) {
                for (Mob hunter : Fleeing.hunters(player, LOSE_RANGE)) {
                    if (hunter.distanceToSqr(cloud) <= FOG_RADIUS * FOG_RADIUS
                            || hunter.distanceToSqr(trail) <= FOG_RADIUS * FOG_RADIUS) lose(hunter, player);
                }
            }
            return true;
        });
        return lost;
    }

    /** It forgets them, and will not pick them again for IGNORE_TICKS unless it meets them within RECOGNIZE (or they hit it). */
    private static void lose(Mob hunter, ServerPlayer player) {
        LoseTrack.forget(hunter, player);
        LoseTrack.ignore(hunter, player, IGNORE_TICKS, RECOGNIZE);
    }
}
