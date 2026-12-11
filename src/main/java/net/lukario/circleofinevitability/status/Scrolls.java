package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Scrolls: spells kept on paper. A player carries a pouch of them, oldest first; reading one casts its spell at
 * once, for free, with no chant and no cooldown of its own. Any spell can be a scroll: it is registered once with
 * a key and written as a function of who reads it and how strong it is, with no payment inside, so the same code
 * runs when it is cast by hand, read from a scroll, repeated by an echo or empowered by a passive. Knowledge Emperor's
 * Scrolls Professor is built on it (docs/pathways/KNOWLEDGE_EMPEROR.md, "Scroll pouch").
 *
 *   // once, in a static block: the key (no commas, no '|'), its name, what it costs to cast by hand, and the spell
 *   Scrolls.register("my_pathway_hex", "Hex", 1250, (reader, sl, power) -> hex(reader, sl, power));
 *
 *   // in the ability, when it is cast by hand: remembered as the last Scrollable spell this player cast
 *   if (hex(player, sl, 1f)) Scrolls.cast(player, "my_pathway_hex");
 *
 *   Scrolls.add(player, "my_pathway_hex", 3);       // into the pouch (3 at most); returns the key that fell out, or null
 *   String oldest = Scrolls.takeOldest(player);      // out of the pouch (null: it is empty)
 *   Scrolls.Kind kind = Scrolls.kind(oldest);        // what it is: kind.spell().cast(reader, sl, 1f)
 *   Scrolls.putBack(player, oldest);                 // the spell found nothing to do: back in front, unspent
 *   Scrolls.pouch(player)   Scrolls.size(player)   Scrolls.lastCast(player)   Scrolls.clear(player)
 *   Scrolls.addListener((player, pouch) -> ...)      // the pouch changed: show it (pictures by the hotbar)
 *
 * A spell returns true when it went off and false when it found nothing to do (no target): a scroll that is read is
 * only used up when it went off. The pouch is saved with the player (relogging keeps it); dying burns it.
 *
 * Pouches of their own. The calls above are the one pouch every player carries (Knowledge Emperor's). Anything else
 * that keeps spells on paper gets a pouch of its own, by name, saved apart and shown by its own listeners, so two
 * Pathways (or an artifact) never mix their scrolls. Each scroll in it may carry a short note of the keeper's (how
 * strong it was written, how much life a folded Painting had left), without commas or '|':
 *
 *   static final Scrolls.Pouch FOLDER = Scrolls.pouch("my_pathway_folder");   // the same pouch for the same name
 *   FOLDER.add(player, "my_pathway_hex", "250", 3);  // with a note; a full pouch drops its oldest (returned, or null)
 *   FOLDER.isFull(player, 3)    FOLDER.count(player, "my_pathway_hex")    FOLDER.entries(player)    FOLDER.keys(player)
 *   Scrolls.Entry one = FOLDER.take(player, "my_pathway_hex");   // the oldest of that kind (null: none)
 *   one.key()   one.note()   one.kind()                 FOLDER.takeOldest(player)    FOLDER.putBack(player, one)
 *   FOLDER.clear(player)    FOLDER.show(player)    FOLDER.addListener((player, keys) -> ...)
 *
 * Every pouch follows the same rules: kept through relogging, burnt on death, and told to its listeners again when
 * its keeper logs in or comes back after dying (so pictures by the hotbar come back or go). Scrolls.DEFAULT is the
 * pouch the plain calls use.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Scrolls {

    /** A spell as it is kept on a scroll. 'power' is 1 for a plain cast (1.5 = half again as strong). */
    @FunctionalInterface
    public interface Spell {
        boolean cast(ServerPlayer reader, ServerLevel sl, float power);
    }

    /** One kind of scroll: its key, what players are told it is called, what casting it by hand costs, and the spell. */
    public record Kind(String key, String name, int cost, Spell spell) {}

    /** One scroll in a pouch: its kind's key and the keeper's note ("" when there is none). */
    public record Entry(String key, String note) {
        public Entry {
            note = note == null ? "" : note;
        }

        /** What it is, or null if its kind is no longer registered. */
        public Kind kind() {
            return Scrolls.kind(key);
        }
    }

    /** A pouch changed (a scroll in, read, dropped, or the pouch emptied): its keys, oldest first. */
    @FunctionalInterface
    public interface Listener {
        void changed(Player player, List<String> pouch);
    }

    private static final Map<String, Kind> KINDS = new LinkedHashMap<>();
    private static final Map<String, Pouch> POUCHES = new LinkedHashMap<>();

    private static final String SAVED = "circle_of_inevitability_scrolls";
    private static final String LAST_CAST = "circle_of_inevitability_scrolls_last";
    /** Between the scrolls of a pouch, and between a scroll's key and its note. */
    private static final String BETWEEN = ",";
    private static final String NOTE = "|";

    /** The pouch every player carries: the plain calls (add, takeOldest, pouch...) work on it. */
    public static final Pouch DEFAULT = new Pouch("", SAVED);

    private Scrolls() {}

    // =========================
    // Kinds
    // =========================

    /** Registers a kind of scroll (call it once, in a static block). Registering a key again replaces it. */
    public static Kind register(String key, String name, int cost, Spell spell) {
        if (key.contains(BETWEEN) || key.contains(NOTE)) {
            throw new IllegalArgumentException("Scrolls: a key may not hold a comma or '|': " + key);
        }
        Kind kind = new Kind(key, name, cost, spell);
        KINDS.put(key, kind);
        return kind;
    }

    /** The kind with this key, or null. */
    public static Kind kind(String key) {
        return key == null ? null : KINDS.get(key);
    }

    /** Listens to the plain pouch (Scrolls.DEFAULT). A named pouch has its own: pouch.addListener. */
    public static void addListener(Listener listener) {
        DEFAULT.addListener(listener);
    }

    // =========================
    // The last spell cast by hand (what an Inscribe would write)
    // =========================

    /** A Scrollable spell was just cast by hand: it is what this player cast last. */
    public static void cast(LivingEntity player, String key) {
        if (KINDS.containsKey(key)) player.getPersistentData().putString(LAST_CAST, key);
    }

    /** The kind this player cast last by hand, or null. */
    public static Kind lastCast(Player player) {
        return kind(player.getPersistentData().getStringOr(LAST_CAST, ""));
    }

    // =========================
    // The plain pouch (Scrolls.DEFAULT)
    // =========================

    /** The keys in the pouch, oldest first (a copy). Keys no longer registered are left out. */
    public static List<String> pouch(Player player) {
        return DEFAULT.keys(player);
    }

    public static int size(Player player) {
        return DEFAULT.size(player);
    }

    public static boolean isFull(Player player, int capacity) {
        return DEFAULT.isFull(player, capacity);
    }

    /**
     * A scroll into the pouch, newest last. A full pouch drops its oldest first: that key is returned (null when
     * nothing fell out). A pouch fuller than 'capacity' (it was made smaller) drops until it fits.
     */
    public static String add(Player player, String key, int capacity) {
        Entry dropped = DEFAULT.add(player, key, "", capacity);
        return dropped == null ? null : dropped.key();
    }

    /** The oldest scroll out of the pouch (null when it is empty). */
    public static String takeOldest(Player player) {
        Entry oldest = DEFAULT.takeOldest(player);
        return oldest == null ? null : oldest.key();
    }

    /** A scroll that was taken but not used goes back in front, as the oldest. */
    public static void putBack(Player player, String key) {
        DEFAULT.putBack(player, new Entry(key, ""));
    }

    /** Everything in the pouch is gone. */
    public static void clear(Player player) {
        DEFAULT.clear(player);
    }

    /** Tells the listeners again what is in the pouch (after a relog, when its pictures were lost). */
    public static void show(Player player) {
        DEFAULT.show(player);
    }

    // =========================
    // Pouches of their own
    // =========================

    /** The pouch with this name (made the first time it is asked for). Names are lowercase, without commas or '|'. */
    public static Pouch pouch(String name) {
        if (name == null || name.isEmpty() || name.contains(BETWEEN) || name.contains(NOTE)) {
            throw new IllegalArgumentException("Scrolls: a pouch needs a name without commas or '|': " + name);
        }
        return POUCHES.computeIfAbsent(name, n -> new Pouch(n, SAVED + "_" + n));
    }

    /** A pouch of scrolls carried by a player: saved with them, burnt on death. */
    public static final class Pouch {
        private final String name;
        private final String saveKey;
        private final List<Listener> listeners = new ArrayList<>();

        private Pouch(String name, String saveKey) {
            this.name = name;
            this.saveKey = saveKey;
        }

        /** Its name ("" for the plain pouch). */
        public String name() {
            return name;
        }

        /** What is in it, oldest first (a copy). Scrolls whose kind is no longer registered are left out. */
        public List<Entry> entries(Player player) {
            String saved = player.getPersistentData().getStringOr(saveKey, "");
            List<Entry> entries = new ArrayList<>();
            if (saved.isEmpty()) return entries;
            for (String one : saved.split(BETWEEN)) {
                int cut = one.indexOf(NOTE);
                String key = cut < 0 ? one : one.substring(0, cut);
                if (KINDS.containsKey(key)) entries.add(new Entry(key, cut < 0 ? "" : one.substring(cut + 1)));
            }
            return entries;
        }

        /** The keys in it, oldest first (a copy). */
        public List<String> keys(Player player) {
            List<String> keys = new ArrayList<>();
            for (Entry entry : entries(player)) keys.add(entry.key());
            return keys;
        }

        public int size(Player player) {
            return entries(player).size();
        }

        public boolean isFull(Player player, int capacity) {
            return size(player) >= capacity;
        }

        /** How many scrolls of this kind are in it. */
        public int count(Player player, String key) {
            int count = 0;
            for (Entry entry : entries(player)) {
                if (entry.key().equals(key)) count++;
            }
            return count;
        }

        /**
         * A scroll in, newest last, with the keeper's note ("" or null for none). A full pouch drops its oldest first:
         * that scroll is returned (null when nothing fell out, or when the key is not a registered kind).
         */
        public Entry add(Player player, String key, String note, int capacity) {
            if (!KINDS.containsKey(key) || capacity <= 0) return null;
            String written = note == null ? "" : note;
            if (written.contains(BETWEEN) || written.contains(NOTE)) {
                throw new IllegalArgumentException("Scrolls: a note may not hold a comma or '|': " + written);
            }
            List<Entry> entries = entries(player);
            Entry dropped = null;
            while (entries.size() >= capacity) dropped = entries.remove(0);
            entries.add(new Entry(key, written));
            save(player, entries);
            return dropped;
        }

        /** The oldest scroll of this kind out of the pouch, or null when there is none. */
        public Entry take(Player player, String key) {
            List<Entry> entries = entries(player);
            for (int i = 0; i < entries.size(); i++) {
                if (!entries.get(i).key().equals(key)) continue;
                Entry taken = entries.remove(i);
                save(player, entries);
                return taken;
            }
            return null;
        }

        /** The oldest scroll out of the pouch, or null when it is empty. */
        public Entry takeOldest(Player player) {
            List<Entry> entries = entries(player);
            if (entries.isEmpty()) return null;
            Entry oldest = entries.remove(0);
            save(player, entries);
            return oldest;
        }

        /** A scroll that was taken but not used goes back in front, as the oldest. */
        public void putBack(Player player, Entry entry) {
            if (entry == null || !KINDS.containsKey(entry.key())) return;
            List<Entry> entries = entries(player);
            entries.add(0, entry);
            save(player, entries);
        }

        /** Everything in it is gone. */
        public void clear(Player player) {
            if (player.getPersistentData().getStringOr(saveKey, "").isEmpty()) return;
            save(player, Collections.emptyList());
        }

        /** Tells its listeners again what is in it (after a relog or a death, when its pictures were lost). */
        public void show(Player player) {
            List<String> keys = keys(player);
            for (Listener listener : listeners) listener.changed(player, keys);
        }

        /** Runs whenever this pouch changes. Once, in a static block. */
        public void addListener(Listener listener) {
            listeners.add(listener);
        }

        private void save(Player player, List<Entry> entries) {
            if (entries.isEmpty()) {
                player.getPersistentData().remove(saveKey);
            } else {
                StringBuilder saved = new StringBuilder();
                for (Entry entry : entries) {
                    if (!saved.isEmpty()) saved.append(BETWEEN);
                    saved.append(entry.key());
                    if (!entry.note().isEmpty()) saved.append(NOTE).append(entry.note());
                }
                player.getPersistentData().putString(saveKey, saved.toString());
            }
            List<String> keys = new ArrayList<>();
            for (Entry entry : entries) keys.add(entry.key());
            List<String> copy = List.copyOf(keys);
            for (Listener listener : listeners) listener.changed(player, copy);
        }
    }

    private static void showAll(Player player) {
        DEFAULT.show(player);
        for (Pouch pouch : POUCHES.values()) pouch.show(player);
    }

    // a new body after death starts with empty pouches (the persistent data is not carried over); say so
    @SubscribeEvent
    public static void onScrollsRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) showAll(player);
    }

    // the pictures of what is carried were lost with the old connection: show them again
    @SubscribeEvent
    public static void onScrollsLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            for (Pouch pouch : POUCHES.values()) pouch.show(player);
        }
    }
}
