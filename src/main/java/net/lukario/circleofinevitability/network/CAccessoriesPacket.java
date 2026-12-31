package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.accessory.AccessoryPanel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;

/** Server -> Client: what a player in view wears in the accessory slots, which accessories they do not want to see, without what is inside (item/accessory/AccessoryEvents). */
public record CAccessoriesPacket(int player, List<ItemStack> worn, int hidden) {

    public CAccessoriesPacket(RegistryFriendlyByteBuf buffer) {
        this(buffer.readVarInt(), ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buffer), buffer.readVarInt());
    }

    public void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(player);
        ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buffer, worn);
        buffer.writeVarInt(hidden);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) AccessoryPanel.playerWears(player, worn, hidden);
    }
}
