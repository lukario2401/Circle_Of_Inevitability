package net.lukario.circleofinevitability.particles.fx;

import net.lukario.circleofinevitability.CircleOfInevitability;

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
 * All the models of one Pathway (or of anything else) that a generator in tools/model_gen made, read from the catalogue the generator
 * writes beside them: assets/circle_of_inevitability/&lt;name&gt;_models.txt. What is added to the generator is known here without touching Java.
 * <pre>
 * public static final ModelShelf SHELF = ModelShelf.read("door_pathway");
 *
 * SHELF.run("slam", 16)                      // every frame once, first to last, in 16 ticks
 * SHELF.back("slam", 16)                     // ...last to first
 * SHELF.still("star_key", 3, 60)             // one frame, for 60 ticks
 * SHELF.living("crystal_ball", 100, 5)       // stirs on its own: there and back through its frames, 5 ticks a step
 * SHELF.turning("planet_ember", 100, 6)      // ...always onward (wheels, planets, needles)
 * SHELF.opens("peephole", 6, 100)            // opens in 6 ticks, stays, shuts again in the last 6 of 100
 * SHELF.comes("cage_wall", 8, 200)           // builds itself up in 8 ticks and stays at its last frame
 * SHELF.of("anything")                       // only the model, with its frames and its look: the keys are yours
 * SHELF.set("form_1_whole")                  // several models over each other: parts(), each with its frame
 * </pre>
 * Every one of them is a {@link ModelFx}, so .scale(2), .tag(..), .key(..) go on from there. The look (glowing, see-through) comes from the
 * catalogue. Sizes are as built: 16 units are a block, pivot (8, 0, 8), front at -Z. Show them with {@link Eyes}; see them in the game
 * with a {@link FxGallery}.
 *
 * The catalogue: "name shelf frames smooth(0/1) width height depth bottom look" a line (blocks; look: g glows, d has a faint light of its own (DIM),
 * u unshaded, s see-through, - none), "set name scale model:frame model:frame ..." after them, # for remarks. tools/model_gen/door_pathway/generate.py writes one.
 */
public final class ModelShelf {

    /** The light of models with a "d" in the catalogue: enough to make out a dark shape at night. */
    public static final int DIM = 8;

    /** One model: where it lies, how many frames it has, how much room it takes in blocks (bottom: its lowest point from the pivot). */
    public record Entry(String folder, String name, String shelf, int frames, boolean smooth, float width, float height, float depth, float bottom, String look) {
        public ModelFx fx() {
            ModelFx fx = ModelFx.of(folder + "/" + shelf + "/" + name).frames(frames);
            if (smooth) fx = fx.smooth();
            if (look.contains("g")) fx = fx.glow();
            if (look.contains("d")) fx = fx.glow(DIM);
            if (look.contains("u")) fx = fx.unshaded();
            return look.contains("s") ? fx.seeThrough() : fx;
        }

        /** The file of a frame, under models/model_fx/ and without .json. */
        public String file(int frame) {
            return folder + "/" + shelf + "/" + name + (frames > 1 ? "_" + frame : "");
        }
    }

    /** One model of a set, and the frame it stands in. */
    public record Part(Entry entry, int frame) {
        public ModelFx fx() {
            return entry.fx().key(0, ModelFx.pose().frame(frame));
        }
    }

    /** Models that belong over each other, or beside each other in a list: the same place, turn and scale. */
    public record Together(String name, float scale, List<Part> parts) {
        /** Shows all of them. 'how' may add a tag, a lifetime ... to each. */
        public void show(Eyes eyes, java.util.function.UnaryOperator<ModelFx> how, net.minecraft.world.phys.Vec3 at, float yaw) {
            for (Part part : parts) eyes.at(how.apply(part.fx().scale(scale)), at, yaw);
        }
    }

    private final String name;
    private final Map<String, Entry> all = new LinkedHashMap<>();
    private final Map<String, Together> sets = new LinkedHashMap<>();

    private ModelShelf(String name) {
        this.name = name;
    }

