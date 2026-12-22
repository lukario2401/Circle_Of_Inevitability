package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthVortex;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/** Client -> Server: the lines drawn on the Vortex screen. TruthVortex.drawn checks every one of them. */
public record TruthVortexActionPacket(List<Line> lines) {
    /** More lines than anyone may draw. */
    private static final int MOST = 16;

    /** From one party to another (their numbers in TruthVortexPacket), and which TruthVortex.Flow (its ordinal). */
    public record Line(int from, int to, int flow) {}

    public TruthVortexActionPacket(FriendlyByteBuf buffer) {
        this(read(buffer));
    }

    static List<Line> read(FriendlyByteBuf buffer) {
        int count = Math.clamp(buffer.readVarInt(), 0, MOST);
        List<Line> lines = new ArrayList<>(count);
        for (int i = 0; i < count; i++) lines.add(new Line(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt()));
        return lines;
    }

    static void write(FriendlyByteBuf buffer, List<Line> lines) {
        int count = Math.min(MOST, lines.size());
        buffer.writeVarInt(count);
        for (Line line : lines.subList(0, count)) {
            buffer.writeVarInt(line.from);
            buffer.writeVarInt(line.to);
            buffer.writeVarInt(line.flow);
        }
    }

    public void encode(FriendlyByteBuf buffer) {
        write(buffer, lines);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null) TruthVortex.drawn(player, lines);
    }
}
