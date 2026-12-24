package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyter;
import net.lukario.circleofinevitability.combat.Abolish;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.DamageWard;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Everything in the mod that is a seal, a ward, a wall, a field or a domain, as food for Devour the Seal. aimed(...) finds the one that a
 * Hydra looks at; its 'eat' ends it for whoever made it. What was eaten is a morsel with a Shape, and spat out it stands again as its
 * eater's own (Standing).
 *
 * A new kind of field: one more block in fields(...). A new kind of hold: one more line in freed(...).
 */
final class Seals {

    // =========================
    // Numbers
    // =========================
    /** How near the line of sight the middle of a field must be when its own size is not known. */
    private static final double NEAR = 4;
    /** Enclosures are looked for this far round whoever they hold. */
    private static final double ENCLOSURES = 48;
    /** The Black Emperor's Abolish a Rule follows its owner, this far round them. */
    private static final double ABOLISHED = 12;
    static final String ABOLISH_A_RULE = "black_emperor_abolish";

    /** Standing again: how long, how large at most, and what the eater's own field does each second. */
    static final int STANDS = 300;
    static final double WARD_RADIUS = 3, FIELD_RADIUS = 8, LARGEST = 16, WALL_WIDTH = 10, WALL_HEIGHT = 5;
    static final float FIELD_DAMAGE = 8, SHELTERS = 0.4f;
    static final int SEALS = 100;

    /** WARD: a dome as wide as one body. HOLD: what was on somebody. */
    enum Shape { DOME, WALL, FIELD, WARD, HOLD }

    /** One that can be eaten. 'eat' ends it, and says whether it was still there. */
    record Found(String name, Shape shape, Vec3 at, double radius, int rgb, BooleanSupplier eat) {}

    private Seals() {}

    // =========================
    // Looking
    // =========================

    /** What the caster looks at within 'range': what holds the friend there, what guards the enemy there, else the nearest field on the line or round the caster. */
    static @Nullable Found aimed(LivingEntity caster, ServerLevel sl, double range) {
        Predicate<LivingEntity> hostile = owner -> owner != null && owner != caster && !Spells.isFriend(caster, owner);
        LivingEntity friend = Spells.aimAlly(caster, sl, range);
        if (friend != null) return isHeld(friend) ? new Found("What held " + nameOf(friend), Shape.HOLD, middle(friend), friend.getBbWidth(), 0xFFE0C060,
                () -> freed(friend, sl, hostile)) : null;
        Vec3 eye = caster.getEyePosition(), end = eye.add(caster.getLookAngle().scale(range));
        Found field = fields(caster, sl, eye, end, hostile).stream().min(Comparator.comparingDouble(one -> distance(one, eye, end))).orElse(null);
        LivingEntity enemy = Spells.aimEnemy(caster, sl, range);
        if (enemy == null) return field;
        if (field != null && field.at.distanceTo(eye) < enemy.distanceTo(caster)) return field;
        return new Found("The ward of " + nameOf(enemy), Shape.WARD, middle(enemy), WARD_RADIUS, rgbOf(enemy), () -> bared(enemy) || field != null && field.eat.getAsBoolean());
    }

    /** Every wall, dome, field, domain and abolished rule of the enemy that the line crosses, or that the caster stands in. */
    private static List<Found> fields(LivingEntity caster, ServerLevel sl, Vec3 eye, Vec3 end, Predicate<LivingEntity> hostile) {
        List<Found> all = new ArrayList<>();
        for (Wall.Raised wall : Wall.crossedBy(sl, eye, end)) if (hostile.test(wall.owner()))
            all.add(new Found("The wall of " + nameOf(wall.owner()), Shape.WALL, eye.lerp(end, 0.15), WALL_WIDTH / 2, rgbOf(wall.owner()), () -> {
                boolean stood = Wall.isRaised(wall.owner(), wall.name());
                Wall.close(wall.owner(), wall.name());
                return stood;
            }));
        List<Dome.Raised> domes = new ArrayList<>(Dome.crossedBy(sl, eye, end));
        domes.addAll(Dome.raisedAt(sl, caster.position()));
        for (Dome.Raised dome : domes) if (hostile.test(dome.owner()))
            all.add(new Found("The dome of " + nameOf(dome.owner()), Shape.DOME, dome.center(), dome.radius(), rgbOf(dome.owner()), () -> {
                boolean stood = Dome.isRaised(dome.owner(), dome.name());
                Dome.close(dome.owner(), dome.name());
                return stood;
            }));
        for (Zone zone : Zone.near(sl, eye, eye.distanceTo(end) + FIELD_RADIUS, hostile)) if (distance(zone.center(), eye, end) <= NEAR || zone.center().distanceTo(caster.position()) <= FIELD_RADIUS)
            all.add(new Found("The field of " + nameOf(zone.owner()), Shape.FIELD, zone.center(), FIELD_RADIUS, rgbOf(zone.owner()), zone::close));
        for (Vec3 spot : List.of(Spells.aimPoint(caster, sl, eye.distanceTo(end)), caster.position())) for (Player owner : Enclosure.ownersAround(sl, spot, null)) if (hostile.test(owner))
            all.add(new Found("The domain of " + nameOf(owner), Shape.FIELD, spot, FIELD_RADIUS, rgbOf(owner), () -> Enclosure.closeNear(sl, spot, ENCLOSURES, whose -> whose == owner) > 0));
        for (Player owner : sl.players()) if (hostile.test(owner) && Abolish.isOpen(owner, ABOLISH_A_RULE) && (distance(owner.position(), eye, end) <= ABOLISHED || owner.distanceTo(caster) <= ABOLISHED))
            all.add(new Found("The abolished rule of " + nameOf(owner), Shape.FIELD, owner.position(), FIELD_RADIUS, rgbOf(owner), () -> {
                Abolish.close(owner, ABOLISH_A_RULE);
                return true;
            }));
        return all;
    }

