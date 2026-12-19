package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.client.wheel_of_fortune.WheelOfFortuneScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.jspecify.annotations.Nullable;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneTuning.*;

/**
 * Server -> Client: open the die's R wheel (WheelOfFortuneWheel.open), or with 'refresh' update one that is open (after a
 * Give away). The bars themselves come from client/ClientFortuneBars (FortuneBars syncs them every tick); this carries
 * what the screen cannot know: the creature aimed at when R was pressed, the Cast wait, and the wheel's numbers from
 * WheelOfFortuneTuning so the screen's previews match the server. Registered in network/PacketHandler.
 */
public record WheelOfFortuneOpenPacket(boolean refresh, int targetId, String targetName, boolean targetFriendly,
                                       float targetDistance, int castLeft, int castTotal, boolean awake,
                                       float giveStep, float debtShare, float minFortune, float minMisfortune,
                                       float cashLow, float cashTop, float encounterAt, float dropStrength) {

    /** What the wheel shows this player now, aimed at 'target' (null: nobody). */
    public static WheelOfFortuneOpenPacket of(ServerPlayer player, @Nullable LivingEntity target, boolean refresh) {
        boolean has = target != null && target.isAlive();
        return new WheelOfFortuneOpenPacket(refresh,
                has ? target.getId() : -1,
                has ? target.getName().getString() : "",
                has && WheelOfFortuneWheel.friendly(player, target),
                has ? target.distanceTo(player) : 0,
                WheelOfFortuneWheel.castLeft(player), WheelOfFortuneFrenzy.on(player) ? 0 : CAST_COOLDOWN_SECONDS * 20,
                WheelOfFortune.awake(player),
                (float) GIVE_STEP, (float) DEBT_SHARE, (float) CASH_IN_MIN_FORTUNE, (float) DROP_MIN_MISFORTUNE,
                (float) CASH_IN_STRENGTH, (float) CASH_IN_TOP_STRENGTH, (float) ENCOUNTER_AT, (float) DROP_STRENGTH);
    }

    public WheelOfFortuneOpenPacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readVarInt(), buffer.readUtf(), buffer.readBoolean(), buffer.readFloat(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean(),
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(refresh);
        buffer.writeVarInt(targetId);
        buffer.writeUtf(targetName.length() > 128 ? targetName.substring(0, 128) : targetName);
        buffer.writeBoolean(targetFriendly);
        buffer.writeFloat(targetDistance);
        buffer.writeVarInt(Math.max(0, castLeft));
        buffer.writeVarInt(Math.max(0, castTotal));
        buffer.writeBoolean(awake);
        buffer.writeFloat(giveStep);
        buffer.writeFloat(debtShare);
        buffer.writeFloat(minFortune);
        buffer.writeFloat(minMisfortune);
        buffer.writeFloat(cashLow);
        buffer.writeFloat(cashTop);
        buffer.writeFloat(encounterAt);
        buffer.writeFloat(dropStrength);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) WheelOfFortuneScreen.show(this);
    }
}
