package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import org.jspecify.annotations.Nullable;

/**
 * Client -> Server: a button on the Gray Ledger (GrayLedger.Action) with the key of the line it is for ("" for
 * REFRESH and CLOSE). Checked and done in GrayLedger.act. Registered in network/PacketHandler.
 */
public record GrayLedgerActionPacket(GrayLedger.@Nullable Action action, String key) {

    public GrayLedgerActionPacket(FriendlyByteBuf buffer) {
        this(GrayLedger.Action.of(buffer.readVarInt()), buffer.readUtf(128));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(action == null ? -1 : action.ordinal());
        buffer.writeUtf(key == null ? "" : key.length() > 128 ? key.substring(0, 128) : key, 128);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && action != null) GrayLedger.act(player, action, key);
    }
}
