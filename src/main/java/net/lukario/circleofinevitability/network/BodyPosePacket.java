package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientBodyPose;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jspecify.annotations.Nullable;

/** Server -> Client: your own body is held in this pose, or no longer (combat/BodyPose). */
public record BodyPosePacket(int pose) {
    private static final int NONE = 0;

    public static BodyPosePacket of(@Nullable Pose pose) {
        return new BodyPosePacket(pose == null ? NONE : pose.ordinal() + 1);
    }

    public BodyPosePacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(pose);
    }

    public void handle(CustomPayloadEvent.Context context) {
        Pose[] poses = Pose.values();
        if (FMLEnvironment.dist.isClient()) ClientBodyPose.set(pose <= NONE || pose > poses.length ? null : poses[pose - 1]);
    }
}
