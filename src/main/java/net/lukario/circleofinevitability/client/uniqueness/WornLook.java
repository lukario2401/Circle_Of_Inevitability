package net.lukario.circleofinevitability.client.uniqueness;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.mixin.WornLookLayerAccess;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * How a worn Uniqueness changes the look of whoever wears it, for everyone who sees them (their own third-person view
 * included): hide their skin, their other armour, what they hold, the vanilla cape; draw pieces of its own on them that
 * follow the head and body; and run an aura (particles) round them every client tick. Client only.
 *
 *   WornLook.of(Fool.UNIQUENESS)            // worn in its own slot (the mask on the head): that slot stays drawn
 *           .hideEverything()               // skin, other armour and elytra, held items, cape, first-person bare arm
 *           .texture("textures/entity/fool/cloak.png")
 *           .piece(new FoolCloak())         // the hood and cape, drawn in model space
 *           .aura(WornMist.gray())          // gray fog round them
 *           .register();                    // once, at client setup (FMLClientSetupEvent)
 *
 * Pieces build their faces each frame into QuadMesh (pixels, as the head and body ModelParts see them) and the
 * look draws them with its texture, lit like the wearer. Cloth gives a cape that hangs, flies out behind a runner and
 * ripples. Whatever the look keeps (the Uniqueness's own worn model, drawn by the armour layer) is drawn as before.
 *
 * Hooks: RenderLivingEvent.Pre (render state, and adds WornLook's layer to each player renderer once),
 * client/mixin/WornLookModelMixin (skin parts), WornLookArmorMixin (armour), RenderHandEvent (first-person arm),
 * ClientTickEvent (auras and piece ticks). Documented in docs/SEALED_ARTIFACTS.md ("A look of its own while worn").
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WornLook {

    /** Auras and piece ticks run for wearers this close to the camera (blocks). */
    public static final double RANGE = 48;

    /** What a look draws on its wearer: called while the wearer is drawn, once a frame. */
    public interface Piece {
        /**
         * Add this frame's faces to 'into' (head and body meshes, cleared each frame). 'partialTick' is how far into
         * the tick the frame is (0..1).
         */
        void build(Player wearer, AvatarRenderState state, float partialTick, Faces into);

        /** Once a client tick for every wearer in range (move cloth, count time...). */
        default void tick(Player wearer) {}

        /** The wearer with this entity id is gone (out of range, took it off, left): drop what you kept for it. */
        default void forget(int entityId) {}
    }

    /** Particles round a wearer, once a client tick. 'ownView' is true for your own wearer seen in first person. */
    public interface Aura {
        void tick(Player wearer, boolean ownView);
    }

    /** Where a piece's faces go: each mesh is drawn on that part of the model, in its pixels. */
    public static final class Faces {
        private final QuadMesh head, body;

        Faces(int textureWidth, int textureHeight) {
            head = new QuadMesh(textureWidth, textureHeight);
            body = new QuadMesh(textureWidth, textureHeight);
        }

        /** Follows the head: x -4..4, y -8..0, z -4..4 is the head cube (front is -z). */
        public QuadMesh head() {
            return head;
        }

        /** Follows the body: x -4..4, y 0..12, z -2..2 is the body cube (front is -z). */
        public QuadMesh body() {
            return body;
        }
    }

    private static final List<WornLook> LOOKS = new CopyOnWriteArrayList<>();
    /** Player renderers WornLook's layer was added to. */
    private static final Set<Object> RENDERERS = Collections.newSetFromMap(new WeakHashMap<>());
    /** Player models whose parts a look hid in their last pose (shown again before the next one). */
    private static final Set<PlayerModel> HIDDEN = Collections.newSetFromMap(new WeakHashMap<>());

    private final Predicate<Player> wears;
    private EquipmentSlot ownSlot;
    private boolean hideBody, keepHead, hideArmor, hideHeld, hideCape, hideArm;
    private Identifier texture;
    private int textureWidth = 64, textureHeight = 64;
    private RenderType renderType;
    private final List<Piece> pieces = new ArrayList<>();
    private final List<Aura> auras = new ArrayList<>();
    /** Entity ids of the wearers in range last tick (to tell pieces when one goes). */
    private final Set<Integer> wearers = new java.util.HashSet<>();

    private WornLook(Predicate<Player> wears) {
        this.wears = wears;
    }

    /** The look of a worn Uniqueness: on while it is worn in its slot, and that slot's model stays drawn. */
    public static WornLook of(Uniqueness uniqueness) {
        return new WornLook(uniqueness::wornBy).keepSlot(uniqueness.wornSlot());
    }

    /** A look that is on while 'wears' says so (client side; the player may be anyone in view). */
    public static WornLook of(Predicate<Player> wears) {
        return new WornLook(wears);
    }

    /** This slot's armour stays drawn when hideArmor() is on (the Uniqueness's own worn model is drawn there). */
    public WornLook keepSlot(EquipmentSlot slot) {
        this.ownSlot = slot;
        return this;
    }

    /** No skin: head, body, arms and legs (with their hat, jacket, sleeves and trousers layers). */
    public WornLook hideBody() {
        hideBody = true;
        return this;
    }

    /** hideBody() leaves the head (and its hat layer) after all: for a body that is a model of its own, with the player's face on it. */
    public WornLook keepHead() {
        keepHead = true;
        return this;
    }

    /** No armour in the other slots, no elytra, no head item (a carved pumpkin, a skull). */
    public WornLook hideArmor() {
        hideArmor = true;
        return this;
    }

    /** Nothing held shows in their hands (in third person; your own first-person items stay, you need to see them). */
    public WornLook hideHeldItems() {
        hideHeld = true;
        return this;
    }

    /** No vanilla cape and no parrots on the shoulders. */
    public WornLook hideCape() {
        hideCape = true;
        return this;
    }

    /** Your own bare arm is not drawn in first person (an arm holding something still is, with the item). */
    public WornLook hideFirstPersonArm() {
        hideArm = true;
        return this;
    }

    /** All five above. */
    public WornLook hideEverything() {
        return hideBody().hideArmor().hideHeldItems().hideCape().hideFirstPersonArm();
    }

    /** The texture every piece of this look uses ("textures/entity/..." in this mod), 64 x 64 unless size(...) says. */
    public WornLook texture(String path) {
        return texture(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, path));
    }

    public WornLook texture(Identifier texture) {
        this.texture = texture;
        this.renderType = null;
        return this;
    }

    /** The texture's size in pixels (QuadMesh rects are in these pixels). */
    public WornLook size(int width, int height) {
        this.textureWidth = width;
        this.textureHeight = height;
        return this;
    }

    public WornLook piece(Piece piece) {
        pieces.add(piece);
        return this;
    }

    public WornLook aura(Aura aura) {
        auras.add(aura);
        return this;
    }

    /** Turns the look on. Call once (client setup); a second call does nothing. */
    public WornLook register() {
        if (!LOOKS.contains(this)) LOOKS.add(this);
        return this;
    }

    /** True while this look is on for 'player'. */
    public boolean on(Player player) {
        return player != null && !player.isSpectator() && wears.test(player);
    }

    /** The first registered look that is on for this player, or null. */
    public static WornLook of(Player player) {
        if (player == null || LOOKS.isEmpty()) return null;
        for (WornLook look : LOOKS) if (look.on(player)) return look;
        return null;
    }

    /** The look on the player with this entity id (in the client level), or null. */
    public static WornLook byId(int entityId) {
        if (LOOKS.isEmpty()) return null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return null;
        Entity entity = minecraft.level.getEntity(entityId);
        return entity instanceof Player player ? of(player) : null;
    }

    /** True when this entity (by id) wears a look that hides what its hands hold: for a layer that draws a held item itself. */
    public static boolean hidesHeld(int entityId) {
        WornLook look = LOOKS.isEmpty() ? null : byId(entityId);
        return look != null && look.hideHeld;
    }

    // ---- drawing: the render state (before the model is posed)

    @SubscribeEvent
    public static boolean onWornLookRender(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (LOOKS.isEmpty() || !(event.getState() instanceof AvatarRenderState state)) return false;
        addLayerTo(event.getRenderer());
        WornLook look = byId(state.id);
        if (look == null) return false;
        if (look.hideCape) {
            state.showCape = false;
            state.parrotOnLeftShoulder = null;
            state.parrotOnRightShoulder = null;
        }
        if (look.hideHeld) {
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
        }
        if (look.hideArmor) {
            if (look.ownSlot != EquipmentSlot.HEAD) state.headItem.clear();
            if (look.ownSlot != EquipmentSlot.CHEST) state.chestEquipment = ItemStack.EMPTY;   // the elytra reads this
        }
        return false;
    }

    /** True when the armour in 'slot' should not be drawn on this wearer (WornLookArmorMixin). */
    public static boolean hidesArmor(HumanoidRenderState state, EquipmentSlot slot) {
        if (LOOKS.isEmpty() || !(state instanceof AvatarRenderState avatar)) return false;
        WornLook look = byId(avatar.id);
        return look != null && look.hideArmor && slot != look.ownSlot;
    }

    /** Before the player model is posed: show again what a look hid last time (WornLookModelMixin). */
    public static void showParts(PlayerModel model) {
        if (!HIDDEN.remove(model)) return;
        model.head.visible = true;
        model.body.visible = true;
        model.rightArm.visible = true;
        model.leftArm.visible = true;
        model.rightLeg.visible = true;
        model.leftLeg.visible = true;
    }

    /** After the player model is posed: hide the skin of a wearer (WornLookModelMixin). */
    public static void hideParts(PlayerModel model, AvatarRenderState state) {
        if (LOOKS.isEmpty()) return;
        WornLook look = byId(state.id);
        if (look == null || !look.hideBody) return;
        model.head.visible = look.keepHead;
        model.body.visible = false;
        model.rightArm.visible = false;
        model.leftArm.visible = false;
        model.rightLeg.visible = false;
        model.leftLeg.visible = false;
        HIDDEN.add(model);
    }

    @SubscribeEvent
    public static boolean onWornLookHand(RenderHandEvent event) {
        if (LOOKS.isEmpty() || !event.getItemStack().isEmpty()) return false;
        WornLook look = of(Minecraft.getInstance().player);
        return look != null && look.hideArm;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addLayerTo(Object renderer) {
        if (renderer == null || RENDERERS.contains(renderer)) return;
        RENDERERS.add(renderer);
        if (!(renderer instanceof WornLookLayerAccess access) || !(renderer instanceof RenderLayerParent parent)) return;
        access.coi$layers().add(new Layer(parent));
    }

    /** Draws the looks' pieces on a wearer, after the model is posed. */
    private static final class Layer extends RenderLayer<AvatarRenderState, PlayerModel> {
        Layer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                           float yRot, float xRot) {
            WornLook look = byId(state.id);
            if (look == null || look.pieces.isEmpty() || look.texture == null) return;
            Entity entity = Minecraft.getInstance().level.getEntity(state.id);
            if (!(entity instanceof Player wearer)) return;
            float partial = state.ageInTicks - (float) Math.floor(state.ageInTicks);
            Faces faces = new Faces(look.textureWidth, look.textureHeight);
            for (Piece piece : look.pieces) piece.build(wearer, state, partial, faces);
            PlayerModel model = getParentModel();
            look.submit(pose, collector, light, model.head, faces.head());
            look.submit(pose, collector, light, model.body, faces.body());
        }
    }

    private void submit(PoseStack pose, SubmitNodeCollector collector, int light,
                        net.minecraft.client.model.geom.ModelPart part, QuadMesh mesh) {
        if (mesh.size() == 0) return;
        pose.pushPose();
        part.translateAndRotate(pose);
        Matrix4f position = new Matrix4f(pose.last().pose());
        Matrix3f normal = new Matrix3f(pose.last().normal());
        pose.popPose();
        if (renderType == null) renderType = RenderType.create("circle_of_inevitability_worn_look_" + texture.getPath().replace('/', '_'),
                RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_CULL)
                        .withTexture("Sampler0", texture)
                        .useLightmap()
                        .useOverlay()
                        .sortOnUpload()
                        .createRenderSetup());
        // the corners are already where the camera sees them, as ModelFxRenderer does
        collector.order(0).submitCustomGeometry(new PoseStack(), renderType,
                (p, buffer) -> write(buffer, mesh, position, normal, light));
    }

    private static void write(VertexConsumer buffer, QuadMesh mesh, Matrix4f position, Matrix3f normal, int light) {
        Vector3f at = new Vector3f(), facing = new Vector3f();
        mesh.emit((x, y, z, u, v, nx, ny, nz) -> {
            at.set(x / 16f, y / 16f, z / 16f);
            position.transformPosition(at);
            facing.set(nx, ny, nz);
            normal.transform(facing);
            facing.normalize();
            buffer.addVertex(at.x(), at.y(), at.z())
                    .setColor(1f, 1f, 1f, 1f)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(facing.x(), facing.y(), facing.z());
        });
    }

    // ---- every client tick: auras and pieces

    @SubscribeEvent
    public static void onWornLookTick(TickEvent.ClientTickEvent.Post event) {
        if (LOOKS.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            for (WornLook look : LOOKS) look.forgetAll();
            return;
        }
        if (minecraft.isPaused()) return;
        for (WornLook look : LOOKS) look.tick(minecraft);
    }

    private void tick(Minecraft minecraft) {
        Set<Integer> seen = new java.util.HashSet<>();
        Player self = minecraft.player;
        for (Player player : minecraft.level.players()) {
            if (player.distanceToSqr(self) > RANGE * RANGE || of(player) != this) continue;
            seen.add(player.getId());
            boolean ownView = player == self && minecraft.options.getCameraType().isFirstPerson();
            for (Piece piece : pieces) piece.tick(player);
            if (!player.isInvisible()) for (Aura aura : auras) aura.tick(player, ownView);
        }
        for (Integer id : wearers) if (!seen.contains(id)) for (Piece piece : pieces) piece.forget(id);
        wearers.clear();
        wearers.addAll(seen);
    }

    private void forgetAll() {
        for (Integer id : wearers) for (Piece piece : pieces) piece.forget(id);
        wearers.clear();
    }

    /** Every look registered (read only). */
    public static List<WornLook> all() {
        return Collections.unmodifiableList(LOOKS);
    }

    /** For tests: the options a look has on. */
    public Map<String, Boolean> hides() {
        return Map.of("body", hideBody, "armor", hideArmor, "held", hideHeld, "cape", hideCape, "arm", hideArm);
    }
}
