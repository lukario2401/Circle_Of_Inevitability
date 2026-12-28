package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Host Tree (Sequence 5): a tree takes you in. A face shows on its trunk. A killing blow anywhere in its dimension and you step out
 * of it with half your health; it then needs 10 minutes, and another death before that costs you the tree. Within 32 blocks you use
 * abilities one Sequence stronger and heal out of a fight. Anybody can cut the face down. The tree is kept on the player.
 */
final class HostTree {

    static final int LEAFLESS = 12000, NEAR = 32, FIRE_SECONDS = 10;
    private static final String TREE = "patriarch_host_tree", BARE = "patriarch_host_bare_until";

    /** Where whose face is, while they are online. */
    static final Map<UUID, Host> HOSTS = new HashMap<>();

    static final class Host {
        final ServerLevel level;
        final BlockPos at;
        final Direction face;
        int burnt, struck;
        /** Leaves shown as gone. */
        final java.util.List<BlockPos> stripped = new java.util.ArrayList<>();

        Host(ServerLevel level, BlockPos at, Direction face) {
            this.level = level;
            this.at = at;
            this.face = face;
        }
    }

    private HostTree() {}

    /** A log with leaves somewhere above it: something alive. */
    static boolean isTree(ServerLevel sl, BlockPos at) {
        BlockState state = sl.getBlockState(at);
        if (!state.is(BlockTags.LOGS)) return false;
        BlockPos.MutableBlockPos up = at.mutable();
        for (int i = 0; i < 24; i++) {
            up.move(Direction.UP);
            BlockState above = sl.getBlockState(up);
            if (above.is(BlockTags.LEAVES)) return true;
            for (Direction side : Direction.Plane.HORIZONTAL) if (sl.getBlockState(up.relative(side)).is(BlockTags.LEAVES)) return true;
            if (!above.is(BlockTags.LOGS) && !above.isAir()) return false;
        }
        return false;
    }

    static AbilityWheel.Result claim(ServerPlayer player, ServerLevel sl) {
        BlockPos feet = player.blockPosition().above(), best = null;
        for (BlockPos at : BlockPos.betweenClosed(feet.offset(-4, -1, -4), feet.offset(4, 1, 4)))
            if (isTree(sl, at) && (best == null || at.distSqr(feet) < best.distSqr(feet))) best = at.immutable();
        if (best == null) return Patriarch.refuse(player, "There is no living tree within 4 blocks to take you in.");
        Direction face = Direction.getApproximateNearest(player.getX() - best.getX() - 0.5, 0, player.getZ() - best.getZ() - 0.5);
        HOSTS.put(player.getUUID(), new Host(sl, best, face));
        player.getPersistentData().putString(TREE, sl.dimension().identifier() + " " + best.getX() + " " + best.getY() + " " + best.getZ() + " " + face.getName());
        player.getPersistentData().remove(BARE);
        show(HOSTS.get(player.getUUID()), 0, 22);
        Spells.sound(sl, Vec3.atCenterOf(best), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 1f, 0.8f);
        Spells.tell(player, Component.literal("The tree takes you in."));
        return AbilityWheel.Result.DONE;
    }

