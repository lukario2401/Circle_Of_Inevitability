package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Client -> Server: a button on the Hanged Man soul screen (HangedManControls.Action), naming the soul by its id (none
 * for slot-only and all-servant actions) and a number (a slot, or 1/0 for Guard/Attack). Checked and done in
 * HangedManControls.act. Registered in network/PacketHandler.
 */
public record HangedManActionPacket(HangedManControls.Action action, @Nullable UUID soul, int arg) {

    public HangedManActionPacket(FriendlyByteBuf buffer) {
        this(readAction(buffer), buffer.readBoolean() ? buffer.readUUID() : null, buffer.readVarInt());
    }

    private static HangedManControls.@Nullable Action readAction(FriendlyByteBuf buffer) {
        int ordinal = buffer.readVarInt();
        HangedManControls.Action[] all = HangedManControls.Action.values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(action.ordinal());
        buffer.writeBoolean(soul != null);
        if (soul != null) buffer.writeUUID(soul);
        buffer.writeVarInt(arg);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && action != null) HangedManControls.act(player, action, soul, arg);
    }
}
