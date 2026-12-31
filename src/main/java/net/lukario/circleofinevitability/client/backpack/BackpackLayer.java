package net.lukario.circleofinevitability.client.backpack;

import net.lukario.circleofinevitability.client.accessory.AccessoryLooks;
import net.lukario.circleofinevitability.client.gear.BeltGear;
import net.lukario.circleofinevitability.client.gear.WornGear;
import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.lukario.circleofinevitability.item.accessory.AccessoryType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Draws what a player wears in the accessory slots, on their body, for everyone who sees them. */
public final class BackpackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    public BackpackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        if (Minecraft.getInstance().level == null || !(Minecraft.getInstance().level.getEntity(state.id) instanceof Player wearer) || state.isInvisible || !AccessoryLooks.shown(wearer)) return;
        for (int i = 0; i < Accessories.SLOTS.size(); i++) {
            ItemStack worn = Accessories.of(wearer).getItem(i);
            if (!worn.isEmpty()) draw(Accessories.SLOTS.get(i), worn, pose, collector, light, state);
        }
    }

    /** Anything with a file accessory/<item id>.worn.json shows on the back (client/gear/WornGear); the belt has its own clip (BeltGear). */
    private void draw(AccessoryType slot, ItemStack worn, PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state) {
        if (slot == Accessories.BELT) BeltGear.draw(pose, collector, light, state, getParentModel(), worn);
        else WornGear.draw(pose, collector, light, state, getParentModel(), worn);
    }
}
