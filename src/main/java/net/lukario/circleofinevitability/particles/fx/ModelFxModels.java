package net.lukario.circleofinevitability.particles.fx;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The ModelFx models: every models/model_fx/**.json (any namespace), read again on every resource reload.
 * Their textures come from the particle atlas (textures/model_fx/, added to it by assets/minecraft/atlases/particles.json).
 * (26.2: the game's model baker no longer takes standalone models (no ModelEvent.RegisterAdditional, no BakedModel),
 * so the parts of the block-model format these files use are read here: elements with from/to, an optional rotation
 * (origin with axis + angle, or x/y/z; rescale) and faces with uv, rotation and texture. The corners come out in the
 * same order, at the same places and with the same texture spots as the game's own FaceBakery makes them.)
 * One key of our own: "enlarge": 2 makes everything in the file twice as large round the middle of the block (8, 8, 8). The
 * game looks through these files too and complains about anything outside -16..32, so larger models are kept small in the file.
 * A file that cannot be read is logged and left out; ModelFxRenderer then simply draws nothing for it.
 */
final class ModelFxModels {

    /**
     * The faces of one model, element by element, in the order DOWN, UP, NORTH, SOUTH, WEST, EAST within an element, packed: all models of
     * the mod together have millions of faces, and as an object each they would fill the memory of the game (that was 370 bytes a face, this is 55).
     * A face of a cube is a parallelogram, so three corners say where the fourth is.
     */
    static final class Model {
        private static final int FLOATS = 13;       // three corners (x, y, z in blocks, 0..1 = one block), then the texture's u0, v0, u1, v1 (0..1 in it)
        private static final Direction[] SIDES = Direction.values();

        private final float[] numbers;
        private final byte[] sides;                 // the side it faces, + 8 for each quarter turn of its texture
        private final short[] paints;               // which of 'textures' it is painted with
        private final Identifier[] textures;

        private Model(List<float[]> numbers, List<Byte> sides, List<Short> paints, List<Identifier> textures) {
            int size = sides.size();
            this.numbers = new float[size * FLOATS];
            this.sides = new byte[size];
            this.paints = new short[size];
            for (int i = 0; i < size; i++) {
                System.arraycopy(numbers.get(i), 0, this.numbers, i * FLOATS, FLOATS);
                this.sides[i] = sides.get(i);
                this.paints[i] = paints.get(i);
            }
            this.textures = textures.toArray(Identifier[]::new);
        }

        /** How many faces it has. */
        int size() {
            return sides.length;
        }

        /** The side this face looks to before its cube is turned. */
        Direction direction(int face) {
            return SIDES[sides[face] & 7];
        }

        /** Its texture. The same object for every face of this model that is painted with the same one. */
        Identifier texture(int face) {
            return textures[paints[face]];
        }

        /** Fills in the 4 corners of a face, in blocks. */
        void corners(int face, float[] x, float[] y, float[] z) {
            int at = face * FLOATS;
            for (int i = 0; i < 3; i++, at += 3) {
                x[i] = numbers[at];
                y[i] = numbers[at + 1];
                z[i] = numbers[at + 2];
            }
            x[3] = x[0] + x[2] - x[1];
            y[3] = y[0] + y[2] - y[1];
            z[3] = z[0] + z[2] - z[1];
        }

        /** Where on its texture (0..1) corner 'corner' is, across. */
        float u(int face, int corner) {
            int spot = (corner + (sides[face] >> 3)) & 3; // the face's own rotation turns the texture, not the corners
            return numbers[face * FLOATS + (spot < 2 ? 9 : 11)];
        }

        /** The same, down. */
        float v(int face, int corner) {
            int spot = (corner + (sides[face] >> 3)) & 3;
            return numbers[face * FLOATS + (spot == 0 || spot == 3 ? 10 : 12)];
        }
    }

    private static final String FOLDER = "models/" + ModelFx.FOLDER;

    private static volatile Map<Identifier, Model> models = Map.of();

    private ModelFxModels() {}

    /** The model with this id (namespace:model_fx/name), or null when there is no such file or it could not be read. */
    static Model get(Identifier id) {
        return models.get(id);
    }

