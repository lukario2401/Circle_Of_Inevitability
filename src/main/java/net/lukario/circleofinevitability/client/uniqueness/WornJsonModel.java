package net.lukario.circleofinevitability.client.uniqueness;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.util.List;

/**
 * Any worn piece made of cubes listed in a JSON file, one list per body part ("head", "body", "right_arm", "left_arm",
 * "right_leg", "left_leg"), each cube {origin, size, region} in that part's pixels and a "regions" map of texture
 * offsets: what the model generators in tools/model_gen write (unlit_road/boots.py). Parts not listed are empty.
 * A new worn uniqueness needs only its JSON and one line in UniquenessClient:  WornJsonModel.factory("my/thing.worn.json").
 */
public class WornJsonModel extends HumanoidModel<HumanoidRenderState> {
    private static final List<String> PARTS = List.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg");

    private WornJsonModel(LayerDefinition layer) {
        this(layer.bakeRoot());
    }

    /** For a model with parts of its own (layer(geometry, extra)): its baked root. */
    protected WornJsonModel(net.minecraft.client.model.geom.ModelPart root) {
        super(root);
    }

    /** A factory for UniquenessClient.WORN_MODELS (reads the file again each time, so a resource reload shows). */
    public static java.util.function.Supplier<HumanoidModel<?>> factory(String path) {
        Identifier geometry = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, path);
        return () -> new WornJsonModel(layer(geometry));
    }

    /** Where each part hangs on the body, as in HumanoidModel's own mesh (the cubes are in that part's pixels). */
    private static PartPose pose(String part) {
        return switch (part) {
            case "right_arm" -> PartPose.offset(-5, 2, 0);
            case "left_arm" -> PartPose.offset(5, 2, 0);
            case "right_leg" -> PartPose.offset(-1.9f, 12, 0);
            case "left_leg" -> PartPose.offset(1.9f, 12, 0);
            default -> PartPose.ZERO;
        };
    }

    static LayerDefinition layer(Identifier geometry) {
        return layer(geometry, root -> {});
    }

    /** As layer(geometry), with 'extra' adding parts of its own under the root (UnlitRoadBootsModel's tentacles). */
    static LayerDefinition layer(Identifier geometry, java.util.function.Consumer<PartDefinition> extra) {
        JsonObject json;
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(geometry).openAsReader()) {
            json = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load the worn model " + geometry, e);
        }
        JsonObject regions = json.getAsJsonObject("regions");
        JsonObject parts = json.getAsJsonObject("parts");
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (String part : PARTS) {
            CubeListBuilder cubes = CubeListBuilder.create();
            if (parts.has(part)) {
                for (JsonElement e : parts.getAsJsonArray(part)) {
                    JsonObject cube = e.getAsJsonObject();
                    var origin = cube.getAsJsonArray("origin");
                    var size = cube.getAsJsonArray("size");
                    var uv = regions.getAsJsonArray(cube.get("region").getAsString());
                    cubes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt())
                            .addBox(origin.get(0).getAsFloat(), origin.get(1).getAsFloat(), origin.get(2).getAsFloat(),
                                    size.get(0).getAsFloat(), size.get(1).getAsFloat(), size.get(2).getAsFloat());
                }
            }
            PartDefinition defined = root.addOrReplaceChild(part, cubes, pose(part));
            if (part.equals("head")) defined.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        }
        extra.accept(root);
        var texture = json.getAsJsonArray("texture_size");
        return LayerDefinition.create(mesh, texture.get(0).getAsInt(), texture.get(1).getAsInt());
    }
}
