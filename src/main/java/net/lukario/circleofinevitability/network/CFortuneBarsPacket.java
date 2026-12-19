package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientFortuneBars;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: the player's own four fate bars (Luck, Hex, Fortune, Misfortune).
 * Don't send it yourself: fate/FortuneBars sends it whenever they change. Read them with client/ClientFortuneBars.
 */
public class CFortuneBarsPacket {

    private final float luck;
    private final float hex;
    private final float fortune;
    private final float misfortune;

    public CFortuneBarsPacket(float luck, float hex, float fortune, float misfortune) {
        this.luck = luck;
        this.hex = hex;
        this.fortune = fortune;
        this.misfortune = misfortune;
    }

    public CFortuneBarsPacket(FriendlyByteBuf buffer) {
        this.luck = buffer.readFloat();
        this.hex = buffer.readFloat();
        this.fortune = buffer.readFloat();
        this.misfortune = buffer.readFloat();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeFloat(luck);
        buffer.writeFloat(hex);
        buffer.writeFloat(fortune);
        buffer.writeFloat(misfortune);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientFortuneBars.receive(luck, hex, fortune, misfortune);
    }
}
