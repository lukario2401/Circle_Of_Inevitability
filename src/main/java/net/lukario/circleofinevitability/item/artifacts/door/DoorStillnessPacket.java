package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.client.door.DoorStillnessHud;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: the Door's stillness timer on the bearer's screen (client/door/DoorStillnessHud).
 * Sent by DoorStillness only. Registered in network/PacketHandler.
 *
 *   HIDE       take everything off the screen
 *   COUNTDOWN  the door timer: 'ticks' left of 'total'
 *   SHUT       they moved in time: the door on screen slams shut and fades
 *   LOST       below the world: 'ticks' left of 'total', the exit Door at (x, y, z)
 */
public class DoorStillnessPacket {

    public static final byte HIDE = 0, COUNTDOWN = 1, SHUT = 2, LOST = 3;

    private final byte phase;
    private final int ticks, total;
    private final double x, y, z;

    private DoorStillnessPacket(byte phase, int ticks, int total, double x, double y, double z) {
        this.phase = phase;
        this.ticks = ticks;
        this.total = total;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static DoorStillnessPacket hide() { return new DoorStillnessPacket(HIDE, 0, 0, 0, 0, 0); }

    public static DoorStillnessPacket shut() { return new DoorStillnessPacket(SHUT, 0, 0, 0, 0, 0); }

    public static DoorStillnessPacket countdown(int ticks, int total) {
        return new DoorStillnessPacket(COUNTDOWN, ticks, total, 0, 0, 0);
    }

    public static DoorStillnessPacket lost(int ticks, int total, Vec3 exit) {
        return new DoorStillnessPacket(LOST, ticks, total, exit.x, exit.y, exit.z);
    }

    public DoorStillnessPacket(FriendlyByteBuf buffer) {
        this.phase = buffer.readByte();
        this.ticks = buffer.readInt();
        this.total = buffer.readInt();
        this.x = buffer.readDouble();
        this.y = buffer.readDouble();
        this.z = buffer.readDouble();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeByte(phase);
        buffer.writeInt(ticks);
        buffer.writeInt(total);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
    }

    public byte phase() { return phase; }

    public int ticks() { return ticks; }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) DoorStillnessHud.set(phase, ticks, total, x, y, z);
    }
}
