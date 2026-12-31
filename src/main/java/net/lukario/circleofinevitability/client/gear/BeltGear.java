package net.lukario.circleofinevitability.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.client.revolver.RevolverClient;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What hangs on the belt: a revolver, held at its handle by a small clip on the belt (tools/model_gen/gear/gun_belt.py), on the side of
 * its owner's main hand. It swings with the steps. Something else for the belt slot that is not a revolver is drawn like what is on the back,
 * by its own accessory/&lt;item id&gt;.worn.json.
 */
public final class BeltGear {
    private BeltGear() {}

    /** Where the clip holds the handle: at the belt, on the side, by the back (pixels, as in gun_belt.py). */
    private static final Vector3f CLIP = new Vector3f(5.3f, .95f, .95f);
    /** The point of the gun the band is round (its own pixels), and how large the gun is. */
    private static final Vector3f HANDLE = new Vector3f(0, -9.3f, 6.9f);
    private static final float GUN = .5f;

    public static void draw(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, PlayerModel model, ItemStack worn) {
        if (!(worn.getItem() instanceof RevolverItem gun)) {
            WornGear.draw(pose, collector, light, state, model, worn);
            return;
        }
        GearMesh mesh = GearMesh.of("accessory/gun_belt.worn.json");
        if (mesh == null || state.isInvisible || !model.body.visible) return;
        float side = state.mainArm == HumanoidArm.RIGHT ? -1 : 1;                // the model's right is its -x
        boolean armored = !state.legsEquipment.isEmpty() || !state.chestEquipment.isEmpty();
        float out = armored ? .9f : 0;
        float swing = Mth.sin(state.walkAnimationPos * .6662f) * Math.min(1, state.walkAnimationSpeed) * 14 - model.body.xRot * Mth.RAD_TO_DEG;

        GearMesh.Pose belt = mesh.pose().move("clip", out, 0, 0).turn("clip", -swing, 0, 0);
        if (armored) belt.scale("belt", 1.2f, 1, 1.32f);
        GearDraw.onPart(pose, collector, light, model.body, mesh, belt, new Matrix4f().translate(0, 12, 2).scale(side, -1, 1));

        // muzzle down, its top to the front, the handle up at the belt
        Matrix4f place = new Matrix4f().translate(side * (CLIP.x + out), 12 - CLIP.y, 2 + CLIP.z).rotateX(swing * Mth.DEG_TO_RAD)
                .mul(new Matrix4f(-1, 0, 0, 0, 0, 0, -1, 0, 0, -1, 0, 0, 0, 0, 0, 1)).scale(GUN).translate(-HANDLE.x, -HANDLE.y, -HANDLE.z);
        RevolverClient.hanging(pose, collector, light, model.body, worn, gun.tier, place, 90 - swing);
    }
}
