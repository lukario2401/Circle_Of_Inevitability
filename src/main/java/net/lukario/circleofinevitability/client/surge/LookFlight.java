package net.lukario.circleofinevitability.client.surge;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Flying where you look, no walking needed: each tick, before the player moves, their motion becomes their look
 * direction times 'speed' (blocks a tick). Walls still stop them (the game's own collision does). Client side, for
 * the player this game controls (a player's movement is decided by their own game); the server should take their
 * gravity away meanwhile (Attributes.GRAVITY), or it will think they hover and kick them.
 *
 *   LookFlight.steer(localPlayer, .8f);              // from a client-side PlayerTickEvent.Pre
 *   LookFlight.steer(localPlayer, .8f, .5f);         // turn in half a tick's worth: a little drift in turns
 */
public final class LookFlight {
    private LookFlight() {}

    public static void steer(Player player, float speed) {
        steer(player, speed, 1f);
    }

    /** 'grip' 0..1: how much of the motion follows the look this tick (1: all of it, lower: it swings round more slowly). */
    public static void steer(Player player, float speed, float grip) {
        Vec3 want = player.getLookAngle().scale(speed);
        Vec3 now = player.getDeltaMovement();
        player.setDeltaMovement(grip >= 1f ? want : now.lerp(want, grip).normalize().scale(speed));
        player.resetFallDistance();
    }
}
