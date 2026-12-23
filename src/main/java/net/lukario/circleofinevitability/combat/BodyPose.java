package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.network.BodyPosePacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.jspecify.annotations.Nullable;

/**
 * Holds a body in a pose: lying down, crawling, crouching. Works on players and mobs, and everybody sees it, the player's
 * own camera and third person view too (the game works a player's pose out anew every tick, on both sides: this stops that).
 *
 *   BodyPose.hold(caster, Pose.SWIMMING);        // a player lies flat on the ground (0.6 blocks: it can still be hit)
 *   BodyPose.hold(caster, Pose.SLEEPING);        // on its back, a mob too, but only 0.2 blocks of it can be hit
 *   BodyPose.release(caster);                    // gets up again. Always call it when your ability ends
 *   BodyPose.isHeld(caster, Pose.SLEEPING)
 *
 * It is only the shape of the body: it can still walk, fight and cast (status Root stops that). Not saved: a relog, a
 * respawn or a restart stands a player up. The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class BodyPose {
    private BodyPose() {}

    public static void hold(LivingEntity body, Pose pose) {
        if (body instanceof ServerPlayer player) force(player, pose);
        body.setPose(pose);
    }

    public static void release(LivingEntity body) {
        if (body instanceof ServerPlayer player) {
            if (player.getForcedPose() == null) return;
            force(player, null);
        }
        if (body.isAlive()) body.setPose(Pose.STANDING);
    }

    public static boolean isHeld(LivingEntity body, Pose pose) {
        return body instanceof ServerPlayer player ? player.getForcedPose() == pose : body.getPose() == pose;
    }

    private static void force(ServerPlayer player, @Nullable Pose pose) {
        player.setForcedPose(pose);
        PacketHandler.sendToPlayer(BodyPosePacket.of(pose), player);
    }
}
