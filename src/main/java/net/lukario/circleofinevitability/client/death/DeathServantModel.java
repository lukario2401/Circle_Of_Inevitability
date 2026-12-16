package net.lukario.circleofinevitability.client.death;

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
import java.util.Map;

/**
 * The Death servant: one rig (assets/.../death/death_servant.rig.json, from tools/model_gen/death_servant/servant.py).
 * Hand-written motion: it hovers and bobs, its robe trails and ripples behind it (more as it flies), its scythe arm
 * reaps in a wide arc when it attacks, both arms rise when it casts, and its soul lamp swings at its belt.
 */
public final class DeathServantModel extends EntityModel<DeathServantRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "death_servant"), "main");
    private static final String RIG = "death/death_servant.rig.json";

    private final Map<String, ModelPart> bones = new HashMap<>();
    private final ModelPart body, head, rightArm, leftArm, tail1, tail2, tail3, scythe, lamp;

    public DeathServantModel(ModelPart root) {
        super(root);
        bones.put("_root", root);
        for (JsonElement e : read().getAsJsonArray("bones")) {
            JsonObject bone = e.getAsJsonObject();
            String name = bone.get("name").getAsString();
            JsonElement parent = bone.get("parent");
            String parentName = parent == null || parent.isJsonNull() ? "_root" : parent.getAsString();
            bones.put(name, bones.get(parentName).getChild(name));
        }
        body = bones.get("body");
        head = bones.get("head");
        rightArm = bones.get("right_arm");
        leftArm = bones.get("left_arm");
        tail1 = bones.get("tail1");
        tail2 = bones.get("tail2");
        tail3 = bones.get("tail3");
        scythe = bones.get("scythe");
        lamp = bones.get("lamp");
    }

    public static LayerDefinition createLayer() {
        return CubeRig.bake(read());
    }

    private static JsonObject read() {
        Identifier id = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, RIG);
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load the Death servant rig " + id, e);
        }
    }

    @Override
    public void setupAnim(DeathServantRenderer.State s) {
        super.setupAnim(s);
        float age = s.ageInTicks;
        float speed = Math.min(1, s.walkAnimationSpeed * 2.5f);
        // ---- hovering: the whole figure bobs, and leans into its flight
        float bob = Mth.sin(age * .1f) * 1.2f;
        for (ModelPart part : new ModelPart[]{body, head, rightArm, leftArm}) part.y += bob;
        body.xRot = .1f + speed * .35f;
        // ---- the head looks around
        head.yRot = s.yRot * Mth.DEG_TO_RAD;
        head.xRot = s.xRot * Mth.DEG_TO_RAD;
        // ---- the robe trails behind and ripples
        tail1.xRot = .15f + speed * .45f + Mth.sin(age * .12f) * .08f;
        tail2.xRot = .1f + speed * .3f + Mth.sin(age * .12f - 1f) * .12f;
        tail3.xRot = .1f + speed * .25f + Mth.sin(age * .12f - 2f) * .16f;
        tail2.zRot = Mth.sin(age * .07f) * .08f;
        tail3.zRot = Mth.sin(age * .07f - 1f) * .12f;
        // ---- the soul lamp swings at its belt
        if (lamp != null) {
            lamp.xRot = Mth.sin(age * .15f) * .25f - speed * .3f;
            lamp.zRot = Mth.cos(age * .11f) * .15f;
        }
        // ---- arms: the scythe held ready, the other hand reaching a little, a slow spectral drift
        float drift = Mth.sin(age * .06f) * .06f;
        rightArm.xRot = -.35f + drift;
        rightArm.yRot = 0;
        rightArm.zRot = .12f;
        leftArm.xRot = -.25f - drift + speed * .3f;
        leftArm.yRot = 0;
        leftArm.zRot = -.15f;
        if (scythe != null) {
            scythe.xRot = .35f;
            scythe.yRot = 0;
            scythe.zRot = 0;
        }
        // ---- guarding: the scythe brought across, the free hand thrown forward
        if (s.guarding) {
            rightArm.xRot = -1.1f;
            rightArm.yRot = -.5f;
            leftArm.xRot = -1.4f;
            leftArm.yRot = .3f;
            if (scythe != null) scythe.zRot = 1.2f;
        }
        // ---- casting: both arms raised, the lamp blazing
        if (s.casting > 0) {
            float c = Math.min(1, s.casting / 6f);
            rightArm.xRot = Mth.lerp(c, rightArm.xRot, -2.6f + Mth.sin(age * .5f) * .1f);
            leftArm.xRot = Mth.lerp(c, leftArm.xRot, -2.6f + Mth.cos(age * .5f) * .1f);
            rightArm.zRot = Mth.lerp(c, rightArm.zRot, .35f);
            leftArm.zRot = Mth.lerp(c, leftArm.zRot, -.35f);
            head.xRot = Mth.lerp(c, head.xRot, -.4f);
        }
        // ---- the reap: a wide, falling arc of the scythe
        if (s.attackTime > 0) {
            float t = s.attackTime;
            float arc = Mth.sin(t * Mth.PI);
            rightArm.xRot = -2.4f + t * 2.6f;
            rightArm.yRot = -.6f + t * 1.0f;
            body.yRot = -arc * .35f;
            if (scythe != null) scythe.xRot = .35f + arc * .6f;
        }
    }
}
