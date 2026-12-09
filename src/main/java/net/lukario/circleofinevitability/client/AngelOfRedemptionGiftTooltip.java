package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.CustomData;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * An Angel Of Redemption's Misfortune Gift (angel_of_redemption/AngelOfRedemptionRituals) looks like any other item, except to another
 * Alms Monk (Angel Of Redemption, Sequence 8 or stronger): its tooltip shows the misfortune inside.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class AngelOfRedemptionGiftTooltip {

    private AngelOfRedemptionGiftTooltip() {}

    @SubscribeEvent
    public static void onGiftTooltip(ItemTooltipEvent event) {
        if (!ClientPathwayData.is("Angel Of Redemption") || ClientPathwayData.getSequence() > 8) return;
        CustomData data = event.getItemStack().get(DataComponents.CUSTOM_DATA);
        if (data == null) return;
        var tag = data.copyTag().getCompoundOrEmpty("eternal_aeon_gift");
        if (tag.isEmpty()) return;
        long luck = Math.round(tag.getDoubleOr("luck", 0));
        int levels = tag.getIntOr("levels", 0);
        event.getToolTip().add(Component.literal("§cA Misfortune Gift: luck " + luck + (levels > 0 ? ", Misfortune " + levels : "") + " inside"));
    }
}
