package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.ReplicationFx.Page;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.MobTricks;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The book of a Scribe: every power it has written down, page by page. Saved with the player, and kept through death.
 *
 * What a page holds is an id: a power out of AbilityCatalog ("wheel/fool_x/y", "key/Sun/2/false"), what a creature does
 * ("creature/minecraft:ghast", see Deeds) or a state ("state/blaze", see States). The Sequence of the power decides the colour of its page, and
 * the colour how many there may be, and how strong it is when it is read.
 *
 *   Book.what("creature/minecraft:ghast")            // its name, icon, Sequence and price; null when there is no such thing any more
 *   Book.leaves(player)      Book.add(player, what, 7)      Book.tear(player, id)
 *   Book.strength(Page.YELLOW, 5)                    // how strong a yellow page is when a Sequence 5 reads it
 */
public final class Book {

    /** One thing that can be written down. 'price': what it costs its owner. */
    public record What(String id, String name, String icon, int sequence, int price, Casts.@Nullable Cast cast) {
        Page colour() { return id.startsWith(STATE) ? Page.BROWN : id.startsWith(MobTricks.PREFIX) ? sequence <= 4 ? Page.BROWN : Page.WHITE : Book.colour(sequence); }
    }

    /** One page: what it holds, how strong its owner was, and how often it has been read. */
    public record Leaf(String what, int as, int read) {}

    static final String STATE = "state/";
    private static final String TAG = "door_book", FAILS = "door_ink", SEEN = "door_seen", READ = "door_read", FELT = "door_felt";

    private static final Map<Page, GrowthList.Numbers> MOST = new EnumMap<>(Map.of(
            Page.WHITE, GrowthList.from(6, 20, 24, 30, 36, 44, 52, 60),
            Page.YELLOW, GrowthList.from(6, 8, 10, 14, 18, 24, 30, 36),
            Page.BROWN, GrowthList.from(6, 1, 4, 8, 12, 16, 20, 24),
            Page.BLACK, GrowthList.from(6, 0, 0, 2, 4, 6, 9, 12)));
    /** How often the ink holds, for powers of 9 to 6, then 5, 4, 3, 2, 1 and 0. The rows are the Sequences 6, 5, 4 and 3; from 2 on it always does. */
    static final int[][] INK = {{100, 70, 10, 4, 1, 1, 0}, {100, 100, 50, 25, 5, 2, 1}, {100, 100, 100, 70, 40, 25, 10}, {100, 100, 100, 100, 60, 40, 20}};
    private static final float[] BLACK = {.90f, .70f, .60f, .45f, .35f};
    static final int WRITES = 6, DIGESTED = 100, HARDER = 5;

    private static final Map<String, What> KNOWN = new HashMap<>();
    private static Map<String, AbilityCatalog.Power> powers = Map.of();

    private Book() {}

    // ---------- what there is ----------

    public static @Nullable What what(String id) {
        What known = KNOWN.get(id);
        if (known != null) return known;
        What found = id.startsWith(STATE) ? States.what(id.substring(STATE.length())) : id.startsWith(MobTricks.PREFIX) ? Deeds.what(id) : power(id);
        if (found != null) KNOWN.put(id, found);
        return found;
    }

    private static @Nullable What power(String id) {
        if (powers.isEmpty()) powers = AbilityCatalog.all();
        AbilityCatalog.Power one = powers.get(id);
        if (one == null || !one.cast().copyable()) return null;
        return new What(id, AbilityCatalog.shortName(one), one.icon(), one.sequence(), price(one), one.cast());
    }

    /** Whose power it is: "Sun". Empty for creatures and states. */
    static String pathway(What what) { return what.cast == null ? "" : what.cast.pathway(); }

    private static int price(AbilityCatalog.Power one) {
        return one.cast().entry() != null ? one.cast().entry().cost() : Math.round(Beyonder.maxSpirituality(one.sequence()) / 45);       // a key says its price only when it is pressed
    }

    static Page colour(int sequence) { return sequence >= 7 ? Page.WHITE : sequence >= 5 ? Page.YELLOW : sequence >= 3 ? Page.BROWN : Page.BLACK; }

    /** How strong what a page holds is, compared with the original. */
    public static float strength(Page page, int reader) {
        return switch (page) {
            case WHITE -> .9f;
            case YELLOW -> .65f;
            case BROWN -> reader <= 5 ? .9f : .5f;
            case BLACK -> BLACK[Math.clamp(reader, 0, 4)];
        };
    }

    static String says(Page page) {
        return switch (page) {
            case WHITE -> "What ordinary creatures do, and powers of Sequence 9 to 7. 90% as strong as the original.";
            case YELLOW -> "Powers of Sequence 6 and 5. 65% as strong as the original.";
            case BROWN -> "Powers of Sequence 4 and 3, states, and what the Warden, the Wither and the Dragon do. 50% as strong, from Sequence 5 on 90%.";
            case BLACK -> "Powers of Sequence 2 to 0. 35% as strong at Sequence 4, then 45, 60, 70 and 90%.";
        };
    }

