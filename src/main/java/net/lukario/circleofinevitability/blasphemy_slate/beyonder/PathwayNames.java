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
 *   PathwayNames.slug("Miracle Invoker")                              // "attendant_of_mysteries": its folders and icon names
 *   PathwayNames.current("Attendant Of Mysteries")         // "Miracle Invoker"; a name that was never changed comes back as it is
 *   PathwayNames.migrateId("key/Attendant Of Mysteries/1/false")   // "key/Fool/1/false"
 *   PathwayNames.migrate(tag)                              // the same for everything saved in a tag
 *
 * A name can also go on to another Pathway: HANDED_OVER, for "Black Emperor", which was today's Duke Of Entropy until
 * 2026-12-29, and "Door", which was today's Planeswalker until the same day, and "Darkness", which was today's Servant Of Concealment until
 * 2026-12-30, and "Fool", which was today's Miracle Invoker until 2026-12-31. While no Pathway in SequenceCommands.PATHWAYS has the name, it still means the old one everywhere. Once
 * one does, only what was saved before the handover does (PathwayNameUpdates and the version on items know which).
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
            new Renamed("Attendant Of Mysteries", "Miracle Invoker"),
            new Renamed("Conqueror", "Red Priest"),
            new Renamed("Apocalypse", "Demoness"),
            new Renamed("Beauty Goddess", "Moon"),
            new Renamed("Hand Of God", "Twilight Giant"),
            new Renamed("God Of Decay", "Left Hand Of Decay"),
            new Renamed("Knight Of Misfortune", "Servant Of Concealment"),
            new Renamed("Thunder God", "Tyrant"),
            new Renamed("Abomination", "Chained"),
            new Renamed("Prince Of Abolition", "Duke Of Entropy"),
            new Renamed("Knowledge Emperor", "Hermit"),
            new Renamed("Illuminator", "Paragon"),
            new Renamed("Star Dragon", "Condenser"),
            new Renamed("Key Of Stars", "Planeswalker"),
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

    /**
     * A name that another Pathway has taken, or will take.
     *
     * @param mark  written on every player and Beyonder mob saved since: on them the name means the Pathway that has it now
     * @param name  the name that changed hands
     * @param now   what the Pathway that had it is called now
     * @param items the ITEM_NAMES version since which items know the difference (0: items are left alone)
     * @param ids   saved ids made from the old name, old to new
     */
    record HandedOver(String mark, String name, String now, int items, Map<String, String> ids) {

        String apply(String id) {
            if (id.equals(name)) return now;
            String whole = ids.get(id);
            if (whole != null) return whole;
            if (!id.contains(name)) return id;
            return Pattern.compile("(?<![^/|\\n])" + Pattern.quote(name) + "(?=[/|\\n]|$)").matcher(id).replaceAll(Matcher.quoteReplacement(now));
        }

        /** True while no Pathway has taken the name yet. */
        boolean free() {
            return !SequenceCommands.PATHWAYS.contains(name);
        }
    }

    /** Written on items that keep a Pathway's name (Beyonder Characteristics, stored abilities). One more for each handover that touches items. */
    public static final int ITEM_NAMES = 4;

    /** Second Law: for a few hours on 2026-12-23 it was today's Left Hand Of Decay. */
    static final List<HandedOver> HANDED_OVER = List.of(
            new HandedOver("coi_second_law_split", "Second Law", "Left Hand Of Decay", 0, Map.of()),
            new HandedOver("coi_black_emperor_handed_over", "Black Emperor", "Duke Of Entropy", 1,
                    Map.of("beyonder_dish_black_emperor", "beyonder_dish_duke_of_entropy")),
            new HandedOver("coi_door_handed_over", "Door", "Planeswalker", 2, Map.of("beyonder_dish_door", "beyonder_dish_planeswalker",
                    "beyonder_dish_door_after", "beyonder_dish_planeswalker_after")),
            new HandedOver("coi_darkness_handed_over", "Darkness", "Servant Of Concealment", 3, Map.of("beyonder_dish_darkness", "beyonder_dish_servant_of_concealment",
                    "beyonder_dish_darkness_after", "beyonder_dish_servant_of_concealment_after")),
            new HandedOver("coi_fool_handed_over", "Fool", "Miracle Invoker", 4, Map.of("beyonder_dish_fool", "beyonder_dish_miracle_invoker",
                    "beyonder_dish_fool_after", "beyonder_dish_miracle_invoker_after")));

    /** A Pathway whose pictures are not in a folder of its own name: "door" is taken by the Key With No Door, "darkness" is the name of an effect, "fool" is the Fool's Mask. */
    private static final Map<String, String> OWN_SLUGS = Map.of("Door", "door_pathway", "Darkness", "darkness_pathway", "Fool", "fool_pathway");

    static {
        for (Renamed one : RENAMED) {
            NOW.put(one.old, one.now);
            SLUGS.putIfAbsent(one.now, plainSlug(one.old));
        }
        SLUGS.putAll(OWN_SLUGS);
        IN_ID = Pattern.compile("(?<![^/|\\n])(" + RENAMED.stream().map(one -> Pattern.quote(one.old))
                .collect(Collectors.joining("|")) + ")(?=[/|])");
    }

    private PathwayNames() {}

    /** The name now of a Pathway given by an old or a current name; anything else comes back unchanged. */
    public static String current(String name) {
        return freeNames(NOW.getOrDefault(name, name));
    }

    /** What its textures, icons and wheel ids are called: "attendant_of_mysteries" for "Miracle Invoker". */
    public static String slug(String pathway) {
        String slug = SLUGS.get(pathway);
        return slug != null ? slug : plainSlug(pathway);
    }

    private static String plainSlug(String name) {
        return name.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    /** An ability id, or a saved line of them, with every old Pathway name in it brought up to date. */
    public static String migrateId(String id) {
        return freeNames(replace(id, IN_ID, NOW));
    }

    /** A Pathway's name or an ability id as an item saved it, brought up to date. 'names' is the ITEM_NAMES it was saved with (0: none). */
    public static String fromItem(String id, int names) {
        for (HandedOver one : HANDED_OVER) if (one.items > names) id = one.apply(id);
        return migrateId(id);
    }

    private static String freeNames(String id) {
        for (HandedOver one : HANDED_OVER) if (one.free()) id = one.apply(id);
        return id;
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

    /** Only for what was saved before the name changed hands (PathwayNameUpdates). */
    static boolean handOver(HandedOver one, CompoundTag tag) {
        return migrate(tag, one::apply);
    }

    /** The same by the name alone, "Black Emperor". False if it never changed hands, or the tag does not have it. */
    public static boolean handOver(String name, CompoundTag tag) {
        boolean changed = false;
        for (HandedOver one : HANDED_OVER) if (one.name.equals(name)) changed |= handOver(one, tag);
        return changed;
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
