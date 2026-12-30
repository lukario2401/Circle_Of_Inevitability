package net.lukario.circleofinevitability.client.structure;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.model.CubeRig;
import net.lukario.circleofinevitability.structure.CatacombShade;
import net.lukario.circleofinevitability.structure.MaskedBeyonder;
import net.lukario.circleofinevitability.structure.Pirate;
import net.lukario.circleofinevitability.structure.StructureEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.io.Reader;

/** Draws who lives in the structures. Rigs and textures: tools/model_gen/structures/folk.py. */
public final class StructureFolk {

    private static final ModelLayerLocation MASKED = layer("masked_beyonder"), PIRATE = layer("pirate"), SHADE = layer("catacomb_shade");

    private StructureFolk() {}

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name), "main");
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/entity/structures/" + name + ".png");
    }

    private static LayerDefinition bake(ModelLayerLocation layer) {
        Identifier id = layer.model().withPath(name -> "structures/" + name + ".rig.json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).openAsReader()) {
            return CubeRig.bake(JsonParser.parseReader(reader).getAsJsonObject());
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load the rig " + id, e);
        }
    }

    // =========================
    // The masked guests
    // =========================

    static final class MaskedState extends HumanoidRenderState {
        int mask;
    }

    private static final class MaskedModel extends HumanoidModel<MaskedState> {
        private final ModelPart[] masks = new ModelPart[MaskedBeyonder.MASKS];
        private final ModelPart cloak, robe;

        MaskedModel(ModelPart root) {
            super(root);
            for (int i = 0; i < masks.length; i++) masks[i] = head.getChild("mask_" + i);
            cloak = body.getChild("cloak_back");
            robe = body.getChild("robe");
        }

        @Override
        public void setupAnim(MaskedState s) {
            super.setupAnim(s);
            for (int i = 0; i < masks.length; i++) masks[i].visible = i == s.mask;
            float walks = Math.min(1, s.walkAnimationSpeed);
            cloak.xRot += walks * .45f + Mth.sin(s.ageInTicks * .06f) * .03f;
            robe.xRot += Mth.sin(s.walkAnimationPos * .66f) * .06f * walks;
            // the hands together in front, as long as nothing happens
            if (s.attackTime <= 0) {
                rightArm.xRot = Mth.lerp(walks, -.75f, rightArm.xRot);
                leftArm.xRot = Mth.lerp(walks, -.75f, leftArm.xRot);
                rightArm.yRot = Mth.lerp(walks, -.55f, 0);
                leftArm.yRot = Mth.lerp(walks, .55f, 0);
            }
        }
    }

    // =========================
    // The pirates
    // =========================

    static final class PirateState extends HumanoidRenderState {
        boolean captain, aims;
    }

    private static final class PirateModel extends HumanoidModel<PirateState> {
        PirateModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(PirateState s) {
            super.setupAnim(s);
            head.getChild("captain_head").visible = s.captain;
            head.getChild("crew_head").visible = !s.captain;
            ModelPart coat = body.getChild("captain_body");
            coat.visible = s.captain;
            body.getChild("crew_body").visible = !s.captain;
            rightArm.getChild("right_coat_sleeve").visible = s.captain;
            leftArm.getChild("left_coat_sleeve").visible = s.captain;
            float walks = Math.min(1, s.walkAnimationSpeed);
            coat.getChild("tail_right").xRot = walks * .35f;
            coat.getChild("tail_left").xRot = walks * .35f;
            if (s.aims) {                                                           // the revolver up, at whoever he looks at
                rightArm.xRot = head.xRot - Mth.HALF_PI;
                rightArm.yRot = head.yRot - .06f;
                rightArm.zRot = 0;
            }
        }
    }

    // =========================
    // The shade
    // =========================

    private static final class ShadeModel extends HumanoidModel<HumanoidRenderState> {
        ShadeModel(ModelPart root) {
            super(root, RenderTypes::entityTranslucent);
        }

        @Override
        public void setupAnim(HumanoidRenderState s) {
            super.setupAnim(s);
            float t = s.ageInTicks;
            head.zRot = Mth.sin(t * .045f) * .12f;
            head.xRot += .15f;
            // the arms reach out, the fingers never quite still
            rightArm.xRot = -1.15f + Mth.sin(t * .07f) * .12f;
            leftArm.xRot = -1.0f + Mth.sin(t * .06f + 2) * .15f;
            rightArm.yRot = -.12f;
            leftArm.yRot = .12f;
            body.getChild("veil").xRot += Mth.sin(t * .05f) * .08f;
            body.getChild("robe").zRot = Mth.sin(t * .05f) * .03f;
        }
    }

    // =========================
    // Renderers
    // =========================

    private abstract static class Folk<T extends Mob, S extends HumanoidRenderState, M extends HumanoidModel<S>> extends HumanoidMobRenderer<T, S, M> {
        private final Identifier texture;

        Folk(EntityRendererProvider.Context context, M model, String texture) {
            super(context, model, .5f);
            this.texture = texture(texture);
            // they carry hats and hoods of their own: a helmet is not drawn over them
            layers.removeIf(layer -> layer instanceof net.minecraft.client.renderer.entity.layers.CustomHeadLayer);
        }

        @Override
        public Identifier getTextureLocation(S state) {
            return texture;
        }
    }

    private static final class MaskedRenderer extends Folk<MaskedBeyonder, MaskedState, MaskedModel> {
        MaskedRenderer(EntityRendererProvider.Context context) {
            super(context, new MaskedModel(context.bakeLayer(MASKED)), "masked_beyonder");
        }

        @Override
        public MaskedState createRenderState() {
            return new MaskedState();
        }

        @Override
        public void extractRenderState(MaskedBeyonder guest, MaskedState state, float partialTick) {
            super.extractRenderState(guest, state, partialTick);
            state.mask = Math.floorMod(guest.mask(), MaskedBeyonder.MASKS);
        }
    }

    private static final class PirateRenderer extends Folk<Pirate, PirateState, PirateModel> {
        PirateRenderer(EntityRendererProvider.Context context) {
            super(context, new PirateModel(context.bakeLayer(PIRATE)), "pirate");
        }

        @Override
        public PirateState createRenderState() {
            return new PirateState();
        }

        @Override
        public void extractRenderState(Pirate pirate, PirateState state, float partialTick) {
            super.extractRenderState(pirate, state, partialTick);
            state.captain = pirate.captain();
            state.aims = pirate.captain() && pirate.isAggressive();
        }
    }

    private static final class ShadeRenderer extends Folk<CatacombShade, HumanoidRenderState, ShadeModel> {
        private static final RenderType GLOW = RenderTypes.eyes(texture("catacomb_shade_glow"));
        private static final float SIZE = 1.3f;

        ShadeRenderer(EntityRendererProvider.Context context) {
            super(context, new ShadeModel(context.bakeLayer(SHADE)), "catacomb_shade");
            shadowRadius = 0;
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return GLOW;
                }
            });
        }

        @Override
        public HumanoidRenderState createRenderState() {
            return new HumanoidRenderState();
        }

        @Override
        protected void scale(HumanoidRenderState state, PoseStack pose) {
            pose.scale(SIZE, SIZE, SIZE);
            pose.translate(0, -.05f + Mth.sin(state.ageInTicks * .05f) * .04f, 0);
        }
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent
        public static void folkLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            for (ModelLayerLocation layer : new ModelLayerLocation[]{MASKED, PIRATE, SHADE}) event.registerLayerDefinition(layer, () -> bake(layer));
        }

        @SubscribeEvent
        public static void folkRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(StructureEntities.MASKED.get(), MaskedRenderer::new);
            event.registerEntityRenderer(StructureEntities.PIRATE.get(), PirateRenderer::new);
            event.registerEntityRenderer(StructureEntities.SHADE.get(), ShadeRenderer::new);
        }
    }
}
