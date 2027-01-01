package net.lukario.circleofinevitability.client.gear;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.uniqueness.HandPlace;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * A 3D shape in moving parts, as tools/model_gen/gear writes it (gear/&lt;id&gt;.mesh.json, accessory/&lt;id&gt;.worn.json): each part has a pivot, maybe a
 * parent, faces that are lit like the holder and faces that shine. Read once, again after a resource reload (F3+T).
 *
 *   GearMesh mesh = GearMesh.of("gear/revolver_1.mesh.json");           // null when there is no such file
 *   GearMesh.Pose pose = mesh.pose().turn("drum", 0, 0, 60).move("ejector", 0, 0, 1.5f).hide("flash");
 *   pose.build(place, lit, glow);                                        // 'place': from the shape's pixels to the pixels it is drawn in
 *
 * Parts whose name starts with "skin_" are never drawn by themselves: pose.skin("tip_2", "skin_tip_life") draws that one's faces in place of another's
 * (a coloured bullet in a chamber).
 *
 * A file may number its faces with the colour the game paints on them ("lit_tint", "glow_tint" in a part: a number a face, -1 none; the forged weapons
 * have them): build(place, lit, glow, 2) adds only the faces with that number. pose.only("rune_3") draws that part alone, everything in its place.
 *
 * The shape's own space: 16 pixels to a block, y up, x to the right, its front toward -z. A part the file does not have is ignored.
 */
public final class GearMesh {

    /** 16 numbers a face: its four corners from the top left round, then its rectangle on the texture (x, y, width, height; 0..1 of it once read). */
    private record Part(String name, int parent, float x, float y, float z, float[] lit, float[] glow, int[] litTint, int[] glowTint) {}

    /** The number of a face without a tint, and what stands for faces of any number. */
    public static final int NO_TINT = -1, ANY_TINT = Integer.MIN_VALUE;

    private static final int FACE = 16;
    private static final Map<String, Optional<GearMesh>> READ = new HashMap<>();

    private final Part[] parts;
    private final Map<String, Integer> index = new HashMap<>();
    private final Identifier texture;

    private GearMesh(JsonObject json) {
        texture = Identifier.parse(json.get("texture").getAsString());
        JsonArray size = json.getAsJsonArray("texture_size");
        float width = size.get(0).getAsFloat(), height = size.get(1).getAsFloat();
        JsonArray list = json.getAsJsonArray("parts");
        parts = new Part[list.size()];
        for (int i = 0; i < parts.length; i++) {
            JsonObject part = list.get(i).getAsJsonObject();
            JsonElement parent = part.get("parent");
            JsonArray pivot = part.getAsJsonArray("pivot");
            String name = part.get("name").getAsString();
            parts[i] = new Part(name, parent == null || parent.isJsonNull() ? -1 : index.getOrDefault(parent.getAsString(), -1),
                    pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat(),
                    faces(part.getAsJsonArray("lit"), width, height), faces(part.getAsJsonArray("glow"), width, height),
                    tints(part.getAsJsonArray("lit_tint")), tints(part.getAsJsonArray("glow_tint")));
            index.put(name, i);
        }
    }