    /** Reads the files off the main thread, swaps them in on it. Registered in ModelFxRenderer. */
    static final PreparableReloadListener RELOADER = new SimplePreparableReloadListener<Map<Identifier, Model>>() {
        @Override
        protected Map<Identifier, Model> prepare(ResourceManager resources, ProfilerFiller profiler) {
            return load(resources);
        }

        @Override
        protected void apply(Map<Identifier, Model> loaded, ResourceManager resources, ProfilerFiller profiler) {
            models = loaded;
        }
    };

    static Map<Identifier, Model> load(ResourceManager resources) {
        Map<Identifier, Model> loaded = new ConcurrentHashMap<>();
        Map<Identifier, Resource> files;
        try {
            files = resources.listResources(FOLDER, file -> file.getPath().endsWith(".json"));
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("Could not list the model_fx models", e);
            return Map.of();
        }
        Map<Identifier, Identifier> textures = new ConcurrentHashMap<>();   // one object for each texture, however many models are painted with it
        files.entrySet().parallelStream().forEach(file -> {
            String path = file.getKey().getPath(); // models/model_fx/order_hammer.json
            Identifier id = Identifier.fromNamespaceAndPath(file.getKey().getNamespace(),
                    path.substring("models/".length(), path.length() - ".json".length()));
            try (Reader reader = file.getValue().openAsReader()) {
                loaded.put(id, read(JsonParser.parseReader(reader).getAsJsonObject(), textures));
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("Could not read the model_fx model {}: {}", file.getKey(), e.toString());
            }
        });
        return Map.copyOf(loaded);
    }

    // =========================
    // Reading one file
    // =========================

    /** What has been read of a file so far. */
    private static final class Pile {
        final List<float[]> numbers = new ArrayList<>();
        final List<Byte> sides = new ArrayList<>();
        final List<Short> paints = new ArrayList<>();
        final List<Identifier> textures = new ArrayList<>();
        final Map<String, Short> byReference = new HashMap<>();
    }

