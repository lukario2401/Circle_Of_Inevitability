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
import java.util.List;
import java.util.Map;

/**
 * The Death servant: one rig (assets/.../death/death_servant.rig.json, from tools/model_gen/death_servant/servant.py).
 * Hand-written motion: it hovers and bobs, leaning into its flight; its skirt strips, cape, sash and hood point trail
 * and ripple behind it (more as it flies); its jaw chatters, and drops when it casts or reaps; its scythe arm reaps in
 * a wide arc; both arms rise and the claw hand splays when it casts; the soul lamp swings at its hip; three souls
 * circle it while it is awake, and the seal (two chains, a padlock, a paper over its face) shows only while sealed.
 * Bones the rig authors with a rotation (fingers, blade, hood point, spikes, the seal) are only ever added to here.
 */
public final class DeathServantModel extends EntityModel<DeathServantRenderer.State> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "death_servant"), "main");
    private static final String RIG = "death/death_servant.rig.json";
    private static final String[] STRIPS = {"front_r", "front_l", "side_r", "side_l", "back_r", "back_l", "back_c"};
    private static final int SOULS = 3, FINGERS = 4;

    private final Map<String, ModelPart> bones = new HashMap<>();
    private final ModelPart body, head, jaw, hoodTip, cape, sash, lamp, wisp, paper, lock, chainA, chainB;
    private final ModelPart rightArm, rightForearm, leftArm, leftForearm, scythe, leftThumb;
    private final ModelPart[] strips = new ModelPart[STRIPS.length], stripEnds = new ModelPart[STRIPS.length];
    private final ModelPart[] souls = new ModelPart[SOULS], fingers = new ModelPart[FINGERS], fingerTips = new ModelPart[FINGERS];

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
        body = part("body");
        head = part("head");
        jaw = part("jaw");
        hoodTip = part("hood_tip");
        cape = part("cape");
        sash = part("sash");
        lamp = part("lamp");
        wisp = part("wisp");
        paper = part("seal_paper");
        lock = part("seal_lock");
        chainA = part("seal_chain_a");
        chainB = part("seal_chain_b");
        rightArm = part("right_arm");
        rightForearm = part("right_forearm");
        leftArm = part("left_arm");
        leftForearm = part("left_forearm");
        scythe = part("scythe");
        leftThumb = part("left_thumb");
        for (int i = 0; i < STRIPS.length; i++) {
            strips[i] = part("strip_" + STRIPS[i]);
            stripEnds[i] = part("strip_" + STRIPS[i] + "2");
        }
        for (int i = 0; i < SOULS; i++) souls[i] = part("soul" + i);
        for (int i = 0; i < FINGERS; i++) {
            fingers[i] = part("left_finger" + i);
            fingerTips[i] = part("left_finger" + i + "_tip");
        }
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
            throw new IllegalStateException("Cannot load the Death servant rig " + id, e);
        }
    }

    @Override
    public void setupAnim(DeathServantRenderer.State s) {
        super.setupAnim(s);                                   // back to the rig's pose
        float age = s.ageInTicks;
        float speed = Math.min(1, s.walkAnimationSpeed * 2.5f);
        float cast = s.casting > 0 ? Math.min(1, s.casting / 6f) : 0;
        float reap = s.attackTime > 0 ? Mth.sin(s.attackTime * Mth.PI) : 0;
        // ---- hovering: the whole figure bobs, and leans into its flight
        body.y += Mth.sin(age * .1f) * 1.2f;
        body.xRot = .1f + speed * .35f;
        // ---- the head looks around; the jaw chatters, and drops wide to cast or reap
        head.yRot = Mth.clamp(s.yRot, -60, 60) * Mth.DEG_TO_RAD;
        head.xRot = Mth.clamp(s.xRot, -40, 40) * Mth.DEG_TO_RAD;
        jaw.xRot = Math.max(0, Mth.sin(age * .23f)) * .06f + Math.max(cast * .5f, reap * .4f);
        hoodTip.xRot += Mth.sin(age * .09f) * .06f - speed * .25f;
        // ---- the cloth trails behind and ripples: cape, sash, the skirt's strips and the flame under them
        cape.xRot = .15f + speed * .55f + Mth.sin(age * .11f) * .05f;
        sash.xRot = -.05f + speed * .5f + Mth.sin(age * .13f - .5f) * .08f;
        sash.zRot = Mth.sin(age * .07f) * .06f;
        for (int i = 0; i < STRIPS.length; i++) {
            boolean back = STRIPS[i].startsWith("back"), side = STRIPS[i].startsWith("side");
            float phase = i * 1.3f;
            float trail = back ? .2f + speed * .6f : side ? .05f + speed * .35f : .05f + speed * .2f;
            strips[i].xRot = trail + Mth.sin(age * .12f - phase) * .07f;
            strips[i].zRot = side ? (STRIPS[i].endsWith("_r") ? .12f : -.12f) * (1 + speed) : Mth.sin(age * .08f - phase) * .05f;
            stripEnds[i].xRot = speed * .3f + Mth.sin(age * .12f - phase - 1f) * .14f;
            stripEnds[i].zRot = Mth.sin(age * .09f - phase - 1f) * .1f;
        }
        wisp.yRot = age * .05f;
        wisp.xRot = speed * .5f;
        // ---- the soul lamp swings at its hip
        lamp.xRot = Mth.sin(age * .15f) * .25f - speed * .3f;
        lamp.zRot = Mth.cos(age * .11f) * .15f;
        // ---- three souls circle it while it is awake; the seal shows only while it is sealed
        for (int i = 0; i < SOULS; i++) {
            ModelPart soul = souls[i];
            soul.visible = s.awake;
            float angle = age * .07f + i * Mth.TWO_PI / SOULS;
            soul.x = Mth.cos(angle) * 9;
            soul.z = Mth.sin(angle) * 9;
            soul.y += Mth.sin(age * .13f + i * 2) * 2.5f - i * 1.5f;
            soul.yRot = -angle;                               // its tail trails along the circle
        }
        paper.visible = lock.visible = chainA.visible = chainB.visible = !s.awake;
        paper.zRot += Mth.sin(age * .1f) * .08f;
        paper.xRot -= speed * .4f;
        // ---- arms: the scythe held upright, the claw hand half raised, a slow spectral drift
        float drift = Mth.sin(age * .06f) * .06f;
        rightArm.xRot = -.35f + drift;
        rightArm.zRot = .12f;
        rightForearm.xRot = -.25f;
        scythe.xRot = .6f - drift;
        leftArm.xRot = -.25f - drift + speed * .3f;
        leftArm.zRot = -.15f;
        leftForearm.xRot = -.5f;
        float curl = Mth.sin(age * .05f) * .12f;              // the fingers flex slowly
        for (int i = 0; i < FINGERS; i++) fingerTips[i].xRot += curl;
        // ---- guarding: the scythe brought across, the free hand thrown forward
        if (s.guarding) {
            rightArm.xRot = -1.1f;
            rightArm.yRot = -.5f;
            rightForearm.xRot = -.2f;
            scythe.xRot = .35f;
            scythe.zRot = 1.2f;
            leftArm.xRot = -1.4f;
            leftArm.yRot = .3f;
            leftForearm.xRot = -.15f;
        }
        // ---- casting: both arms raised, the claw spread wide, the head thrown back
        if (cast > 0) {
            rightArm.xRot = Mth.lerp(cast, rightArm.xRot, -2.6f + Mth.sin(age * .5f) * .1f);
            leftArm.xRot = Mth.lerp(cast, leftArm.xRot, -2.6f + Mth.cos(age * .5f) * .1f);
            rightArm.zRot = Mth.lerp(cast, rightArm.zRot, .35f);
            leftArm.zRot = Mth.lerp(cast, leftArm.zRot, -.35f);
            rightForearm.xRot = Mth.lerp(cast, rightForearm.xRot, 0);
            leftForearm.xRot = Mth.lerp(cast, leftForearm.xRot, 0);
            head.xRot = Mth.lerp(cast, head.xRot, -.4f);
            for (int i = 0; i < FINGERS; i++) {
                fingers[i].zRot += cast * (i - 1.5f) * .2f;
                fingerTips[i].xRot += cast * .5f;
            }
            leftThumb.zRot -= cast * .3f;
        }
        // ---- the reap: a wide, falling arc of the scythe
        if (s.attackTime > 0) {
            float t = s.attackTime;
            rightArm.xRot = -2.4f + t * 2.6f;
            rightArm.yRot = -.6f + t * 1.0f;
            rightForearm.xRot = -.2f;
            body.yRot = -reap * .35f;
            scythe.xRot = .6f + reap * .6f;
        }
    }
}
