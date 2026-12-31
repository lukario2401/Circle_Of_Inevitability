package net.lukario.circleofinevitability.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.accessory.AccessoryLooks;
import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Something worn on the back (a backpack; later a quiver, a scroll case...): accessory/&lt;item id&gt;.worn.json, from tools/model_gen/gear/backpack.py.
 * Give an item such a file and it shows on its wearer, no code needed. In that file y = 0 is the hips and 12 the shoulders, z = 0 the wearer's back
 * and +z away from it, x to the wearer's right. Parts that carry one of these names move by themselves:
 *
 *   straps              go round the chest: they widen over armor instead of moving back with the pack
 *   lantern, charm      hang and swing with the steps
 *   flap                bounces a little on a run
 *   mote_0, mote_1 ...  float round where they are
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WornGear {
    private WornGear() {}

    /** How far armor pushes the pack back (pixels). */
    private static final float ARMOR = .95f;

    /** The shape 'worn' has on a back, or null. */
    public static GearMesh of(ItemStack worn) {
        if (worn == null || worn.isEmpty()) return null;
        Identifier id = BuiltInRegistries.ITEM.getKey(worn.getItem());
        return id == null ? null : GearMesh.of("accessory/" + id.getPath() + ".worn.json");
    }

    /** From a render layer of the player, after the model is posed. */
    public static void draw(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, PlayerModel model, ItemStack worn) {
        GearMesh mesh = of(worn);
        if (mesh == null || state.isInvisible || !model.body.visible) return;
        float age = state.ageInTicks, step = state.walkAnimationPos * .6662f, pace = Math.min(1, state.walkAnimationSpeed);
        var chest = state.chestEquipment.get(DataComponents.EQUIPPABLE);
        boolean armored = chest != null && chest.slot() == EquipmentSlot.CHEST;
        float back = armored ? ARMOR : 0, lean = model.body.xRot * Mth.RAD_TO_DEG;

        GearMesh.Pose p = mesh.pose();
        float bob = Mth.abs(Mth.sin(step)) * pace;
        p.move("pack", 0, 0, back).move("flap", 0, 0, back).turn("flap", bob * -5, 0, 0);
        if (armored) p.scale("straps", 1.2f, 1.08f, 1.36f);
        float fore = lean + Mth.sin(step * 2) * pace * 16 + Mth.sin(age * .07f) * 2, aside = Mth.sin(step) * pace * 15 + Mth.sin(age * .053f + 1) * 2;
        for (String hanging : new String[]{"lantern", "charm"}) p.move(hanging, 0, 0, back).turn(hanging, fore, 0, aside);
        for (int i = 0; mesh.has("mote_" + i); i++) {
            float turn = age * (.045f + i * .007f) + i * 1.9f;
            p.move("mote_" + i, Mth.cos(turn) * .55f, Mth.sin(turn * 1.3f) * .8f, back + Mth.sin(turn) * .4f).turn("mote_" + i, 0, age * 3 + i * 50, 0);
        }
        // the body part: y down from the shoulders, its back at z = 2, the wearer's right at -x
        GearDraw.onPart(pose, collector, light, model.body, mesh, p, new Matrix4f().translate(0, 12, 2).scale(-1, -1, 1));
    }

    /** A pack on the back leaves no room for a cape. */
    @SubscribeEvent
    public static boolean onWornGearCape(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (event.getState() instanceof AvatarRenderState state && state.showCape && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getEntity(state.id) instanceof Player wearer && of(Accessories.worn(wearer, Accessories.BACK)) != null && AccessoryLooks.shown(wearer)) state.showCape = false;
        return false;
    }
}
