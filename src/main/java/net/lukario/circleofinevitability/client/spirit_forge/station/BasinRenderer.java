package net.lukario.circleofinevitability.client.spirit_forge.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.lukario.circleofinevitability.item.spirit_forge.Tempers;
import net.lukario.circleofinevitability.item.spirit_forge.station.BasinBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.Billet;
import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The water in the basin, the Characteristic that floats in it and the blade that is quenched. */
final class BasinRenderer extends StationRenderer<BasinBlockEntity, BasinRenderer.Quench> {
    private static final String ID = "spirit_basin";
    /** The lean comes every tick, but not evenly: only as slow as it takes to hide that. */
    private static final float LEAN_SLOW = .7f, WATER_SLOW = 5;
    /** The Characteristic: how large, how high over the water, how it bobs and turns (degrees a tick), how far it lies back. */
    private static final float STONE = .36f, STONE_UP = .05f, STONE_BOBS = .014f, STONE_TURNS = 1.1f, STONE_LIES = -38;

    static final class Quench extends Kept {
        final BasinShape.In in = new BasinShape.In();
        private final Eased water = new Eased(), leanX = new Eased(), leanY = new Eased(), progress = new Eased();
        private boolean quenched;
    }

    BasinRenderer(BlockEntityRendererProvider.Context context) { super(context, ID); }

    @Override Quench keep() { return new Quench(); }

    @Override
    boolean extract(BasinBlockEntity basin, Quench kept, State state, Level level, Vec3 eye, float partial) {
        StationView view = kept.view;
        BasinShape.In in = kept.in;
        Billet billet = basin.work();
        in.billet = billet != null;
        in.quenching = billet != null && basin.quenching();
        if (in.quenching && !kept.quenched) {                       // it has just gone in
            in.heatBefore = Math.max(ForgeTuning.ORANGE, basin.heat());
            kept.progress.jump(basin.quenchProgress());
            kept.leanX.jump(0);
            kept.leanY.jump(0);
        }
        kept.quenched = in.quenching;
        in.water = kept.water.to(basin.water(), kept.ticks, WATER_SLOW);
        in.progress = in.quenching ? kept.progress.to(basin.quenchProgress(), kept.ticks, 1) : 0;
        in.leanX = in.quenching ? kept.leanX.to(basin.leanX(partial), kept.ticks, LEAN_SLOW) : 0;
        in.leanY = in.quenching ? kept.leanY.to(basin.leanY(partial), kept.ticks, LEAN_SLOW) : 0;
        in.bothWays = view.sequence <= ForgeTuning.PITCH_FROM;
        in.blade = billet == null ? null : blade(kept, level, billet.type());
        in.heat = basin.heat();
        in.metal = ForgePen.metal(view.sequence);
        in.vein = view.vein;
        in.time = view.time;
        in.eyeX = (float) eye.x;
        in.eyeY = (float) eye.y;
        in.eyeZ = (float) eye.z;
        StationPart look = StationParts.of(ID);
        in.drawsWater = look == null || !look.drawsWater();
        item(state.item, basin.characteristic(), level);

        view.heat = in.heat;
        view.water = in.water;
        view.quenching = in.quenching;
        BasinShape.Hold hold = in.billet ? BasinShape.hold(in) : null;
        view.held = hold != null;
        view.leanX = hold == null ? 0 : hold.leanX();
        view.leanY = hold == null ? 0 : hold.leanY();
        if (hold != null) {
            view.gripX = hold.gripX() * 16;
            view.gripY = hold.gripY() * 16;
            view.gripZ = hold.gripZ() * 16;
        }
        ForgedWeapon.Temper temper = Tempers.of(basin.characteristic());
        view.charged = temper != null;
        view.temper = temper == null ? "" : temper.pathway();
        return in.billet || in.water > .02f || !state.item.isEmpty();
    }

    @Override void draw(Quench kept, ForgePen pen) { BasinShape.draw(pen, kept.in); }

    /** The Characteristic: it floats, and while the blade is quenched it is drawn to it and grows less. */
    @Override
    void drawItems(Quench kept, State state, PoseStack pose, SubmitNodeCollector collector) {
        if (state.item.isEmpty()) return;
        BasinShape.In in = kept.in;
        float size = STONE * (in.quenching ? 1 - .9f * in.progress : 1), time = in.time, out = in.quenching ? .2f * (1 - in.progress) : 0, round = time * (in.quenching ? .12f : 0);
        pose.pushPose();
        pose.translate(.5f + (float) Math.cos(round) * out, BasinShape.surface(in.water) + STONE_UP + STONE_BOBS * (float) Math.sin(time * .08f), .5f + (float) Math.sin(round) * out);
        pose.mulPose(Axis.YP.rotationDegrees(time * STONE_TURNS % 360));
        pose.mulPose(Axis.XP.rotationDegrees(STONE_LIES));
        pose.scale(size, size, size);
        show(state.item, pose, collector, state.lightCoords);
        pose.popPose();
    }
}
