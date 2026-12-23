package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.second_law.LeftHandOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: the Left Hand of Decay fills this player's screen for so many ticks, then it fades by itself.
 * Don't send it yourself: the Second Law Pathway's SecondLawFxHighest.handFills does, again and again while it holds them.
 */
public class CLeftHandPacket {

    private final int ticks;        // 0 = it fades now

    public CLeftHandPacket(int ticks) {
        this.ticks = ticks;
    }

    public CLeftHandPacket(FriendlyByteBuf buffer) {
        this.ticks = buffer.readVarInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) {
            LeftHandOverlay.hold(ticks);
        }
    }
}
