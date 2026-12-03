package net.lukario.circleofinevitability.client.uniqueness;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.model.CubeRig;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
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
 * The Fallen Court: one rig (assets/.../black_emperor/fallen_court.rig.json, from tools/model_gen/black_emperor/
 * fallen_court.py) whose clothes and gear are shown by rank. Hand-written motion: a swaggering walk, an open palm held
 * out while it demands tribute, a bow when paid, an overhead blow when it attacks, a cape that sways, and clawing out
 * of the ground while it rises.
 */
public final class FallenCourtModel extends EntityModel<FallenCourtRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "fallen_courtier"), "main");
    private static final String RIG = "black_emperor/fallen_court.rig.json";
    /** The bones each rank wears (the bare body is always shown). */
    private static final String[][] GEAR = {
            {"fur_mantle", "loincloth", "horns", "right_wraps", "left_wraps", "club"},
            {"robe", "robe_skirt", "wig", "right_sleeve", "left_sleeve", "ledger", "gavel"},
            {"coat", "coat_tails", "tophat", "purse", "right_cuff", "left_cuff", "coin"},
            {"doublet", "ruff", "cape", "right_epaulette", "left_epaulette", "right_glove", "left_glove", "circlet", "rapier"},
            {"doublet", "ruff", "emperor_cape", "right_epaulette", "left_epaulette", "right_glove", "left_glove", "emperor_crown", "scepter"}};

    private final Map<String, ModelPart> bones = new HashMap<>();
    private final ModelPart head, body, rightArm, leftArm, rightLeg, leftLeg;

    public FallenCourtModel(ModelPart root) {
        super(root);
        bones.put("_root", root);
        for (JsonElement e : read().getAsJsonArray("bones")) {
            JsonObject bone = e.getAsJsonObject();
            String name = bone.get("name").getAsString();
            JsonElement parent = bone.get("parent");
            String parentName = parent == null || parent.isJsonNull() ? "_root" : parent.getAsString();
            bones.put(name, bones.get(parentName).getChild(name));
        }
        head = bones.get("head");
        body = bones.get("body");
        rightArm = bones.get("right_arm");
        leftArm = bones.get("left_arm");
        rightLeg = bones.get("right_leg");
        leftLeg = bones.get("left_leg");
    }

    public static LayerDefinition createLayer() {
        return CubeRig.bake(read());
    }

    private static JsonObject read() {
        Identifier id = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, RIG);
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load the Fallen Court rig " + id, e);
        }
    }

    @Override
    public void setupAnim(FallenCourtRenderer.State s) {
        super.setupAnim(s);
        int rank = Math.clamp(s.rank, 0, GEAR.length - 1);
        for (String[] gear : GEAR)
            for (String bone : gear) {
                ModelPart part = bones.get(bone);
                if (part != null) part.visible = false;
            }
        for (String bone : GEAR[rank]) {
            ModelPart part = bones.get(bone);
            if (part != null) part.visible = true;
        }

        float age = s.ageInTicks;
        float speed = Math.min(1, s.walkAnimationSpeed);
        float stride = s.walkAnimationPos * .6662f;
        head.yRot = s.yRot * Mth.DEG_TO_RAD;
        head.xRot = s.xRot * Mth.DEG_TO_RAD;
        // ---- a swaggering walk: long strides, the shoulders rolling
        rightLeg.xRot = Mth.cos(stride) * 1.0f * speed;
        leftLeg.xRot = Mth.cos(stride + Mth.PI) * 1.0f * speed;
        body.yRot = Mth.cos(stride) * .08f * speed;
        rightArm.xRot = Mth.cos(stride + Mth.PI) * .7f * speed - .1f;
        leftArm.xRot = Mth.cos(stride) * .7f * speed - .1f;
        rightArm.zRot = .06f + Mth.sin(age * .06f) * .03f;
        leftArm.zRot = -.06f - Mth.sin(age * .06f) * .03f;
        if (rank == FallenCourtier.BARBARIAN) rightArm.xRot -= .35f;                // the club resting forward
        if (rank >= FallenCourtier.EARL) {                                           // a noble's straight back
            rightArm.xRot -= .25f;
            head.xRot -= .08f;
        }
        // ---- demanding: the left hand held out, palm up, and a slow impatient bob
        if (s.mood == FallenCourtier.DEMANDING) {
            leftArm.xRot = -1.25f + Mth.sin(age * .15f) * .08f;
            leftArm.yRot = .2f;
            head.xRot += .1f;
        }
        // ---- paid: a deep bow
        if (s.mood == FallenCourtier.PAID) {
            body.xRot = .55f;
            head.xRot = .7f;
            head.z -= 3.5f;
            head.y += 1.8f;
            rightArm.xRot = .4f;
            rightArm.z -= 3f;
            leftArm.xRot = -.2f;
            leftArm.z -= 3f;
        }
        // ---- the attack: an overhead blow with whatever it holds
        if (s.attackTime > 0) {
            float t = s.attackTime;
            float swing = Mth.sin(t * Mth.PI);
            rightArm.xRot = -2.4f + t * 2.6f;
            rightArm.yRot = swing * .3f;
            body.yRot = -swing * .25f;
            body.xRot += swing * .12f;
        }
        for (String capeName : new String[]{"cape", "emperor_cape", "coat_tails"}) {
            ModelPart cape = bones.get(capeName);
            if (cape != null) cape.xRot = .12f + speed * .45f + Mth.sin(age * .1f) * .05f;
        }
        // ---- rising: clawing up out of the ground
        if (s.rise < 1) {
            float claw = 1 - s.rise;
            rightArm.xRot = Mth.lerp(claw, rightArm.xRot, -2.7f + Mth.sin(age * .6f) * .35f);
            leftArm.xRot = Mth.lerp(claw, leftArm.xRot, -2.7f + Mth.cos(age * .6f) * .35f);
            head.xRot = Mth.lerp(claw, head.xRot, -.5f);
            body.xRot = Mth.lerp(claw, body.xRot, .3f);
        }
    }
}
