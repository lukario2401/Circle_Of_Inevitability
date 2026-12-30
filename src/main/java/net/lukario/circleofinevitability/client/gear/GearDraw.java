package net.lukario.circleofinevitability.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.client.uniqueness.QuadMesh;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws a GearMesh on a part of a posed body (the bag on a back), from a render layer:
 *
 *   GearDraw.onPart(pose, collector, light, model.body, mesh, mesh.pose().turn("lantern", 8, 0, 0), place);
 *
 * What is held in a hand needs none of this: client/uniqueness/HandGear draws it.
 */
public final class GearDraw {
    private GearDraw() {}

    private static final Map<Identifier, RenderType> TYPES = new HashMap<>();

    /** Solid with its light, or full bright, seen from the front only, clear pixels left out. */
    public static RenderType type(Identifier texture) {
        return TYPES.computeIfAbsent(texture, t -> RenderType.create("circle_of_inevitability_gear_" + t.getPath().replace('/', '_'),
                RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_CULL)
                        .withTexture("Sampler0", t)
                        .useLightmap()
                        .useOverlay()
                        .sortOnUpload()
                        .createRenderSetup()));
    }

    /** 'place': from the shape's pixels to the part's own (y down, 16 to a block). */
    public static void onPart(PoseStack pose, SubmitNodeCollector collector, int light, ModelPart part, GearMesh mesh, GearMesh.Pose posed, Matrix4f place) {
        QuadMesh lit = GearMesh.sheet(), glow = GearMesh.sheet();
        posed.build(place, lit, glow);
        pose.pushPose();
        part.translateAndRotate(pose);
        Matrix4f position = new Matrix4f(pose.last().pose());
        Matrix3f normal = new Matrix3f(pose.last().normal());
        pose.popPose();
        RenderType type = type(mesh.texture());
        // the corners are already where the camera sees them, as HandGear and WornLook do
        if (lit.size() > 0) collector.order(0).submitCustomGeometry(new PoseStack(), type, (p, buffer) -> write(buffer, lit, position, normal, light));
        if (glow.size() > 0) collector.order(1).submitCustomGeometry(new PoseStack(), type, (p, buffer) -> write(buffer, glow, position, normal, HandGear.FULL_BRIGHT));
    }

    private static void write(VertexConsumer buffer, QuadMesh mesh, Matrix4f position, Matrix3f normal, int light) {
        Vector3f at = new Vector3f(), facing = new Vector3f();
        mesh.emit((x, y, z, u, v, nx, ny, nz) -> {
            position.transformPosition(at.set(x / 16f, y / 16f, z / 16f));
            normal.transform(facing.set(nx, ny, nz)).normalize();
            buffer.addVertex(at.x(), at.y(), at.z())
                    .setColor(1f, 1f, 1f, 1f)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(facing.x(), facing.y(), facing.z());
        });
    }
}