    private static int[] tints(JsonArray list) {
        if (list == null) return null;
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i).getAsInt();
        return out;
    }

    private static float[] faces(JsonArray list, float width, float height) {
        float[] out = new float[list.size() * FACE];
        int o = 0;
        for (JsonElement face : list) for (JsonElement number : face.getAsJsonArray()) out[o++] = number.getAsFloat();
        for (int i = 12; i < out.length; i += FACE) {
            out[i] /= width;
            out[i + 1] /= height;
            out[i + 2] /= width;
            out[i + 3] /= height;
        }
        return out;
    }

    /** The shape in this file (a path under assets/circle_of_inevitability/), or null when it is missing or cannot be read (logged once). */
    public static GearMesh of(String path) {
        return READ.computeIfAbsent(path, GearMesh::read).orElse(null);
    }

    private static Optional<GearMesh> read(String path) {
        Identifier file = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, path);
        var resource = Minecraft.getInstance().getResourceManager().getResource(file);
        if (resource.isEmpty()) return Optional.empty();
        try (Reader reader = resource.get().openAsReader()) {
            return Optional.of(new GearMesh(JsonParser.parseReader(reader).getAsJsonObject()));
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("Could not read the gear model {}", file, e);
            return Optional.empty();
        }
    }

    public Identifier texture() {
        return texture;
    }

    /** An empty mesh to build into: the texture spots of these shapes are fractions of the texture, so its size is 1 by 1 (HandGear.size(1, 1) too). */
    public static QuadMesh sheet() {
        return new QuadMesh(1, 1);
    }

    /** A HandPlace as the 'place' that build(...) takes. */
    public static Matrix4f place(HandPlace at) {
        float[] t = at.turn();
        float s = at.scale(), m = at.mirror() ? -1 : 1;
        return new Matrix4f(m * t[0] * s, t[3] * s, t[6] * s, 0, m * t[1] * s, t[4] * s, t[7] * s, 0, m * t[2] * s, t[5] * s, t[8] * s, 0,
                m * at.x(), at.y(), at.z(), 1);
    }

    /** Where a part turns, as the file puts it (pixels), or null without that part. */
    public Vector3f pivot(String part) {
        Integer i = index.get(part);
        return i == null ? null : new Vector3f(parts[i].x, parts[i].y, parts[i].z);
    }

    public boolean has(String part) {
        return index.containsKey(part);
    }

    /** Every part where the file puts it, to be moved. */
    public Pose pose() {
        return new Pose();
    }

    /** Where each part is this frame. */
    public final class Pose {
        private final Matrix4f[] own = new Matrix4f[parts.length];
        private final boolean[] hidden = new boolean[parts.length];
        private final int[] skins = new int[parts.length];
        private boolean[] only;

        private Pose() {}

        /** Turns a part round its pivot: about x first, then y, then z (degrees), on top of what was done to it before. */
        public Pose turn(String part, float x, float y, float z) {
            Integer i = index.get(part);
            if (i == null) return this;
            Part p = parts[i];
            own(i).translate(p.x, p.y, p.z).rotateZYX((float) Math.toRadians(z), (float) Math.toRadians(y), (float) Math.toRadians(x)).translate(-p.x, -p.y, -p.z);
            return this;
        }

        /** Moves a part (pixels). */
        public Pose move(String part, float x, float y, float z) {
            Integer i = index.get(part);
            if (i != null) own(i).translate(x, y, z);
            return this;
        }

        /** Makes a part larger or smaller round its pivot. */
        public Pose scale(String part, float x, float y, float z) {
            Integer i = index.get(part);
            if (i == null) return this;
            Part p = parts[i];
            own(i).translate(p.x, p.y, p.z).scale(x, y, z).translate(-p.x, -p.y, -p.z);
            return this;
        }

        /** Leaves a part out, and everything that hangs on it. */
        public Pose hide(String part) {
            Integer i = index.get(part);
            if (i != null) hidden[i] = true;
            return this;
        }

        /** Draws a part with the faces of a skin part, at its own place. Without such a skin it looks as it is. */
        public Pose skin(String part, String skin) {
            Integer i = index.get(part), s = index.get(skin);
            if (i != null && s != null) skins[i] = s + 1;
            return this;
        }

        /** Draws these parts and no others (not what hangs on them either), each where it would be anyway. Without a name: all of them again. */
        public Pose only(String... names) {
            only = names.length == 0 ? null : new boolean[parts.length];
            for (String name : names) {
                Integer i = index.get(name);
                if (i != null) only[i] = true;
            }
            return this;
        }

        /** How far a part has been moved and turned in all (pixels): for something that is no part but goes along with one. */
        public Matrix4f moved(String part) {
            Matrix4f out = new Matrix4f();
            Integer i = index.get(part);
            for (int at = i == null ? -1 : i; at >= 0; at = parts[at].parent) if (own[at] != null) out = new Matrix4f(own[at]).mul(out);
            return out;
        }

        private Matrix4f own(int i) {
            if (own[i] == null) own[i] = new Matrix4f();
            return own[i];
        }

        /** Where a point of a part is (in the shape's pixels) with everything moved. */
        public Vector3f at(String part, float x, float y, float z) {
            Vector3f p = new Vector3f(x, y, z);
            Integer i = index.get(part);
            for (int at = i == null ? -1 : i; at >= 0; at = parts[at].parent) if (own[at] != null) own[at].transformPosition(p);
            return p;
        }

        /** Adds every face to the two meshes, moved by 'place' (which may mirror). */
        public void build(Matrix4f place, QuadMesh lit, QuadMesh glow) {
            build(place, lit, glow, ANY_TINT);
        }

        /** The same with the faces of one tint number only (NO_TINT: those without one). */
        public void build(Matrix4f place, QuadMesh lit, QuadMesh glow, int tint) {
            Matrix4f[] world = new Matrix4f[parts.length];
            float[][] c = new float[4][3];
            Vector3f v = new Vector3f(), a = new Vector3f(), b = new Vector3f();
            for (int i = 0; i < parts.length; i++) {
                Part part = parts[i];
                if (part.name.startsWith("skin_")) continue;
                if (part.parent >= 0 && hidden[part.parent]) hidden[i] = true;
                if (hidden[i]) continue;
                Matrix4f up = part.parent < 0 ? place : world[part.parent];
                world[i] = own[i] == null ? up : new Matrix4f(up).mul(own[i]);
                if (only != null && !only[i]) continue;
                boolean mirrored = world[i].determinant3x3() < 0;
                Matrix4f at = world[i];
                if (skins[i] > 0) {
                    Part skin = parts[skins[i] - 1];
                    at = new Matrix4f(at).translate(part.x - skin.x, part.y - skin.y, part.z - skin.z);
                    part = skin;
                }
                add(part.lit, part.litTint, tint, at, mirrored, lit, c, v, a, b);
                add(part.glow, part.glowTint, tint, at, mirrored, glow, c, v, a, b);
            }
        }

        private void add(float[] faces, int[] tints, int tint, Matrix4f world, boolean mirrored, QuadMesh into, float[][] c, Vector3f v, Vector3f a, Vector3f b) {
            for (int o = 0; o < faces.length; o += FACE) {
                if (tint != ANY_TINT && tint != (tints == null || o / FACE >= tints.length ? NO_TINT : tints[o / FACE])) continue;
                for (int n = 0; n < 4; n++) {
                    v.set(faces[o + n * 3], faces[o + n * 3 + 1], faces[o + n * 3 + 2]);
                    world.transformPosition(v);
                    c[n][0] = v.x;
                    c[n][1] = v.y;
                    c[n][2] = v.z;
                }
                // outward: down its left side crossed with along its top (the other way round in a mirror)
                a.set(c[3][0] - c[0][0], c[3][1] - c[0][1], c[3][2] - c[0][2]);
                b.set(c[1][0] - c[0][0], c[1][1] - c[0][1], c[1][2] - c[0][2]);
                a.cross(b);
                if (mirrored) a.negate();
                into.quad(c[0], c[1], c[2], c[3], QuadMesh.rect(faces[o + 12], faces[o + 13], faces[o + 14], faces[o + 15]), a.x, a.y, a.z);
            }
        }
    }

    /** Forgets every file on a resource reload, so that it is read again. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Reload {
        private Reload() {}

        @SubscribeEvent
        public static void onGearMeshReload(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) (ResourceManager resources) -> READ.clear());
        }
    }
}
