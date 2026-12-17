package net.lukario.circleofinevitability.client.fool;

import net.lukario.circleofinevitability.client.uniqueness.Cloth;
import net.lukario.circleofinevitability.client.uniqueness.WornLook;
import net.lukario.circleofinevitability.item.artifacts.fool.FoolUnsealed;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * The Fool's cloak, drawn on whoever wears the mask: a deep hood round the mask, a mantle on the shoulders and a long
 * cape that hangs still, flies out behind them when they run or fall and ripples as they go (Cloth). The shape is in
 * FoolCloakShape; FoolLook puts it on the wearer. Unsealed (FoolUnsealed) the cape is longer, down to the ground.
 */
public final class FoolCloak implements WornLook.Piece {

    /** How far the hood's point droops: when still, and when running (it is blown straighter back). */
    public static final float HOOD_DROOP_STILL = .75f, HOOD_DROOP_RUNNING = .2f;
    /** Speed (blocks/tick) at which the hood counts as running. */
    public static final float RUNNING_SPEED = .25f;

    private final Map<Integer, Cloth> capes = new HashMap<>();
    private final Map<Integer, Float> speeds = new HashMap<>();

    @Override
    public void tick(Player wearer) {
        Cloth cloth = capes.computeIfAbsent(wearer.getId(), id -> new Cloth(FoolCloakShape.CAPE_SEGMENTS));
        double dx = wearer.getX() - wearer.xo, dy = wearer.getY() - wearer.yo, dz = wearer.getZ() - wearer.zo;
        // into the body's frame: forward is where the body faces, side is to its right
        double yaw = Math.toRadians(wearer.yBodyRot);
        double forwardX = -Math.sin(yaw), forwardZ = Math.cos(yaw);
        double forward = dx * forwardX + dz * forwardZ;
        double side = dx * -forwardZ + dz * forwardX;
        double turn = Mth.wrapDegrees(wearer.yBodyRot - wearer.yBodyRotO);
        cloth.update(forward, side, dy, turn);
        speeds.put(wearer.getId(), (float) Math.sqrt(dx * dx + dz * dz));
    }

    @Override
    public void forget(int entityId) {
        capes.remove(entityId);
        speeds.remove(entityId);
    }

    @Override
    public void build(Player wearer, AvatarRenderState state, float partialTick, WornLook.Faces into) {
        float running = Math.min(1, speeds.getOrDefault(wearer.getId(), 0f) / RUNNING_SPEED);
        FoolCloakShape.hood(into.head(), Mth.lerp(running, HOOD_DROOP_STILL, HOOD_DROOP_RUNNING));
        FoolCloakShape.mantle(into.body());
        Cloth cloth = capes.get(wearer.getId());
        if (cloth == null) cloth = new Cloth(FoolCloakShape.CAPE_SEGMENTS);   // first frame, before its first tick
        boolean unsealed = FoolUnsealed.unsealed(wearer.getItemBySlot(EquipmentSlot.HEAD));
        FoolCloakShape.cape(into.body(), cloth, partialTick, unsealed ? FoolCloakShape.CAPE_LENGTH_UNSEALED : FoolCloakShape.CAPE_LENGTH);
    }
}
