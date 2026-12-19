package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import org.jspecify.annotations.Nullable;

/**
 * Client -> Server: a choice on the die's R wheel (WheelOfFortuneWheel.Action): which bar (0 Luck, 1 Hex, 2 Fortune,
 * 3 Misfortune), how much, and the creature the wheel was aimed at (-1: none). Checked and done in
 * WheelOfFortuneWheel.act. Registered in network/PacketHandler.
 */
public record WheelOfFortuneActionPacket(WheelOfFortuneWheel.@Nullable Action action, int bar, float amount, int targetId) {

    public WheelOfFortuneActionPacket(FriendlyByteBuf buffer) {
        this(readAction(buffer), buffer.readVarInt(), buffer.readFloat(), buffer.readVarInt());
    }

    private static WheelOfFortuneWheel.@Nullable Action readAction(FriendlyByteBuf buffer) {
        int ordinal = buffer.readVarInt();
        WheelOfFortuneWheel.Action[] all = WheelOfFortuneWheel.Action.values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(action == null ? -1 : action.ordinal());
        buffer.writeVarInt(bar);
        buffer.writeFloat(amount);
        buffer.writeVarInt(targetId);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && action != null) WheelOfFortuneWheel.act(player, action, bar, amount, targetId);
    }
}
