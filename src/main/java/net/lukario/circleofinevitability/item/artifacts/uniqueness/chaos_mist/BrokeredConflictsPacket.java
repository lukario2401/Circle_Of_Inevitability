package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.client.chaos_mist.ClientBrokeredConflicts;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;

/**
 * Server -> Client: a Chaos Mist holder's brokered conflicts (part 8), for part 9's lines between the two parties and
 * the Ledger's times. 'pending' is the entity id of the mob picked first and waiting for its partner (-1: none) with
 * 'pendingLeft' ticks left; then one entry per running deal: the two entity ids, ticks left, ticks in all, and whether
 * it was free (both guilty). Sent when anything changes and once a second while a deal runs. Registered in
 * network/PacketHandler.
 */
public record BrokeredConflictsPacket(int pending, int pendingLeft, int[] a, int[] b, int[] left, int[] total, boolean[] free) {
    /** No more than this many deals in one packet, whatever the tuning says. */
    private static final int MAX = 32;

    public BrokeredConflictsPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readVarInt(), read(buffer));
    }

    private BrokeredConflictsPacket(int pending, int pendingLeft, Object[] read) {
        this(pending, pendingLeft, (int[]) read[0], (int[]) read[1], (int[]) read[2], (int[]) read[3], (boolean[]) read[4]);
    }

    private static Object[] read(FriendlyByteBuf buffer) {
        int n = Math.min(MAX, Math.max(0, buffer.readVarInt()));
        int[] a = new int[n], b = new int[n], left = new int[n], total = new int[n];
        boolean[] free = new boolean[n];
        for (int i = 0; i < n; i++) {
            a[i] = buffer.readVarInt();
            b[i] = buffer.readVarInt();
            left[i] = buffer.readVarInt();
            total[i] = buffer.readVarInt();
            free[i] = buffer.readBoolean();
        }
        return new Object[]{a, b, left, total, free};
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(pending);
        buffer.writeVarInt(Math.max(0, pendingLeft));
        int n = Math.min(MAX, Math.min(a.length, Math.min(b.length, Math.min(left.length, Math.min(total.length, free.length)))));
        buffer.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            buffer.writeVarInt(a[i]);
            buffer.writeVarInt(b[i]);
            buffer.writeVarInt(Math.max(0, left[i]));
            buffer.writeVarInt(Math.max(0, total[i]));
            buffer.writeBoolean(free[i]);
        }
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientBrokeredConflicts.receive(this);
    }

    /** What 'player' should know now. */
    public static BrokeredConflictsPacket of(ServerPlayer player) {
        Mob first = BrokeredConflicts.pending(player);
        List<BrokeredConflicts.Conflict> list = BrokeredConflicts.active(player);
        int n = Math.min(MAX, list.size());
        int[] a = new int[n], b = new int[n], left = new int[n], total = new int[n];
        boolean[] free = new boolean[n];
        for (int i = 0; i < n; i++) {
            BrokeredConflicts.Conflict c = list.get(i);
            a[i] = c.aId();
            b[i] = c.bId();
            left[i] = c.ticksLeft();
            total[i] = c.length();
            free[i] = c.free();
        }
        return new BrokeredConflictsPacket(first == null ? -1 : first.getId(),
                first == null ? 0 : BrokeredConflicts.pendingTicksLeft(player), a, b, left, total, free);
    }

    /** Sends 'player' their deals. */
    public static void send(ServerPlayer player) {
        if (player.connection == null) return;   // a test player that never joined
        PacketHandler.sendToPlayer(of(player), player);
    }
}
