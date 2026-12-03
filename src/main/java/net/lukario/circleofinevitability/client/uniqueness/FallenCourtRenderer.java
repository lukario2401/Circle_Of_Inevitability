package net.lukario.circleofinevitability.client.uniqueness;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
import net.minecraft.client.renderer.SubmitNodeCollector;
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

/** Draws the Fallen Court (court palette; the Fallen Emperor in its own) with burning gold eyes, sunk while rising. */
public final class FallenCourtRenderer extends MobRenderer<FallenCourtier, FallenCourtRenderer.State, FallenCourtModel> {
    public static final class State extends LivingEntityRenderState {
        public int rank, mood;
        public float rise = 1;
        public float attackTime;
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/entity/black_emperor/" + name + ".png");
    }

    private static final Identifier COURT = texture("court"), EMPEROR = texture("emperor");
    private static final RenderType COURT_GLOW = RenderTypes.eyes(texture("court_emissive")),
            EMPEROR_GLOW = RenderTypes.eyes(texture("emperor_emissive"));

    public FallenCourtRenderer(EntityRendererProvider.Context context) {
        super(context, new FallenCourtModel(context.bakeLayer(FallenCourtModel.LAYER)), .5f);
        addLayer(new EyesLayer<>(this) {
            private boolean emperor;

            @Override
            public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
                emperor = state.rank == FallenCourtier.EMPEROR;
                super.submit(pose, collector, light, state, yRot, xRot);
            }

            @Override
            public RenderType renderType() {
                return emperor ? EMPEROR_GLOW : COURT_GLOW;
            }
        });
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return state.rank == FallenCourtier.EMPEROR ? EMPEROR : COURT;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FallenCourtier courtier, State state, float partialTick) {
        super.extractRenderState(courtier, state, partialTick);
        state.rank = courtier.rank();
        state.mood = courtier.mood();
        state.rise = Math.clamp((courtier.tickCount + partialTick) / FallenCourtier.RISE_TICKS, 0f, 1f);
        state.attackTime = courtier.getAttackAnim(partialTick);
    }

    @Override
    protected void scale(State state, PoseStack pose) {
        if (state.rise < 1) {
            float t = state.rise;
            pose.translate(0, (1 - t * t * (3 - 2 * t)) * 2.1f, 0);
        }
    }

    @Override
    protected float getShadowRadius(State state) {
        return super.getShadowRadius(state) * state.rise;
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(FallenCourtModel.LAYER, FallenCourtModel::createLayer);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(FallenCourt.COURTIER.get(), FallenCourtRenderer::new);
        }
    }
}
