package net.lukario.circleofinevitability.combat;

import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Phantoms: an enemy that one player sees and nobody else, because it is not there. It stands up somewhere near them, walks at them, and
 * is gone when it arrives. For dreams, delirium, a mind that is being played with. Steps behind them, whispers and flickering
 * lights are combat/Illusions.
 *
 *   Phantoms.send(player);                                              // a zombie, skeleton, spider or creeper, 6 to 12 blocks off, 3.5 seconds
 *   Phantoms.send(player, EntityTypes.VINDICATOR, 8, 16, 0.2, 100);     // which kind, how near and far, blocks a tick, how long (ticks)
 *
 * It is never in the world: it cannot hurt, be hurt or be found, no other player is told of it, and a sword goes through it.
 * False when there is no room to stand near them.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Phantoms {

    private static final List<EntityType<? extends Mob>> USUAL = List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER);
    private static final double NEAR = 6, FAR = 12, SPEED = 0.14;
    private static final int LASTS = 70;
    /** It takes a step this often (ticks), and is gone this close to them (blocks). */
    private static final int STEP = 2;
    private static final double ARRIVES = 1.4;

    private Phantoms() {}

    /** One of the usual monsters. */
    public static boolean send(ServerPlayer player) {
        return send(player, USUAL.get(player.getRandom().nextInt(USUAL.size())), NEAR, FAR, SPEED, LASTS);
    }

    /** One of this kind, 'near' to 'far' blocks away, that comes on at 'speed' blocks a tick for 'ticks' at most. */
    public static boolean send(ServerPlayer player, EntityType<? extends Mob> kind, double near, double far, double speed, int ticks) {
        if (!(player.level() instanceof ServerLevel sl) || player.connection == null) return false;
        Vec3 from = SafeSpots.randomStandSpot(sl, player.position(), near, far, player.getRandom());
        Mob seen = from == null ? null : kind.create(sl, EntitySpawnReason.TRIGGERED);
        if (seen == null) return false;
        seen.setPos(from);
        face(seen, player);
        player.connection.send(new ClientboundAddEntityPacket(seen, 0, seen.blockPosition()));
        Later.repeat(sl, STEP, ticks, tick -> {
            if (player.level() != sl || player.isRemoved() || seen.distanceToSqr(player) < ARRIVES * ARRIVES) return false;
            seen.setPos(seen.position().add(player.position().subtract(seen.position()).normalize().scale(speed * STEP)));
            face(seen, player);
            player.connection.send(ClientboundEntityPositionSyncPacket.of(seen));
            player.connection.send(new ClientboundRotateHeadPacket(seen, (byte) Mth.floor(seen.getYRot() * 256f / 360f)));
            return true;
        }, () -> {
            if (!player.isRemoved()) player.connection.send(new ClientboundRemoveEntitiesPacket(seen.getId()));
        });
        return true;
    }

    private static void face(Mob seen, ServerPlayer player) {
        seen.setYRot(Spells.yawOf(player.position().subtract(seen.position())));
        seen.setYHeadRot(seen.getYRot());
    }
}
