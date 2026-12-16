package net.lukario.circleofinevitability.item.artifacts.door;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads where a Door bearer typed they want to go. Pure text in, a destination out, so it can be tested on its own.
 *
 *   "120 64 -300"            those coordinates
 *   "120 -300"               the top of the ground at that column
 *   "~ ~10 ~"  "~50 ~ ~-20"  relative to where they stand (a lone "~" is their own coordinate)
 *   "100, 70, 100"           commas and brackets are fine
 *   "nether 10 80 10", "the end 0 70 0", "overworld 0 0", "minecraft:the_nether 5 5"   another dimension
 *   "nether"                 the same spot in another dimension (Overworld to Nether divides by 8, back multiplies)
 *
 * Anything else is a name (of a marked place, a player, "bed", "spawn"...): DoorTeleport looks those up.
 */
public final class DoorTeleportCoordinates {

    /** No world goes further than this from 0. */
    public static final double LIMIT = 29_999_000.0;

    /**
     * What was typed. 'dimension' is a dimension id ("minecraft:the_nether") or null for the one they stand in.
     * 'y' is NaN when only x and z were given (the top of the ground there). error: why it could not be read (or null).
     * name: the text was not coordinates at all (look it up as a place or a person).
     */
    public record Wanted(Double x, Double y, Double z, String dimension, String name, String error) {
        public boolean isName() { return name != null; }
        public boolean isError() { return error != null; }
        public boolean surface() { return y != null && Double.isNaN(y); }
        public boolean sameSpotElsewhere() { return x == null && dimension != null && name == null && error == null; }
    }

    private DoorTeleportCoordinates() {}

    public static Wanted parse(String typed, Vec3 here) {
        if (typed == null) return error("Type where to open the Door.");
        String text = typed.trim().replace(',', ' ').replace('(', ' ').replace(')', ' ')
                .replace('[', ' ').replace(']', ' ').replaceAll("\\s+", " ");
        if (text.isEmpty()) return error("Type where to open the Door.");

        List<String> words = new ArrayList<>(List.of(text.split(" ")));
        String dimension = takeDimension(words);
        List<String> numbers = new ArrayList<>();
        List<String> other = new ArrayList<>();
        for (String word : words) {
            if (isNumberish(word)) numbers.add(word);
            else other.add(word);
        }
        if (!other.isEmpty()) {
            if (dimension == null && numbers.isEmpty()) return new Wanted(null, null, null, null, text, null);
            return error("\"" + String.join(" ", other) + "\" is not a coordinate.");
        }
        if (numbers.isEmpty()) {
            if (dimension != null) return new Wanted(null, null, null, dimension, null, null);
            return error("Type where to open the Door.");
        }
        try {
            if (numbers.size() == 3) {
                double x = read(numbers.get(0), here.x);
                double y = readHeight(numbers.get(1), here.y);
                double z = read(numbers.get(2), here.z);
                if (Math.abs(x) > LIMIT || Math.abs(z) > LIMIT) return error("That is beyond the edge of the world.");
                return new Wanted(x, y, z, dimension, null, null);
            }
            if (numbers.size() == 2) {
                double x = read(numbers.get(0), here.x);
                double z = read(numbers.get(1), here.z);
                if (Math.abs(x) > LIMIT || Math.abs(z) > LIMIT) return error("That is beyond the edge of the world.");
                return new Wanted(x, Double.NaN, z, dimension, null, null);
            }
        } catch (NumberFormatException e) {
            return error("Those numbers could not be read.");
        }
        return error("Give x y z, or x z for the top of the ground there.");
    }

    /** A block coordinate typed without a fraction lands in the middle of its block (as /tp does). */
    private static double read(String word, double own) {
        if (word.startsWith("~")) {
            String rest = word.substring(1);
            return own + (rest.isEmpty() ? 0.0 : Double.parseDouble(rest));
        }
        double value = Double.parseDouble(word);
        return word.contains(".") ? value : value + 0.5;
    }

    /** A height is where the feet go: no half block added. */
    private static double readHeight(String word, double own) {
        if (word.startsWith("~")) {
            String rest = word.substring(1);
            return own + (rest.isEmpty() ? 0.0 : Double.parseDouble(rest));
        }
        return Double.parseDouble(word);
    }

    private static boolean isNumberish(String word) {
        return word.matches("~?-?\\d+(\\.\\d+)?") || word.equals("~") || word.matches("~-?\\.\\d+");
    }

    /** Takes a dimension name out of the words (and returns its id), or null when none was given. */
    private static String takeDimension(List<String> words) {
        for (int i = 0; i < words.size(); i++) {
            String word = words.get(i).toLowerCase(Locale.ROOT);
            String next = i + 1 < words.size() ? words.get(i + 1).toLowerCase(Locale.ROOT) : "";
            if (word.equals("the") && (next.equals("nether") || next.equals("end"))) {
                words.remove(i);
                word = next;
            }
            String id = switch (word) {
                case "overworld", "world", "minecraft:overworld" -> "minecraft:overworld";
                case "nether", "minecraft:the_nether", "the_nether" -> "minecraft:the_nether";
                case "end", "minecraft:the_end", "the_end" -> "minecraft:the_end";
                default -> word.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") ? word : null;
            };
            if (id != null) {
                words.remove(i);
                return id;
            }
        }
        return null;
    }

    /**
     * The same spot in another dimension, as a Nether portal would scale it: the Nether is 8 times smaller than the
     * Overworld; the End and other worlds are taken one to one.
     */
    public static Vec3 scaled(Vec3 at, String fromDimension, String toDimension) {
        boolean fromNether = fromDimension.contains("minecraft:the_nether");
        boolean toNether = toDimension.contains("minecraft:the_nether");
        if (fromNether == toNether) return at;
        double scale = toNether ? 1.0 / 8.0 : 8.0;
        return new Vec3(at.x * scale, at.y, at.z * scale);
    }

    private static Wanted error(String why) {
        return new Wanted(null, null, null, null, null, why);
    }
}
