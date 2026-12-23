package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.chaos_mist.ChaosMistPathwayVortexScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;

/**
 * Server -> Client: open the Vortex screen of the Chaos Mist Pathway: who can be tied in, how many lines may be drawn, and the
 * last pattern as far as its parties are still here.
 */
public record ChaosMistPathwayVortexPacket(List<Party> parties, int lines, List<ChaosMistPathwayVortexActionPacket.Line> last) {
    /** Party.side: what they are to the weaver. */
    public static final int YOU = 0, PARTNER = 1, FRIEND = 2, OTHER = 3;

    /** 'type' is the entity type's id, 'health' 0 to 1. */
    public record Party(String name, String type, int side, float health, int maxHealth) {}

    public ChaosMistPathwayVortexPacket(FriendlyByteBuf buffer) {
        this(buffer.readList(b -> new Party(b.readUtf(), b.readUtf(), b.readVarInt(), b.readFloat(), b.readVarInt())), buffer.readVarInt(),
                ChaosMistPathwayVortexActionPacket.read(buffer));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeCollection(parties, (b, party) -> {
            b.writeUtf(party.name);
            b.writeUtf(party.type);
            b.writeVarInt(party.side);
            b.writeFloat(party.health);
            b.writeVarInt(party.maxHealth);
        });
        buffer.writeVarInt(lines);
        ChaosMistPathwayVortexActionPacket.write(buffer, last);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ChaosMistPathwayVortexScreen.open(this);
    }
}
