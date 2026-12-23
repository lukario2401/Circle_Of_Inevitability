package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingLadder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client -> Server: what was clicked on the ladder of Midoro: open this gate, close that one, or one in the place of the other. Neither:
 * the player climbs down. EverlastingLadder checks all of it.
 */
public record LadderActionPacket(String open, String close) {
    /** The longest id that is read at all. */
    private static final int LONGEST = 32;

    public static LadderActionPacket leave() {
        return new LadderActionPacket("", "");
    }

    public LadderActionPacket(FriendlyByteBuf buffer) {
        this(buffer.readUtf(LONGEST), buffer.readUtf(LONGEST));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(open, LONGEST);
        buffer.writeUtf(close, LONGEST);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) return;
        if (open.isEmpty() && close.isEmpty()) EverlastingLadder.leave(player);
        else EverlastingLadder.clicked(player, open, close);
    }
}
