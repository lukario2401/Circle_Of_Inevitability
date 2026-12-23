package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.SunLabels;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Private overhead text for guilt and public notary proclamations. */
public record CSunLabelPacket(int entityId, String text, int ticks) {
  public CSunLabelPacket(FriendlyByteBuf b) {
    this(b.readInt(), b.readUtf(256), b.readInt());
  }

  public void encode(FriendlyByteBuf b) {
    b.writeInt(entityId);
    b.writeUtf(text, 256);
    b.writeInt(ticks);
  }

  public void handle(CustomPayloadEvent.Context c) {
    if (FMLEnvironment.dist.isClient()) SunLabels.show(entityId, text, ticks);
  }
}
