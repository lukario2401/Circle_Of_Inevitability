package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.BrokeredConflictsPacket;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Client mirror of the local player's brokered conflicts (Chaos Mist part 8), from BrokeredConflictsPacket. Part 9
 * draws the lines between the two parties from deals(); the Ledger screen (part 7) can show the times. Ticks left are
 * counted down here between packets, from the game time the packet came at.
 *
 *   for (ClientBrokeredConflicts.Deal d : ClientBrokeredConflicts.deals()) drawLine(d.a(), d.b(), d.share());
 *   int picked = ClientBrokeredConflicts.pending();   // entity id of the first pick, -1 if none
 */
public final class ClientBrokeredConflicts {

    /** One running deal as the client knows it: the two entity ids, ticks left when 'at', ticks in all, free or paid. */
    public record Deal(int a, int b, int leftAt, int total, boolean free, long at) {
        /** Ticks left now. */
        public int left() {
            Minecraft mc = Minecraft.getInstance();
            long now = mc.level == null ? at : mc.level.getGameTime();
            return (int) Math.max(0, leftAt - (now - at));
        }
        /** Share of the deal still to run, 1 at the start, 0 at the end. */
        public float share() {
            return total <= 0 ? 0 : Math.min(1f, left() / (float) total);
        }
    }

    private static volatile List<Deal> deals = List.of();
    private static volatile int pending = -1, pendingLeft;
    private static volatile long pendingAt;

    private ClientBrokeredConflicts() {}

    /** From BrokeredConflictsPacket. */
    public static void receive(BrokeredConflictsPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        List<Deal> list = new ArrayList<>();
        for (int i = 0; i < packet.a().length; i++)
            list.add(new Deal(packet.a()[i], packet.b()[i], packet.left()[i], packet.total()[i], packet.free()[i], now));
        deals = Collections.unmodifiableList(list);
        pending = packet.pending();
        pendingLeft = packet.pendingLeft();
        pendingAt = now;
    }

    /** The running deals (still with time left). */
    public static List<Deal> deals() {
        List<Deal> out = new ArrayList<>();
        for (Deal d : deals) if (d.left() > 0) out.add(d);
        return out;
    }

    /** True if this entity is a party to one of the local player's deals. */
    public static boolean involved(int entityId) {
        for (Deal d : deals()) if (d.a() == entityId || d.b() == entityId) return true;
        return false;
    }

    /** The entity id of the mob picked first and waiting for its partner, or -1. */
    public static int pending() {
        Minecraft mc = Minecraft.getInstance();
        if (pending < 0 || mc.level == null) return -1;
        return mc.level.getGameTime() - pendingAt > pendingLeft ? -1 : pending;
    }

    /** Forget everything (leaving a world). */
    public static void clear() {
        deals = List.of();
        pending = -1;
    }
}
