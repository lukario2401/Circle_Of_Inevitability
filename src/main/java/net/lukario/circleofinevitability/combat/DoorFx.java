package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.planeswalker.PlaneswalkerFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.UnaryOperator;

import static net.lukario.circleofinevitability.particles.fx.ModelFx.pose;

/**
 * The door that opens and shuts: the Door Pathway frame with its leaf, grown in, swung open, swung shut. Build it one
 * step at a time, then show it (visual only):
 *
 *   DoorFx.door(DoorFx.GOLD, 1.2f).lifetime(40).fade(3, 8)
 *           .grows(0.2f, 6)          // frame and leaf grow from 20% and fade in, done by tick 6
 *           .opens(12)               // the leaf swings open (to -100 degrees), done by tick 12
 *           .shuts(30, 34)           // it stays open until 30 and is shut again by 34
 *           .show(sl, at, yaw);
 *
 *   DoorFx.door(color, size).growsOpen(0.2f, 4)     // a door that arrives already open (something comes out)
 *   .opens(8, -110f)                                 // swing further than usual
 *   .frame(f -> f.key(20, ModelFx.pose().alpha(0f))) // anything else, straight on the frame (or .leaf(...))
 *   .showTo(player, at, yaw)                          // only one player sees it
 *
 * The steps add the same keyframes these doors always had, so the order you call them in is the order they are added
 * (ModelFx replaces a keyframe at the same tick). The leaf is white (LEAF_WHITE) unless you give it a color.
 */
public final class DoorFx {

    /** The frame and the leaf (PlaneswalkerFx's models). */
    public static final ModelFx FRAME = PlaneswalkerFx.DOOR_FRAME;
    public static final ModelFx LEAF = PlaneswalkerFx.DOOR_LEAF;

    /** The gold of the Door's own frames. */
    public static final int GOLD = 0xFFFFE6B0;
    /** The usual leaf. */
    public static final int LEAF_WHITE = 0xF0FFFFFF;
    /** How far a leaf swings open unless told otherwise (degrees). */
    public static final float SWING = -100f;

    private ModelFx frame;
    private ModelFx leaf;
    private float swing = SWING;

    private DoorFx(ModelFx frame, ModelFx leaf) {
        this.frame = frame;
        this.leaf = leaf;
    }

    /** A door with this frame color, 'size' big (1 = 1 x 2 blocks), with a white leaf. */
    public static DoorFx door(int frameColor, float size) {
        return new DoorFx(FRAME.color(frameColor).scale(size), LEAF.color(LEAF_WHITE).scale(size));
    }

    /** Another color for the leaf. */
    public DoorFx leafColor(int argb) {
        leaf = leaf.color(argb);
        return this;
    }

    /** How long the door is there (both parts). */
    public DoorFx lifetime(int ticks) {
        frame = frame.lifetime(ticks);
        leaf = leaf.lifetime(ticks);
        return this;
    }

    /** Fades in and out over these ticks (both parts). */
    public DoorFx fade(int in, int out) {
        frame = frame.fade(in, out);
        leaf = leaf.fade(in, out);
        return this;
    }

    /** Waits this many ticks before showing up (both parts). */
    public DoorFx delay(int ticks) {
        frame = frame.delay(ticks);
        leaf = leaf.delay(ticks);
        return this;
    }

    /** A name for both parts, so clearModels can take the door away early. Null leaves it unnamed. */
    public DoorFx tag(@Nullable String tag) {
        if (tag != null) {
            frame = frame.tag(tag);
            leaf = leaf.tag(tag);
        }
        return this;
    }

    /** Frame and leaf start at 'from' size, unseen, and are full size and solid by tick 'by' (the leaf shut). */
    public DoorFx grows(float from, int by) {
        return grows(from, by, 0f);
    }

    /** Like grows, but the leaf is already open (SWING) when it gets there: something is coming out. */
    public DoorFx growsOpen(float from, int by) {
        return grows(from, by, swing);
    }

    /** Like growsOpen, swung open this far ('degrees'; later opens and shuts use it too). */
    public DoorFx growsOpen(float from, int by, float degrees) {
        swing = degrees;
        return grows(from, by, degrees);
    }

    private DoorFx grows(float from, int by, float leafYaw) {
        frame = frame.key(0, pose().scale(from).alpha(0f))
                .key(by, pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        leaf = leaf.key(0, pose().scale(from).alpha(0f))
                .key(by, pose().scale(1f).alpha(1f).yaw(leafYaw), Ease.OUT_BACK);
        return this;
    }

    /** The leaf has swung open (SWING) by tick 'by'. */
    public DoorFx opens(int by) {
        return opens(by, swing, Ease.OUT);
    }

    /** The leaf has swung open this far ('degrees') by tick 'by'; shuts swings back from there. */
    public DoorFx opens(int by, float degrees) {
        return opens(by, degrees, Ease.OUT);
    }

    /** The same, with your own easing. */
    public DoorFx opens(int by, float degrees, Ease ease) {
        swing = degrees;
        leaf = leaf.key(by, pose().yaw(degrees), ease);
        return this;
    }

    /** The leaf stays open until 'holdUntil', then is shut again by 'shutBy'. */
    public DoorFx shuts(int holdUntil, int shutBy) {
        leaf = leaf.key(holdUntil, pose().yaw(swing)).key(shutBy, pose().yaw(0f), Ease.IN);
        return this;
    }

    /** Anything else on the frame (more keyframes, a tint...). */
    public DoorFx frame(UnaryOperator<ModelFx> change) {
        frame = change.apply(frame);
        return this;
    }

    /** Anything else on the leaf. */
    public DoorFx leaf(UnaryOperator<ModelFx> change) {
        leaf = change.apply(leaf);
        return this;
    }

    /** The frame as built so far. */
    public ModelFx frame() {
        return frame;
    }

    /** The leaf as built so far. */
    public ModelFx leaf() {
        return leaf;
    }

    /** How far the leaf swings open. */
    public float swing() {
        return swing;
    }

    /** Shows it standing at 'at' (the middle of its threshold), facing 'yaw'. */
    public void show(Level level, Vec3 at, float yaw) {
        show(level, at, yaw, 0f);
    }

    /** Shows it tipped by 'pitch' too (90 or -90 = lying flat on the floor or the ceiling). */
    public void show(Level level, Vec3 at, float yaw, float pitch) {
        ParticleShapes.model(level, frame, at, yaw, pitch, 0f);
        ParticleShapes.model(level, leaf, at, yaw, pitch, 0f);
    }

    /** Shows it facing along 'direction'. */
    public void showFacing(Level level, Vec3 at, Vec3 direction) {
        ParticleShapes.modelFacing(level, frame, at, direction);
        ParticleShapes.modelFacing(level, leaf, at, direction);
    }

    /** Shows it to one player only. */
    public void showTo(ServerPlayer viewer, Vec3 at, float yaw) {
        ParticleShapes.modelFor(viewer, frame, at, yaw, 0f, 0f);
        ParticleShapes.modelFor(viewer, leaf, at, yaw, 0f, 0f);
    }

    /** Shows it to one player when 'only' is set, else to everyone near. */
    public void show(@Nullable ServerPlayer only, Level level, Vec3 at, float yaw) {
        if (only != null) showTo(only, at, yaw);
        else show(level, at, yaw);
    }
}