    static String holdsHowMany(Page page) {
        List<String> out = new ArrayList<>();
        for (int sequence = WRITES; sequence >= 0; sequence--) out.add(String.valueOf(MOST.get(page).intAt(sequence)));
        return String.join(", ", out);
    }

    // ---------- the pages ----------

    public static List<Leaf> leaves(Player player) {
        List<Leaf> out = new ArrayList<>();
        for (var one : Kept.of(player).getListOrEmpty(TAG)) if (one instanceof CompoundTag tag) out.add(new Leaf(PathwayNames.migrateId(tag.getStringOr("what", "")), tag.getIntOr("as", 9), tag.getIntOr("read", 0)));
        return out;
    }

    private static void keep(Player player, List<Leaf> leaves) {
        ListTag list = new ListTag();
        for (Leaf one : leaves) {
            CompoundTag tag = new CompoundTag();
            tag.putString("what", one.what);
            tag.putInt("as", one.as);
            tag.putInt("read", one.read);
            list.add(tag);
        }
        Kept.of(player).put(TAG, list);
    }

    static int many(Player player, Page colour) { return (int) leaves(player).stream().filter(one -> what(one.what) instanceof What what && what.colour() == colour).count(); }

    static int most(Player player, Page colour) {
        int sequence = DoorPathway.sequenceOf(player);
        if (sequence > WRITES) return 0;
        return MOST.get(colour).intAt(sequence) + (colour == Page.BROWN && sequence == WRITES && SoulCore.getDigestion(player) >= DIGESTED ? 1 : 0);
    }

    static boolean hasRoom(Player player, Page colour) { return many(player, colour) < most(player, colour); }

    static boolean add(Player player, What what, int as) {
        if (!hasRoom(player, what.colour())) return false;
        List<Leaf> all = leaves(player);
        all.add(new Leaf(what.id, as, 0));
        keep(player, all);
        if (player instanceof ServerPlayer writer) net.lukario.circleofinevitability.advancing.Acting.first(writer, "new_page", what.id);
        return true;
    }

    static @Nullable Leaf next(Player player, String what) {
        Leaf best = null;                                                                   // the one that has been read most goes first
        for (Leaf one : leaves(player)) if (one.what.equals(what) && (best == null || one.read > best.read)) best = one;
        return best;
    }

    /** This page has been read once more. True: it burns. */
    static boolean read(Player player, Leaf leaf) {
        int sequence = DoorPathway.sequenceOf(player), times = sequence == 0 ? Integer.MAX_VALUE : sequence <= 2 ? 3 : 1;
        List<Leaf> all = leaves(player);
        int at = all.indexOf(leaf);
        if (at < 0) return false;
        boolean burns = leaf.read + 1 >= times;
        if (burns) all.remove(at);
        else all.set(at, new Leaf(leaf.what, leaf.as, sequence == 0 ? 0 : leaf.read + 1));
        keep(player, all);
        return burns;
    }

    static boolean tear(Player player, String what) {
        List<Leaf> all = leaves(player);
        Leaf one = next(player, what);
        boolean gone = one != null && all.remove(one);
        if (gone) keep(player, all);
        return gone;
    }

    // ---------- the ink ----------

    /** How often this writer's ink holds a power of this Sequence, in points of a hundred. */
    static int ink(Player player, What what) {
        int sequence = DoorPathway.sequenceOf(player);
        if (sequence <= 2) return 100;
        if (sequence > WRITES) return 0;
        int base = INK[WRITES - sequence][Math.clamp(WRITES - what.sequence, 0, 6)];
        return base == 0 ? 0 : Math.min(100, base + HARDER * Kept.count(player, FAILS, what.id));
    }

    static boolean holds(Player player, What what) {
        if (player.getRandom().nextInt(100) < ink(player, what)) return true;
        Kept.count(player, FAILS, what.id, 1);
        return false;
    }

    // ---------- what one understands ----------

    static void seen(Player player, String what) { Kept.count(player, SEEN, what, 1); }

    static void wasRead(Player player, String what) { Kept.count(player, READ, what, 1); }

    static void felt(Player player, String what) { Kept.count(player, FELT, what, 1); }

    /** Seen five times (three at 1, once at 0), read three times, or felt twice on one's own skin. */
    static boolean understands(Player player, String what) {
        int sequence = DoorPathway.sequenceOf(player), enough = sequence == 0 ? 1 : sequence == 1 ? 3 : 5;
        return Kept.count(player, SEEN, what) >= enough || Kept.count(player, READ, what) >= 3 || Kept.count(player, FELT, what) >= 2;
    }

    static List<What> understood(Player player) {
        Set<String> ids = new LinkedHashSet<>();
        for (String list : List.of(SEEN, READ, FELT)) ids.addAll(Kept.of(player).getCompoundOrEmpty(list).keySet());
        List<What> out = new ArrayList<>();
        for (String id : ids) if (!id.startsWith(STATE) && understands(player, id) && what(id) instanceof What what) out.add(what);
        out.sort(Comparator.comparingInt(What::sequence).thenComparing(What::name));
        return out;
    }
}
