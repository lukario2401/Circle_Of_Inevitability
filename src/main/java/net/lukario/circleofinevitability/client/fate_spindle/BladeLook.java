package net.lukario.circleofinevitability.client.fate_spindle;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.animation.FirstPersonSwing;
import net.lukario.circleofinevitability.client.mixin.WornLookLayerAccess;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindle;
import net.lukario.circleofinevitability.particles.fx.LiveLooks;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Puts the Judge's blade (BladeBound) on the arm that strikes: for everyone on the arm of the player's model, so that it goes along with every pose
 * and swing, and in the bearer's own view with their hand or with what it holds. Whether they have it, how far it has grown and how fresh the last cut
 * is, SpindleBearers knows. What the hand holds is still drawn by whoever draws it; this only adds to it.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BladeLook {

    /** Drawn after the body and what it holds (order 0). */
    private static final int ORDER = 1;
    /** It is never darker than under so much light from blocks (0..15). */
    private static final int LIT = 7;
    /** The renderers our layer was added to (they are made anew when the resources are loaded again). */
    private static final Set<Object> RENDERERS = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean failed;

    private BladeLook() {}

    /** What the blade grows out of. */
    private static BladeBound.Hold hold(ItemStack stack) {
        if (FateSpindle.isSpindle(stack)) return BladeBound.Hold.SPINDLE;
        return stack.isEmpty() || !stack.isDamageableItem() ? BladeBound.Hold.EMPTY : BladeBound.Hold.WEAPON;
    }

    /** place: where the fist is, from where 'worn' was begun; other: the hand with the spindle in it, null: this one or none. */
    private static void draw(LiveLooks.Worn worn, float[] place, float size, BladeBound.Hold hold, SpindleBearers.Bearer bearer, float age, float partial, float @Nullable [] other,
                             boolean own) {
        LiveMesh solid = worn.solid, soft = worn.soft, glow = worn.glow;
        solid.push().apply(place).size(size);
        soft.push().apply(place).size(size);
        glow.push().apply(place).size(size);
        float grown = Mth.lerp(partial, bearer.grownO, bearer.grown), cut = Mth.lerp(partial, bearer.cutO, bearer.cut);
        BladeBound.draw(solid, soft, glow, hold, age, grown, cut * cut, other, own, Mth.lerp(partial, bearer.worldO, bearer.world));
        solid.pop();
        soft.pop();
        glow.pop();
    }

    private static void failed(RuntimeException e) {
        failed = true;
        CircleOfInevitability.LOGGER.error("The Judge's blade could not be drawn and is not shown any more", e);
    }

    // =========================
    // On the arm, for everyone
    // =========================

    @SubscribeEvent
    public static boolean onBladeLookRender(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (!failed && event.getState() instanceof AvatarRenderState state && SpindleBearers.withBlade(state.id) != null) addLayerTo(event.getRenderer());
        return false;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addLayerTo(Object renderer) {
        if (renderer == null || !RENDERERS.add(renderer)) return;
        if (renderer instanceof WornLookLayerAccess access && renderer instanceof RenderLayerParent parent) access.coi$layers().add(new Layer(parent));
    }

    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
            if (failed) return;
            SpindleBearers.Bearer bearer = SpindleBearers.withBlade(state.id);
            Minecraft minecraft = Minecraft.getInstance();
            if (bearer == null || minecraft.level == null || !(minecraft.level.getEntity(state.id) instanceof Player player)) return;
            boolean right = player.getMainArm() == HumanoidArm.RIGHT, slim = HandGear.slim(player);
            PlayerModel model = getParentModel();
            ModelPart arm = right ? model.rightArm : model.leftArm;
            if (!arm.visible) return;
            float[] other = FateSpindle.isSpindle(player.getOffhandItem()) && !FateSpindle.isSpindle(player.getMainHandItem()) ? fist(pose, right ? model.leftArm : model.rightArm, !right, slim) : null;
            pose.pushPose();
            try {
                arm.translateAndRotate(pose);
                LiveLooks.Worn worn = bearer.worn().begin(pose, SpindleBearers.atLeast(light, LIT));
                float partial = state.ageInTicks - (float) Math.floor(state.ageInTicks);
                BladeLook.draw(worn, BladeBound.onArm(right, slim), 1, hold(player.getMainHandItem()), bearer, state.ageInTicks, partial, other, false);
                worn.submit(collector, ORDER);
            } catch (RuntimeException e) {
                failed(e);
            } finally {
                pose.popPose();
            }
        }

        /** Where that arm's fist is, as the camera sees it. */
        private static float[] fist(PoseStack pose, ModelPart arm, boolean right, boolean slim) {
            pose.pushPose();
            arm.translateAndRotate(pose);
            Matrix4f m = new Matrix4f(pose.last().pose());
            pose.popPose();
            float[] p = BladeBound.fist(right, slim);
            return new float[]{m.m00() * p[0] + m.m10() * p[1] + m.m20() * p[2] + m.m30(), m.m01() * p[0] + m.m11() * p[1] + m.m21() * p[2] + m.m31(), m.m02() * p[0] + m.m12() * p[1] + m.m22() * p[2] + m.m32()};
        }
    }

    // =========================
    // In the bearer's own view
    // =========================

    /** Before whoever draws that hand themselves and ends the event there (HandGear, FirstPersonSwing). Never ends it. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onBladeLookHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (failed || player == null || event.getHand() != InteractionHand.MAIN_HAND) return false;
        SpindleBearers.Bearer bearer = SpindleBearers.withBlade(player.getId());
        if (bearer == null || Minecraft.getInstance().getCameraEntity() != player || player.isScoping()
                || player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) return false;
        ItemStack stack = event.getItemStack();
        BladeBound.Hold hold = hold(stack);
        boolean right = player.getMainArm() == HumanoidArm.RIGHT, slim = HandGear.slim(player);
        float partial = event.getPartialTick(), age = player.tickCount + partial;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            if (hold == BladeBound.Hold.WEAPON) FirstPersonSwing.toMainHandItem(pose, player, stack, event.getEquipProgress(), event.getSwingProgress(), partial);
            else {
                HandGear.bareArm(pose, right, slim, hold == BladeBound.Hold.SPINDLE ? HandGear.steadyEquip(right, age, event.getEquipProgress()) : event.getEquipProgress(), event.getSwingProgress());
            }
            LiveLooks.Worn worn = bearer.worn().begin(pose, SpindleBearers.atLeast(event.getPackedLight(), LIT));
            if (hold != BladeBound.Hold.WEAPON && !stack.isEmpty()) {
                // the arm is not to be seen with something in it: the blade stands in the view itself then, and only swings with the arm
                float[] rest = atRest(right, slim);
                worn.solid.apply(rest);
                worn.soft.apply(rest);
                worn.glow.apply(rest);
            }
            draw(worn, BladeBound.inView(right, stack.isEmpty() ? BladeBound.Hold.EMPTY : hold == BladeBound.Hold.WEAPON ? hold : BladeBound.Hold.SPINDLE), BladeBound.viewSize(hold), hold, bearer, age, partial, null, true);
            worn.submit(event.getNodeCollector(), ORDER);
        } catch (RuntimeException e) {
            failed(e);
        } finally {
            pose.popPose();
        }
        return false;
    }

    private static final float[][] AT_REST = new float[4][];

    /** Undoes the arm at rest: after it a point is in blocks from the eye (right, up, toward the viewer), carried along by the swing. */
    private static float[] atRest(boolean right, boolean slim) {
        int i = (right ? 0 : 1) + (slim ? 2 : 0);
        if (AT_REST[i] == null) {
            PoseStack rest = new PoseStack();
            HandGear.bareArm(rest, right, slim, 0, 0);
            Matrix4f m = new Matrix4f(rest.last().pose()).invert();
            AT_REST[i] = new float[]{m.m00(), m.m10(), m.m20(), m.m30(), m.m01(), m.m11(), m.m21(), m.m31(), m.m02(), m.m12(), m.m22(), m.m32()};
        }
        return AT_REST[i];
    }
}