    /** Reads assets/circle_of_inevitability/&lt;name&gt;_models.txt. The models are under models/model_fx/&lt;name&gt;/&lt;shelf&gt;/. */
    public static ModelShelf read(String name) {
        ModelShelf shelf = new ModelShelf(name);
        String path = "/assets/" + CircleOfInevitability.MOD_ID + "/" + name + "_models.txt";
        try (InputStream in = ModelShelf.class.getResourceAsStream(path)) {
            if (in == null) throw new IOException("not found");
            BufferedReader lines = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = lines.readLine(); line != null; line = lines.readLine()) {
                if (!line.isBlank() && !line.startsWith("#")) shelf.line(line.trim().split(" "));
            }
        } catch (IOException | RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Could not read {}: {}", path, e.toString());
        }
        return shelf;
    }

    private void line(String[] p) {
        if (!p[0].equals("set")) {
            all.put(p[0], new Entry(name, p[0], p[1], Integer.parseInt(p[2]), p[3].equals("1"), Float.parseFloat(p[4]), Float.parseFloat(p[5]), Float.parseFloat(p[6]),
                    Float.parseFloat(p[7]), p.length > 8 ? p[8] : "-"));
            return;
        }
        List<Part> parts = new ArrayList<>();
        for (int i = 3; i < p.length; i++) {
            String[] part = p[i].split(":");
            parts.add(new Part(entry(part[0]), Integer.parseInt(part[1])));
        }
        sets.put(p[1], new Together(p[1], Float.parseFloat(p[2]), List.copyOf(parts)));
    }

    public String name() {
        return name;
    }

    public Collection<Entry> all() {
        return Collections.unmodifiableCollection(all.values());
    }

    public Collection<Together> sets() {
        return Collections.unmodifiableCollection(sets.values());
    }

    /** The names of the shelves, in the order of the catalogue. */
    public List<String> shelves() {
        return all.values().stream().map(Entry::shelf).distinct().toList();
    }

    public boolean has(String model) {
        return all.containsKey(model);
    }

    public boolean hasSet(String set) {
        return sets.containsKey(set);
    }

    /** A name that is not there is a mistake in the code: it throws. */
    public Entry entry(String model) {
        Entry entry = all.get(model);
        if (entry == null) throw new IllegalArgumentException("No model called " + model + " in " + name + "_models.txt");
        return entry;
    }

    public Together set(String set) {
        Together together = sets.get(set);
        if (together == null) throw new IllegalArgumentException("No set called " + set + " in " + name + "_models.txt");
        return together;
    }

    // =========================
    // The usual ways of playing one
    // =========================

    /** Only the model, with its frames and its look. */
    public ModelFx of(String model) {
        return entry(model).fx();
    }

    /** Every frame once, first to last, over 'ticks' (it has reached the last a little before the end). */
    public ModelFx run(String model, int ticks) {
        return through(model, ticks, 0, entry(model).frames() - 1);
    }

    /** Every frame once, last to first. */
    public ModelFx back(String model, int ticks) {
        return through(model, ticks, entry(model).frames() - 1, 0);
    }

    /** From one frame to another over 'ticks', then gone. */
    public ModelFx through(String model, int ticks, int first, int last) {
        int fade = Math.min(4, ticks / 4);
        return of(model).lifetime(ticks).fade(Math.min(1, ticks / 6), fade).during(0, 0, ModelFx.pose().frame(first))
                .during(0, Math.max(1, ticks - fade), ModelFx.pose().frame(last));
    }

    /** One frame. */
    public ModelFx still(String model, int frame, int ticks) {
        return of(model).lifetime(ticks).fade(Math.min(3, ticks / 4), Math.min(5, ticks / 4)).key(0, ModelFx.pose().frame(frame));
    }

    /** It stirs for as long as it stays: there and back through its frames, 'ticksPerFrame' for each step. */
    public ModelFx living(String model, int ticks, float ticksPerFrame) {
        return still(model, 0, ticks).swings(ticksPerFrame);
    }

    /** The same, always onward: from the last frame on to the first again. */
    public ModelFx turning(String model, int ticks, float ticksPerFrame) {
        return of(model).lifetime(ticks).loops(ticksPerFrame);
    }

    /** Always onward too, for a model whose last frame looks exactly like its first (a wheel turned by one spoke). */
    public ModelFx laps(String model, int ticks, float ticksPerFrame) {
        return of(model).lifetime(ticks).laps(ticksPerFrame);
    }

    /** From its first frame to its last within 'by' ticks, and it stays like that. */
    public ModelFx comes(String model, int by, int ticks) {
        return of(model).lifetime(ticks).fade(Math.min(2, by), Math.min(6, ticks / 4)).key(0, ModelFx.pose().frame(0)).key(by, ModelFx.pose().frame(entry(model).frames() - 1), ModelFx.Ease.OUT);
    }

    /** The same, and then it stirs between its frame 'first' and its last. */
    public ModelFx comesAlive(String model, int by, int first, int ticks, float ticksPerFrame) {
        return of(model).lifetime(ticks).fade(Math.min(2, by), Math.min(6, ticks / 4)).key(0, ModelFx.pose().frame(0)).key(by, ModelFx.pose().frame(first))
                .swings(ticksPerFrame).loopFrom(by, first, entry(model).frames() - 1);
    }

    /** It opens (first frame to last) within 'by' ticks, stays open, and shuts again in the last 'by' ticks. */
    public ModelFx opens(String model, int by, int ticks) {
        int last = entry(model).frames() - 1;
        return comes(model, by, ticks).key(Math.max(by + 1, ticks - by - 3), ModelFx.pose().frame(last)).key(ticks - 3, ModelFx.pose().frame(0), ModelFx.Ease.IN).fade(Math.min(2, by), 3);
    }
}
