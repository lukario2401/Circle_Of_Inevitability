package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.combat.SidePrompt;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client -> Server: the answer to the question at the side of the screen (combat/SidePrompt). */
public class SSidePromptPacket {

    private final boolean yes;

    public SSidePromptPacket(boolean yes) {
        this.yes = yes;
    }

    public SSidePromptPacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(yes);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null) SidePrompt.answer(player, yes);
    }
}
