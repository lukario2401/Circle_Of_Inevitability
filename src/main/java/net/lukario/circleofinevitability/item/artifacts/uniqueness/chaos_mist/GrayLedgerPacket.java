package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.client.chaos_mist.GrayLedgerScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> Client: open the Gray Ledger (GrayLedger.open), or with 'refresh' update one that is open. Carries every
 * line (GrayLedger.Line), the Gray bar, whether the sphere is awake and when the favour call is ready again, so the
 * screen needs nothing else. The client counts the times down itself. Registered in network/PacketHandler.
 */
public record GrayLedgerPacket(boolean refresh, float gray, boolean awake, int callCooldown, List<GrayLedger.Line> lines) {

    /** What this player's ledger shows now. */
    public static GrayLedgerPacket of(ServerPlayer player, List<GrayLedger.Line> lines, boolean refresh) {
        return new GrayLedgerPacket(refresh, (float) GrayBar.get(player), ChaosMist.awake(player),
                net.lukario.circleofinevitability.combat.Timers.kept(player).left(Favours.CALL_UNTIL), lines);
    }

    public GrayLedgerPacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readFloat(), buffer.readBoolean(), buffer.readVarInt(), readLines(buffer));
    }

    private static List<GrayLedger.Line> readLines(FriendlyByteBuf buffer) {
        int count = Math.min(buffer.readVarInt(), GrayLedger.MAX_LINES);
        List<GrayLedger.Line> lines = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            GrayLedger.Section section = GrayLedger.Section.of(buffer.readVarInt());
            String key = buffer.readUtf(128), title = buffer.readUtf(128), detail = buffer.readUtf(256);
            int left = buffer.readVarInt(), total = buffer.readVarInt();
            boolean endable = buffer.readBoolean();
            int cost = buffer.readVarInt();
            if (section != null) lines.add(new GrayLedger.Line(section, key, title, detail, left, total, endable, cost));
        }
        return lines;
    }

    private static String cut(String text, int max) {
        return text == null ? "" : text.length() > max ? text.substring(0, max) : text;
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(refresh);
        buffer.writeFloat(gray);
        buffer.writeBoolean(awake);
        buffer.writeVarInt(Math.max(0, callCooldown));
        int count = Math.min(lines.size(), GrayLedger.MAX_LINES);
        buffer.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            GrayLedger.Line line = lines.get(i);
            buffer.writeVarInt(line.section().ordinal());
            buffer.writeUtf(cut(line.key(), 128), 128);
            buffer.writeUtf(cut(line.title(), 128), 128);
            buffer.writeUtf(cut(line.detail(), 256), 256);
            buffer.writeVarInt(line.ticksLeft());                // -1: no end (a VarInt takes it)
            buffer.writeVarInt(line.totalTicks());
            buffer.writeBoolean(line.endable());
            buffer.writeVarInt(line.grayCost());
        }
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) GrayLedgerScreen.show(this);
    }
}
