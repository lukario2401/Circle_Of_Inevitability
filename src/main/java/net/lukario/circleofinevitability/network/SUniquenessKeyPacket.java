package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.KeyHold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * The Uniqueness key (default R). Pressed: cast (or, sneaking, choose) with the Uniqueness the player wears or holds. Let go
 * (letGo()): only told to KeyHold, for powers that last as long as the key is held.
 */
public class SUniquenessKeyPacket {
    private static final int SNEAK = 1, UP = 2;

    private final boolean sneak, up;

    /** Pressed, 'sneak' with sneak held. */
    public SUniquenessKeyPacket(boolean sneak) { this(sneak, false); }
    private SUniquenessKeyPacket(boolean sneak, boolean up) {
        this.sneak = sneak;
        this.up = up;
    }
    public SUniquenessKeyPacket(FriendlyByteBuf buffer) { this(buffer.readUnsignedByte()); }
    private SUniquenessKeyPacket(int flags) { this((flags & SNEAK) != 0, (flags & UP) != 0); }

    /** The key is up again. */
    public static SUniquenessKeyPacket letGo() { return new SUniquenessKeyPacket(false, true); }

    public void encode(FriendlyByteBuf buffer) { buffer.writeByte((sneak ? SNEAK : 0) | (up ? UP : 0)); }

    /** True for letGo(). */
    public boolean isUp() { return up; }

    /** Pressed with sneak held. */
    public boolean isSneak() { return sneak; }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) return;
        if (up) {                                              // heard with the camera away too: no key stays down for ever
            KeyHold.released(player);
            return;
        }
        if (DetachedCamera.active(player) || !(player.level() instanceof ServerLevel level)) return;
        KeyHold.pressed(player);
        UniquenessItem.castFromKey(level, player, sneak);
    }
}
