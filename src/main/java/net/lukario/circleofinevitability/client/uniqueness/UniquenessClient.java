package net.lukario.circleofinevitability.client.uniqueness;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * How a Uniqueness's item looks on a player: a spear is held raised (ArmPose.SPEAR), and a worn one (Uniqueness.worn,
 * a crown, boots) is drawn by the model registered here under its id. A new worn uniqueness adds one line to
 * WORN_MODELS (WornJsonModel.factory reads any generator's JSON).
 */
public final class UniquenessClient {
    /** Uniqueness id -> its worn model (made again after a resource reload). */
    private static final Map<String, Supplier<HumanoidModel<?>>> WORN_MODELS = Map.of(
            net.lukario.circleofinevitability.item.artifacts.BlackEmperor.ID, BlackEmperorCrownModel::create,
            net.lukario.circleofinevitability.item.artifacts.UnlitRoad.ID, UnlitRoadBootsModel::create,
            net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.ID, WornJsonModel.factory("unbroken_circle/circle.worn.json"),
            net.lukario.circleofinevitability.item.artifacts.door.DoorUniqueness.ID, WornJsonModel.factory("door_unsealed/leggings.worn.json"),
            net.lukario.circleofinevitability.item.artifacts.fool.Fool.ID, WornJsonModel.factory("fool/mask.worn.json"));

    private UniquenessClient() {}

    /** 'uniqueness' is read lazily: Forge asks for this from inside the Item constructor, before it is set. */
    public static IClientItemExtensions extensions(Supplier<Uniqueness> uniqueness) {
        return new IClientItemExtensions() {
            private EntityModelSet bakedFor;
            private final Map<String, HumanoidModel<?>> models = new HashMap<>();

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                Uniqueness u = uniqueness.get();
                return u != null && u.isSpear() ? HumanoidModel.ArmPose.SPEAR : null;
            }

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntityRenderState state, ItemStack stack,
                                                          EquipmentSlot slot, HumanoidModel<?> original) {
                Uniqueness u = uniqueness.get();
                Supplier<HumanoidModel<?>> factory = u == null ? null : WORN_MODELS.get(u.id());
                if (factory == null) return original;
                EntityModelSet current = Minecraft.getInstance().getEntityModels();
                if (bakedFor != current) {
                    models.clear();
                    bakedFor = current;
                }
                return models.computeIfAbsent(u.id(), id -> factory.get());
            }
        };
    }
}
