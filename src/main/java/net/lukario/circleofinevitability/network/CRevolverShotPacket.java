package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.revolver.RevolverFx;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Server -> Client: a revolver went off, or clicked empty (tier 0): client/revolver/RevolverFx draws it. */
public record CRevolverShotPacket(int shooter, boolean offHand, Vec3 end, int tier, boolean hitEntity, Item round) {

    public CRevolverShotPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readBoolean(), new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
                buffer.readVarInt(), buffer.readBoolean(), BuiltInRegistries.ITEM.byId(buffer.readVarInt()));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(shooter);
        buffer.writeBoolean(offHand);
        buffer.writeDouble(end.x);
        buffer.writeDouble(end.y);
        buffer.writeDouble(end.z);
        buffer.writeVarInt(tier);
        buffer.writeBoolean(hitEntity);
        buffer.writeVarInt(BuiltInRegistries.ITEM.getId(round));
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) Client.show(this);
    }

    private static final class Client {
        static void show(CRevolverShotPacket shot) {
            if (Minecraft.getInstance().level == null
                    || !(Minecraft.getInstance().level.getEntity(shot.shooter) instanceof LivingEntity shooter)) return;
            InteractionHand hand = shot.offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (shot.tier == 0) RevolverFx.dry(shooter, hand);
            else RevolverFx.fired(shooter, hand, shot.end, shot.tier, shot.hitEntity, shot.round);
        }
    }
}
