package net.lukario.circleofinevitability.item.spirit_forge.station;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The shape a billet is hammered into: a file in data/NAMESPACE/circle_of_inevitability/forge_outline/, sent to the players' games.
 *   { "weapon": "spirit_sword", "levels": [ { "from_sequence": 9, "rows": ["...2....", "22233321", ...] }, ... ] }
 * A digit is how thick the metal should be there, a dot is none. The weapon lies along the columns, its tip on the right; 16 columns
 * and 10 rows at most. A billet gets the level with the smallest from_sequence that is not below its own Sequence. What the
 * smith starts with and how many strikes they have follows from it (HammerGame).
 *
 * @param weapon its item id, without the mod's name
 */
public record Outline(String weapon, List<Detail> levels) {

    public static final int MOST_COLUMNS = 16, MOST_ROWS = 10;
    public static final ResourceKey<Registry<Outline>> REGISTRY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "forge_outline"));

    /** One drawing of it, for billets of this Sequence and stronger ones. */
    public record Detail(int fromSequence, List<String> rows) {
        private static final Codec<Detail> RAW = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 9).fieldOf("from_sequence").forGetter(Detail::fromSequence),
                Codec.STRING.listOf().fieldOf("rows").forGetter(Detail::rows)
        ).apply(i, Detail::new));
        public static final Codec<Detail> CODEC = RAW.validate(Detail::checked);

        private static DataResult<Detail> checked(Detail detail) {
            if (detail.rows.isEmpty() || detail.rows.size() > MOST_ROWS) return DataResult.error(() -> "An outline has 1 to " + MOST_ROWS + " rows");
            int columns = detail.rows.get(0).length(), metal = 0;
            for (String row : detail.rows) {
                if (row.length() != columns || columns < 1 || columns > MOST_COLUMNS || !row.matches("[0-9.]+"))
                    return DataResult.error(() -> "Rows of an outline are equally long, at most " + MOST_COLUMNS + " digits and dots: " + row);
                for (char one : row.toCharArray()) metal += one == '.' ? 0 : one - '0';
            }
            return metal > 0 ? DataResult.success(detail) : DataResult.error(() -> "An outline without metal");
        }

        public int columns() { return rows.get(0).length(); }
        /** How thick each cell should be, row after row. */
        public int[] wanted() {
            int[] cells = new int[columns() * rows.size()];
            for (int i = 0; i < cells.length; i++) {
                char one = rows.get(i / columns()).charAt(i % columns());
                cells[i] = one == '.' ? 0 : one - '0';
            }
            return cells;
        }
    }

    public static final Codec<Outline> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("weapon").forGetter(Outline::weapon),
            Detail.CODEC.listOf().fieldOf("levels").forGetter(Outline::levels)
    ).apply(i, Outline::new));

    /** The drawing for a billet of that Sequence; the roughest when none fits, null when there are none at all. */
    public @Nullable Detail of(int sequence) {
        Detail best = null, roughest = null;
        for (Detail detail : levels) {
            if (roughest == null || detail.fromSequence > roughest.fromSequence) roughest = detail;
            if (detail.fromSequence >= sequence && (best == null || detail.fromSequence < best.fromSequence)) best = detail;
        }
        return best == null ? roughest : best;
    }

    /** Server and client. Null: nobody has drawn this weapon. */
    public static @Nullable Detail of(Level level, String weapon, int sequence) {
        if (weapon.isEmpty()) return null;
        for (Outline outline : level.registryAccess().lookupOrThrow(REGISTRY)) if (outline.weapon.equals(weapon)) return outline.of(sequence);
        return null;
    }

    private static final Map<List<String>, Integer> PARS = new ConcurrentHashMap<>();

    /** HammerGame.par, worked out once for each drawing. */
    public static int par(Detail detail) { return PARS.computeIfAbsent(detail.rows, rows -> HammerGame.par(detail.wanted(), detail.columns())); }
}
