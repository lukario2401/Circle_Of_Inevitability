package net.lukario.circleofinevitability.particles.fx;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Finds what was forgotten in a {@link ModelShelf} or among the pictures of a Pathway, for a game test. A model or a picture that is not there
 * is only noticed in the game, as nothing or as a black and purple square; here it is a line of text.
 * <pre>
 * List&lt;String&gt; wrong = ShelfCheck.models(DoorModels.SHELF);                                         // every frame of every model, every texture it names, every set
 * wrong.addAll(ShelfCheck.pictures("ability_menus/door_pathway/", Stream.of("blink", "exile")));  // icons under textures/gui/
 * if (!wrong.isEmpty()) h.fail(String.join(", ", wrong));
 * </pre>
 */
public final class ShelfCheck {

    private ShelfCheck() {}

    private static InputStream asset(String path) {
        return ShelfCheck.class.getResourceAsStream("/assets/" + CircleOfInevitability.MOD_ID + "/" + path);
    }

    private static boolean there(String path) {
        return ShelfCheck.class.getResource("/assets/" + CircleOfInevitability.MOD_ID + "/" + path) != null;
    }

    /** What is wrong with the models of a shelf; empty if nothing is. */
    public static List<String> models(ModelShelf shelf) {
        List<String> wrong = new ArrayList<>();
        TreeSet<String> pictures = new TreeSet<>();
        for (ModelShelf.Entry entry : shelf.all()) {
            for (int frame = 0; frame < entry.frames(); frame++) model(entry.file(frame), pictures, wrong);
        }
        for (String picture : pictures) if (!there("textures/" + picture + ".png")) wrong.add("no texture " + picture);
        for (ModelShelf.Together set : shelf.sets()) {
            if (set.scale() <= 0 || set.parts().size() < 2) wrong.add(set.name() + " is a set of one");
            for (ModelShelf.Part part : set.parts()) {
                if (part.frame() >= part.entry().frames()) wrong.add(set.name() + ": " + part.entry().name() + " has no frame " + part.frame());
            }
        }
        return wrong;
    }

    private static void model(String path, TreeSet<String> pictures, List<String> wrong) {
        try (InputStream in = asset("models/model_fx/" + path + ".json")) {
            if (in == null) {
                wrong.add("no model " + path);
                return;
            }
            JsonObject model = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            if (model.getAsJsonArray("elements").isEmpty()) wrong.add(path + " is empty");
            JsonObject textures = model.getAsJsonObject("textures");
            for (Map.Entry<String, JsonElement> texture : textures.entrySet()) pictures.add(texture.getValue().getAsString().split(":")[1]);
            TreeSet<String> missing = new TreeSet<>();
            for (JsonElement element : model.getAsJsonArray("elements")) {
                for (Map.Entry<String, JsonElement> face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    String wanted = face.getValue().getAsJsonObject().get("texture").getAsString().substring(1);
                    if (!textures.has(wanted)) missing.add(wanted);
                }
            }
            for (String one : missing) wrong.add(path + " names no texture for #" + one);
        } catch (IOException e) {
            wrong.add(path + ": " + e);
        }
    }

    /** Which of these pictures are not under textures/gui/'folder' (names without .png). */
    public static List<String> pictures(String folder, Stream<String> names) {
        return names.filter(name -> !there("textures/gui/" + folder + name + ".png")).map(name -> "no picture " + folder + name).toList();
    }
}
