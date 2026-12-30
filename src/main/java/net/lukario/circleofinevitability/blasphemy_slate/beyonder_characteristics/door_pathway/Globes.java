package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.BlockAging;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.OwnerNotes;
import net.lukario.circleofinevitability.combat.Pocket;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Transplant;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Snow globes: a round piece of the world, with everybody in it, goes into a Pocket (combat/Transplant) and comes out where you set it down.
 * The ground it takes the place of closes the hole it has left. Whoever is in it lives in it, and steps off its edge to get out.
 */
final class Globes {

    static final double SMALL = 12, LARGE = 32, REACH = 64;
    static final int MANY = 3;
    static final String GLOBE = "globe/";
    private static final String KEPT = "door_globes", BACK = "door_globe_back";

    /** Whose globe is on its way. */
    private static final Set<UUID> BUSY = new HashSet<>();

    /** One that you carry. 'slot': which of your Pockets it lies in. */
    record Globe(int slot, String dimension, BlockPos came, double radius, String label) {}

    private Globes() {}

    static double radius(int sequence) { return sequence == 0 ? LARGE : SMALL; }

    static List<Globe> all(Player player) {
        List<Globe> out = new ArrayList<>();
        CompoundTag kept = OwnerNotes.of(((ServerLevel) player.level()).getServer(), KEPT, player.getUUID());
        for (int slot = 0; slot < MANY; slot++) if (kept.contains("" + slot)) {
            CompoundTag one = kept.getCompoundOrEmpty("" + slot);
            out.add(new Globe(slot, one.getStringOr("in", ""), new BlockPos(one.getIntOr("x", 0), one.getIntOr("y", 0), one.getIntOr("z", 0)), one.getDoubleOr("radius", SMALL), one.getStringOr("label", "A place")));
        }
        return out;
    }

    /** The next empty one, or -1 when your hands are full: one globe, three at Sequence 0. */
    static int free(Player player) {
        List<Globe> all = all(player);
        if (all.size() >= (DoorPathway.isDoor(player, 0) ? MANY : 1)) return -1;
        for (int slot = 0; slot < MANY; slot++) {
            int now = slot;
            if (all.stream().noneMatch(one -> one.slot == now)) return slot;
        }
        return -1;
    }

    /** With the world: whoever leaves while it is on its way has it when they come back. */
    private static void keeps(MinecraftServer server, UUID owner, int slot, @Nullable CompoundTag what) {
        CompoundTag kept = OwnerNotes.of(server, KEPT, owner);
        if (what == null) kept.remove("" + slot);
        else kept.put("" + slot, what);
        OwnerNotes.put(server, KEPT, owner, kept);
    }

    private static String pocket(Player player, int slot) { return "door_globe/" + player.getUUID() + "/" + slot; }

    private static @Nullable String cannot(ServerPlayer player, ServerLevel sl, double radius, BlockHitResult spot) {
        if (!Config.doorScenesMoveBlocks) return "No place can be moved on this server.";
        if (Pocket.is(sl) && Pocket.at(sl, player.position()) != null) return "This place is in a pocket already.";
        if (!BlockAging.mayAge(player, sl)) return "You may not change anything here.";
        if (spot.getType() != HitResult.Type.BLOCK) return "Look at the ground.";
        if (Vec3.atCenterOf(spot.getBlockPos()).distanceTo(player.position()) < radius + 1.5) return "Stand outside of it: " + (int) radius + " blocks away and a little more.";
        return null;
    }

    /** Level with the ground you stand on, whether you look at a wall, a roof or the grass: so the ground of a globe fits where it is set down. */
    private static BlockPos middle(ServerPlayer player, ServerLevel sl, BlockHitResult seen, double radius) {
        int ground = net.minecraft.util.Mth.floor(Spells.groundAt(player, sl, player.position()).y - .01);
        BlockPos spot = seen.getBlockPos();
        return (Math.abs(spot.getY() - ground) <= radius / 2 ? spot.atY(ground) : spot).immutable();
    }

