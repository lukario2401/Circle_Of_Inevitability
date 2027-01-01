package net.lukario.circleofinevitability.client.spirit_forge.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.spirit_forge.SpiritForgeLooks;
import net.lukario.circleofinevitability.item.spirit_forge.station.Outline;
import net.lukario.circleofinevitability.item.spirit_forge.station.StationBlockEntity;
import net.lukario.circleofinevitability.particles.fx.LiveLooks;
import net.lukario.circleofinevitability.particles.fx.LiveMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * What the four stations' renderers have in common. Each frame extract(...) reads the block entity into the In of a shape (GaugeShape,
 * AnvilShape and so on, plain Java), draw(...) has the shape build its faces. What has to glide from frame to frame is kept for each
 * station in its Kept. A renderer that throws is switched off for the session and says so in the log once.
 *
 * @param <T> the station
 * @param <K> what is kept of it between frames
 */
abstract class StationRenderer<T extends StationBlockEntity, K extends StationRenderer.Kept> implements BlockEntityRenderer<T, StationRenderer.State> {

    /** Nothing of it is drawn further away than this. */
    private static final int SEEN = 48;
    /** How much of the sky's light is left at night, and the hour of its clock (0 sunrise .. 24000) by which it has gone and comes again. */
    private static final float NIGHT = .3f, DUSK = 12000, DARK = 13500, DAWN = 22500, LIGHT = 23800;
    /** The colour of spirit where there is nothing to ask for its Sequence. */
    private static final int VEIN = 0x9FD8FF;
    private static final Identifier SHEET = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, ForgePen.SHEET);

    /** What is kept of one station from frame to frame. */
    static class Kept {
        /** Made once there is something to draw: an empty station needs none of its room. */
        private LiveLooks.@Nullable Worn meshes;
        final StationView view = new StationView();
        double last = Double.NaN;
        /** Ticks since it was drawn last. */
        float ticks;
        private String bladeOf = "";
        private @Nullable Blade blade;
    }

    /** What is extracted for one frame. Everything else is in 'kept', which nobody writes before this frame is drawn. */
    static final class State extends BlockEntityRenderState {
        @Nullable Kept kept;
        /** Degrees that turn the station's own space (front north) into the world. */
        float turn, day;
        boolean busy;
        final ItemStackRenderState item = new ItemStackRenderState(), second = new ItemStackRenderState();
    }

    private final String id;
    private final ItemModelResolver items;
    private final Map<T, K> all = new WeakHashMap<>();
    private boolean failed;

    StationRenderer(BlockEntityRendererProvider.Context context, String id) {
        this.id = id;
        items = context.itemModelResolver();
    }

    // ---- for each station

    abstract K keep();
    /** Reads the station. 'eye' is the viewer's, in the station's own space. False: there is nothing to draw. */
    abstract boolean extract(T station, K kept, State state, Level level, Vec3 eye, float partial);
    abstract void draw(K kept, ForgePen pen);
    /** What of it the game draws as items, with the pose in the station's own space. */
    void drawItems(K kept, State state, PoseStack pose, SubmitNodeCollector collector) {}

    // ---- the game's side

    @Override public State createRenderState() { return new State(); }
    @Override public int getViewDistance() { return SEEN; }

    @Override
    public final void extractRenderState(T station, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(station, state, partial, camera, crumbling);
        state.kept = null;
        Level level = station.getLevel();
        if (failed || level == null) return;
        try {
            K kept = all.computeIfAbsent(station, one -> keep());
            double now = level.getGameTime() + (double) partial;
            kept.ticks = Double.isNaN(kept.last) || now < kept.last ? 1000 : (float) (now - kept.last);
            kept.last = now;
            StationView view = kept.view;
            view.station = id;
            view.at = station.getBlockPos();
            view.facing = station.facing();
            view.time = (float) (now % 72000);
            view.light = state.lightCoords;
            view.sequence = station.sequence();
            view.vein = (view.sequence < 0 ? VEIN : SpiritForgeLooks.veinColour(view.sequence)) & 0xFFFFFF;
            state.turn = 180 - view.facing.toYRot();
            state.day = day(level, state.lightCoords);
            state.busy = extract(station, kept, state, level, station.toLocal(camera), partial);
            state.kept = kept;
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public final void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.kept == null || failed) return;
        K kept = (K) state.kept;
        pose.pushPose();
        try {
            pose.translate(.5f, 0, .5f);
            pose.mulPose(Axis.YP.rotationDegrees(state.turn));
            pose.translate(-.5f, 0, -.5f);
            StationPart look = StationParts.of(id);
            if (look != null) look.submit(kept.view, pose, collector);
            if (!state.busy) return;
            drawItems(kept, state, pose, collector);
            Kept its = kept;
            LiveLooks.Worn meshes = its.meshes == null ? its.meshes = new LiveLooks.Worn(SHEET) : its.meshes;
            meshes.begin(pose, state.lightCoords);
            draw(kept, new ForgePen(meshes.solid, meshes.soft, meshes.glow, state.lightCoords, state.day));
            meshes.submit(collector, 1);
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        } finally {
            pose.popPose();
        }
    }

    private void fail(Throwable why) {
        failed = true;
        CircleOfInevitability.LOGGER.error("What happens at the station {} could not be drawn and is not any more", id, why);
    }

    // ---- what they share

    /** How light the world is at a packed light, 0..1: the steam and the water, which the game does not light, are coloured by it. */
    private static float day(Level level, int packed) {
        float hour = Math.floorMod(level.getOverworldClockTime(), 24000L), night = LiveMesh.smooth(DUSK, DARK, hour) * LiveMesh.smooth(LIGHT, DAWN, hour);
        return Math.max(packed >> 4 & 15, (packed >> 20 & 15) * (1 - night * (1 - NIGHT))) / 15f;
    }

    /** The finished shape of that weapon out of its finest outline, null when nobody has drawn it. */
    static @Nullable Blade blade(Kept kept, Level level, String weapon) {
        if (weapon.equals(kept.bladeOf) && (kept.blade != null || weapon.isEmpty())) return kept.blade;
        Outline.Detail finest = Outline.of(level, weapon, 0);
        kept.bladeOf = weapon;
        if (finest == null) return kept.blade = null;
        int[] cells = finest.wanted();
        return kept.blade = Blade.of(finest.columns(), finest.rows().size(), i -> cells[i]);
    }

    /** The player at this screen, if they may work at the station (nobody else is its smith), or null. */
    static @Nullable LocalPlayer smith(StationBlockEntity station) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null || player.isSpectator() || station.smith() != null && !station.smith().equals(player.getUUID()) ? null : player;
    }

    void item(ItemStackRenderState into, ItemStack stack, Level level) {
        if (stack.isEmpty()) into.clear();
        else items.updateForTopItem(into, stack, ItemDisplayContext.FIXED, level, null, 0);
    }

    static void show(ItemStackRenderState item, PoseStack pose, SubmitNodeCollector collector, int light) {
        if (!item.isEmpty()) item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
    }
}
