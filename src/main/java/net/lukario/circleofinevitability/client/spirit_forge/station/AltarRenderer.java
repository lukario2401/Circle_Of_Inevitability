package net.lukario.circleofinevitability.client.spirit_forge.station;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.lukario.circleofinevitability.item.spirit_forge.station.AltarBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.Billet;
import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeTuning;
import net.lukario.circleofinevitability.item.spirit_forge.station.RuneGame;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/** The blade on the altar, the runes over it, the hilt beside it and at last the weapon. */
final class AltarRenderer extends StationRenderer<AltarBlockEntity, AltarRenderer.Rite> {
    /** How long the runes take to come and to go, in ticks. */
    private static final float COMES = 22, GOES = 12;
    /** The hilt: how large, how it lies (degrees). */
    private static final float HILT = .30f, HILT_TURN = 24;
    /** The weapon: how large (its picture is a little over a block), how it floats and turns (degrees a tick). */
    private static final float WEAPON = .78f, WEAPON_BOBS = .025f, WEAPON_TURNS = 1.2f, WEAPON_LIES = 45;
    private static final float[] RUNES_AT = new float[AltarShape.RUNES * 3];

    static {
        for (int i = 0; i < AltarShape.RUNES; i++) {
            Vec3 at = AltarBlockEntity.runeAt(i);
            RUNES_AT[i * 3] = (float) at.x;
            RUNES_AT[i * 3 + 1] = (float) at.y;
            RUNES_AT[i * 3 + 2] = (float) at.z;
        }
    }

    static final class Rite extends Kept {
        final AltarShape.In in = new AltarShape.In();
        private final Eased runes = new Eased(), light = new Eased();
        /** When each rune was last lit: the game forgets it sooner than its light fades. */
        private final long[] litAt = new long[AltarShape.RUNES];
        private long finishedAt = Long.MIN_VALUE / 2;
        private boolean worked;
        private int vein = 0x9FD8FF;

        Rite() {
            in.at = RUNES_AT;
            Arrays.fill(litAt, Long.MIN_VALUE / 2);
        }
    }

    AltarRenderer(BlockEntityRendererProvider.Context context) { super(context, "spirit_altar"); }

    @Override Rite keep() { return new Rite(); }

    @Override
    boolean extract(AltarBlockEntity altar, Rite kept, State state, Level level, Vec3 eye, float partial) {
        StationView view = kept.view;
        AltarShape.In in = kept.in;
        Billet billet = altar.work();
        long now = level.getGameTime();
        in.billet = billet != null;
        boolean finished = !altar.finished().isEmpty();
        if (finished && !in.finished && kept.worked) kept.finishedAt = now;              // before our eyes, not when we come by later
        in.finished = finished;
        in.finishedAge = now - kept.finishedAt + partial;
        kept.worked = in.billet;
        if (view.sequence >= 0) kept.vein = view.vein;                                    // once it is finished there is no billet to ask
        in.vein = kept.vein;
        in.blade = billet == null ? null : blade(kept, level, billet.type());
        in.heat = altar.heat();
        in.metal = ForgePen.metal(view.sequence);
        in.time = view.time;

        boolean runes = in.billet && (altar.awakening() || !altar.hilt().isEmpty());
        in.runes = kept.runes.step(runes ? 1 : 0, kept.ticks, 1 / (runes ? COMES : GOES));
        in.showing = altar.showing();
        int lit = altar.litRune();
        if (lit >= 0 && lit < AltarShape.RUNES && now - altar.litAt() < AltarShape.FLARE) kept.litAt[lit] = Math.max(kept.litAt[lit], altar.litAt());
        for (int i = 0; i < AltarShape.RUNES; i++) in.litAge[i] = Math.min(1000, now - kept.litAt[i] + partial);
        in.done = altar.runesDone();
        in.row = altar.awakening() ? altar.rowLength() : 0;
        in.wrong = altar.wrong();
        in.light = kept.light.to(altar.awakening() ? share(view.sequence, in.row, in.done) : 0, kept.ticks, 4);
        LocalPlayer player = altar.awakening() && !in.showing ? smith(altar) : null;
        in.aimed = player == null ? -1 : altar.aimed(player.getEyePosition(partial), player.getViewVector(partial));
        item(state.item, altar.hilt(), level);
        item(state.second, altar.finished(), level);

        view.vein = in.vein;
        view.heat = in.heat;
        view.awake = in.runes;
        view.done = in.light;
        view.finished = finished;
        view.flare = 0;
        for (int i = 0; i < AltarShape.RUNES; i++) view.flare = Math.max(view.flare, AltarShape.flare(in, i));
        return in.billet || in.finished || in.runes > 0 || !state.item.isEmpty();
    }

    /** How much of all the runes of all rounds is done: that light stays in the blade when the next, longer row begins. */
    private static float share(int sequence, int row, int done) {
        int before = 0, all = RuneGame.runesInAll(Math.max(0, sequence));
        for (int length = ForgeTuning.FIRST_ROW; length < row; length++) before += length;
        return all <= 0 ? 0 : Math.min(1, (before + done) / (float) all);
    }

    @Override void draw(Rite kept, ForgePen pen) { AltarShape.draw(pen, kept.in); }

    @Override
    void drawItems(Rite kept, State state, PoseStack pose, SubmitNodeCollector collector) {
        if (!state.item.isEmpty()) {
            pose.pushPose();
            pose.translate(AltarShape.HILT_X, AltarShape.TOP + .012f, AltarShape.HILT_Z);
            pose.mulPose(Axis.YP.rotationDegrees(HILT_TURN));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(HILT, HILT, HILT);
            show(state.item, pose, collector, state.lightCoords);
            pose.popPose();
        }
        if (!state.second.isEmpty()) {
            float time = kept.in.time;
            pose.pushPose();
            pose.translate(.5f, AltarShape.FINISHED_Y + WEAPON_BOBS * (float) Math.sin(time * .07f), .5f);
            pose.mulPose(Axis.YP.rotationDegrees(time * WEAPON_TURNS % 360));
            pose.mulPose(Axis.ZP.rotationDegrees(WEAPON_LIES));                  // item frames show it slanted: now it lies level
            pose.scale(WEAPON, WEAPON, WEAPON);
            show(state.second, pose, collector, state.lightCoords);
            pose.popPose();
        }
    }
}
