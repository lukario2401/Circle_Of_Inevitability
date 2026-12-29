package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.particles.fx.ModelFx;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The models of the new Black Emperor Pathway, made by tools/model_gen/black_emperor_pathway (docs/pathways/black_emperor/MODELS.md).
 * The generator writes black_emperor_models.txt beside them, so what is added there is known here without touching Java.
 *
 *   ParticleShapes.model(sl, BlackEmperorModels.of("throne").lifetime(40), at, yaw, 0f, 0f);
 *
 * of(name) already has the right .frames(n), and .smooth() where the frames can glide; which frame shows is up to the keys.
 * Sizes are as built: scale 1, pivot (8, 0, 8), front at -Z.
 *
 * A Together is several models played over each other: the baboon, its crown and its nine arms are models of their own, so that
 * every arm can have its own task. together("prince_throne") says which parts, in which frame, and how large.
 */
public final class BlackEmperorModels {

    private static final String CATALOG = "/assets/" + CircleOfInevitability.MOD_ID + "/black_emperor_models.txt";
    private static final String FOLDER = "black_emperor/";

    /** The frames of an arm (duke_arm_1 to duke_arm_9). */
    public static final int ARM_HANGS = 0, ARM_RAISED = 1, ARM_STRIKES = 2, ARM_GUARDS = 3, ARM_GRIPS = 4, ARM_LIMP = 5;

    /** One model: its name, where it lies, how many frames, and how much room it takes in blocks (bottom: its lowest point from the pivot). */
    public record Entry(String name, String shelf, int frames, boolean smooth, float width, float height, float depth, float bottom) {
        public ModelFx fx() {
            ModelFx fx = ModelFx.of(FOLDER + shelf + "/" + name).frames(frames);
            return smooth ? fx.smooth() : fx;
        }
    }

    /** One model of a Together, and the frame it stands in. */
    public record Part(Entry entry, int frame) {
        public ModelFx fx() {
            return entry.fx().key(0, ModelFx.pose().frame(frame));
        }
    }

    /** Models that belong over each other: the same place, turn and scale. */
    public record Together(String name, float scale, List<Part> parts) {}

    private static final Map<String, Entry> ALL = new LinkedHashMap<>();
    private static final Map<String, Together> SETS = new LinkedHashMap<>();

    static {
        read();
    }

    private BlackEmperorModels() {}

    public static Collection<Entry> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static Collection<Together> sets() {
        return Collections.unmodifiableCollection(SETS.values());
    }

    /** null when there is none of that name. */
    public static Entry entry(String name) {
        return ALL.get(name);
    }

    /** null when there is none of that name. */
    public static Together together(String name) {
        return SETS.get(name);
    }

    public static ModelFx of(String name) {
        Entry entry = ALL.get(name);
        if (entry == null) throw new IllegalArgumentException("No Black Emperor model called " + name);
        return entry.fx();
    }

    private static void read() {
        try (InputStream in = BlackEmperorModels.class.getResourceAsStream(CATALOG)) {
            if (in == null) throw new IOException("not found");
            BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.trim().split(" ");
                if (p[0].equals("set")) SETS.put(p[1], set(p));                            // they stand after every model
                else ALL.put(p[0], new Entry(p[0], p[1], Integer.parseInt(p[2]), p[3].equals("1"),
                        Float.parseFloat(p[4]), Float.parseFloat(p[5]), Float.parseFloat(p[6]), Float.parseFloat(p[7])));
            }
        } catch (IOException | RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Could not read {}: {}", CATALOG, e.toString());
        }
    }

    private static Together set(String[] p) {
        List<Part> parts = new ArrayList<>();
        for (int i = 3; i < p.length; i++) {
            String[] part = p[i].split(":");
            Entry entry = ALL.get(part[0]);
            if (entry == null) throw new IllegalArgumentException("No model called " + part[0] + " for the set " + p[1]);
            parts.add(new Part(entry, Integer.parseInt(part[1])));
        }
        return new Together(p[1], Float.parseFloat(p[2]), List.copyOf(parts));
    }
}
