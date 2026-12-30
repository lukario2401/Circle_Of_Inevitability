package net.lukario.circleofinevitability.client.accessory;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.backpack.BackpackLayer;
import net.lukario.circleofinevitability.client.backpack.BackpackScreen;
import net.lukario.circleofinevitability.client.mixin.WornLookLayerAccess;
import net.lukario.circleofinevitability.client.revolver.CylinderScreen;
import net.lukario.circleofinevitability.client.revolver.RevolverClient;
import net.lukario.circleofinevitability.item.backpack.BackpackMenu;
import net.lukario.circleofinevitability.item.revolver.CylinderMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Client setup of the accessories, the backpacks and the revolvers. */
public final class AccessoryClient {

    private AccessoryClient() {}

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void onAccessorySetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                BackpackMenu.TYPES.forEach(type -> MenuScreens.register(type.get(), BackpackScreen::new));
                CylinderMenu.TYPES.forEach(type -> MenuScreens.register(type.get(), CylinderScreen::new));
                RevolverClient.register();
            });
        }
    }

    /** Player renderers that already have the layer (they are made again after a resource reload). */
    private static final Set<Object> RENDERERS = Collections.newSetFromMap(new WeakHashMap<>());

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Layers {
        @SuppressWarnings({"unchecked", "rawtypes"})
        @SubscribeEvent
        public static boolean onAccessoryRender(RenderLivingEvent.Pre<?, ?, ?> event) {
            Object renderer = event.getRenderer();
            if (event.getState() instanceof AvatarRenderState && renderer instanceof WornLookLayerAccess access
                    && renderer instanceof RenderLayerParent parent && RENDERERS.add(renderer))
                access.coi$layers().add(new BackpackLayer(parent));
            return false;
        }
    }
}
