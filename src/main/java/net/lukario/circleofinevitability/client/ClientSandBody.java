package net.lukario.circleofinevitability.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.mixin.WornLookLayerAccess;
import net.lukario.circleofinevitability.combat.SandBody;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Client side of combat/SandBody: whoever is made of sand right now, drawn so. Their own model is drawn once more over itself with
 * running sand on it (the way a spider's eyes are drawn over the spider), half see-through, so it moves with every pose and still
 * shows whose body it is. It works on every creature with a renderer of its own for living things, from this mod or not.
 *
 * The server repeats it every second while it lasts, so an entry that stops being repeated runs out by itself. You shouldn't need
 * to touch this: use SandBody.wear on the server.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientSandBody {

    /** Pictures in one round of the running sand, and how many ticks each is shown (fx.py: FLOW). */
    private static final int PICTURES = 8, PICTURE_TICKS = 3;
    /** Grains that fall off a body in a tick, and how near it must be for them (blocks). */
    private static final float SELF_GRAINS = 0.45f, HUSK_GRAINS = 0.3f;
    private static final double RANGE = 40;

    private record Worn(SandBody.Kind kind, long until) {}

    private static final Map<Integer, Worn> WORN = new HashMap<>();                               // entity id -> until this game time
    /** The renderers our layer was added to (they are made anew when the resources are loaded again). */
    private static final Set<Object> RENDERERS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<SandBody.Kind, RenderType[]> SAND = new HashMap<>();
    /** What the creature being drawn right now is made of. The event below sets it before every single one. */
    private static SandBody.@Nullable Kind drawing;

    private ClientSandBody() {}

    /** From CSandBodyPacket. ticks 0 = drawn as usual again. */
    public static void set(int entityId, int kind, int ticks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (ticks <= 0 || kind < 0 || kind >= SandBody.Kind.values().length || minecraft.level == null) {
            WORN.remove(entityId);
            return;
        }
        WORN.put(entityId, new Worn(SandBody.Kind.values()[kind], minecraft.level.getGameTime() + ticks));
    }

    // =========================
    // Drawing
    // =========================

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onSandBodyRender(RenderLivingEvent.Pre<?, ?, ?> event) {
        drawing = WORN.isEmpty() ? null : kindOf(event.getState());
        if (drawing != null) addLayerTo(event.getRenderer());
    }

    /**
     * Whose picture this is. A player's (or a likeness of one) says so itself; for the others the one of the same type that stands
     * where it is drawn, between its place a tick ago and now (as in ClientConcealment).
     */
    private static SandBody.@Nullable Kind kindOf(EntityRenderState state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return null;
        if (state instanceof AvatarRenderState avatar) {
            Worn worn = WORN.get(avatar.id);
            return worn == null ? null : worn.kind;
        }
        for (Map.Entry<Integer, Worn> entry : WORN.entrySet()) {
            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (entity != null && entity.getType() == state.entityType
                    && between(state.x, entity.xOld, entity.getX())
                    && between(state.y, entity.yOld, entity.getY())
                    && between(state.z, entity.zOld, entity.getZ())) return entry.getValue().kind;
        }
        return null;
    }

    private static boolean between(double value, double a, double b) {
        return value >= Math.min(a, b) - 1.0E-4 && value <= Math.max(a, b) + 1.0E-4;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addLayerTo(Object renderer) {
        if (renderer == null || RENDERERS.contains(renderer)) return;
        RENDERERS.add(renderer);
        if (!(renderer instanceof WornLookLayerAccess access) || !(renderer instanceof RenderLayerParent parent)) return;
        access.coi$layers().add(new Sand(parent));
    }

    /** The model once more, in sand. */
    private static final class Sand extends EyesLayer<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> {
        Sand(RenderLayerParent<LivingEntityRenderState, EntityModel<LivingEntityRenderState>> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, LivingEntityRenderState state, float yRot, float xRot) {
            if (drawing != null && !state.isInvisible) super.submit(pose, collector, light, state, yRot, xRot);
        }

        @Override
        public RenderType renderType() {
            RenderType[] pictures = SAND.computeIfAbsent(drawing == null ? SandBody.Kind.HUSK : drawing, ClientSandBody::pictures);
            Minecraft minecraft = Minecraft.getInstance();
            long time = minecraft.level == null ? 0 : minecraft.level.getGameTime();
            return pictures[(int) (time / PICTURE_TICKS % PICTURES)];
        }
    }

    private static RenderType[] pictures(SandBody.Kind kind) {
        String name = kind == SandBody.Kind.SELF ? "self_" : "husk_";
        RenderType[] made = new RenderType[PICTURES];
        for (int i = 0; i < PICTURES; i++) {
            made[i] = RenderType.create("circle_of_inevitability_sand_body_" + name + i,
                    RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT_CULL)
                            .withTexture("Sampler0", Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/entity/sand_body/" + name + i + ".png"))
                            .useLightmap()
                            .useOverlay()
                            .sortOnUpload()
                            .createRenderSetup());
        }
        return made;
    }

    // =========================
    // Every tick: grains fall off, what ran out is forgotten
    // =========================

    @SubscribeEvent
    public static void onSandBodyClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {                                // left the world
            WORN.clear();
            return;
        }
        if (WORN.isEmpty() || minecraft.isPaused()) return;
        RandomSource random = minecraft.level.getRandom();
        long now = minecraft.level.getGameTime();
        for (Iterator<Map.Entry<Integer, Worn>> it = WORN.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Worn> entry = it.next();
            if (now > entry.getValue().until) {
                it.remove();
                continue;
            }
            Entity body = minecraft.level.getEntity(entry.getKey());
            if (body == null || body.isInvisible() || body.distanceToSqr(minecraft.player) > RANGE * RANGE) continue;
            if (random.nextFloat() > (entry.getValue().kind == SandBody.Kind.SELF ? SELF_GRAINS : HUSK_GRAINS)) continue;
            double wide = body.getBbWidth() * 1.05;
            minecraft.level.addParticle(SandBody.GRAIN, body.getX() + (random.nextDouble() - 0.5) * wide, body.getY() + body.getBbHeight() * (0.2 + 0.7 * random.nextDouble()),
                    body.getZ() + (random.nextDouble() - 0.5) * wide, 0, -0.02, 0);
        }
    }
}
