package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.client.hanged_man.HangedManScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: open the Hanged Man soul screen (sneak + R; HangedManControls.openScreen). It carries nothing: the
 * souls are already on the client (HangedManSoulsPacket). Registered in network/PacketHandler.
 */
public record HangedManOpenScreenPacket() {

    public HangedManOpenScreenPacket(FriendlyByteBuf buffer) {
        this();
    }

    public void encode(FriendlyByteBuf buffer) {}

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) HangedManScreen.open();
    }
}
