package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.status.Anchors;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The places a Door bearer has marked, to open a Door to later from anywhere, and "Back": where they last stepped
 * through a Door from. Unlike Key Of Stars' Star Anchors these never fade and have names; they are kept with the
 * player through death and relog (ServerPlayer.PERSISTED_NBT_TAG), in every dimension.
 *
 *   DoorTeleportPlaces.mark(player, "Home", sl, spot, yaw)      // false when full (MAX) ; the same name replaces
 *   List<Place> all = DoorTeleportPlaces.list(player)          // in the order they were marked
 *   DoorTeleportPlaces.forget(player, "Home")
 *   Place aimed = DoorTeleportPlaces.aimed(player, 5)          // the one in this dimension nearest the crosshair
 *   DoorTeleportPlaces.back(player) / setBack(player, place)
 *
 * A place's dimension is written as Anchors.dimensionOf(level) writes it (Teleport.levelNamed reads it back).
 */
public final class DoorTeleportPlaces {

    /** At most this many marked places. */
    public static final int MAX = 32;
    /** A name is cut to this many characters. */
    public static final int NAME_LENGTH = 24;

    static final String TAG = "circle_of_inevitability_door_places";
    static final String BACK = "circle_of_inevitability_door_back";

    public record Place(String name, String dimension, Vec3 at, float yaw) {
        public boolean isIn(Level level) {
            return dimension.equals(Anchors.dimensionOf(level));
        }
    }

    private DoorTeleportPlaces() {}

    // =========================
    // Marked places
    // =========================

    public static List<Place> list(Player owner) {
        CompoundTag all = kept(owner).getCompoundOrEmpty(TAG);
        int count = all.getIntOr("Count", 0);
        List<Place> places = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Place place = read(all.getCompoundOrEmpty(String.valueOf(i)));
            if (place != null) places.add(place);
        }
        return places;
    }

    /** Marks 'at' in this level under 'name' (one with the same name is replaced). False when MAX are marked already. */
    public static boolean mark(Player owner, String name, ServerLevel sl, Vec3 at, float yaw) {
        String clean = cleanName(name);
        if (clean.isEmpty()) clean = freeName(owner);
        List<Place> places = list(owner);
        int same = indexOf(places, clean);
        Place place = new Place(clean, Anchors.dimensionOf(sl), at, yaw);
        if (same >= 0) places.set(same, place);
        else if (places.size() >= MAX) return false;
        else places.add(place);
        save(owner, places);
        return true;
    }

    /** Forgets the place of this name. The place forgotten, or null. */
    public static Place forget(Player owner, String name) {
        List<Place> places = list(owner);
        int index = indexOf(places, cleanName(name));
        if (index < 0) return null;
        Place gone = places.remove(index);
        save(owner, places);
        return gone;
    }

    public static Place named(Player owner, String name) {
        List<Place> places = list(owner);
        int index = indexOf(places, cleanName(name));
        return index < 0 ? null : places.get(index);
    }

    /** The marked place in this dimension nearest to the crosshair, no more than 'degrees' off; null if none. */
    public static Place aimed(Player owner, double degrees) {
        Vec3 eye = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();
        double best = Math.cos(Math.toRadians(degrees));
        Place found = null;
        for (Place place : list(owner)) {
            if (!place.isIn(owner.level())) continue;
            Vec3 way = place.at().add(0, 1.0, 0).subtract(eye);
            if (way.lengthSqr() < 4.0) continue;                         // standing on it
            double cos = way.normalize().dot(look);
            if (cos >= best) {
                best = cos;
                found = place;
            }
        }
        return found;
    }

    /** "Place 1", "Place 2"... the first one not taken. */
    public static String freeName(Player owner) {
        List<Place> places = list(owner);
        for (int i = 1; ; i++) {
            String name = "Place " + i;
            if (indexOf(places, name) < 0) return name;
        }
    }

    public static String cleanName(String name) {
        if (name == null) return "";
        String clean = name.replaceAll("[\\p{Cntrl}]", "").trim().replaceAll("\\s+", " ");
        return clean.length() > NAME_LENGTH ? clean.substring(0, NAME_LENGTH).trim() : clean;
    }

    private static int indexOf(List<Place> places, String name) {
        for (int i = 0; i < places.size(); i++)
            if (places.get(i).name().toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT))) return i;
        return -1;
    }

    public static void clear(Player owner) {
        CompoundTag kept = kept(owner);
        kept.remove(TAG);
        kept.remove(BACK);
        owner.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    // =========================
    // Back: where they last stepped through a Door from
    // =========================

    public static Place back(Player owner) {
        return read(kept(owner).getCompoundOrEmpty(BACK));
    }

    public static void setBack(Player owner, ServerLevel sl, Vec3 at, float yaw) {
        CompoundTag kept = kept(owner);
        kept.put(BACK, write(new Place("Back", Anchors.dimensionOf(sl), at, yaw)));
        owner.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    // =========================
    // Saving
    // =========================

    private static CompoundTag kept(Player owner) {
        return owner.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
    }

    private static void save(Player owner, List<Place> places) {
        CompoundTag all = new CompoundTag();
        all.putInt("Count", places.size());
        for (int i = 0; i < places.size(); i++) all.put(String.valueOf(i), write(places.get(i)));
        CompoundTag kept = kept(owner);
        kept.put(TAG, all);
        owner.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    private static CompoundTag write(Place place) {
        CompoundTag one = new CompoundTag();
        one.putString("Name", place.name());
        one.putString("Dim", place.dimension());
        one.putDouble("X", place.at().x);
        one.putDouble("Y", place.at().y);
        one.putDouble("Z", place.at().z);
        one.putFloat("Yaw", place.yaw());
        return one;
    }

    private static Place read(CompoundTag one) {
        String dim = one.getStringOr("Dim", "");
        if (dim.isEmpty()) return null;
        return new Place(one.getStringOr("Name", "Place"), dim,
                new Vec3(one.getDoubleOr("X", 0.0), one.getDoubleOr("Y", 0.0), one.getDoubleOr("Z", 0.0)),
                one.getFloatOr("Yaw", 0f));
    }

    // =========================
    // Showing
    // =========================

    /** "Overworld", "Nether", "End", or the dimension's own path for a modded one. */
    public static String dimensionName(String dimension) {
        String id = dimension;
        int slash = id.lastIndexOf('/');
        if (slash >= 0) id = id.substring(slash + 1);
        id = id.replace("]", "").trim();
        return switch (id) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "End";
            default -> {
                String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
                path = path.replace('_', ' ');
                yield path.isEmpty() ? "Somewhere" : Character.toUpperCase(path.charAt(0)) + path.substring(1);
            }
        };
    }

    /** "Nether · 120 64 -300 · 540 blocks" (the distance only when it is in the viewer's dimension). */
    public static String describe(Player viewer, String dimension, Vec3 at) {
        StringBuilder text = new StringBuilder(dimensionName(dimension)).append(" · ")
                .append((int) Math.floor(at.x)).append(' ').append((int) Math.floor(at.y)).append(' ')
                .append((int) Math.floor(at.z));
        if (dimension.equals(Anchors.dimensionOf(viewer.level())))
            text.append(" · ").append((int) Math.round(viewer.position().distanceTo(at))).append(" blocks");
        return text.toString();
    }
}
