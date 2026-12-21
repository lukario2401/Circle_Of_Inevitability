package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.client.chaos_mist.ClientVortexWeb;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: one bearer's Vortex (ChaosMistVortex.sync): the bearer's entity id, the ids of the enemies tied
 * into it, the ticks left and where it lies. No members and 0 ticks: the web is gone. Sent to the bearer and everyone
 * who sees them, when it is woven, every VORTEX_SYNC_TICKS while it stands and when it ends. Registered in
 * network/PacketHandler; client/chaos_mist/ClientVortexWeb keeps it.
 */
public record VortexWebPacket(int owner, int[] members, int ticksLeft, double x, double y, double z, float radius) {
    /** No more than this many members in one packet, whatever the tuning says. */
    private static final int MAX = 128;

    /** The web of this bearer is gone. */
    public static VortexWebPacket cleared(int owner) {
        return new VortexWebPacket(owner, new int[0], 0, 0, 0, 0, 0);
    }

    public VortexWebPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), readIds(buffer), buffer.readVarInt(), buffer.readDouble(), buffer.readDouble(),
                buffer.readDouble(), buffer.readFloat());
    }

    private static int[] readIds(FriendlyByteBuf buffer) {
        int n = Math.min(MAX, Math.max(0, buffer.readVarInt()));
        int[] ids = new int[n];
        for (int i = 0; i < n; i++) ids[i] = buffer.readVarInt();
        return ids;
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(owner);
        int n = Math.min(MAX, members.length);
        buffer.writeVarInt(n);
        for (int i = 0; i < n; i++) buffer.writeVarInt(members[i]);
        buffer.writeVarInt(Math.max(0, ticksLeft));
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeFloat(radius);
    }

    /** True when this says the web is gone. */
    public boolean isCleared() {
        return members.length == 0 || ticksLeft <= 0;
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientVortexWeb.receive(this);
    }
}
