package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.station.Billet;
import net.lukario.circleofinevitability.item.spirit_forge.station.CrucibleBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The heat gauge beside the crucible, and the metal in its pot. */
final class CrucibleRenderer extends StationRenderer<CrucibleBlockEntity, CrucibleRenderer.Pot> {
    private static final String ID = "spirit_crucible";
    /** How long the gauge takes to come and go, and the bellows to open again after a pump, in ticks. */
    private static final float COMES = 9, OPENS = 9, PRESSES = 2;
    /** What is sent every few ticks runs after it this slowly. */
    private static final float SLOW = 3;
    /** A fire colder than this needs no gauge when only a billet lies in it. */
    private static final float COLD_FIRE = ForgeTuning.COLD + 6;

    static final class Pot extends Kept {
        final GaugeShape.In gauge = new GaugeShape.In();
        final CrucibleShape.In pot = new CrucibleShape.In();
        private final Eased shown = new Eased(), temperature = new Eased(), centre = new Eased(), progress = new Eased(), burn = new Eased(), heat = new Eased();
        /** It lasts while the gauge goes: whether that was one for smelting. */
        private boolean smelting;
    }

    CrucibleRenderer(BlockEntityRendererProvider.Context context) { super(context, ID); }

    @Override Pot keep() { return new Pot(); }

    @Override
    boolean extract(CrucibleBlockEntity crucible, Pot kept, State state, Level level, Vec3 eye, float partial) {
        StationView view = kept.view;
        Billet billet = crucible.work();
        boolean smelts = crucible.smelting(), heats = billet != null && !smelts && (crucible.burning() || crucible.temperature() > COLD_FIRE);
        if (smelts || heats) kept.smelting = smelts;
        float t = kept.ticks;

        GaugeShape.In gauge = kept.gauge;
        gauge.shown = kept.shown.step(smelts || heats ? 1 : 0, t, 1 / COMES);
        gauge.smelting = kept.smelting;
        gauge.temperature = kept.temperature.to(crucible.temperature(), t, SLOW);
        gauge.bandCentre = kept.centre.to(crucible.bandCentre(), t, SLOW);
        gauge.bandHalf = crucible.bandHalf();
        gauge.progress = kept.progress.to(smelts ? crucible.progress() : billet != null ? 1 : 0, t, SLOW);
        gauge.burn = kept.burn.to(smelts ? crucible.burn() : 0, t, SLOW);
        gauge.fuel = crucible.fuelTicks();
        gauge.vein = view.vein;
        gauge.time = view.time;
        gauge.eyeX = (float) eye.x;
        gauge.eyeY = (float) eye.y;
        gauge.eyeZ = (float) eye.z;

        CrucibleShape.In pot = kept.pot;
        pot.hasMetal = crucible.hasMetal();
        pot.hasIngot = crucible.hasIngot();
        pot.smelting = smelts;
        pot.billet = billet != null;
        String metal = crucible.metalId();
        pot.metal = metal.equals("netherite") ? 2 : metal.equals("diamond") ? 1 : metal.equals("iron") ? 0 : ForgePen.metal(view.sequence);
        pot.vein = view.vein;
        pot.temperature = gauge.temperature;
        pot.progress = gauge.progress;
        pot.heat = billet == null ? 0 : kept.heat.to(crucible.heat(), t, SLOW);
        pot.blade = billet == null || billet.stage() == Billet.Stage.SMELTED ? null : blade(kept, level, billet.type());
        pot.time = view.time;

        view.heat = gauge.temperature / 100;
        view.burning = crucible.burning();
        view.melt = smelts ? gauge.progress : 0;
        float since = level.getGameTime() - crucible.pumpedAt() + partial;
        view.pump = since < 0 || since > OPENS ? 0 : since < PRESSES ? since / PRESSES : 1 - (since - PRESSES) / (OPENS - PRESSES);
        return gauge.shown > 0 || pot.billet || pot.hasMetal || pot.hasIngot;
    }

    @Override
    void draw(Pot kept, ForgePen pen) {
        StationPart look = StationParts.of(ID);
        if (look == null || !look.drawsMelt() || kept.pot.billet) CrucibleShape.draw(pen, kept.pot);
        GaugeShape.draw(pen, kept.gauge);
    }
}
