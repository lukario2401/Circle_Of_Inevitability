package net.lukario.circleofinevitability.client.uniqueness;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.Reader;

/**
 * The Black Emperor, worn: a crown of black iron and gold with uneven spikes and tipped scales hanging from its front
 * spire. Its cubes come from black_emperor/crown.worn.json and its atlas from
 * textures/entity/equipment/humanoid/black_emperor_uniqueness.png (both by tools/model_gen/black_emperor/crown.py).
 * The scales sway a little as the wearer moves.
 */
public final class BlackEmperorCrownModel extends HumanoidModel<HumanoidRenderState> {
    private static final Identifier GEOMETRY = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "black_emperor/crown.worn.json");

    public BlackEmperorCrownModel(ModelPart root) {
        super(root);
    }

    public static BlackEmperorCrownModel create() {
        return new BlackEmperorCrownModel(createLayer().bakeRoot());
    }

    public static LayerDefinition createLayer() {
        JsonObject json;
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(GEOMETRY).openAsReader()) {
            json = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load the Black Emperor crown " + GEOMETRY, e);
        }
        JsonObject regions = json.getAsJsonObject("regions");
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        CubeListBuilder crown = CubeListBuilder.create();
        for (JsonElement e : json.getAsJsonArray("cubes")) {
            JsonObject cube = e.getAsJsonObject();
            var origin = cube.getAsJsonArray("origin");
            var size = cube.getAsJsonArray("size");
            var uv = regions.getAsJsonArray(cube.get("region").getAsString());
            crown.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt())
                    .addBox(origin.get(0).getAsFloat(), origin.get(1).getAsFloat(), origin.get(2).getAsFloat(),
                            size.get(0).getAsFloat(), size.get(1).getAsFloat(), size.get(2).getAsFloat());
        }
        PartDefinition head = root.addOrReplaceChild("head", crown, PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        for (String part : new String[]{"body", "right_arm", "left_arm", "right_leg", "left_leg"})
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        var texture = json.getAsJsonArray("texture_size");
        return LayerDefinition.create(mesh, texture.get(0).getAsInt(), texture.get(1).getAsInt());
    }
}
