package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.item.spirit_forge.station.AnvilBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.Billet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The billet on the anvil, the ghost of the weapon over it, and the rail with the strikes. */
final class AnvilRenderer extends StationRenderer<AnvilBlockEntity, AnvilRenderer.Work> {
    /** How long the ghost of another weapon takes to appear, and the hammer to fall and to rise again, in ticks. */
    private static final float GHOST = 8, FALLS = 1.5f, RISES = 7;
    private static final int[] NONE = {};

    static final class Work extends Kept {
        final AnvilShape.In in = new AnvilShape.In();
        private final Eased heat = new Eased(), ghost = new Eased();
        /** The cells are read again only when the billet is another one (the block entity looks up its drawing for each that is asked). */
        private @Nullable Billet read;
        private String drawing = "";
        /** The grid there was last. */
        private int columns, rows;
    }

    AnvilRenderer(BlockEntityRendererProvider.Context context) { super(context, "spirit_anvil"); }

    @Override Work keep() { return new Work(); }

    @Override
    boolean extract(AnvilBlockEntity anvil, Work kept, State state, Level level, Vec3 eye, float partial) {
        StationView view = kept.view;
        AnvilShape.In in = kept.in;
        Billet billet = anvil.work();
        if (billet != kept.read || billet != null && !in.outline && anvil.hasOutline()) reads(anvil, kept, billet);
        in.billet = billet != null;
        in.blade = billet == null || billet.stage() == Billet.Stage.SMELTED ? null : blade(kept, level, billet.type());
        in.metal = ForgePen.metal(view.sequence);
        in.heat = billet == null ? 0 : kept.heat.to(anvil.heat(), kept.ticks, 1.5f);
        in.time = view.time;
        in.ghost = in.outline ? kept.ghost.step(1, kept.ticks, 1 / GHOST) : 0;
        in.playing = in.outline;
        if (in.outline) AnvilShape.flow(in.shown, in.cells, kept.ticks);
        in.struckAge = Math.max(0, level.getGameTime() - anvil.struckAt() + partial);
        in.struckCell = anvil.struckCell();
        LocalPlayer player = in.outline && Minecraft.getInstance().hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(anvil.getBlockPos()) ? smith(anvil) : null;
        in.aimed = player == null ? -1 : anvil.aimed(player.getEyePosition(partial), player.getViewVector(partial));

        view.heat = in.heat;
        view.hammer = in.struckAge < FALLS ? in.struckAge / FALLS : Math.max(0, 1 - (in.struckAge - FALLS) / RISES);
        if (in.columns > 0) {                                                            // with the last blow the grid goes, but that blow too falls on its cell
            kept.columns = in.columns;
            kept.rows = in.rows;
        }
        if (in.struckCell >= 0 && in.struckCell < kept.columns * kept.rows) {
            view.hammerX = (AnvilShape.X0 + (in.struckCell % kept.columns + .5f) * (AnvilShape.X1 - AnvilShape.X0) / kept.columns - .5f) * 16;
            view.hammerZ = (AnvilShape.Z0 + (in.struckCell / kept.columns + .5f) * (AnvilShape.Z1 - AnvilShape.Z0) / kept.rows - .5f) * 16;
            if (in.struckCell < in.cells.length) view.hammerUp = in.cells[in.struckCell] * AnvilShape.UNIT * 16;
        }
        return in.billet;
    }

    private static void reads(AnvilBlockEntity anvil, Work kept, @Nullable Billet billet) {
        AnvilShape.In in = kept.in;
        kept.read = billet;
        in.outline = billet != null && anvil.hasOutline();
        String drawing = in.outline ? billet.type() + " " + billet.sequence() : "";
        boolean another = !drawing.equals(kept.drawing);
        kept.drawing = drawing;
        if (!in.outline) {
            in.columns = in.rows = 0;
            in.cells = in.wanted = NONE;
            kept.ghost.jump(0);
            return;
        }
        in.columns = anvil.columns();
        in.rows = anvil.rows();
        int n = in.columns * in.rows;
        if (in.cells.length != n) {
            in.cells = new int[n];
            in.wanted = new int[n];
            in.shown = new float[n];
            another = true;
        }
        for (int i = 0; i < n; i++) {
            in.cells[i] = anvil.cell(i);
            in.wanted[i] = anvil.wanted(i);
            if (another) in.shown[i] = in.cells[i];
        }
        if (another) kept.ghost.jump(0);
        in.strikesLeft = anvil.strikesLeft();
        in.coldStrikes = anvil.coldStrikes();
    }

    @Override void draw(Work kept, ForgePen pen) { AnvilShape.draw(pen, kept.in); }
}
