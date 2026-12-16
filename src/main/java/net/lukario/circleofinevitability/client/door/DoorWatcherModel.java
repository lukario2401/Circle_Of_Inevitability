package net.lukario.circleofinevitability.client.door;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.model.CubeRig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Watcher: one rig (assets/.../door/door_watcher.rig.json, from tools/model_gen/door_watcher/watcher.py).
 * Hand-written motion: the door sways as it hangs; its leaves stand ajar while it watches, swing wide when it acts
 * and shut when it leaves; the great eye's iris wanders a little and follows its bearer up and down, it blinks now and
 * then (and stares, unblinking, while it acts); the small eyes in the stars blink on their own; the tendrils under
 * the threshold sway; three Worms of Star circle it and the ring of star motes behind it turns slowly.
 */
public final class DoorWatcherModel extends EntityModel<DoorWatcherRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "door_watcher"), "main");
    private static final String RIG = "door/door_watcher.rig.json";
    private static final int TENDRILS = 5, WORMS = 3, SMALL_EYES = 4;
    /** How far the leaves swing (radians) when fully open. */
    private static final float SWING = 1.65f;

    private final Map<String, ModelPart> bones = new HashMap<>();
    private final ModelPart door, leafL, leafR, eye, iris, lids, halo;
    private final ModelPart[][] tendrils = new ModelPart[TENDRILS][3];
    private final ModelPart[] worms = new ModelPart[WORMS], smallEyes = new ModelPart[SMALL_EYES];

    public DoorWatcherModel(ModelPart root) {
        super(root);
        bones.put("_root", root);
        for (JsonElement e : read().getAsJsonArray("bones")) {
            JsonObject bone = e.getAsJsonObject();
            String name = bone.get("name").getAsString();
            JsonElement parent = bone.get("parent");
            String parentName = parent == null || parent.isJsonNull() ? "_root" : parent.getAsString();
            ModelPart parentPart = bones.get(parentName);
            if (parentPart != null) bones.put(name, parentPart.getChild(name));
        }
        door = part("door");
        leafL = part("leaf_l");
        leafR = part("leaf_r");
        eye = part("eye");
        iris = part("iris");
        lids = part("lids");
        halo = part("halo");
        for (int k = 0; k < TENDRILS; k++) {
            tendrils[k][0] = part("tendril" + k);
            tendrils[k][1] = part("tendril" + k + "_1");
            tendrils[k][2] = part("tendril" + k + "_2");
        }
        for (int k = 0; k < WORMS; k++) worms[k] = part("worm" + k);
        for (int k = 0; k < SMALL_EYES; k++) smallEyes[k] = part("eye_small" + k);
    }

    /** A bone of the rig, or an empty stand-in if the rig no longer has it (so the rig can change freely). */
    private ModelPart part(String name) {
        ModelPart part = bones.get(name);
        return part != null ? part : new ModelPart(List.of(), Map.of());
    }

    public static LayerDefinition createLayer() {
        return CubeRig.bake(read());
    }

    private static JsonObject read() {
        Identifier id = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, RIG);
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load the Watcher rig " + id, e);
        }
    }

    @Override
    public void setupAnim(DoorWatcherRenderer.State s) {
        super.setupAnim(s);                                   // back to the rig's pose
        float age = s.ageInTicks;
        float open = Mth.clamp(s.open, 0, 1);
        // ---- it hangs in the air, swaying a little
        door.zRot = Mth.sin(age * .04f) * .03f;
        door.xRot = Mth.sin(age * .03f + 1) * .025f;
        // ---- the leaves: ajar while it watches, wide (and shuddering) while it acts, shut as it leaves
        float shudder = s.acting ? Mth.sin(age * .9f) * .05f : 0;
        leafL.yRot = open * SWING + shudder;
        leafR.yRot = -open * SWING - shudder;
        // ---- the great eye: the iris drifts and follows its bearer up and down; a blink now and then
        float wander = s.acting ? 0 : Mth.sin(age * .021f + s.seed) * .9f;
        iris.x = wander;
        iris.y = Mth.clamp(s.xRot / 35f, -1, 1) * .9f + (s.acting ? 0 : Mth.cos(age * .017f + s.seed) * .3f);
        int cycle = Math.floorMod((int) age + s.seed * 37, 97);
        lids.visible = s.closing || (!s.acting && cycle < 4);
        eye.visible = open > .02f;
        // ---- the small eyes in the stars open with the doors and blink on their own
        for (int k = 0; k < SMALL_EYES; k++) {
            int own = Math.floorMod((int) age + s.seed * 13 + k * 29, 61);
            smallEyes[k].visible = open > .25f && (s.acting || own > 3);
        }
        // ---- the tendrils under the threshold sway, more when it acts
        float stir = s.acting ? 2.2f : 1;
        for (int k = 0; k < TENDRILS; k++) {
            float phase = k * 1.1f;
            tendrils[k][0].xRot = Mth.sin(age * .07f + phase) * .18f * stir;
            tendrils[k][0].zRot = Mth.cos(age * .05f + phase) * .12f * stir;
            tendrils[k][1].xRot = Mth.sin(age * .07f + phase - .8f) * .25f * stir;
            tendrils[k][2].xRot = Mth.sin(age * .07f + phase - 1.6f) * .32f * stir;
            tendrils[k][2].zRot = Mth.cos(age * .06f + phase - 1.6f) * .2f * stir;
        }
        // ---- three Worms of Star circle it, faster when it acts; the ring of motes turns
        float spin = s.acting ? .09f : .035f;
        for (int k = 0; k < WORMS; k++) {
            float angle = age * spin + k * Mth.TWO_PI / WORMS;
            ModelPart worm = worms[k];
            worm.visible = open > .1f;
            worm.x = Mth.cos(angle) * 15;
            worm.z = Mth.sin(angle) * 7;
            worm.y += Mth.sin(age * .09f + k * 2) * 6;
            worm.yRot = -angle;
            worm.zRot = Mth.sin(age * .2f + k) * .3f;
        }
        halo.zRot = age * (s.acting ? .03f : .008f);
        halo.visible = open > .05f;
    }
}