    /** After a relog. */
    static Host of(ServerPlayer player) {
        Host host = HOSTS.get(player.getUUID());
        String saved = player.getPersistentData().getStringOr(TREE, "");
        if (host != null || saved.isEmpty()) return host;
        String[] p = saved.split(" ");
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            if (!level.dimension().identifier().equals(Identifier.parse(p[0]))) continue;
            host = new Host(level, new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])), Direction.byName(p[4]));
            HOSTS.put(player.getUUID(), host);
        }
        return host;
    }

    private static void show(Host host, int frame, int ticks) {
        PatriarchModels.Entry entry = PatriarchModels.entry("host_face");
        if (entry == null) return;
        Vec3 at = Vec3.atBottomCenterOf(host.at).add(host.face.getStepX() * 0.52, 0, host.face.getStepZ() * 0.52);
        ParticleShapes.model(host.level, entry.fx().lifetime(ticks).key(0, ModelFx.pose().frame(frame)), at, Spells.yawOf(new Vec3(host.face.getStepX(), 0, host.face.getStepZ())), 0f, 0f);
    }

    /** Near the tree: one Sequence stronger. */
    static boolean near(Player player) {
        Host host = HOSTS.get(player.getUUID());
        return host != null && host.level == player.level() && player.distanceToSqr(Vec3.atCenterOf(host.at)) <= NEAR * NEAR;
    }

    static boolean bare(Player player) {
        return player.getPersistentData().getLongOr(BARE, 0L) > player.level().getGameTime();
    }

    /** Once a second. */
    static void second(ServerPlayer player) {
        Host host = of(player);
        if (host == null || !host.level.hasChunkAt(host.at)) return;
        if (!host.level.getBlockState(host.at).is(BlockTags.LOGS)) {
            fell(player, host);
            return;
        }
        boolean burning = false;
        for (Direction side : Direction.values()) if (host.level.getBlockState(host.at.relative(side)).is(BlockTags.FIRE)) burning = true;
        host.burnt = burning ? host.burnt + 1 : 0;
        if (host.burnt >= FIRE_SECONDS) {
            host.level.destroyBlock(host.at, false);
            fell(player, host);
            return;
        }
        if (host.struck > 0) host.struck--;
        show(host, host.burnt > 0 ? 2 : host.struck > 0 ? 1 : 0, 22);
        if (bare(player)) {
            ParticleShapes.model(host.level, PatriarchModels.of("falling_leaves").lifetime(20), Vec3.atBottomCenterOf(host.at.above(3)), 0f, 0f, 0f);
            strip(host, true);
        } else if (!host.stripped.isEmpty()) strip(host, false);
        if (near(player) && player.tickCount - player.getLastHurtByMobTimestamp() > 200) player.heal(1f);
    }

    /** Shows the players near that the tree has no leaves (or has them again). Only what they see changes, not the world. */
    private static void strip(Host host, boolean bare) {
        if (bare && host.stripped.isEmpty())
            for (BlockPos at : BlockPos.betweenClosed(host.at.offset(-4, 0, -4), host.at.offset(4, 12, 4)))
                if (host.level.getBlockState(at).is(BlockTags.LEAVES)) host.stripped.add(at.immutable());
        for (ServerPlayer viewer : host.level.players()) {
            if (viewer.blockPosition().distSqr(host.at) > 96 * 96) continue;
            for (BlockPos at : host.stripped)
                viewer.connection.send(new net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket(at,
                        bare ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : host.level.getBlockState(at)));
        }
        if (!bare) host.stripped.clear();
    }

    static void struck(ServerPlayer owner, Host host) {
        if (host.struck == 0) Spells.tell(owner, Component.literal("Somebody strikes your tree!"));
        host.struck = 5;
        show(host, 1, 22);
    }

    static void fell(ServerPlayer player, Host host) {
        strip(host, false);
        forget(player);
        Spells.tell(player, Component.literal("Your Host Tree has fallen."));
        Spells.sound(host.level, Vec3.atCenterOf(host.at), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 1f, 0.7f);
        player.hurtServer((ServerLevel) player.level(), player.damageSources().magic(), player.getMaxHealth() / 4);
    }

    static void forget(Player player) {
        HOSTS.remove(player.getUUID());
        player.getPersistentData().remove(TREE);
        player.getPersistentData().remove(BARE);
    }

    /** True: the tree saved them. */
    static boolean saves(ServerPlayer player, DamageSource source) {
        Host host = of(player);
        if (host == null || host.level != player.level() || !host.level.getBlockState(host.at).is(BlockTags.LOGS)) return false;
        DeathSaves.Check save = DeathSaves.check(player, source);
        if (!save.ok() || !save.claim()) return false;
        DeathSaves.grace(player, 40);
        if (bare(player)) {                                                   // it dies in your place
            player.setHealth(1f);
            host.level.destroyBlock(host.at, false);
            forget(player);
            Spells.tell(player, Component.literal("Your tree dies in your place."));
            return true;
        }
        Vec3 out = Vec3.atBottomCenterOf(host.at.relative(host.face));
        player.setHealth(player.getMaxHealth() / 2);
        player.clearFire();
        player.teleportTo(out.x, out.y, out.z);
        player.fallDistance = 0;
        player.getPersistentData().putLong(BARE, player.level().getGameTime() + LEAFLESS);
        Spells.sound(host.level, out, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 1f, 0.9f);
        PatriarchFx.on(host.level, "falling_leaves", player, 1.0, 40);
        return true;
    }
}
