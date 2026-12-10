package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.MobStatsLabels;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** The live stats of a Beyonder mob (beyonder_mobs/MobStats), for the HUD panel. Empty text takes it away. */
public record CMobStatsPacket(int entityId, String text, int ticks) {
  public static final int MAX_TEXT = 2048;

  public CMobStatsPacket(FriendlyByteBuf b) {
    this(b.readInt(), b.readUtf(MAX_TEXT), b.readInt());
  }

  public void encode(FriendlyByteBuf b) {
    b.writeInt(entityId);
    b.writeUtf(text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT) : text, MAX_TEXT);
    b.writeInt(ticks);
  }

  public void handle(CustomPayloadEvent.Context c) {
    if (FMLEnvironment.dist.isClient()) MobStatsLabels.show(entityId, text, ticks);
  }
}
