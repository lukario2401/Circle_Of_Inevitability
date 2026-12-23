package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Every Pathway is named after its Sequence 0 ("Fool"). Until 2026-12-23 they were named after their Sequence 1
 * ("Attendant Of Mysteries"), and the files, icons, sounds and classes still are: this table joins the two.
 *
 *   PathwayNames.slug("Fool")                              // "attendant_of_mysteries": its folders and icon names
 *   PathwayNames.current("Attendant Of Mysteries")         // "Fool"; a name that was never changed comes back as it is
 *   PathwayNames.migrateId("key/Attendant Of Mysteries/1/false")   // "key/Fool/1/false"
 *   PathwayNames.migrate(tag)                              // the same for everything saved in a tag
 *
 * To rename a Pathway: change its name in SequenceCommands.PATHWAYS and wherever it is written, and add one line to
 * RENAMED (old name, new name). Old worlds, items and commands then follow by themselves (PathwayNameUpdates). A
 * Pathway not listed here has the slug its own name gives ("Ferry Man": ferry_man).
 */
public final class PathwayNames {

    private record Renamed(String old, String now) {}

    /** Old name, name now. The slug comes from the first old name of a Pathway: keep that line when you rename it again. */
    private static final List<Renamed> RENAMED = List.of(
            new Renamed("Filthy Monarch", "Abyss"),
            new Renamed("Nature Walker", "Mother"),
            new Renamed("Author", "Visionary"),
            new Renamed("White Angel", "Sun"),
            new Renamed("Omniscient Eye", "White Tower"),
            new Renamed("Worm Of Time", "Error"),
            new Renamed("Hand Of Order", "Justiciar"),
            new Renamed("Attendant Of Mysteries", "Fool"),
            new Renamed("Conqueror", "Red Priest"),
            new Renamed("Apocalypse", "Demoness"),
            new Renamed("Beauty Goddess", "Moon"),
            new Renamed("Hand Of God", "Twilight Giant"),
            new Renamed("God Of Decay", "Left Hand Of Decay"),
            new Renamed("Knight Of Misfortune", "Darkness"),
            new Renamed("Thunder God", "Tyrant"),
            new Renamed("Abomination", "Chained"),
            new Renamed("Prince Of Abolition", "Black Emperor"),
            new Renamed("Knowledge Emperor", "Hermit"),
            new Renamed("Illuminator", "Paragon"),
            new Renamed("Star Dragon", "Condenser"),
            new Renamed("Key Of Stars", "Door"),
            new Renamed("Snake Of Mercury", "Wheel Of Fortune"),
            new Renamed("Observer", "Sublunary Eye"),
            new Renamed("Pale Emperor", "Death"),
            new Renamed("Dark Angel", "Hanged Man"),
            new Renamed("Angel Of Redemption", "Eternal Aeon"),
            new Renamed("Truth", "Chaos Mist"),
            new Renamed("Blade Of Fate", "Eternal Edict"));

    private static final Map<String, String> NOW = new HashMap<>();
    private static final Map<String, String> SLUGS = new HashMap<>();
    /** An old name standing as one part of an id: "Observer/3", "key/Observer/1/false", "Observer|5". */
    private static final Pattern IN_ID;

    private static final Map<String, String> SPLIT = Map.of("Second Law", "Left Hand Of Decay");
    private static final Pattern SECOND_LAW = Pattern.compile("(?<![^/|\\n])(Second Law)(?=[/|])");

    static {
        for (Renamed one : RENAMED) {
            NOW.put(one.old, one.now);
            SLUGS.putIfAbsent(one.now, plainSlug(one.old));
        }
        IN_ID = Pattern.compile("(?<![^/|\\n])(" + RENAMED.stream().map(one -> Pattern.quote(one.old))
                .collect(Collectors.joining("|")) + ")(?=[/|])");
    }

    private PathwayNames() {}

    /** The name now of a Pathway given by an old or a current name; anything else comes back unchanged. */
    public static String current(String name) {
        return NOW.getOrDefault(name, name);
    }

    /** What its textures, icons and wheel ids are called: "attendant_of_mysteries" for "Fool". */
    public static String slug(String pathway) {
        String slug = SLUGS.get(pathway);
        return slug != null ? slug : plainSlug(pathway);
    }

    private static String plainSlug(String name) {
        return name.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    /** An ability id, or a saved line of them, with every old Pathway name in it brought up to date. */
    public static String migrateId(String id) {
        return replace(id, IN_ID, NOW);
    }

    private static String replace(String id, Pattern inId, Map<String, String> names) {
        String whole = names.get(id);
        if (whole != null) return whole;
        if (id.indexOf('/') < 0 && id.indexOf('|') < 0) return id;
        return inId.matcher(id).replaceAll(found -> Matcher.quoteReplacement(names.get(found.group(1))));
    }

    /** Brings every key and every text in the tag (and the tags in it) up to date. True if anything changed. */
    public static boolean migrate(CompoundTag tag) {
        return migrate(tag, PathwayNames::migrateId);
    }

    /** Only for what was saved on 2026-12-23 before the new Second Law existed (PathwayNameUpdates). */
    public static boolean splitSecondLaw(CompoundTag tag) {
        return migrate(tag, id -> replace(id, SECOND_LAW, SPLIT));
    }

    private static boolean migrate(CompoundTag tag, UnaryOperator<String> names) {
        boolean changed = false;
        for (String key : List.copyOf(tag.keySet())) {
            Tag value = tag.get(key);
            if (value instanceof StringTag text) {
                String now = names.apply(text.value());
                if (!now.equals(text.value())) {
                    tag.putString(key, now);
                    changed = true;
                }
            } else {
                changed |= migrateInside(value, names);
            }
            String keyNow = names.apply(key);
            if (!keyNow.equals(key)) {
                Tag moved = tag.get(key);
                tag.remove(key);
                if (!tag.contains(keyNow)) tag.put(keyNow, moved);
                changed = true;
            }
        }
        return changed;
    }

    private static boolean migrateInside(Tag value, UnaryOperator<String> names) {
        if (value instanceof CompoundTag inner) return migrate(inner, names);
        if (!(value instanceof ListTag list)) return false;
        boolean changed = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) instanceof StringTag text) {
                String now = names.apply(text.value());
                if (!now.equals(text.value())) {
                    list.set(i, StringTag.valueOf(now));
                    changed = true;
                }
            } else {
                changed |= migrateInside(list.get(i), names);
            }
        }
        return changed;
    }
}
