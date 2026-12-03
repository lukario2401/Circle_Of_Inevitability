package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** The Uniqueness key (default R): cast (or, sneaking, choose) with the Uniqueness the player wears or holds. */
public class SUniquenessKeyPacket {
    private final boolean sneak;

    public SUniquenessKeyPacket(boolean sneak) { this.sneak = sneak; }
    public SUniquenessKeyPacket(FriendlyByteBuf buffer) { this.sneak = buffer.readBoolean(); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeBoolean(sneak); }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || DetachedCamera.active(player) || !(player.level() instanceof ServerLevel level)) return;
        UniquenessItem.castFromKey(level, player, sneak);
    }
}
