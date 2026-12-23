package net.lukario.circleofinevitability.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Pose;
import org.jspecify.annotations.Nullable;

/** The viewer's own side of combat/BodyPose: without it their client would stand their body up again every tick. */
public final class ClientBodyPose {
    private ClientBodyPose() {}

    public static void set(@Nullable Pose pose) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.setForcedPose(pose);
    }
}
