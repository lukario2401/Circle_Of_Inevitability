package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.client.chaos_mist.ClientMistForms;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: a Chaos Mist look that the client draws itself (ChaosMistFx sends it; registered in
 * network/PacketHandler; client/chaos_mist/ClientMistForms handles it).
 *
 *   UNCERTAIN           a hit on you never happened: your own view shivers for a moment (only you).
 *   BLINK               you blinked inside the Vortex: a white flash fades from your view (only you).
 *
 * @param entityId whose look it is
 * @param kind     Kind ordinal
 * @param ticks    how long, where it matters (0: the client's own default)
 */
public record ChaosMistFxPacket(int entityId, int kind, int ticks) {

    public enum Kind { UNCERTAIN, BLINK }

    /** Sends it to 'player' alone (it is their own view). Server only. Who is mist, MistForm tells the clients itself. */
    public static void send(Player player, Kind kind, int ticks) {
        if (!(player instanceof ServerPlayer sp) || kind == null) return;
        ChaosMistFxPacket packet = new ChaosMistFxPacket(sp.getId(), kind.ordinal(), Math.max(0, ticks));
        try {
            if (sp.connection != null) PacketHandler.sendToPlayer(packet, sp);
        } catch (RuntimeException ignored) {
            // a look never breaks anything: a player who can't be reached just misses the shiver
        }
    }

    public ChaosMistFxPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readByte(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeByte(kind);
        buffer.writeVarInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient() && kind >= 0 && kind < Kind.values().length)
            ClientMistForms.handle(entityId, Kind.values()[kind], ticks);
    }
}