    static AbilityWheel.Result takes(ServerPlayer player, ServerLevel sl) {
        int slot = free(player);
        if (slot < 0) return DoorPathway.refuse(player, "You carry a globe already. Set it down first.");
        double radius = radius(DoorPathway.sequenceOf(player));
        BlockHitResult seen = Eye.of(player).block(player, REACH);
        String no = cannot(player, sl, radius, seen);
        if (no != null) return DoorPathway.refuse(player, no);
        BlockPos spot = middle(player, sl, seen, radius);
        MinecraftServer server = sl.getServer();
        BlockPos middle = Pocket.of(server, pocket(player, slot));
        ServerLevel pockets = Pocket.level(server);
        if (BUSY.contains(player.getUUID()) || Transplant.isGoing(pockets, middle)) return DoorPathway.refuse(player, "The last one is still settling.");
        CompoundTag one = new CompoundTag();
        one.putString("in", sl.dimension().toString());
        one.putInt("x", spot.getX());
        one.putInt("y", spot.getY());
        one.putInt("z", spot.getZ());
        one.putDouble("radius", radius);
        one.putString("label", spot.getX() + ", " + spot.getY() + ", " + spot.getZ() + (sl.dimension() == net.minecraft.world.level.Level.OVERWORLD ? "" : " (" + sl.dimension().identifier().getPath().replace('_', ' ') + ")"));
        ConcealmentFx.placeIntoGlobe(Eyes.all(sl), Vec3.atCenterOf(spot), radius, player);
        BUSY.add(player.getUUID());
        Later.run(sl, ConcealmentFx.INTO_GLOBE, () -> {
            boolean goes = Transplant.of(sl, spot, pockets, middle, radius).takes(who -> goesIn(who, player, sl, spot, radius)).onDone(() -> {
                keeps(server, player.getUUID(), slot, one);
                BUSY.remove(player.getUUID());
            }).start(player);
            if (!goes) BUSY.remove(player.getUUID());
        });
        return AbilityWheel.Result.DONE;
    }

    /** Everybody who stands in it but you and bosses. A player remembers the way out. */
    private static boolean goesIn(Entity who, ServerPlayer you, ServerLevel sl, BlockPos spot, double radius) {
        if (who == you || who instanceof LivingEntity one && Spells.isBoss(one)) return false;
        if (who instanceof ServerPlayer player) {
            CompoundTag back = new CompoundTag();
            back.putString("in", sl.dimension().toString());
            back.putDouble("x", spot.getX() + radius + 2);
            back.putDouble("y", spot.getY() + 1);
            back.putDouble("z", spot.getZ() + .5);
            Kept.of(player).put(BACK, back);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You are in a snow globe. Step off its edge to get out."));
        }
        return true;
    }

    static AbilityWheel.Result setsDown(ServerPlayer player, ServerLevel sl, int slot) {
        Globe globe = all(player).stream().filter(one -> one.slot == slot).findFirst().orElse(null);
        if (globe == null) return DoorPathway.refuse(player, "You do not carry that one any more. Sneak to choose.");
        BlockHitResult seen = Eye.of(player).block(player, REACH);
        String no = cannot(player, sl, globe.radius, seen);
        if (no != null) return DoorPathway.refuse(player, no);
        MinecraftServer server = sl.getServer();
        ServerLevel pockets = Pocket.level(server), came = Teleport.levelNamed(server, globe.dimension);
        BlockPos spot = middle(player, sl, seen, globe.radius), middle = Pocket.of(server, pocket(player, slot));
        if (BUSY.contains(player.getUUID()) || Transplant.isGoing(pockets, middle)) return DoorPathway.refuse(player, "It is still settling.");
        BUSY.add(player.getUUID());
        ConcealmentFx.globe(Eyes.all(sl), Vec3.atBottomCenterOf(spot.above()), ConcealmentFx.INTO_GLOBE + 6, null);
        Later.run(sl, ConcealmentFx.INTO_GLOBE, () -> {
            boolean goes = Transplant.of(pockets, middle, sl, spot, globe.radius).takes(who -> true).onDone(() -> {
                keeps(server, player.getUUID(), slot, null);
                BUSY.remove(player.getUUID());
                ConcealmentFx.revealed(Eyes.all(sl), Vec3.atCenterOf(spot), globe.radius);
                // what stood here goes where the globe came from, but not over the globe itself if that is the same place
                if (came != null) Transplant.of(pockets, middle, came, globe.came, globe.radius).fillsOnly(pos -> came != sl || pos.distSqr(spot) > globe.radius * globe.radius).start(null);
            }).start(player);
            if (!goes) BUSY.remove(player.getUUID());
        });
        return AbilityWheel.Result.DONE;
    }

    /** Off the edge, and you are out: beside the hole the globe has left. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 5 != 0 || !Pocket.is(sl)) return;
        String name = Pocket.at(sl, player.position());
        if (name == null || !name.startsWith("door_globe/")) return;
        BlockPos middle = Pocket.of(sl.getServer(), name);
        if (player.position().distanceTo(Vec3.atCenterOf(middle)) < LARGE + 4 && player.getY() > middle.getY() - LARGE - 2 && (player.onGround() || player.getDeltaMovement().y > -.7)) return;
        CompoundTag back = Kept.of(player).getCompoundOrEmpty(BACK);
        ServerLevel to = back.isEmpty() ? null : Teleport.levelNamed(sl.getServer(), back.getStringOr("in", ""));
        Vec3 at = new Vec3(back.getDoubleOr("x", 0), back.getDoubleOr("y", 0), back.getDoubleOr("z", 0));
        if (to == null) {
            to = sl.getServer().overworld();
            at = Vec3.atBottomCenterOf(to.getRespawnData().pos());
        }
        if (Teleport.of(player).ignoringTeleportRoots().fallGuard(200).goTo(to, at)) DoorsFx.comesOut(Eyes.all(to), player.position());
    }

    static void stops() { BUSY.clear(); }
}
