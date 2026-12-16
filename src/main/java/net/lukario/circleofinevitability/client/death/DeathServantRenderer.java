package net.lukario.circleofinevitability.client.death;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.death.DeathServant;
import net.lukario.circleofinevitability.item.artifacts.death.DeathServants;
import net.lukario.circleofinevitability.item.artifacts.death.ServantMode;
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

/** Draws the Death servant: bright soul fire while the lantern is awake, a greyed, guttering echo while it is sealed. */
public final class DeathServantRenderer extends MobRenderer<DeathServant, DeathServantRenderer.State, DeathServantModel> {
    public static final class State extends LivingEntityRenderState {
        public boolean awake = true, guarding;
        public float attackTime, casting;
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/entity/death/" + name + ".png");
    }

    private static final Identifier AWAKE = texture("servant_awake"), SEALED = texture("servant_sealed");
    private static final RenderType AWAKE_GLOW = RenderTypes.eyes(texture("servant_awake_emissive")),
            SEALED_GLOW = RenderTypes.eyes(texture("servant_sealed_emissive"));

    public DeathServantRenderer(EntityRendererProvider.Context context) {
        super(context, new DeathServantModel(context.bakeLayer(DeathServantModel.LAYER)), .4f);
        addLayer(new EyesLayer<>(this) {
            private boolean awake = true;

            @Override
            public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
                awake = state.awake;
                super.submit(pose, collector, light, state, yRot, xRot);
            }

            @Override
            public RenderType renderType() {
                return awake ? AWAKE_GLOW : SEALED_GLOW;
            }
        });
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return state.awake ? AWAKE : SEALED;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DeathServant servant, State state, float partialTick) {
        super.extractRenderState(servant, state, partialTick);
        state.awake = servant.awake();
        state.guarding = servant.mode() == ServantMode.GUARD;
        state.attackTime = servant.getAttackAnim(partialTick);
        state.casting = Math.max(0, servant.castingTicks() - partialTick);
    }

    /** A floating spirit casts only a faint shadow. */
    @Override
    protected float getShadowRadius(State state) {
        return super.getShadowRadius(state) * .6f;
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent
        public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(DeathServantModel.LAYER, DeathServantModel::createLayer);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(DeathServants.SERVANT.get(), DeathServantRenderer::new);
        }
    }
}
