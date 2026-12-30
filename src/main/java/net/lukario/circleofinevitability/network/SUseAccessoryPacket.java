package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.lukario.circleofinevitability.item.accessory.Accessory;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client -> Server: use the accessory in this slot (its slot was right clicked), or with KEY the first one worn that has a use (the accessory key). */
public record SUseAccessoryPacket(int slot) {

    public static final int KEY = -1;

    public SUseAccessoryPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(slot);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || !player.isAlive() || player.isSpectator() || DetachedCamera.active(player)) return;
        for (int i = 0; i < Accessories.SLOTS.size(); i++) {
            ItemStack stack = Accessories.of(player).getItem(i);
            if ((slot == KEY || slot == i) && stack.getItem() instanceof Accessory accessory && accessory.hasUse()) {
                accessory.use(player, stack);
                return;
            }
        }
    }
}
