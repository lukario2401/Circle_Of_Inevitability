package net.lukario.circleofinevitability.client.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.armor.ArmorRig;
import net.lukario.circleofinevitability.client.armor.ArmorTentacles;
import net.lukario.circleofinevitability.client.surge.PlayerDissolve;
import net.lukario.circleofinevitability.item.armor.TentacleCombat;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.NightTendrilsBoon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The Unlit Road's boots (unlit_road/boots.worn.json) with the Inevitability armor's tentacles (ArmorTentacles) out of
 * the back: as many as the boots show (NightTendrilsBoon.SHOWN), lashing at the boots' TentacleCombat strike.
 *
 * The armor layer hides the body part for boots, so the tentacles hang under the root in a part ("tendrils") that is
 * posed like the body every frame: the same place as the armor's. Hidden while the wearer dissolves into darkness
 * (PlayerDissolve, the surge) or flies.
 */
public final class UnlitRoadBootsModel extends WornJsonModel {
    private static final Identifier GEOMETRY = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "unlit_road/boots.worn.json");
    /** On the boots' 128x64 texture: the shadow region for the flesh, the violet one for the stripe. */
    private static final int FLESH_U = 32, FLESH_V = 16, STRIPE_U = 64, STRIPE_V = 0;

    private final ModelPart rig;
    private final ModelPart[][] tendrils;

    private UnlitRoadBootsModel(ModelPart root) {
        super(root);
        this.rig = root.getChild("tendrils");
        this.tendrils = ArmorTentacles.find(rig, ArmorTentacles.MAX);
    }

    /** For UniquenessClient.WORN_MODELS (reads the JSON again each time, so a resource reload shows). */
    public static HumanoidModel<?> create() {
        return new UnlitRoadBootsModel(layer(GEOMETRY, root -> ArmorTentacles.add(
                root.addOrReplaceChild("tendrils", CubeListBuilder.create(), PartPose.ZERO),
                ArmorTentacles.MAX, FLESH_U, FLESH_V, STRIPE_U, STRIPE_V)).bakeRoot());
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        rig.x = body.x; rig.y = body.y; rig.z = body.z;
        rig.xRot = body.xRot; rig.yRot = body.yRot; rig.zRot = body.zRot;
        CompoundTag data = state.feetEquipment.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        int shown = hidden(state) ? 0 : Math.clamp(data.getIntOr(NightTendrilsBoon.SHOWN, 0), 0, ArmorTentacles.MAX);
        rig.visible = shown > 0;
        for (int i = 0; i < ArmorTentacles.MAX; i++) for (ModelPart part : tendrils[i]) part.visible = i < shown;
        if (shown == 0) return;
        var level = Minecraft.getInstance().level;
        Vector3f local = new Vector3f();
        float reach = ArmorRig.strike(state, data.getCompoundOrEmpty(TentacleCombat.VISUAL_KEY), level == null ? 0 : level.getGameTime(),
                level == null ? "" : level.dimension().identifier().toString(), rig, local);
        ArmorTentacles.animate(tendrils, state, reach, new Vec3(local.x, local.y, local.z));
    }

    /** Turned into darkness (surging), or flying: by elytra, or in creative (known for the local player). */
    private static boolean hidden(HumanoidRenderState state) {
        if (state.isFallFlying) return true;
        if (!(state instanceof AvatarRenderState avatar)) return false;
        if (PlayerDissolve.of(avatar.id) > 0) return true;
        var level = Minecraft.getInstance().level;
        Entity entity = level == null ? null : level.getEntity(avatar.id);
        return entity instanceof Player player && player.getAbilities().flying;
    }
}
