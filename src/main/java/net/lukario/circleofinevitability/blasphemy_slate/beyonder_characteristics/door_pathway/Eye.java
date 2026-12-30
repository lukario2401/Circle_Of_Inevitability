package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Where a cast begins: your own eyes, or the hole of a Peephole. Every ability of this Pathway that can be cast through a hole asks
 * Eye.of(player) for the place it looks from and aims with it. Another place to cast from is one line: Eye.addFrom(player -> an Eye or null).
 */
record Eye(ServerLevel level, Vec3 at, Vec3 look, boolean away) {

    private static final List<Function<ServerPlayer, Eye>> FROM = new ArrayList<>();

    static void addFrom(Function<ServerPlayer, Eye> from) { FROM.add(from); }

    static Eye of(LivingEntity who) {
        if (who instanceof ServerPlayer player) for (Function<ServerPlayer, Eye> from : FROM) {
            Eye eye = from.apply(player);
            if (eye != null) return eye;
        }
        return new Eye((ServerLevel) who.level(), who.getEyePosition(), who.getLookAngle(), false);
    }

    /** Before the hand, where a ray comes out. */
    Vec3 hand() {
        Vec3 side = new Vec3(-look.z, 0, look.x);
        side = side.lengthSqr() < 1.0E-4 ? Vec3.ZERO : side.normalize();
        if (away) return at.add(look.scale(.3));
        // far enough and to the side, or the sign of a cast hides what you aim at
        Vec3 wanted = at.add(look.scale(1.8)).add(side.scale(.55)).add(0, -.4, 0);
        BlockHitResult wall = level.clip(new ClipContext(at, wanted, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return wall.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? wanted : at.lerp(wall.getLocation(), .7);
    }

    float yaw() { return Spells.yawOf(look); }

    BlockHitResult block(LivingEntity who, double range) {
        return level.clip(new ClipContext(at, at.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
    }

    /** The first solid thing looked at, or the end of the reach. */
    Vec3 point(LivingEntity who, double range) { return block(who, range).getLocation(); }

    /** On the ground where one looks. */
    Vec3 ground(LivingEntity who, double range) {
        Vec3 at = point(who, range);
        return Spells.groundAt(who, level, at.subtract(look.scale(.2)));
    }

    boolean sees(LivingEntity who, Vec3 spot) {
        return level.clip(new ClipContext(at, spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() == HitResult.Type.MISS;
    }

    double angle(Vec3 spot) {
        Vec3 to = spot.subtract(at);
        return to.lengthSqr() < 1.0E-6 ? 0 : Math.toDegrees(Math.acos(Math.clamp(to.normalize().dot(look.normalize()), -1, 1)));
    }

    /** The first one on the line of sight that this fits, or null. */
    @Nullable LivingEntity first(LivingEntity who, double range, double grow, Predicate<LivingEntity> fits) {
        Vec3 to = point(who, range);
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, to).inflate(1.5), one -> one != who && one.isAlive() && !one.isSpectator() && fits.test(one))) {
            AABB body = one.getBoundingBox().inflate(grow);
            Vec3 meets = body.contains(at) ? at : body.clip(at, to).orElse(null);
            if (meets != null && meets.distanceToSqr(at) < least) {
                least = meets.distanceToSqr(at);
                best = one;
            }
        }
        return best;
    }

    /** The enemy looked at, or null. */
    @Nullable LivingEntity enemy(LivingEntity who, double range) { return enemy(who, range, .4); }

    @Nullable LivingEntity enemy(LivingEntity who, double range, double grow) {
        if (!away) {
            LivingEntity aimed = Spells.aimEnemy(who, level, range);
            if (aimed != null) return aimed;
        }
        LivingEntity first = first(who, range, grow, one -> Spells.isEnemy(who, one) && Spells.canBeChosen(who, one));
        return first == null ? AnotherWorld.reaches(who) : first;                           // in a world of one's own there may be no distance
    }

    /** Whoever is looked at, friend or enemy. */
    @Nullable LivingEntity anybody(LivingEntity who, double range) {
        return first(who, range, .3, one -> Spells.isFriend(who, one) || Spells.isEnemy(who, one) && Spells.canBeChosen(who, one));
    }

    /** Enemies within so many degrees of the line of sight, the nearest to it first. Walls count unless 'through'. */
    List<LivingEntity> near(LivingEntity who, double range, double degrees, boolean through) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity one : Spells.enemiesAround(who, level, at, range))
            if (Spells.canBeChosen(who, one) && angle(one.getBoundingBox().getCenter()) <= degrees && (through || sees(who, one.getBoundingBox().getCenter()))) out.add(one);
        out.sort(java.util.Comparator.comparingDouble(one -> angle(one.getBoundingBox().getCenter())));
        return out;
    }
}
