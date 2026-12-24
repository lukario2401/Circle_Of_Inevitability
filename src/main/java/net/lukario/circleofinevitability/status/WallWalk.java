package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CWallWalkPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * WallWalk: a player passes through solid blocks the way a spectator does, without becoming one (no spectator menu, no
 * teleporting to other players; the hotbar, items and abilities work as always). A Dimensional Shadow's walk, a ghost,
 * anything "walls do not stop it". Works from any class/ability:
 *
 *   WallWalk.start(player, "my_pathway_walk");      // until it is stopped: pair it with what grants it (a Form, a Phase)
 *   WallWalk.isOn(player)    WallWalk.source(player)
 *   WallWalk.stop(player);                          // ends any walk
 *   WallWalk.stop(player, "my_pathway_walk");       // ends it only if this source started it
 *
 * Walls only give way while the player flies (Flight, creative-style flying) or is already inside blocks: standing on
 * the ground in the open they walk on it as usual, so nothing sinks through the floor. Inside blocks they always fly
 * (without Flight of their own it is lent while they are inside) and nothing there smothers them. They cannot go below
 * the bottom of the world or out through the world border.
 *
 * When it ends inside blocks they are put out at the nearest spot where they fit (within OUT_SEARCH blocks, else on
 * top of the ground above), and the fall after it does no harm (FallGuard). It ends on death, logout and a change of
 * dimension. Not saved. The client is told (network/CWallWalkPacket), because a player's own client moves them.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WallWalk {

    /** How far round a player who is still inside blocks when the walk ends a place to stand is looked for. */
    public static int OUT_SEARCH = 8;
    /** How long the fall after being put out (or after lent flight is taken back) is safe. */
    public static int FALL_GUARD_TICKS = 200;
    /** A spot in water or lava counts as this much further away when looking for where to put someone out. */
    private static final double WET = 40.0;
    /** The body counts as inside blocks only when it overlaps them by more than this (resting on a floor is not inside). */
    private static final double INSIDE_MARGIN = 1.0E-3;

    /** One walk: what started it, and whether it lent the player flight to stay up inside blocks. */
    private static final class Walk {
        private String source;
        private boolean lentFlight;

        private Walk(String source) {
            this.source = source;
        }
    }

    private static final Map<UUID, Walk> WALKS = new HashMap<>();        // the server's
    private static volatile boolean clientOn;                            // the local player's own client

    private WallWalk() {}

    // =========================
    // API
    // =========================

    /** Walls give way for this player until stop(...). Already walking: the walk now belongs to 'source'. */
    public static void start(Player player, String source) {
        if (player.level().isClientSide() || !player.isAlive()) return;
        String from = source == null ? "" : source;
        Walk walk = WALKS.get(player.getUUID());
        if (walk != null) {
            walk.source = from;
            return;
        }
        WALKS.put(player.getUUID(), new Walk(from));
        if (player instanceof ServerPlayer sp) PacketHandler.sendToPlayer(new CWallWalkPacket(true), sp);
    }

    public static boolean isOn(Player player) {
        return player != null && WALKS.containsKey(player.getUUID());
    }

    /** What started the walk ("" when there is none). */
    public static String source(Player player) {
        Walk walk = player == null ? null : WALKS.get(player.getUUID());
        return walk == null ? "" : walk.source;
    }

    /** Ends the walk now, putting the player out of any blocks they are in. Does nothing if they are not walking. */
    public static void stop(Player player) {
        end(player, true);
    }

    /** Ends the walk only if 'source' started it. */
    public static void stop(Player player, String source) {
        if (isOn(player) && source(player).equals(source)) end(player, true);
    }

    /** True when the entity's body is inside solid blocks. */
    public static boolean insideBlocks(Entity entity) {
        return !entity.level().noBlockCollision(entity, entity.getBoundingBox().deflate(INSIDE_MARGIN));
    }

    /**
     * One tick of a walk, before the player moves (the status runs it itself, on the server and on the player's own
     * client: tests that never tick a player call it by hand).
     */
    public static void tick(Player player) {
        boolean inside = insideBlocks(player);
        Abilities abilities = player.getAbilities();
        boolean server = !player.level().isClientSide();
        Walk walk = server ? WALKS.get(player.getUUID()) : null;
        if (inside && !abilities.flying) {
            // inside blocks they always fly: there is nothing to stand on and they must not sink out of the world
            if (walk != null && !abilities.mayfly) walk.lentFlight = true;
            abilities.mayfly = true;
            abilities.flying = true;
            if (server) player.onUpdateAbilities();
        } else if (!inside && walk != null && walk.lentFlight) {
            walk.lentFlight = false;
            takeBackFlight(player);
        }
        player.noPhysics = inside || abilities.flying;
        if (player.noPhysics) {
            player.setOnGround(false);              // like a spectator: else they walk on, as fast as on the floor they last stood on
            keepInWorld(player);
        }
    }

    // =========================
    // Internals
    // =========================

    private static void end(Player player, boolean putOut) {
        Walk walk = WALKS.remove(player.getUUID());
        if (walk == null) return;
        player.noPhysics = player.isSpectator();
        if (!(player instanceof ServerPlayer sp)) return;
        PacketHandler.sendToPlayer(new CWallWalkPacket(false), sp);
        if (putOut && insideBlocks(sp)) {
            putOut(sp);
            FallGuard.protect(sp, FALL_GUARD_TICKS);
        }
        if (walk.lentFlight) takeBackFlight(sp);
    }

    /**
     * Flight that was only lent for the inside of blocks is over. Flight of their own keeps them flying, and so does a
     * creative player's (told by its abilities, which build instantly) or a spectator's.
     */
    private static void takeBackFlight(Player player) {
        if (Flight.has(player) || player.getAbilities().instabuild || player.isSpectator()) return;
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        FallGuard.protect(player, FALL_GUARD_TICKS);
    }

    /** Not below the bottom of the world, not out through its border. */
    private static void keepInWorld(Player player) {
        Level level = player.level();
        WorldBorder border = level.getWorldBorder();
        double half = player.getBbWidth() / 2.0;
        double x = player.getX();
        double y = Math.max(player.getY(), level.getMinY());
        double z = player.getZ();
        if (border.getMaxX() - border.getMinX() > half * 2.0) x = Mth.clamp(x, border.getMinX() + half, border.getMaxX() - half);
        if (border.getMaxZ() - border.getMinZ() > half * 2.0) z = Mth.clamp(z, border.getMinZ() + half, border.getMaxZ() - half);
        if (x == player.getX() && y == player.getY() && z == player.getZ()) return;
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(x != player.getX() ? 0 : motion.x, y != player.getY() ? Math.max(0, motion.y) : motion.y,
                z != player.getZ() ? 0 : motion.z);
        player.setPos(x, y, z);
    }

    /** At the nearest spot round them where they fit (dry ones first), else on top of the ground above them. */
    private static void putOut(ServerPlayer player) {
        Vec3 feet = nearestFit(player, OUT_SEARCH);
        if (feet == null) {
            BlockPos top = player.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, player.blockPosition());
            feet = Vec3.atBottomCenterOf(top);
        }
        player.teleportTo(feet.x, feet.y, feet.z);
    }

    private static Vec3 nearestFit(Player player, int reach) {
        Level level = player.level();
        BlockPos here = player.blockPosition();
        AABB body = player.getBoundingBox();
        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;
        for (int dy = -reach; dy <= reach; dy++) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double score = dx * dx + dy * dy + dz * dz - (dy > 0 ? 0.5 : 0.0);   // up a little sooner
                    if (score >= bestScore) continue;
                    Vec3 feet = new Vec3(here.getX() + dx + 0.5, here.getY() + dy, here.getZ() + dz + 0.5);
                    if (feet.y < level.getMinY()) continue;
                    AABB there = body.move(feet.subtract(player.position()));
                    if (!level.getWorldBorder().isWithinBounds(there) || !level.noCollision(player, there)) continue;
                    if (level.containsAnyLiquid(there)) {
                        score += WET;
                        if (score >= bestScore) continue;
                    }
                    best = feet;
                    bestScore = score;
                }
            }
        }
        return best;
    }

    /** Only network/CWallWalkPacket and the client's logout call this: whether the local player walks through walls. */
    public static void setClient(boolean on) {
        clientOn = on;
    }

    // =========================
    // Events
    // =========================

    // runs at the start of the player's living tick: after Player.tick has reset noPhysics, before they move
    @SubscribeEvent
    public static void onWallWalkLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        boolean walking = player.level().isClientSide() ? clientOn && player.isLocalPlayer() : WALKS.containsKey(player.getUUID());
        if (walking) tick(player);
    }

    @SubscribeEvent
    public static void onWallWalkDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) end(player, false);
    }

    // before the player is saved: they log out standing in the open
    @SubscribeEvent
    public static void onWallWalkLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity(), true);
    }

    @SubscribeEvent
    public static void onWallWalkDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        end(event.getEntity(), true);
    }
}
