package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.accessory.AccessoryPanel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;

/** Server -> Client: what a player in view wears in the accessory slots, without what is inside (item/accessory/AccessoryEvents). */
public record CAccessoriesPacket(int player, List<ItemStack> worn) {

    public CAccessoriesPacket(RegistryFriendlyByteBuf buffer) {
        this(buffer.readVarInt(), ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buffer));
    }

    public void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(player);
        ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buffer, worn);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) AccessoryPanel.otherPlayerWears(player, worn);
    }
}