    private static double distance(Found one, Vec3 eye, Vec3 end) {
        return Math.max(0, distance(one.at, eye, end) - one.radius) * 4 + one.at.distanceTo(eye);
    }

    /** From a point to a line. */
    private static double distance(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 line = to.subtract(from);
        double share = Math.clamp(point.subtract(from).dot(line) / Math.max(1.0E-6, line.lengthSqr()), 0, 1);
        return point.distanceTo(from.add(line.scale(share)));
    }

    // =========================
    // On somebody
    // =========================

    static boolean isHeld(LivingEntity one) {
        return Root.isRooted(one) || Seal.isSealed(one) || AbilityLock.isLocked(one) || Silence.isSilenced(one) || Enclosure.holds(one) || isKeySealed(one) || isSpellSealed(one);
    }

    private static boolean isKeySealed(LivingEntity one) {
        if (one instanceof Player player) for (int key = 1; key <= 7; key++) if (KeySeal.isSealed(player, key)) return true;
        return false;
    }

    private static boolean isSpellSealed(LivingEntity one) {
        Casts.Cast last = Casts.last(one);
        return last != null && SpellSeal.ticksLeft(one, last) > 0;
    }

    /** Every seal, lock, silence and root on them is gone, and the domain that keeps them. False: there was none any more. */
    static boolean freed(LivingEntity one, ServerLevel sl, Predicate<LivingEntity> hostile) {
        if (!isHeld(one)) return false;
        if (Seal.isSealed(one)) Seal.lift(one);
        if (AbilityLock.isLocked(one)) AbilityLock.lift(one);
        if (Silence.isSilenced(one)) Silence.lift(one);
        if (Enclosure.holds(one)) Enclosure.closeNear(sl, one.position(), ENCLOSURES, hostile);
        if (one instanceof Player player) KeySeal.unsealAll(player);
        SpellSeal.unsealAll(one);
        if (Root.isRooted(one)) Unbound.free(one, 1, true);
        return true;
    }

    /** Its wards, stand-ins and second lives are gone. False: it had none. */
    static boolean bared(LivingEntity one) {
        boolean guarded = Seal.isGuarded(one);
        if (Dispel.statuses(one) == 0 && !guarded) return false;
        DamageWard.clear(one);
        return true;
    }

    // =========================
    // Standing again
    // =========================

    static Stomach.Morsel morsel(Found eaten) {
        return Morsels.seal(eaten.name, eaten.rgb, new Standing(eaten.shape, Math.min(LARGEST, eaten.radius)));
    }

    /** Spat out, it stands where its eater looks, and it is theirs. */
    record Standing(Shape shape, double radius) implements Morsels.Life {
        @Override public boolean spit(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, @Nullable LivingEntity target, Vec3 at, float strength) {
            if (shape == Shape.HOLD) return seals(target);
            Vec3 ground = Spells.groundAt(owner, sl, (target == null ? at : target.position()).add(0, 1, 0));
            String name = "tail_devourer_eaten_" + shape.name().toLowerCase(java.util.Locale.ROOT);
            switch (shape) {
                case WALL -> Wall.at(ground, owner.getYRot(), WALL_WIDTH, WALL_HEIGHT).lasts(STANDS).stopsProjectiles().raise(owner, sl, name);
                case FIELD -> Decree.at(ground, radius).forbid(Decree.Rule.PASSAGE, Decree.Rule.HEALING).lasts(STANDS)
                        .onPulse(20, left -> grinds(owner, sl, ground, strength)).write(owner, sl, name);
                default -> Dome.at(ground, radius).lasts(STANDS).keepsEnemiesOut().stopsProjectiles().shields(SHELTERS).raise(owner, sl, name);
            }
            TailDevourerFx.teethRing(sl, ground, shape == Shape.WALL ? WALL_WIDTH / 2 : radius, 1, STANDS, 0);
            return true;
        }

        private boolean seals(@Nullable LivingEntity target) {
            return target != null && Seal.apply(target, Spells.holdLength(target, SEALS));
        }

        private void grinds(LivingEntity owner, ServerLevel sl, Vec3 ground, float strength) {
            for (LivingEntity one : Spells.enemiesAround(owner, sl, ground, radius)) Spells.strike(owner, one, FIELD_DAMAGE * strength * TailDevourer.growth(owner, TailDevourer.HYDRA));
        }
    }

    private static Vec3 middle(LivingEntity one) {
        return one.getBoundingBox().getCenter();
    }

    private static String nameOf(LivingEntity one) {
        return one.getName().getString();
    }

    private static int rgbOf(LivingEntity one) {
        return Beyonders.isBeyonder(one) ? 0xFF000000 | ProfanePresbyter.pathwayColor(Beyonders.pathwayOf(one)) : 0xFFE0C060;
    }
}
