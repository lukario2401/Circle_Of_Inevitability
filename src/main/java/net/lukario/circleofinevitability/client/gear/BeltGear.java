package net.lukario.circleofinevitability.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.client.revolver.RevolverClient;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * What hangs on the belt: a revolver in a holster on the leg of its owner's main hand, and the gun belt (tools/model_gen/gear/holster.py).
 * Something else for the belt slot that is not a revolver is drawn like what is on the back, by its own accessory/&lt;item id&gt;.worn.json.
 */
public final class BeltGear {
    private BeltGear() {}

    private static final float GUN = .5f;

    public static void draw(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, PlayerModel model, ItemStack worn) {
        if (!(worn.getItem() instanceof RevolverItem gun)) {
            WornGear.draw(pose, collector, light, state, model, worn);
            return;
        }
        GearMesh mesh = GearMesh.of("accessory/holster.worn.json");
        if (mesh == null || state.isInvisible || !model.body.visible) return;
        boolean right = state.mainArm == HumanoidArm.RIGHT, armored = !state.legsEquipment.isEmpty();
        float side = right ? -1 : 1, out = armored ? .7f : 0;                    // the model's right is its -x

        GearMesh.Pose belt = mesh.pose().hide("holster").hide("strap");
        if (armored || !state.chestEquipment.isEmpty()) belt.scale("belt", 1.2f, 1, 1.32f);
        GearDraw.onPart(pose, collector, light, model.body, mesh, belt, new Matrix4f().translate(0, 12, 2).scale(-1, -1, 1));

        ModelPart leg = right ? model.rightLeg : model.leftLeg;
        GearMesh.Pose holster = mesh.pose().hide("belt").move("holster", out, 0, 0);
        if (armored) holster.scale("strap", 1.3f, 1, 1.3f);
        GearDraw.onPart(pose, collector, light, leg, mesh, holster, new Matrix4f().translate(0, 0, 2).scale(side, -1, 1));

        // muzzle down, its top to the front, so that the grip lies ready behind the hand
        Matrix4f place = new Matrix4f().translate(side * (3.5f + out), 2.5f, 0)
                .mul(new Matrix4f(-1, 0, 0, 0, 0, 0, -1, 0, 0, -1, 0, 0, 0, 0, 0, 1)).scale(GUN).translate(0, 1, 0);
        RevolverClient.holstered(pose, collector, light, leg, worn, gun.tier, place);
    }
}
