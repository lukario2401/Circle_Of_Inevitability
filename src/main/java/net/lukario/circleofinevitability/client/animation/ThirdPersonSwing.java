package net.lukario.circleofinevitability.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.mixin.WornLookLayerAccess;
import net.lukario.circleofinevitability.client.uniqueness.HandGear;
import net.lukario.circleofinevitability.client.uniqueness.WornLook;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderAvatarEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Third person (F5, and every other player you see): while a swing plays for a player, their sword arm gets our
 * own arm pose instead of vanilla's "holding an item" pose, and vanilla's attack swing is switched off for that
 * frame. The held sword follows the arm by itself.
 *
 * How (26.2 / Forge 65): RenderAvatarEvent.Pre runs before the model is posed, with the render state. We set
 * state.rightArmPose (or left) to SWING, a HumanoidModel.ArmPose made with Forge's ArmPose.create, and
 * state.attackTime to 0. HumanoidModel.setupAnim then calls our transformer for that arm. Vanilla fills the
 * render state again every frame, so nothing needs restoring, and it must not be restored in Post: the model
 * is drawn later in the frame from the same state. Model parts are reset by every setupAnim.
 *
 * Pose.off: the other arm gets the same arm pose while that hand is empty.
 * Pose.hold: turns the item in the fist, which vanilla's item layer cannot do. So while such a swing (or any swing of a forged
 * weapon, so that the weapon never changes hands in between) plays, the hand's item is cleared from the render state and a
 * layer of ours draws it as ItemInHandLayer does, with the turn at the grip. An item drawn as HandGear is left alone: its own
 * drawing may ask holdOf(player).
 * If ArmPose.create fails (Forge did not extend the enum), third person just stays vanilla.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ThirdPersonSwing {

    private static final Map<Integer, SwingAnimation.Pose> THIS_FRAME = new HashMap<>(); // entity id -> pose to draw
    private static HumanoidModel.ArmPose swingPose;
    private static final Set<Integer> HELD_BY_US = new HashSet<>();                     // entity ids whose item our layer draws
    private static final Set<Object> RENDERERS = Collections.newSetFromMap(new WeakHashMap<>()); // those that have our layer
    private static boolean triedCreate;
    private static boolean failed; // after one error: vanilla for the rest of the session

    /** Pose.hold's pitch + lets the tip fall forward and down, toward along the arm. In the item's space at the grip that is a turn about -x. */
    private static final float HOLD_PITCH_SIGN = -1;
    /** The middle of the fist, in the space an item is drawn in there (blocks). */
    private static final float GRIP_Y = -2 / 16f, GRIP_Z = 1.5f / 16f;

    private ThirdPersonSwing() {}

    /** The pose this player is drawn in this frame (as authored, for a right hand), or null: for a look that draws the held item itself. Its hold turn goes through turnHold. */
    public static SwingAnimation.@Nullable Pose holdOf(Player player) {
        return player == null ? null : THIS_FRAME.get(player.getId());
    }

    /**
     * Turns the item in the fist by the pose's hold, in the space vanilla's ItemInHandLayer gives an item, round the middle of the
     * fist (tools/swing_stage/render.py has the same GRIP). 'pose' is mirrored already for a left hand.
     */
    public static void turnHold(PoseStack poseStack, SwingAnimation.Pose pose) {
        poseStack.translate(0, GRIP_Y, GRIP_Z);
        poseStack.mulPose(Axis.ZP.rotationDegrees(pose.holdRoll));
        poseStack.mulPose(Axis.YP.rotationDegrees(pose.holdYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(HOLD_PITCH_SIGN * pose.holdPitch));
        poseStack.translate(0, -GRIP_Y, -GRIP_Z);
    }

    /** Our arm pose, made on first use. Null if Forge could not make it (third person then stays vanilla). */
    private static HumanoidModel.ArmPose swingPose() {
        if (!triedCreate) {
            triedCreate = true;
            try {
                swingPose = HumanoidModel.ArmPose.create("CIRCLE_OF_INEVITABILITY_SWING", false, false, ThirdPersonSwing::applyTransform);
            } catch (Throwable e) {
                swingPose = null;
                CircleOfInevitability.LOGGER.warn("Swing animations: could not add an arm pose, third-person swings stay vanilla", e);
            }
        }
        return swingPose;
    }

    @SubscribeEvent
    public static void onThirdPersonSwingRenderAvatar(RenderAvatarEvent.Pre event) {
        AvatarRenderState state = event.getState();
        THIS_FRAME.remove(state.id);
        HELD_BY_US.remove(state.id);
        Minecraft minecraft = Minecraft.getInstance();
        if (failed || minecraft.level == null) return;
        try {
            if (!(minecraft.level.getEntity(state.id) instanceof Player player)) return;
            boolean thrown = SwingPlayer.handEmpty(player);                 // a spear that has left the hand
            if (thrown) (state.mainArm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState).clear();
            SwingAnimation.Pose pose = SwingPlayer.poseFor(player, minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            if (pose == null) return;
            if (state.isUsingItem && state.useItemHand == InteractionHand.MAIN_HAND) return;  // eating, blocking...: vanilla
            boolean right = state.mainArm == HumanoidArm.RIGHT;
            HumanoidModel.ArmPose current = right ? state.rightArmPose : state.leftArmPose;
            ItemStack held = player.getMainHandItem();
            boolean forged = SpiritWeapons.isForged(held);
            if (current != HumanoidModel.ArmPose.ITEM && current != HumanoidModel.ArmPose.EMPTY
                    && !(forged && current == HumanoidModel.ArmPose.SPEAR)) return; // crossbow, spear...: vanilla
            HumanoidModel.ArmPose ours = swingPose();
            if (ours == null) return;

            THIS_FRAME.put(state.id, pose);
            if (right) state.rightArmPose = ours;
            else state.leftArmPose = ours;
            if ((pose.offPitch != 0 || pose.offYaw != 0 || pose.offRoll != 0) && player.getOffhandItem().isEmpty()
                    && (right ? state.leftArmPose : state.rightArmPose) == HumanoidModel.ArmPose.EMPTY) {
                if (right) state.leftArmPose = ours;
                else state.rightArmPose = ours;
            }
            boolean turned = pose.holdPitch != 0 || pose.holdYaw != 0 || pose.holdRoll != 0;
            if (!thrown && (forged || turned) && !held.isEmpty() && HandGear.gearOf(held) == null) {
                HELD_BY_US.add(state.id);
                (right ? state.rightHandItemState : state.leftHandItemState).clear();   // our layer draws it
            }
            if (state.attackArm == state.mainArm) state.attackTime = 0f;  // no vanilla swing on top of ours
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    /** Called by HumanoidModel.setupAnim for each arm that has our pose: the sword arm, and the other one when the pose moves it. Angles in the pose are degrees. */
    private static void applyTransform(HumanoidModel<? extends HumanoidRenderState> model, HumanoidRenderState state, HumanoidArm arm) {
        if (failed || !(state instanceof AvatarRenderState avatar)) return;
        SwingAnimation.Pose pose = THIS_FRAME.get(avatar.id);
        if (pose == null) return;
        try {
            if (avatar.mainArm == HumanoidArm.LEFT) pose = pose.mirrored();
            ModelPart part = model.getArm(arm);
            if (arm != avatar.mainArm) {
                // outward is the other way round on this side; the shoulders are moved by the sword arm's turn
                part.xRot = part.xRot * 0.5F + pose.offPitch * Mth.DEG_TO_RAD;
                part.yRot = (pose.bodyYaw - pose.offYaw) * Mth.DEG_TO_RAD;
                part.zRot = -pose.offRoll * Mth.DEG_TO_RAD;
                return;
            }
            part.xRot = part.xRot * 0.5F + pose.armPitch * Mth.DEG_TO_RAD;   // keeps half the walking swing, like vanilla's ITEM pose
            part.yRot = pose.armYaw * Mth.DEG_TO_RAD;
            part.zRot = pose.armRoll * Mth.DEG_TO_RAD;
            float body = pose.bodyYaw * Mth.DEG_TO_RAD;
            if (body != 0f) {
                // twist the upper body and move both shoulders with it, as vanilla's setupAttackAnimation does
                model.body.yRot = body;
                model.rightArm.z = Mth.sin(body) * 5.0F * state.ageScale;
                model.rightArm.x = -Mth.cos(body) * 5.0F * state.ageScale;
                model.leftArm.z = -Mth.sin(body) * 5.0F * state.ageScale;
                model.leftArm.x = Mth.cos(body) * 5.0F * state.ageScale;
                part.yRot += body;
            }
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    // ---- the item, turned in the fist

    @SubscribeEvent
    public static void onThirdPersonSwingAddLayer(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (!failed && event.getState() instanceof AvatarRenderState) addLayerTo(event.getRenderer());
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
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
            if (failed || !HELD_BY_US.contains(state.id)) return;
            SwingAnimation.Pose pose = THIS_FRAME.get(state.id);
            Minecraft minecraft = Minecraft.getInstance();
            if (pose == null || minecraft.level == null || !(minecraft.level.getEntity(state.id) instanceof Player player)) return;
            boolean right = state.mainArm == HumanoidArm.RIGHT;
            PlayerModel model = getParentModel();
            ModelPart arm = right ? model.rightArm : model.leftArm;
            if (!arm.visible || WornLook.hidesHeld(state.id)) return;       // the look they have on has no arm, or nothing in it
            poseStack.pushPose();
            try {
                // as vanilla (PlayerModel.translateToHand, ItemInHandLayer): a slim arm's fist is half a pixel further in
                float in = HandGear.slim(player) ? right ? .5f : -.5f : 0;
                arm.x += in;
                arm.translateAndRotate(poseStack);
                arm.x -= in;
                poseStack.mulPose(Axis.XP.rotationDegrees(-90));
                poseStack.mulPose(Axis.YP.rotationDegrees(180));
                poseStack.translate((right ? 1 : -1) / 16f, .125f, -.625f);
                turnHold(poseStack, right ? pose : pose.mirrored());
                minecraft.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, player.getMainHandItem(),
                        right ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.THIRD_PERSON_LEFT_HAND, poseStack, collector, light);
            } catch (RuntimeException e) {
                fail(e);
            } finally {
                poseStack.popPose();
            }
        }
    }

    private static void fail(RuntimeException e) {
        failed = true;
        THIS_FRAME.clear();
        HELD_BY_US.clear();
        CircleOfInevitability.LOGGER.error("Swing animations: third-person posing failed, using vanilla swings from now on", e);
    }

    @SubscribeEvent
    public static void onThirdPersonSwingClientTick(TickEvent.ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null && !THIS_FRAME.isEmpty()) { // left the world
            THIS_FRAME.clear();
            HELD_BY_US.clear();
        }
    }
}
