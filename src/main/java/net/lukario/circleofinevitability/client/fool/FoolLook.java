package net.lukario.circleofinevitability.client.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.uniqueness.WornLook;
import net.lukario.circleofinevitability.client.uniqueness.WornMist;
import net.lukario.circleofinevitability.item.artifacts.fool.Fool;
import net.lukario.circleofinevitability.item.artifacts.fool.FoolUnsealed;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * How the Fool's mask makes its wearer look, to everyone who sees them: nothing of them shows but the mask (drawn by
 * the mask's own worn model) and a gray cloak (FoolCloak), with gray fog curling round them (WornMist). Their skin,
 * other armour, elytra, held items and vanilla cape are hidden, and in first person their bare arm too.
 * Unsealed (FoolUnsealed) the fog is thicker and the cape longer; the cracked mask is its own equipment asset.
 * Built on the shared WornLook helper.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FoolLook {

    /** The cloak's texture (tools/item_art/fool_cloak.py paints it). */
    public static final String TEXTURE = "textures/entity/fool/cloak.png";
    /** How thick the gray fog is (1 = WornMist's usual amount). */
    public static final float FOG_DENSITY = 1.1f;
    /** Unsealed (FoolUnsealed): the fog pours out thicker. */
    public static final float FOG_DENSITY_UNSEALED = 2.4f;

    private static final WornMist FOG = WornMist.gray().density(FOG_DENSITY);
    private static final WornMist FOG_UNSEALED = WornMist.gray().density(FOG_DENSITY_UNSEALED);

    public static final WornLook LOOK = WornLook.of(Fool.UNIQUENESS)
            .hideEverything()
            .texture(TEXTURE)
            .size(FoolCloakShape.TEXTURE_SIZE, FoolCloakShape.TEXTURE_SIZE)
            .piece(new FoolCloak())
            .aura((wearer, ownView) -> (FoolUnsealed.unsealed(wearer.getItemBySlot(EquipmentSlot.HEAD)) ? FOG_UNSEALED : FOG)
                    .tick(wearer, ownView));

    private FoolLook() {}

    @SubscribeEvent
    public static void onFoolLookSetup(FMLClientSetupEvent event) {
        LOOK.register();
    }
}
