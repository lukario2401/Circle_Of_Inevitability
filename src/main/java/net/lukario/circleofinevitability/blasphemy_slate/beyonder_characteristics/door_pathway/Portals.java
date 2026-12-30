package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The portals somebody has gone through, and where in the End they have been: for the opened portal and for "Where was I?". Kept through death. */
final class Portals {

    static final int MOST = 10, PLACES = 12;
    static final double APART = 192;

    private Portals() {}

    private static CompoundTag kept(Player player) { return player.getPersistentData().getCompoundOrEmpty(net.minecraft.server.level.ServerPlayer.PERSISTED_NBT_TAG); }

    private static List<Coordinates.Coordinate> list(Player player, String name) {
        List<Coordinates.Coordinate> out = new ArrayList<>();
        for (var one : kept(player).getListOrEmpty(name)) if (one instanceof CompoundTag tag) out.add(Coordinates.read(tag));
        return out;
    }

    private static void keep(Player player, String name, List<Coordinates.Coordinate> all) {
        ListTag list = new ListTag();
        for (var one : all) list.add(Coordinates.write(one));
        CompoundTag kept = kept(player);
        kept.put(name, list);
        player.getPersistentData().put(net.minecraft.server.level.ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    /** The newest first. */
    static List<Coordinates.Coordinate> used(Player player) { return list(player, "door_portals"); }

    static List<Coordinates.Coordinate> inTheEnd(Player player) { return list(player, "door_end_places"); }

    /** They have gone from one world to another: the portal they left by and the one they came out of. */
    static void travelled(ServerPlayer player, ServerLevel from, Vec3 left) {
        List<Coordinates.Coordinate> all = new ArrayList<>(used(player));
        add(all, "Portal", from, left, player.getYRot());
        add(all, "Portal", player.level(), player.position(), player.getYRot());
        while (all.size() > MOST) all.removeLast();
        keep(player, "door_portals", all);
    }

    private static void add(List<Coordinates.Coordinate> all, String name, ServerLevel sl, Vec3 at, float yaw) {
        String world = net.lukario.circleofinevitability.status.Anchors.dimensionOf(sl);
        all.removeIf(one -> one.dimension().equals(world) && one.at().distanceToSqr(at) < 64);
        all.addFirst(new Coordinates.Coordinate(name, world, at, yaw));
    }

    /** Every 5 seconds in the End. */
    static void remembersEnd(ServerPlayer player) {
        if (player.level().dimension() != Level.END || !player.onGround()) return;
        List<Coordinates.Coordinate> all = new ArrayList<>(inTheEnd(player));
        for (var one : all) if (one.at().distanceToSqr(player.position()) < APART * APART) return;
        add(all, all.isEmpty() ? "Where you arrived" : "Place " + (all.size() + 1), player.level(), player.position(), player.getYRot());
        while (all.size() > PLACES) all.removeLast();
        keep(player, "door_end_places", all);
    }

    /** An opened portal: choose where it leads. */
    static boolean leads(ServerPlayer you, ServerLevel sl, BlockPos pos, boolean end) {
        List<Coordinates.Coordinate> all = end ? inTheEnd(you) : used(you).stream().filter(one -> !one.dimension().endsWith("the_end")).toList();
        if (all.isEmpty()) {
            Spells.tell(you, Component.literal(end ? "You have not been anywhere in the End yet." : "You have not used any other portal yet."));
            return false;
        }
        AbilityList list = AbilityList.create("door_portal").title("Where does it lead?");
        for (var one : all) list.row(DoorPathway.icon("door_opening"), one.name(), one.where());
        list.onPick((player, picks) -> {
            if (picks.isEmpty() || picks.getFirst() >= all.size()) return;
            var there = all.get(picks.getFirst());
            goes(player, there);
            for (var friend : Spells.alliesAround(player, sl, Vec3.atCenterOf(pos), 4)) if (friend instanceof ServerPlayer one) goes(one, there);
        }).open(you);
        return true;
    }

    /** Off to a place, wherever it is, on ground that is safe. False: they cannot go. */
    static boolean goes(ServerPlayer player, Coordinates.Coordinate there) {
        ServerLevel to = there.level(player);
        if (to == null) return false;
        return goes(player, to, there.at());
    }

    static boolean goes(net.minecraft.world.entity.LivingEntity one, ServerLevel to, Vec3 there) {
        SafeSpots.load(to, there);
        Vec3 safe = Teleport.fits(one, to, there) ? there : SafeSpots.nearest(one, to, there, 6, true);
        if (safe == null) safe = there;
        boolean went = to == one.level() ? Teleport.of(one).fallGuard(100).go(to, safe) : Teleport.of(one).fallGuard(100).goTo(to, safe);
        if (went) DoorsFx.comesOut(Eyes.all(to), safe);
        return went;
    }
}
