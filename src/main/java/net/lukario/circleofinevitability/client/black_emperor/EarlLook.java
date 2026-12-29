package net.lukario.circleofinevitability.client.black_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.Forms;
import net.lukario.circleofinevitability.client.uniqueness.WornLook;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** The Mythical Form of a Black Emperor of Sequence 4 has no head of its own: the player's sits on its neck, and nothing else of them shows. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EarlLook {

    private static final WornLook LOOK = WornLook.of(player -> {
        var step = player.getAttribute(Attributes.STEP_HEIGHT);
        return step != null && step.hasModifier(Forms.FACE);
    }).hideBody().keepHead().hideArmor().keepSlot(EquipmentSlot.HEAD).hideHeldItems().hideCape();

    private EarlLook() {}

    @SubscribeEvent
    public static void onEarlLookSetup(FMLClientSetupEvent event) { LOOK.register(); }
}
