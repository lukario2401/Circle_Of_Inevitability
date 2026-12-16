package net.lukario.circleofinevitability.client.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.door.DoorWatcher;
import net.lukario.circleofinevitability.item.artifacts.door.DoorWatcherEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws the Watcher of Someone Is Watching: a door of starlight with an eye in it. The stars, the eyes, the runes,
 * the tendril tips and the Worms of Star glow in the dark (the emissive map); the rest is lit as the world is.
 */
public final class DoorWatcherRenderer extends MobRenderer<DoorWatcherEntity, DoorWatcherRenderer.State, DoorWatcherModel> {
    public static final class State extends LivingEntityRenderState {
        /** How open its doors are drawn (0..1), whether it is acting, closing to leave, and a number to vary blinks. */
        public float open;
        public boolean acting, closing, watching;
        public int seed;
    }

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/entity/door/watcher.png");
    private static final RenderType GLOW = RenderTypes.eyes(
            Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/entity/door/watcher_emissive.png"));

    public DoorWatcherRenderer(EntityRendererProvider.Context context) {
        super(context, new DoorWatcherModel(context.bakeLayer(DoorWatcherModel.LAYER)), .3f);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return TEXTURE;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DoorWatcherEntity watcher, State state, float partialTick) {
        super.extractRenderState(watcher, state, partialTick);
        state.open = watcher.openness(partialTick);
        state.acting = watcher.acting() > 0;
        state.closing = state.open < .05f;
        state.watching = watcher.watchedId() >= 0;
        state.seed = watcher.getId();
    }

    /** It hangs in the air: only a faint shadow. */
    @Override
    protected float getShadowRadius(State state) {
        return super.getShadowRadius(state) * .5f;
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(DoorWatcherModel.LAYER, DoorWatcherModel::createLayer);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(DoorWatcher.WATCHER.get(), DoorWatcherRenderer::new);
        }
    }
}
