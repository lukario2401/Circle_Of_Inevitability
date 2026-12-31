package net.lukario.circleofinevitability.particles.fx;

import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * The places displays are hung on: a chest, a hand, a spot ahead or beside; and how large a model has to be for a body. For the ...Fx classes of a Pathway,
 * by static import:
 * <pre>
 * eyes.at(SHELF.run("crescent_cut", 8).scale(bodySize(target)), chest(target), yaw(from, target.position()));
 * eyes.at(SHELF.run("chaser", 40), beside(target, yaw, -2, 1), yaw);         // two blocks behind them, one to the right
 * eyes.at(widened(SHELF.run("line_calm", 16), radius / 3), ground, 0);       // a wave twenty times as wide, and not twenty times as high
 * </pre>
 */
public final class FxPlaces {

    private FxPlaces() {}

    public static ModelFx.Pose pose() {
        return ModelFx.pose();
    }

    public static Vec3 chest(Entity one) {
        return one.position().add(0, one.getBbHeight() * .6, 0);
    }

    public static Vec3 top(Entity one) {
        return one.position().add(0, one.getBbHeight(), 0);
    }

    /** Between their eyes, a little before the face. */
    public static Vec3 brow(Entity one) {
        return one.getEyePosition().add(one.getLookAngle().scale(one.getBbWidth() * .55));
    }

    public static Vec3 mouth(Entity one) {
        return one.getEyePosition().add(0, -.12 * bodySize(one), 0).add(one.getLookAngle().scale(one.getBbWidth() * .6));
    }

    public static Vec3 hand(LivingEntity one, Eyes eyes) {
        Vec3 hand = SpellFx.handOf(one, eyes.level());
        return hand == null ? chest(one) : hand;
    }

    /** What is built for a person (1.8 high) grows and shrinks with a body: a little more than half for a chicken, five times for a giant. */
    public static float bodySize(Entity one) {
        return Math.clamp(Math.max(one.getBbHeight() / 1.8f, one.getBbWidth() / .75f), .5f, 6f);
    }

    /** The exact scale of something skin-tight that was drawn on a person 32 units high: a player's 32 units are only 1.875 blocks in the world. See Eyes.onFace for the head alone. */
    public static float personSize(Entity one) {
        return one.getBbHeight() / 1.92f;
    }

    /** The same for what lies on the ground round a body or hangs over it. */
    public static float wideSize(Entity one) {
        return Math.clamp(one.getBbWidth() / .6f, .7f, 6f);
    }

    /** 'far' blocks along a yaw, on one height. */
    public static Vec3 ahead(float yaw, double far) {
        return Vec3.directionFromRotation(0f, yaw).scale(far);
    }

    /** A spot 'forward' blocks along 'yaw' from somebody's feet (less than 0: behind) and 'right' blocks to the side. */
    public static Vec3 beside(Entity one, float yaw, double forward, double right) {
        return beside(one.position(), yaw, forward, right);
    }

    public static Vec3 beside(Vec3 at, float yaw, double forward, double right) {
        return at.add(ahead(yaw, forward)).add(ahead(yaw + 90f, right));
    }

    public static float yaw(Vec3 from, Vec3 to) {
        return Spells.yawOf(to.subtract(from));
    }

    /** On which side of where somebody looks a spot lies, in degrees: 0 ahead, 90 to the right, -90 to the left, 180 behind. */
    public static float side(Entity looks, Vec3 spot) {
        Vec3 way = spot.subtract(looks.getEyePosition());
        return Mth.wrapDegrees(Spells.yawOf(way) - looks.getYRot());
    }

    /** A flat model (a wave, a ring) 'times' as wide, but only the root of it as high: a ring of 100 blocks is not a wall of 20. */
    public static ModelFx widened(ModelFx fx, float times) {
        return fx.scale(fx.scaleX() * times, fx.scaleY() * (times <= 1 ? times : (float) Math.sqrt(times)), fx.scaleZ() * times);
    }

    /** A name for models that have to be taken away again: "darkness_domain_&lt;something nobody else has&gt;". */
    public static String tag(String what) {
        return what + "_" + UUID.randomUUID();
    }
}