    private static Model read(JsonObject root, Map<Identifier, Identifier> known) {
        Map<String, String> textures = new HashMap<>();
        if (root.has("textures")) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("textures").entrySet()) {
                textures.put(entry.getKey(), entry.getValue().getAsString());
            }
        }
        Pile pile = new Pile();
        float enlarge = root.has("enlarge") ? root.get("enlarge").getAsFloat() : 1f;
        if (root.has("elements")) {
            for (JsonElement element : root.getAsJsonArray("elements")) {
                readElement(element.getAsJsonObject(), textures, enlarge, pile, known);
            }
        }
        return new Model(pile.numbers, pile.sides, pile.paints, pile.textures);
    }

    private static void readElement(JsonObject element, Map<String, String> textures, float enlarge, Pile pile,
                                    Map<Identifier, Identifier> known) {
        Vector3f from = enlarged(vector(element.getAsJsonArray("from")), enlarge);
        Vector3f to = enlarged(vector(element.getAsJsonArray("to")), enlarge);

        Matrix4f rotation = null;
        Vector3f origin = null;
        if (element.has("rotation")) {
            JsonObject r = element.getAsJsonObject("rotation");
            origin = enlarged(vector(r.getAsJsonArray("origin")), enlarge).mul(1f / 16f);
            rotation = new Matrix4f();
            if (r.has("axis") || r.has("angle")) {
                float angle = r.get("angle").getAsFloat();
                Direction.Axis axis = Direction.Axis.byName(r.get("axis").getAsString().toLowerCase(Locale.ROOT));
                if (axis == null) throw new IllegalArgumentException("Invalid rotation axis: " + r.get("axis"));
                if (angle != 0f) rotation.rotation((float) Math.toRadians(angle), axis.getPositive().getUnitVec3f());
            } else {
                float x = r.has("x") ? r.get("x").getAsFloat() : 0f;
                float y = r.has("y") ? r.get("y").getAsFloat() : 0f;
                float z = r.has("z") ? r.get("z").getAsFloat() : 0f;
                rotation.rotationZYX((float) Math.toRadians(z), (float) Math.toRadians(y), (float) Math.toRadians(x));
            }
            if (r.has("rescale") && r.get("rescale").getAsBoolean()) {
                // stretch the turned element back out to the size it had (the game's CuboidRotation does the same)
                rotation.scale(rescale(rotation, Direction.Axis.X), rescale(rotation, Direction.Axis.Y),
                        rescale(rotation, Direction.Axis.Z));
            }
        }

        JsonObject faces = element.getAsJsonObject("faces");
        for (Direction direction : Direction.values()) {
            if (!faces.has(direction.getName())) continue;
            JsonObject face = faces.getAsJsonObject(direction.getName());

            float[] uv = face.has("uv") ? uvs(face.getAsJsonArray("uv")) : defaultUv(from, to, direction);
            int shift = quarterTurns(face.has("rotation") ? face.get("rotation").getAsInt() : 0);
            String reference = face.get("texture").getAsString();
            Short paint = pile.byReference.get(reference);
            if (paint == null) {
                paint = (short) pile.textures.size();
                pile.byReference.put(reference, paint);
                Identifier texture = texture(reference, textures);
                pile.textures.add(known.computeIfAbsent(texture, same -> same));
            }

            float[] numbers = new float[Model.FLOATS];
            FaceInfo info = FaceInfo.fromFacing(direction);
            for (int i = 0; i < 3; i++) {
                Vector3f corner = info.getVertexInfo(i).select(from, to).div(16f);
                if (rotation != null) {
                    corner.sub(origin);
                    rotation.transformPosition(corner);
                    corner.add(origin);
                }
                numbers[i * 3] = corner.x();
                numbers[i * 3 + 1] = corner.y();
                numbers[i * 3 + 2] = corner.z();
            }
            for (int i = 0; i < 4; i++) numbers[9 + i] = uv[i] / 16f;
            pile.numbers.add(numbers);
            pile.sides.add((byte) (direction.ordinal() + 8 * shift));
            pile.paints.add(paint);
        }
    }

    private static float rescale(Matrix4f rotation, Direction.Axis axis) {
        Vector3f turned = rotation.transformDirection(new Vector3f(axis.getPositive().getUnitVec3f()));
        return 1f / Math.max(Math.max(Math.abs(turned.x()), Math.abs(turned.y())), Math.abs(turned.z()));
    }

    /** The texture spots used when a face has no "uv": the part of the texture the face covers in a 16 x 16 square. */
    private static float[] defaultUv(Vector3f from, Vector3f to, Direction direction) {
        return switch (direction) {
            case DOWN -> new float[]{from.x(), 16f - to.z(), to.x(), 16f - from.z()};
            case UP -> new float[]{from.x(), from.z(), to.x(), to.z()};
            case NORTH -> new float[]{16f - to.x(), 16f - to.y(), 16f - from.x(), 16f - from.y()};
            case SOUTH -> new float[]{from.x(), 16f - to.y(), to.x(), 16f - from.y()};
            case WEST -> new float[]{from.z(), 16f - to.y(), to.z(), 16f - from.y()};
            case EAST -> new float[]{16f - to.z(), 16f - to.y(), 16f - from.z(), 16f - from.y()};
        };
    }

    private static int quarterTurns(int degrees) {
        int turned = Math.floorMod(degrees, 360);
        if (turned % 90 != 0) throw new IllegalArgumentException("Invalid rotation " + degrees + ", only 0/90/180/270 allowed");
        return turned / 90;
    }

    /** "#0" -> the texture called 0 in "textures" (which may again point at another one). */
    private static Identifier texture(String reference, Map<String, String> textures) {
        String name = reference;
        for (int depth = 0; depth < 8; depth++) {
            String key = name.startsWith("#") ? name.substring(1) : name;
            String next = textures.get(key);
            if (next == null) break;
            name = next;
        }
        if (name.startsWith("#")) throw new IllegalArgumentException("Texture " + reference + " is not defined");
        Identifier id = Identifier.tryParse(name);
        if (id == null) throw new IllegalArgumentException("Invalid texture " + name);
        return id;
    }

    private static Vector3f enlarged(Vector3f at, float times) {
        return times == 1f ? at : at.sub(8f, 8f, 8f).mul(times).add(8f, 8f, 8f);
    }

    private static Vector3f vector(JsonArray array) {
        if (array.size() != 3) throw new IllegalArgumentException("Expected 3 values, found " + array.size());
        return new Vector3f(array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat());
    }

    private static float[] uvs(JsonArray array) {
        if (array.size() != 4) throw new IllegalArgumentException("Expected 4 uv values, found " + array.size());
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat(), array.get(3).getAsFloat()};
    }
}
