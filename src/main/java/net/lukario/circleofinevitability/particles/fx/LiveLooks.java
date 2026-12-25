package net.lukario.circleofinevitability.particles.fx;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Looks the client draws by itself, anew in every frame, somewhere in the world: what glides, sways, flows or is written by hand
 * and would jerk if it were ModelFx sent again and again. The server only tells the client that it is there (one small packet,
 * repeated now and then); where it is and how it moves is worked out here, at the frame rate. Client only.
 *
 *   LiveLooks.add(new LiveLooks.Look() {                                   // once, in client setup
 *       public boolean isShown() { return !MINE.isEmpty(); }               // nothing costs anything while this is false
 *       public void tick(ClientLevel level) { ... }                        // 20 times a second: springs, timers
 *       public void draw(LiveLooks.Frame frame) {                          // every frame
 *           LiveMesh cloth = frame.solid(TEXTURE);                         // lit like a mob, hides what is behind it
 *           LiveMesh water = frame.soft(TEXTURE), light = frame.glow(TEXTURE);
 *           cloth.push().move(at.x - frame.camera.x, ...)...               // camera-relative: see LiveMesh
 *       }
 *   });
 *
 * solid: as ModelFx is drawn (the game's two lights by each corner's normal, the light you give the mesh, far faces first, fainter
 * than a tenth in the texture = a hole). soft: see-through and always as bright as you colour it, hides nothing. glow: light added
 * on top. A picture is a png of its own ("textures/..."), not in an atlas. A level that is left clears nothing by itself: tick is
 * told the level, forget what belongs to another one.
 *
 * It rides along with the ModelFx group of the particle engine (ModelFxRenderer), so it is drawn wherever models are. A look that
 * throws is switched off for the session and says so in the log once.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LiveLooks {

    /** One look, however many of it there are in the world. */
    public interface Look {
        /** Is there any of it right now? While not, draw is never called (tick is). */
        boolean isShown();

        /** Once a client tick, not while the game is paused. */
        void tick(ClientLevel level);

        /** This frame's faces. */
        void draw(Frame frame);
    }

    /** What a look knows of the frame it is drawn in, and the meshes it draws into. */
    public static final class Frame {
        /** Where the camera is; everything in a mesh is counted from here. */
        public Vec3 camera = Vec3.ZERO;
        public float yaw, pitch, partialTick;
        /** The entity whose eyes these are, or -1, and whether the camera has left them (third person). */
        public int viewer = -1;
        public boolean detached;

        private final Map<RenderType, LiveMesh> meshes = new HashMap<>();
        /** In the order they are drawn: solid, soft, glow. */
        private final List<List<Drawn>> passes = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());

        private record Drawn(RenderType type, LiveMesh mesh) {}

        public LiveMesh solid(Identifier texture) { return mesh(0, texture); }

        public LiveMesh soft(Identifier texture) { return mesh(1, texture); }

        public LiveMesh glow(Identifier texture) { return mesh(2, texture); }

        /** True if this entity is the one looking, out of their own eyes. */
        public boolean isOwnView(Entity entity) {
            return !detached && entity != null && entity.getId() == viewer;
        }

        private LiveMesh mesh(int pass, Identifier texture) {
            RenderType type = type(pass, texture);
            return meshes.computeIfAbsent(type, t -> {
                LiveMesh mesh = new LiveMesh();
                passes.get(pass).add(new Drawn(t, mesh));
                return mesh;
            });
        }

        private void begin(Camera view, float partial) {
            meshes.values().forEach(LiveMesh::clear);
            camera = view.position();
            yaw = view.yRot();
            pitch = view.xRot();
            partialTick = partial;
            detached = view.isDetached();
            viewer = view.entity() == null ? -1 : view.entity().getId();
        }

        boolean isEmpty() {
            for (LiveMesh mesh : meshes.values()) if (mesh.faces() > 0) return false;
            return true;
        }

        /** order: the first of the three passes. */
        void submit(SubmitNodeCollector collector, int order) {
            for (int pass = 0; pass < passes.size(); pass++) {
                for (Drawn drawn : passes.get(pass)) {
                    if (drawn.mesh.faces() == 0) continue;
                    collector.order(order + pass).submitCustomGeometry(new PoseStack(), drawn.type, (pose, buffer) -> write(buffer, drawn.mesh));
                }
            }
        }
    }

    /**
     * The same three meshes for something worn or held, drawn where the game draws its wearer: in a RenderLayer of a creature, or in RenderHandEvent
     * for the bearer's own view. Keep one for each wearer.
     *
     *   worn.begin(pose, light);                      // the meshes are empty and their place is the pose's: an arm's, a head's (blocks, y down there)
     *   worn.solid.push()...                          // draw into solid, soft and glow
     *   worn.submit(collector, 1);                    // orders 1, 2 and 3
     */
    public static final class Worn {
        /** A mesh is written out after it was handed over, and one wearer may be drawn several times in a frame (their inventory shows them too). */
        private static final int SETS = 4;
        private static final Matrix4f POSE = new Matrix4f();

        private final RenderType[] types = new RenderType[3];
        private final LiveMesh[][] sets = new LiveMesh[SETS][3];
        private int turn;
        public LiveMesh solid, soft, glow;

        public Worn(Identifier texture) {
            for (int pass = 0; pass < 3; pass++) {
                types[pass] = type(pass, texture);
                for (LiveMesh[] set : sets) set[pass] = new LiveMesh();
            }
        }

        public Worn begin(PoseStack pose, int light) {
            LiveMesh[] set = sets[turn = (turn + 1) % SETS];
            Matrix4f m = POSE.set(pose.last().pose());
            float[] place = {m.m00(), m.m10(), m.m20(), m.m30(), m.m01(), m.m11(), m.m21(), m.m31(), m.m02(), m.m12(), m.m22(), m.m32()};
            for (LiveMesh mesh : set) {
                mesh.clear();
                mesh.light(light).apply(place);
            }
            solid = set[0];
            soft = set[1];
            glow = set[2];
            return this;
        }

        public void submit(SubmitNodeCollector collector, int order) {
            LiveMesh[] set = sets[turn];
            for (int pass = 0; pass < 3; pass++) {
                LiveMesh mesh = set[pass];
                if (mesh.faces() > 0) collector.order(order + pass).submitCustomGeometry(new PoseStack(), types[pass], (pose, buffer) -> write(buffer, mesh));
            }
        }
    }

    private static void write(VertexConsumer buffer, LiveMesh mesh) {
        mesh.write((x, y, z, u, v, nx, ny, nz, argb, light) -> buffer.addVertex(x, y, z)
                .setColor((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(nx, ny, nz));
    }

    // =========================
    // Ways of drawing
    // =========================

    private static final DepthStencilState NO_DEPTH_WRITE = new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false);
    private static final RenderPipeline SOFT = plain("pipeline/live_look_soft", BlendFunction.TRANSLUCENT), GLOW = plain("pipeline/live_look_glow", BlendFunction.LIGHTNING);

    /** Coloured by its corners alone, writes no depth (as ModelFxRenderer's auras). */
    private static RenderPipeline plain(String name, BlendFunction blend) {
        return RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name))
                .withVertexShader("core/entity")
                .withFragmentShader("core/entity")
                .withShaderDefine("EMISSIVE")
                .withShaderDefine("NO_OVERLAY")
                .withShaderDefine("NO_CARDINAL_LIGHTING")
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withColorTargetState(new ColorTargetState(blend))
                .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withDepthStencilState(NO_DEPTH_WRITE)
                .build();
    }

    private static final List<Map<Identifier, RenderType>> TYPES = List.of(new HashMap<>(), new HashMap<>(), new HashMap<>());

    private static RenderType type(int pass, Identifier texture) {
        return TYPES.get(pass).computeIfAbsent(texture, t -> {
            String name = "circle_of_inevitability_live_look_" + pass + "_" + t.getPath().replace('/', '_');
            if (pass == 0) return RenderType.create(name, RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_CULL).withTexture("Sampler0", t)
                    .useLightmap().useOverlay().sortOnUpload().createRenderSetup());
            return RenderType.create(name, RenderSetup.builder(pass == 1 ? SOFT : GLOW).withTexture("Sampler0", t).sortOnUpload().createRenderSetup());
        });
    }

    // =========================
    // All of them
    // =========================

    private static final List<Look> LOOKS = new CopyOnWriteArrayList<>();
    /** A frame is written out a little after it was made: three in turn, so that none is overwritten too early. */
    private static final Frame[] FRAMES = {new Frame(), new Frame(), new Frame()};
    private static int turn;
    /** An unseen ModelFx that keeps the model group from being empty, which the game would not draw. */
    private static final ModelFx KEEPER = ModelFx.of("nothing").color(0x00FFFFFF).lifetime(50);
    private static final int KEEPER_EVERY = 20;
    private static long kept;

    private LiveLooks() {}

    /** Adds a look, for good. Call it in client setup; the same one twice does nothing. */
    public static void add(Look look) {
        if (!LOOKS.contains(look)) LOOKS.add(look);
    }

    private static boolean anyShown() {
        for (Look look : LOOKS) if (look.isShown()) return true;
        return false;
    }

    /** ModelFxRenderer asks once a frame. Null: nothing to draw. */
    static Frame collect(Camera camera, float partialTick) {
        if (!anyShown() || Minecraft.getInstance().level == null) return null;
        Frame frame = FRAMES[turn = (turn + 1) % FRAMES.length];
        frame.begin(camera, partialTick);
        for (Look look : LOOKS) {
            if (!look.isShown()) continue;
            try {
                look.draw(frame);
            } catch (RuntimeException | LinkageError e) {
                drop(look, e);
                frame.begin(camera, partialTick);          // half a look, and a place still pushed: this frame goes without
                return null;
            }
        }
        return frame.isEmpty() ? null : frame;
    }

    private static void drop(Look look, Throwable why) {
        LOOKS.remove(look);
        CircleOfInevitability.LOGGER.error("The look {} failed and is not drawn any more", look.getClass().getName(), why);
    }

    @SubscribeEvent
    public static void onLiveLooksTick(TickEvent.ClientTickEvent.Post event) {
        if (LOOKS.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) return;
        for (Look look : LOOKS) {
            try {
                look.tick(level);
            } catch (RuntimeException | LinkageError e) {
                drop(look, e);
            }
        }
        if (!anyShown()) {
            kept = 0;
            return;
        }
        Entity eyes = minecraft.getCameraEntity();
        if (eyes == null || kept > 0 && level.getGameTime() - kept < KEEPER_EVERY && level.getGameTime() >= kept) return;
        kept = Math.max(1, level.getGameTime());
        level.addParticle(KEEPER, eyes.getX(), eyes.getEyeY(), eyes.getZ(), 0, 0, 0);
    }
}
