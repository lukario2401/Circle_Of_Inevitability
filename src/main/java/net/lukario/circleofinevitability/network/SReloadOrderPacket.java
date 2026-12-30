package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.revolver.CylinderMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.List;

/** Client -> Server: the preferred reload order of the revolver whose cylinder is open; air = any bullet. */
public record SReloadOrderPacket(int menu, List<Item> order) {

    private static final int MOST = 32;

    public SReloadOrderPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readCollection(FriendlyByteBuf.limitValue(java.util.ArrayList::new, MOST), b -> BuiltInRegistries.ITEM.byId(b.readVarInt())));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(menu);
        buffer.writeCollection(order, (b, item) -> b.writeVarInt(BuiltInRegistries.ITEM.getId(item)));
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && player.containerMenu instanceof CylinderMenu open && open.containerId == menu) open.setOrder(player, order);
    }
}
