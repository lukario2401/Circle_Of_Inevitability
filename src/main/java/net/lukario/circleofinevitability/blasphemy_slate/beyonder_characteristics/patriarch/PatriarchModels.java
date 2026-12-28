package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.particles.fx.ModelFx;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The models of the Patriarch Pathway (the Mother Tree of Desire), made by tools/model_gen/patriarch.
 * The generator writes patriarch_models.txt beside them, so what is added there is known here without touching Java.
 *
 *   ParticleShapes.model(sl, PatriarchModels.of("coin").lifetime(40), at, yaw, 0f, 0f);
 *
 * of(name) already has the right .frames(n), and .smooth() where the frames can glide; which frame shows is up to the keys.
 * Sizes are as built: scale 1, pivot (8, 0, 8), front at -Z. What is worn (role_..._head, role_..._body) is made for a
 * player at .scale(.9375f): the head pieces with modelOnHead(..., 0, ...), the body pieces with modelOnTurning.
 */
public final class PatriarchModels {

    private static final String CATALOG = "/assets/" + CircleOfInevitability.MOD_ID + "/patriarch_models.txt";

    /** One model: its name, where it lies, how many frames, and how much room it takes in blocks (bottom: its lowest point from the pivot). */
    public record Entry(String name, String shelf, int frames, boolean smooth, float width, float height, float depth, float bottom) {
        public ModelFx fx() {
            ModelFx fx = ModelFx.of("patriarch/" + shelf + "/" + name).frames(frames);
            return smooth ? fx.smooth() : fx;
        }
    }

    private static final Map<String, Entry> ALL = read();

    private PatriarchModels() {}

    public static Collection<Entry> all() {
        return ALL.values();
    }

    /** null when there is none of that name. */
    public static Entry entry(String name) {
        return ALL.get(name);
    }

    public static ModelFx of(String name) {
        Entry entry = ALL.get(name);
        if (entry == null) throw new IllegalArgumentException("No Patriarch model called " + name);
        return entry.fx();
    }

    private static Map<String, Entry> read() {
        Map<String, Entry> all = new LinkedHashMap<>();
        try (InputStream in = PatriarchModels.class.getResourceAsStream(CATALOG)) {
            if (in == null) throw new IOException("not found");
            BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.trim().split(" ");
                all.put(p[0], new Entry(p[0], p[1], Integer.parseInt(p[2]), p[3].equals("1"),
                        Float.parseFloat(p[4]), Float.parseFloat(p[5]), Float.parseFloat(p[6]), Float.parseFloat(p[7])));
            }
        } catch (IOException | RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Could not read {}: {}", CATALOG, e.toString());
        }
        return Collections.unmodifiableMap(all);
    }
}
