package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLoom;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.UUID;

/**
 * Client -> Server: something was done on the Loom's screen. WEAVE: 'fate' (its number in LoomPacket), and the ids of the
 * two halves; UNPICK: the id of something woven; CLOSE. EternalEdictLoom checks all of it.
 */
public record LoomActionPacket(int what, int fate, String when, String then, UUID woven) {
    public static final int WEAVE = 0, UNPICK = 1, CLOSE = 2;
    private static final int LONGEST = 64;
    private static final UUID NONE = new UUID(0, 0);

    public static LoomActionPacket weave(int fate, String when, String then) { return new LoomActionPacket(WEAVE, fate, when, then, NONE); }
    public static LoomActionPacket unpick(UUID woven) { return new LoomActionPacket(UNPICK, 0, "", "", woven); }
    public static LoomActionPacket close() { return new LoomActionPacket(CLOSE, 0, "", "", NONE); }

    public LoomActionPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(LONGEST), buffer.readUtf(LONGEST), buffer.readUUID());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(what);
        buffer.writeVarInt(fate);
        buffer.writeUtf(when, LONGEST);
        buffer.writeUtf(then, LONGEST);
        buffer.writeUUID(woven);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) return;
        switch (what) {
            case WEAVE -> EternalEdictLoom.woven(player, fate, when, then);
            case UNPICK -> EternalEdictLoom.unpicked(player, woven);
            default -> EternalEdictLoom.closed(player);
        }
    }
}
