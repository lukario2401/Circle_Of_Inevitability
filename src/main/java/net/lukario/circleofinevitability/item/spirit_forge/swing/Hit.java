package net.lukario.circleofinevitability.item.spirit_forge.swing;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Where a blow landed.
 *
 * @param at    on the side of the body turned to the attacker, about as high as the blade comes
 * @param back  from the target to the attacker, flat, length 1
 * @param right the attacker's right (their left when left-handed), flat, length 1
 */
public record Hit(LivingEntity target, Vec3 at, Vec3 back, Vec3 right) {

    public static Hit of(Pen pen, LivingEntity target) {
        double h = target.getBbHeight();
        Vec3 middle = target.getBoundingBox().getCenter(), flat = pen.feet.subtract(target.position()).multiply(1, 0, 1);
        Vec3 back = flat.lengthSqr() < 1e-6 ? pen.ahead.scale(-1) : flat.normalize();
        double y = Mth.clamp(pen.feet.y + 1.2, target.getY() + h * .3, target.getY() + h * .9);
        return new Hit(target, new Vec3(middle.x, y, middle.z).add(back.scale(target.getBbWidth() * .55)), back, pen.right);
    }

    /** Where a blade that goes right through comes out. */
    public Vec3 behind() { return at.subtract(back.scale(target.getBbWidth() * 1.1)); }
}
