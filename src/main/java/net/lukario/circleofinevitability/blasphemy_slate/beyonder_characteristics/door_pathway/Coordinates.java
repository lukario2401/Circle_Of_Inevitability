package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.status.Anchors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Coordinates: places a Traveler has written down, with a name, kept through death (from Sequence 5 on, four at first). Peephole, Dimension
 * Sight, the Wooden Door and the Crystal Ball choose among them; key 5 writes them down and goes there.
 *
 *   Coordinates.write(player, "Home", sl, spot, yaw)            // false: no room for another
 *   Coordinates.all(player)      Coordinates.forget(player, "Home")
 *   Coordinates.choose(player, "Look out where?", one -> true, one -> ...)      // a list to pick from; false when there is none
 */
public final class Coordinates {

    public record Coordinate(String name, String dimension, Vec3 at, float yaw) {
        public ServerLevel level(ServerPlayer player) { return net.lukario.circleofinevitability.combat.Teleport.levelNamed(player.level().getServer(), dimension); }
        public boolean isIn(ServerLevel sl) { return dimension.equals(Anchors.dimensionOf(sl)); }
        public String where() { return dimension.substring(dimension.indexOf(':') + 1).replace('_', ' ') + "  " + (int) Math.floor(at.x) + " " + (int) Math.floor(at.y) + " " + (int) Math.floor(at.z); }
    }

    static final GrowthList.Numbers MOST = GrowthList.from(5, 4, 8, 16, 32, 512);
    private static final String TAG = "door_coordinates";

    private Coordinates() {}

    private static CompoundTag kept(Player player) { return player.getPersistentData().getCompoundOrEmpty(net.minecraft.server.level.ServerPlayer.PERSISTED_NBT_TAG); }

    public static List<Coordinate> all(Player player) {
        List<Coordinate> out = new ArrayList<>();
        for (var one : kept(player).getListOrEmpty(TAG)) if (one instanceof CompoundTag tag) out.add(read(tag));
        return out;
    }

    static CompoundTag write(Coordinate one) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", one.name);
        tag.putString("world", one.dimension);
        tag.putDouble("x", one.at.x);
        tag.putDouble("y", one.at.y);
        tag.putDouble("z", one.at.z);
        tag.putFloat("yaw", one.yaw);
        return tag;
    }

    static Coordinate read(CompoundTag tag) {
        return new Coordinate(tag.getStringOr("name", "?"), tag.getStringOr("world", "minecraft:overworld"),
                new Vec3(tag.getDoubleOr("x", 0), tag.getDoubleOr("y", 64), tag.getDoubleOr("z", 0)), tag.getFloatOr("yaw", 0));
    }

    private static void keep(Player player, List<Coordinate> all) {
        ListTag list = new ListTag();
        for (Coordinate one : all) list.add(write(one));
        CompoundTag kept = kept(player);
        kept.put(TAG, list);
        player.getPersistentData().put(net.minecraft.server.level.ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    public static boolean write(Player player, String name, ServerLevel sl, Vec3 at, float yaw) {
        List<Coordinate> all = all(player);
        String called = name.isBlank() ? "Coordinate " + (all.size() + 1) : name.trim().substring(0, Math.min(24, name.trim().length()));
        all.removeIf(one -> one.name.equalsIgnoreCase(called));
        if (all.size() >= MOST.intAt(DoorPathway.sequenceOf(player))) return false;
        all.add(new Coordinate(called, Anchors.dimensionOf(sl), at, yaw));
        keep(player, all);
        return true;
    }

    public static @org.jetbrains.annotations.Nullable Coordinate named(Player player, String name) {
        for (Coordinate one : all(player)) if (one.name().equals(name)) return one;
        return null;
    }

    public static boolean forget(Player player, String name) {
        List<Coordinate> all = all(player);
        boolean gone = all.removeIf(one -> one.name.equalsIgnoreCase(name));
        keep(player, all);
        return gone;
    }

    static boolean choose(ServerPlayer player, String title, Predicate<Coordinate> fits, Consumer<Coordinate> then) {
        List<Coordinate> all = all(player).stream().filter(fits).toList();
        if (all.isEmpty()) return false;
        AbilityList list = AbilityList.create("door_coordinates").title(title);
        for (Coordinate one : all) list.row(DoorPathway.icon("coordinate"), one.name, one.where());
        list.onPick((you, picks) -> { if (!picks.isEmpty() && picks.getFirst() < all.size()) then.accept(all.get(picks.getFirst())); }).open(player);
        return true;
    }
}
