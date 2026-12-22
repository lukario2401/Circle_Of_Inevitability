package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.SidePromptOverlay;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> Client: a question at the side of the screen (ticks 0 = take it away). Don't send it yourself: use
 * combat/SidePrompt. Only the item's kind and count travel (it is a picture, not the item).
 */
public class CSidePromptPacket {

    private final String title;
    private final List<String> lines;
    private final ItemStack item;
    private final int ticks;

    public CSidePromptPacket(String title, List<String> lines, ItemStack item, int ticks) {
        this.title = title;
        this.lines = List.copyOf(lines);
        this.item = item;
        this.ticks = ticks;
    }

    public CSidePromptPacket(FriendlyByteBuf buffer) {
        this.title = buffer.readUtf();
        int count = buffer.readVarInt();
        List<String> read = new ArrayList<>();
        for (int i = 0; i < count; i++) read.add(buffer.readUtf());
        this.lines = read;
        int items = buffer.readVarInt();
        this.item = items <= 0 ? ItemStack.EMPTY
                : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(buffer.readUtf())), items);
        this.ticks = buffer.readVarInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(title);
        buffer.writeVarInt(lines.size());
        lines.forEach(buffer::writeUtf);
        buffer.writeVarInt(item.isEmpty() ? 0 : item.getCount());
        if (!item.isEmpty()) buffer.writeUtf(BuiltInRegistries.ITEM.getKey(item.getItem()).toString());
        buffer.writeVarInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) SidePromptOverlay.show(title, lines, item, ticks);
    }
}
