package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.HudRowOverlay;
import net.lukario.circleofinevitability.combat.HudRow;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> Client: show, change or (with no pictures) take away a row of small pictures over the hotbar.
 * Don't send it yourself: use combat/HudRow.
 */
public class CHudRowPacket {

    private final String name;
    private final int size;
    private final List<String> images;

    public CHudRowPacket(String name, int size, List<String> images) {
        this.name = name;
        this.size = size;
        this.images = images;
    }

    public CHudRowPacket(FriendlyByteBuf buffer) {
        name = buffer.readUtf();
        size = buffer.readVarInt();
        int count = Math.min(HudRow.MOST, buffer.readVarInt());
        images = new ArrayList<>(count);
        for (int i = 0; i < count; i++) images.add(buffer.readUtf());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(name);
        buffer.writeVarInt(size);
        buffer.writeVarInt(images.size());
        for (String image : images) buffer.writeUtf(image);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) HudRowOverlay.show(name, size, images);
    }
}
