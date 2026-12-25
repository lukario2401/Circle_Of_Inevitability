package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.EdictDesk;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client -> Server: something was done on the page of the Edicts. WRITE: 'key', the law as Edict.key() writes it ("everyone/jumps/lightning");
 * STRIKE_OUT: 'id', the number of a law that stands; CLOSE. EdictDesk checks all of it.
 */
public record EdictActionPacket(int what, String key, int id) {
    public static final int WRITE = 0, STRIKE_OUT = 1, CLOSE = 2;
    /** The longest key that is read at all. */
    public static final int LONGEST = 96;

    public static EdictActionPacket write(String key) { return new EdictActionPacket(WRITE, key, 0); }
    public static EdictActionPacket strikeOut(int id) { return new EdictActionPacket(STRIKE_OUT, "", id); }
    public static EdictActionPacket close() { return new EdictActionPacket(CLOSE, "", 0); }

    public EdictActionPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readUtf(LONGEST), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(what);
        buffer.writeUtf(EdictDeskPacket.cut(key, LONGEST), LONGEST);
        buffer.writeVarInt(id);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null) EdictDesk.act(player, what, key, id);
    }
}
