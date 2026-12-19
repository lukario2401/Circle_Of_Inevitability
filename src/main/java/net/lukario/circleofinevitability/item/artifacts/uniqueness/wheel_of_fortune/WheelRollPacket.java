package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.client.wheel_of_fortune.ClientWheelRolls;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: a Wheel of Fortune die just rolled. Goes to the roller and every player who can see them, so the
 * roller's HUD shows the face (client/wheel_of_fortune/WheelOfFortuneHud) and anyone's view can play the die's roll
 * animation (client/wheel_of_fortune/ClientWheelRolls.addListener). Registered in network/PacketHandler.
 *
 * Call {@link #send} from every roll: the die's own roll every 10 seconds (part 1) and the forced roll of Cast (part 9).
 *
 * @param entityId the roller's entity id
 * @param face     1..6
 * @param forced   true for a Cast (forced) roll, false for the die rolling itself
 */
public record WheelRollPacket(int entityId, int face, boolean forced) {

    /** Tell the roller and everyone watching them that their die rolled this face. Server only. */
    public static void send(LivingEntity roller, int face, boolean forced) {
        if (roller == null || roller.level().isClientSide()) return;
        PacketHandler.sendToTrackingAndSelf(new WheelRollPacket(roller.getId(), Math.max(1, Math.min(6, face)), forced), roller);
    }

    public WheelRollPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readByte(), buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeByte(face);
        buffer.writeBoolean(forced);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient() && face >= 1 && face <= 6) ClientWheelRolls.rolled(entityId, face, forced);
    }
}
