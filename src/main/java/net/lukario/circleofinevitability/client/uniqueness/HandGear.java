package net.lukario.circleofinevitability.client.uniqueness;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.mixin.WornLookLayerAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * Gear worn ON the hand that holds it (a glove, a gauntlet, claws, rings): instead of being drawn as a held item, it
 * is drawn fitted round the arm, in third person for everyone who sees the holder and in first person as your own arm.
 * Client only. Held in either hand; each hand that holds it wears it.
 *
 *   public static final HandGear GLOVE = HandGear.of(stack -> MyGlove.is(stack))
 *           .texture("textures/item/my_glove_model.png")        // 64 x 64 unless .size(w, h)
 *           .shape(new MyGloveShape())                          // a HandGear.Shape: faces in the arm's pixels
 *           .aura((holder, stack, right, ownView) -> ...);       // optional, particles at the hand every client tick
 *
 *   @SubscribeEvent   // on the MOD bus, Dist.CLIENT
 *   public static void onSetup(FMLClientSetupEvent event) { GLOVE.register(); }
 *
 * The shape builds two meshes every frame (QuadMesh, the arm part's pixels: y down, the hand is the bottom of the arm
 * cube, front -z): lit faces, drawn lit like the holder, and glow faces, drawn full bright in Shape.glow's colour
 * (alpha = how strongly). It is told which arm, whether the holder has slim (Alex) arms and whether it is the
 * first-person arm (which shows the arm from the elbow up to near the shoulder, so cover more of it there).
 *
 * Third person: the held item of that hand is not drawn (RenderLivingEvent.Pre clears it from the render state) and a
 * layer added to each player renderer draws the shape on model.rightArm / leftArm, so it follows every swing and pose.
 * First person: RenderHandEvent for that hand is cancelled and the shape is drawn where vanilla draws a bare arm, with
 * the same swing; the arm itself is not drawn (cover it). Documented in docs/SEALED_ARTIFACTS.md ("Gear worn on the
 * hand"). The Hanged Man's glove (client/hanged_man/HangedManGlove) uses it.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class HandGear {

    /** Auras run for holders this close to the camera (blocks). */
    public static final double RANGE = 48;
    /** The light value that draws a face at full brightness. */
    public static final int FULL_BRIGHT = 0xF000F0;

    /** What the gear looks like on an arm, built every frame. */
    public interface Shape {
        /**
         * Add this frame's faces: 'lit' (lit like the holder) and 'glow' (full bright, in glow(...)'s colour), both
         * cleared before. 'ageInTicks' counts up smoothly (for swaying and pulsing).
         */
        void build(ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson, float ageInTicks,
                   QuadMesh lit, QuadMesh glow);

        /** The glow faces' colour this frame, ARGB (alpha = strength; 0 hides them). */
        default int glow(ItemStack stack, float ageInTicks) {
            return 0xFFFFFFFF;
        }

        /**
         * As build(stack, ...), told who holds it (for gear that moves on its own: a die that rolls when its holder's
         * roll packet arrives). By default it calls build(stack, ...).
         */
        default void build(Player holder, ItemStack stack, boolean rightArm, boolean slim, boolean firstPerson,
                           float ageInTicks, QuadMesh lit, QuadMesh glow) {
            build(stack, rightArm, slim, firstPerson, ageInTicks, lit, glow);
        }

        /** As glow(stack, age), told who holds it. By default it calls glow(stack, age). */
        default int glow(Player holder, ItemStack stack, float ageInTicks) {
            return glow(stack, ageInTicks);
        }

        /**
         * The colour the lit faces are multiplied by this frame, ARGB (white: as painted). Lets one texture shift
         * colour, as the Wheel of Fortune's die turns gold with Luck and violet with Hex.
         */
        default int tint(Player holder, ItemStack stack, float ageInTicks) {
            return 0xFFFFFFFF;
        }
    }

    /** Particles (or anything) at a holder's hand, once a client tick. 'ownView' is your own hand in first person. */
    public interface Aura {
        void tick(Player holder, ItemStack stack, boolean rightArm, boolean ownView);
    }

    private static final List<HandGear> GEAR = new CopyOnWriteArrayList<>();
    private static final Set<Object> RENDERERS = Collections.newSetFromMap(new WeakHashMap<>());
    private static boolean firstPersonFailed;

    private final Predicate<ItemStack> matches;
    private Identifier texture;
    private RenderType renderType;
    private int textureWidth = 64, textureHeight = 64;
    private Shape shape;
    private Aura aura;
    private boolean steady;

    private HandGear(Predicate<ItemStack> matches) {
        this.matches = matches;
    }

    /** Gear worn by whoever holds a stack 'matches' accepts. */
    public static HandGear of(Predicate<ItemStack> matches) {
        return new HandGear(matches);
    }

    /** The texture its faces use ("textures/..." in this mod), 64 x 64 unless size(...) says. */
    public HandGear texture(String path) {
        this.texture = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, path);
        this.renderType = null;
        return this;
    }

    /** The texture's size in pixels (QuadMesh rects are in these pixels). */
    public HandGear size(int width, int height) {
        this.textureWidth = width;
        this.textureHeight = height;
        return this;
    }

    public HandGear shape(Shape shape) {
        this.shape = shape;
        return this;
    }

    public HandGear aura(Aura aura) {
        this.aura = aura;
        return this;
    }

    /**
     * In first person, ignore the re-equip dip once the gear has settled in the hand: gear whose stack changes often
     * (a die repainted with its holder's Luck) would otherwise bob down and up each time. It still rises into the
     * hand when first taken out.
     */
    public HandGear steady() {
        this.steady = true;
        return this;
    }

    /** Turns it on. Call once (client setup); a second call does nothing. */
    public HandGear register() {
        if (!GEAR.contains(this)) GEAR.add(this);
        return this;
    }

    /** True if 'stack' is worn as this gear. */
    public boolean matches(ItemStack stack) {
        return stack != null && !stack.isEmpty() && matches.test(stack);
    }

    /** The registered gear 'stack' is, or null. */
    public static HandGear gearOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        for (HandGear gear : GEAR) if (gear.matches(stack)) return gear;
        return null;
    }

    /** What 'player' holds in their right or left arm (main hand or off hand, by their main arm). */
    public static ItemStack inArm(Player player, boolean rightArm) {
        boolean mainIsRight = player.getMainArm() == HumanoidArm.RIGHT;
        return rightArm == mainIsRight ? player.getMainHandItem() : player.getOffhandItem();
    }

    /** Roughly where a holder's hand is in the world (hanging at their side), for particles. */
    public static Vec3 handPos(Player player, boolean rightArm, float partialTick) {
        double yaw = Math.toRadians(Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot));
        double side = rightArm ? .37 : -.37;
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw);
        Vec3 at = player.getPosition(partialTick);
        double y = player.isCrouching() ? .55 : .72;
        return new Vec3(at.x + rx * side + fx * .08, at.y + y, at.z + rz * side + fz * .08);
    }

    // ---- slim arms: read by name (the game ships unobfuscated), wide when anything about it changes

    private static Method getSkin, model;
    private static boolean skinUnreadable;

    /** True if the player has slim (Alex) arms. */
    public static boolean slim(Player player) {
        if (skinUnreadable || player == null) return false;
        try {
            if (getSkin == null) getSkin = player.getClass().getMethod("getSkin");
            Object skin = getSkin.invoke(player);
            if (skin == null) return false;
            if (model == null) model = skin.getClass().getMethod("model");
            return String.valueOf(model.invoke(skin)).toUpperCase(java.util.Locale.ROOT).contains("SLIM");
        } catch (Throwable e) {
            skinUnreadable = true;
            CircleOfInevitability.LOGGER.warn("Hand gear: can't tell slim arms, drawing every arm wide", e);
            return false;
        }
    }

    // ---- third person: hide the held item, draw on the arm

    @SubscribeEvent
    public static boolean onHandGearRender(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (GEAR.isEmpty() || !(event.getState() instanceof AvatarRenderState state)) return false;
        addLayerTo(event.getRenderer());
        Player player = playerOf(state);
        if (player == null) return false;
        if (gearOf(inArm(player, true)) != null) state.rightHandItemState.clear();
        if (gearOf(inArm(player, false)) != null) state.leftHandItemState.clear();
        return false;
    }

    private static Player playerOf(AvatarRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return null;
        Entity entity = minecraft.level.getEntity(state.id);
        return entity instanceof Player player ? player : null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addLayerTo(Object renderer) {
        if (renderer == null || RENDERERS.contains(renderer)) return;
        RENDERERS.add(renderer);
        if (!(renderer instanceof WornLookLayerAccess access) || !(renderer instanceof RenderLayerParent parent)) return;
        access.coi$layers().add(new Layer(parent));
    }

    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                           float yRot, float xRot) {
            if (GEAR.isEmpty()) return;
            Player player = playerOf(state);
            if (player == null) return;
            PlayerModel model = getParentModel();
            for (boolean right : new boolean[]{true, false}) {
                ItemStack stack = inArm(player, right);
                HandGear gear = gearOf(stack);
                ModelPart arm = right ? model.rightArm : model.leftArm;
                if (gear == null || gear.shape == null || gear.texture == null || !arm.visible) continue;
                pose.pushPose();
                arm.translateAndRotate(pose);
                gear.draw(pose, collector, light, player, stack, right, slim(player), false, state.ageInTicks);
                pose.popPose();
            }
        }
    }

    // ---- first person: your own arm

    // before FirstPersonSwing, which would otherwise draw the glove as a held item mid-swing
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onHandGearFirstPerson(RenderHandEvent event) {
        if (GEAR.isEmpty() || firstPersonFailed) return false;
        ItemStack stack = event.getItemStack();
        HandGear gear = gearOf(stack);
        Player player = Minecraft.getInstance().player;
        if (gear == null || gear.shape == null || gear.texture == null || player == null) return false;
        HumanoidArm arm = event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean right = arm == HumanoidArm.RIGHT, slim = slim(player);
        float age = player.tickCount + event.getPartialTick();
        float equip = gear.steady ? steadyEquip(right, age, event.getEquipProgress()) : event.getEquipProgress();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            bareArm(pose, right, slim, equip, event.getSwingProgress());
            gear.draw(pose, event.getNodeCollector(), event.getPackedLight(), player, stack, right, slim, true, age);
            return true;
        } catch (RuntimeException e) {
            firstPersonFailed = true;
            CircleOfInevitability.LOGGER.error("Hand gear: first-person drawing failed, showing the held item from now on", e);
            return false;
        } finally {
            pose.popPose();
        }
    }

    // steady(): per arm (right, left), when the gear was last drawn there and whether it has finished rising
    private static final float[] SEEN = {-1.0E9f, -1.0E9f};
    private static final boolean[] SETTLED = new boolean[2];

    /** The equip progress to draw a steady gear with: vanilla's until it has risen once, then none. Asked again for the same age it says the same. */
    public static float steadyEquip(boolean right, float age, float equip) {
        int i = right ? 0 : 1;
        if (age - SEEN[i] > 2 || age < SEEN[i]) SETTLED[i] = false;     // just taken out (or a new world)
        SEEN[i] = age;
        if (!SETTLED[i] && equip < .01f) SETTLED[i] = true;
        return SETTLED[i] ? 0 : equip;
    }

    /**
     * Moves the pose stack to the arm part itself in your own first-person view, bare or in gear, swing and all (then a point is in blocks, y down, the
     * hand at the foot of the arm): for a look that goes along with that hand.
     */
    public static void bareArm(PoseStack pose, boolean right, boolean slim, float equipProgress, float swingProgress) {
        armTransform(pose, right, equipProgress, swingProgress);
        // the arm part as vanilla poses it for the first-person hand: its resting spot, tilted out a little
        pose.translate((right ? -5 : 5) / 16f, (slim ? 2.5f : 2f) / 16f, 0);
        pose.mulPose(Axis.ZP.rotation(right ? .1f : -.1f));
    }

    /** Vanilla's first-person bare-arm transform (ItemInHandRenderer.renderPlayerArm), up to the arm part. */
    static void armTransform(PoseStack pose, boolean right, float equipProgress, float swingProgress) {
        float f = right ? 1 : -1;
        float root = Mth.sqrt(swingProgress);
        float x = -.3f * Mth.sin(root * Mth.PI);
        float y = .4f * Mth.sin(root * (Mth.PI * 2));
        float z = -.4f * Mth.sin(swingProgress * Mth.PI);
        pose.translate(f * (x + .64000005f), y - .6f + equipProgress * -.6f, z - .71999997f);
        pose.mulPose(Axis.YP.rotationDegrees(f * 45));
        float swing = Mth.sin(swingProgress * swingProgress * Mth.PI);
        float swingRoot = Mth.sin(root * Mth.PI);
        pose.mulPose(Axis.YP.rotationDegrees(f * swingRoot * 70));
        pose.mulPose(Axis.ZP.rotationDegrees(f * swing * -20));
        pose.translate(f * -1, 3.6f, 3.5f);
        pose.mulPose(Axis.ZP.rotationDegrees(f * 120));
        pose.mulPose(Axis.XP.rotationDegrees(200));
        pose.mulPose(Axis.YP.rotationDegrees(f * -135));
        pose.translate(f * 5.6f, 0, 0);
    }

    // ---- drawing

    private void draw(PoseStack pose, SubmitNodeCollector collector, int light, Player holder, ItemStack stack,
                      boolean right, boolean slim, boolean firstPerson, float age) {
        QuadMesh litMesh = new QuadMesh(textureWidth, textureHeight), glowMesh = new QuadMesh(textureWidth, textureHeight);
        shape.build(holder, stack, right, slim, firstPerson, age, litMesh, glowMesh);
        int tint = shape.tint(holder, stack, age);
        Matrix4f position = new Matrix4f(pose.last().pose());
        Matrix3f normal = new Matrix3f(pose.last().normal());
        RenderType type = renderType();
        // the corners are already where the camera sees them, as WornLook and ModelFxRenderer do
        if (litMesh.size() > 0)
            collector.order(0).submitCustomGeometry(new PoseStack(), type,
                    (p, buffer) -> write(buffer, litMesh, position, normal, light, tint));
        int colour = shape.glow(holder, stack, age);
        if (glowMesh.size() > 0 && (colour >>> 24) > 0)
            collector.order(1).submitCustomGeometry(new PoseStack(), type,
                    (p, buffer) -> write(buffer, glowMesh, position, normal, FULL_BRIGHT, colour));
    }

    private RenderType renderType() {
        if (renderType == null) renderType = RenderType.create("circle_of_inevitability_hand_gear_" + texture.getPath().replace('/', '_'),
                RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_CULL)
                        .withTexture("Sampler0", texture)
                        .useLightmap()
                        .useOverlay()
                        .sortOnUpload()
                        .createRenderSetup());
        return renderType;
    }

    private static void write(VertexConsumer buffer, QuadMesh mesh, Matrix4f position, Matrix3f normal, int light, int argb) {
        float a = (argb >>> 24) / 255f, r = (argb >> 16 & 255) / 255f, g = (argb >> 8 & 255) / 255f, b = (argb & 255) / 255f;
        Vector3f at = new Vector3f(), facing = new Vector3f();
        mesh.emit((x, y, z, u, v, nx, ny, nz) -> {
            at.set(x / 16f, y / 16f, z / 16f);
            position.transformPosition(at);
            facing.set(nx, ny, nz);
            normal.transform(facing);
            facing.normalize();
            buffer.addVertex(at.x(), at.y(), at.z())
                    .setColor(r, g, b, a)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(facing.x(), facing.y(), facing.z());
        });
    }

    // ---- every client tick: auras

    @SubscribeEvent
    public static void onHandGearTick(TickEvent.ClientTickEvent.Post event) {
        if (GEAR.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.isPaused()) return;
        Player self = minecraft.player;
        for (Player player : minecraft.level.players()) {
            if (player.isSpectator() || player.isInvisible() || player.distanceToSqr(self) > RANGE * RANGE) continue;
            boolean ownView = player == self && minecraft.options.getCameraType().isFirstPerson();
            for (boolean right : new boolean[]{true, false}) {
                ItemStack stack = inArm(player, right);
                HandGear gear = gearOf(stack);
                if (gear != null && gear.aura != null) gear.aura.tick(player, stack, right, ownView);
            }
        }
    }

    /** Every gear registered (read only). */
    public static List<HandGear> all() {
        return Collections.unmodifiableList(GEAR);
    }
}
