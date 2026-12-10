package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCommand;
import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** The Friends list key (default U): opens the list of this player's Beyonder mob friends (MobCommand.openFriends). */
public class SMobFriendsPacket {
    public SMobFriendsPacket() {}
    public SMobFriendsPacket(FriendlyByteBuf buffer) {}
    public void encode(FriendlyByteBuf buffer) {}

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || DetachedCamera.active(player)) return;
        MobCommand.openFriends(player);
    }
}
