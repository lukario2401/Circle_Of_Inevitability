package net.lukario.circleofinevitability.item.spirit_forge.station;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The piece on its way through the four steps: the data component "spirit_billet" of the item spirit_billet.
 *
 * @param sequence      of its ingot, 9 .. 0
 * @param type          item id of the weapon it becomes ("spirit_sword"), "" until it is chosen at the anvil
 * @param heat          0 to 1, at game time heatAt; it halves every halfLife ticks (heatNow)
 * @param cells         thickness of each cell while it is being hammered, row after row; empty before the first strike and after the last
 * @param smelt         scores of the steps done so far, 0 to 1
 * @param quenchFlaw    taken off the quench score for good: a quench was given up half way
 * @param wrongRunes    runes that were wrong so far; they stay on the blade
 * @param temperPathway of the Beyonder Characteristic it was quenched with, "" for none
 */
public record Billet(int sequence, String type, Stage stage, float heat, long heatAt, float halfLife, List<Integer> cells, int strikes, int coldStrikes,
                     float smelt, float hammer, float quench, float quenchFlaw, int wrongRunes, String temperPathway, int temperSequence) {

    public enum Stage {
        SMELTED("smelted"), HAMMERED("hammered"), QUENCHED("quenched");

        private final String id;
        Stage(String id) { this.id = id; }
        public String id() { return id; }
        static Stage byId(String id) {
            for (Stage stage : values()) if (stage.id.equals(id)) return stage;
            return SMELTED;
        }
    }

    public static final Codec<Billet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 9).fieldOf("sequence").forGetter(Billet::sequence),
            Codec.STRING.optionalFieldOf("type", "").forGetter(Billet::type),
            Codec.STRING.xmap(Stage::byId, Stage::id).optionalFieldOf("stage", Stage.SMELTED).forGetter(Billet::stage),
            Codec.FLOAT.optionalFieldOf("heat", 0f).forGetter(Billet::heat),
            Codec.LONG.optionalFieldOf("heat_at", 0L).forGetter(Billet::heatAt),
            Codec.FLOAT.optionalFieldOf("half_life", ForgeTuning.HALF_LIFE_CARRIED).forGetter(Billet::halfLife),
            Codec.INT.listOf().optionalFieldOf("cells", List.of()).forGetter(Billet::cells),
            Codec.INT.optionalFieldOf("strikes", 0).forGetter(Billet::strikes),
            Codec.INT.optionalFieldOf("cold_strikes", 0).forGetter(Billet::coldStrikes),
            Codec.FLOAT.optionalFieldOf("smelt", 0f).forGetter(Billet::smelt),
            Codec.FLOAT.optionalFieldOf("hammer", 0f).forGetter(Billet::hammer),
            Codec.FLOAT.optionalFieldOf("quench", 0f).forGetter(Billet::quench),
            Codec.FLOAT.optionalFieldOf("quench_flaw", 0f).forGetter(Billet::quenchFlaw),
            Codec.INT.optionalFieldOf("wrong_runes", 0).forGetter(Billet::wrongRunes),
            Codec.STRING.optionalFieldOf("temper_pathway", "").forGetter(Billet::temperPathway),
            Codec.INT.optionalFieldOf("temper_sequence", 9).forGetter(Billet::temperSequence)
    ).apply(instance, Billet::new));

    public static final StreamCodec<FriendlyByteBuf, Billet> STREAM_CODEC = StreamCodec.of(Billet::write, Billet::read);

    private static void write(FriendlyByteBuf buf, Billet billet) {
        buf.writeVarInt(billet.sequence);
        buf.writeUtf(billet.type);
        buf.writeUtf(billet.stage.id());
        buf.writeFloat(billet.heat);
        buf.writeLong(billet.heatAt);
        buf.writeFloat(billet.halfLife);
        buf.writeVarInt(billet.cells.size());
        for (int cell : billet.cells) buf.writeVarInt(cell);
        buf.writeVarInt(billet.strikes);
        buf.writeVarInt(billet.coldStrikes);
        buf.writeFloat(billet.smelt);
        buf.writeFloat(billet.hammer);
        buf.writeFloat(billet.quench);
        buf.writeFloat(billet.quenchFlaw);
        buf.writeVarInt(billet.wrongRunes);
        buf.writeUtf(billet.temperPathway);
        buf.writeVarInt(billet.temperSequence);
    }

    private static Billet read(FriendlyByteBuf buf) {
        int sequence = buf.readVarInt();
        String type = buf.readUtf();
        Stage stage = Stage.byId(buf.readUtf());
        float heat = buf.readFloat();
        long heatAt = buf.readLong();
        float halfLife = buf.readFloat();
        int many = Math.min(1024, buf.readVarInt());
        List<Integer> cells = new ArrayList<>(many);
        for (int i = 0; i < many; i++) cells.add(buf.readVarInt());
        return new Billet(sequence, type, stage, heat, heatAt, halfLife, List.copyOf(cells), buf.readVarInt(), buf.readVarInt(), buf.readFloat(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt(), buf.readUtf(), buf.readVarInt());
    }

    // ---- making and reading

    /** What leaves the crucible: white hot, no weapon yet. */
    public static Billet smelted(int sequence, float score, long time) {
        return new Billet(sequence, "", Stage.SMELTED, 1, time, ForgeTuning.HALF_LIFE_CARRIED, List.of(), 0, 0, score, 0, 0, 0, 0, "", 9);
    }

    /** What lies on that stack, or null when it is no billet. */
    public static @Nullable Billet of(ItemStack stack) { return stack.isEmpty() ? null : stack.get(ModDataComponents.SPIRIT_BILLET.get()); }
    public ItemStack stack() { return on(new ItemStack(ForgeStations.BILLET.get())); }
    /** Writes it on the stack and gives the stack back. */
    public ItemStack on(ItemStack stack) {
        stack.set(ModDataComponents.SPIRIT_BILLET.get(), this);
        paint(stack, Glow.of(heat));
        return stack;
    }
    /** Its picture: in custom_model_data, number 0 is where its glow begins and colour 0 the colour of it (items/spirit_billet.json). */
    static void paint(ItemStack stack, Glow glow) {
        float now = switch (glow) { case WHITE -> ForgeTuning.WHITE; case ORANGE -> ForgeTuning.ORANGE; case RED -> ForgeTuning.RED; case DARK -> 0; };
        CustomModelData was = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (was != null && was.floats().size() == 1 && was.floats().get(0) == now) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(now), List.of(), List.of(), List.of(glow.colour())));
    }

    public float heatNow(long time) { return Glow.cooled(heat, time - heatAt, halfLife); }
    public Glow glow(long time) { return Glow.of(heatNow(time)); }

    // ---- the next state of it

    /** As hot as this from now on, cooling at that pace. */
    public Billet heated(float now, long time, float halfLife) {
        return new Billet(sequence, type, stage, now, time, halfLife, cells, strikes, coldStrikes, smelt, hammer, quench, quenchFlaw, wrongRunes, temperPathway, temperSequence);
    }
    /** The same heat, another pace of cooling (carried, on the anvil). */
    public Billet coolingBy(float halfLife, long time) { return heated(heatNow(time), time, halfLife); }
    public Billet become(String weapon) {
        return new Billet(sequence, weapon, stage, heat, heatAt, halfLife, List.of(), 0, coldStrikes, smelt, hammer, quench, quenchFlaw, wrongRunes, temperPathway, temperSequence);
    }
    public Billet struck(List<Integer> now) {
        return new Billet(sequence, type, stage, heat, heatAt, halfLife, now, strikes + 1, coldStrikes, smelt, hammer, quench, quenchFlaw, wrongRunes, temperPathway, temperSequence);
    }
    public Billet struckCold() {
        return new Billet(sequence, type, stage, heat, heatAt, halfLife, cells, strikes, coldStrikes + 1, smelt, hammer, quench, quenchFlaw, wrongRunes, temperPathway, temperSequence);
    }
    public Billet hammered(float score) {
        return new Billet(sequence, type, Stage.HAMMERED, heat, heatAt, halfLife, List.of(), strikes, coldStrikes, smelt, score, quench, quenchFlaw, wrongRunes, temperPathway, temperSequence);
    }
    /** A quench that was given up: cold again, and never perfect any more. */
    public Billet flawed(float flaw, long time) {
        return new Billet(sequence, type, stage, 0, time, halfLife, cells, strikes, coldStrikes, smelt, hammer, quench, Math.min(1, quenchFlaw + flaw), wrongRunes, temperPathway, temperSequence);
    }
    public Billet quenched(float score, String pathway, int itsSequence, long time) {
        return new Billet(sequence, type, Stage.QUENCHED, 0, time, halfLife, cells, strikes, coldStrikes, smelt, hammer, ForgeTuning.clamp(score - quenchFlaw), quenchFlaw, wrongRunes, pathway, itsSequence);
    }
    public Billet wrongRune() {
        return new Billet(sequence, type, stage, heat, heatAt, halfLife, cells, strikes, coldStrikes, smelt, hammer, quench, quenchFlaw, wrongRunes + 1, temperPathway, temperSequence);
    }
}
