package net.lukario.circleofinevitability.client.armor;

import com.google.gson.JsonObject;
import net.lukario.circleofinevitability.item.armor.InevitabilityArmor;
import net.lukario.circleofinevitability.item.armor.TentacleCombat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.util.Map;

/** Resource-pack editable armor rig with four independently animated, tapered, twelve-segment tentacles. */
public final class InevitabilityArmorModel extends HumanoidModel<HumanoidRenderState> {
    private final EquipmentSlot slot;
    private final ModelPart[][] tendrils;
    public InevitabilityArmorModel(ModelPart root, EquipmentSlot slot) {
        super(root);
        this.slot = slot;
        this.tendrils = slot == EquipmentSlot.CHEST ? ArmorTentacles.find(body, ArmorTentacles.MAX) : null;
    }
    public static LayerDefinition createLayer(EquipmentSlot slot) {
        return createLayer(ArmorRig.load(InevitabilityArmor.id("armor/inevitability.rig.json")), slot);
    }
    /** Pure rig baking entry point, also used by the standalone geometry regression test. */
    public static LayerDefinition createLayer(JsonObject rig, EquipmentSlot slot) {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> parts = ArmorRig.bake(rig, slot, mesh);
        if (slot == EquipmentSlot.CHEST) ArmorTentacles.add(parts.get("body"), ArmorTentacles.MAX, 64, 0, 96, 32);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        if (slot != EquipmentSlot.CHEST) return;
        CompoundTag strike = state.chestEquipment.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getCompoundOrEmpty(TentacleCombat.VISUAL_KEY);
        var level = Minecraft.getInstance().level;
        animateTentacles(state, strike, level == null ? 0 : level.getGameTime(),
                level == null ? "" : level.dimension().identifier().toString());
    }
    /** Evaluate a visual snapshot without accessing live entities or mutating the equipped item. */
    public void animateTentacles(HumanoidRenderState state, CompoundTag strike, long gameTime, String dimension) {
        if (slot != EquipmentSlot.CHEST) return;
        Vector3f local = new Vector3f();
        float reach = ArmorRig.strike(state, strike, gameTime, dimension, body, local);
        ArmorTentacles.animate(tendrils, state, reach, new Vec3(local.x, local.y, local.z));
    }
}
