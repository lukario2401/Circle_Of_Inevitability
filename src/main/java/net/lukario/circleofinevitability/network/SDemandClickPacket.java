package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.artifacts.demands.Demand;
import net.lukario.circleofinevitability.item.artifacts.demands.Demands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** A click at the air (which only the client sees), for the running Demand: attack (left) or use (right). */
public class SDemandClickPacket {
    private final boolean attack;

    public SDemandClickPacket(boolean attack) { this.attack = attack; }
    public SDemandClickPacket(FriendlyByteBuf buffer) { this.attack = buffer.readBoolean(); }
    public void encode(FriendlyByteBuf buffer) { buffer.writeBoolean(attack); }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) return;
        Demands.did(player, attack ? Demand.Kind.ATTACK : Demand.Kind.USE);
        if (attack) net.lukario.circleofinevitability.combat.AirSwings.swung(player);
    }
}
