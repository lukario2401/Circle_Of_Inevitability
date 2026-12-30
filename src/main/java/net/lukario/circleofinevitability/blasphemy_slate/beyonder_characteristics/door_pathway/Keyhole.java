package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.OnceBitten;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Keyhole, the basic attack: a ray of starlight that is there at once and opens the Door lock. Every Sequence teaches it something. */
final class Keyhole {

    static final double REACH = 24, EACH = 3, BEND = 45, DOORS_NEAR = 16, FAR = 64;
    static final int AGAIN = 10, PIN = 10, PIN_AFTER = 60, MOST_DOORS = 4, MOST_AT_ONCE = 3, THICK = 4;
    private static final Map<UUID, Integer> RAYS = new HashMap<>();

    private Keyhole() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        shoots(player, Eye.of(player));
        if (DoorPathway.sequenceOf(player) <= 6 && RAYS.merge(player.getUUID(), 1, Integer::sum) % 3 == 0) {
            Later.run(level, AGAIN, () -> { if (Spells.casterStillHere(player, level)) shoots(player, Eye.of(player)); });
        }
        return AbilityWheel.Result.DONE;
    }

    /** All the rays of one cast. */
    static void shoots(LivingEntity you, Eye eye) {
        int sequence = DoorPathway.sequenceOf(you);
        double reach = REACH + EACH * (9 - sequence);
        DoorsFx.Rides rides = sequence <= 8 ? Tricks.rides(you) : DoorsFx.Rides.NOTHING;
        List<LivingEntity> targets = new ArrayList<>();
        Vec3 from = eye.hand(), end = far(eye, you, reach, sequence <= 3);
        LivingEntity first = met(eye, you, end);
        Vec3 corner = null;
        if (first == null && sequence <= 7) for (LivingEntity one : eye.near(you, reach, BEND, true)) {
            if (!DoorLocks.isOpen(you, one, Authority.POSITION)) continue;
            corner = bends(eye, you, one, reach);
            if (corner == null) continue;
            first = one;
            break;
        }
        if (first == null && sequence <= 1) first = eye.near(you, FAR, 60, true).stream().findFirst().orElse(null);
        if (first != null) targets.add(first);
        if (sequence <= 2) for (LivingEntity one : eye.near(you, reach, BEND, sequence <= 1)) if (targets.size() < MOST_AT_ONCE && !targets.contains(one)) targets.add(one);

        if (targets.isEmpty()) {
            DoorsFx.keyhole(sees(you, eye.level()), from, end, rides);
            return;
        }
        for (LivingEntity target : targets) {
            Vec3 body = target.getBoundingBox().getCenter(), starts = from;
            if (sequence <= 1 && !eye.sees(you, body)) starts = beside(target, body, eye);               // it opens beside them
            if (corner != null && target == first && corner.distanceToSqr(eye.at()) > .01) {
                DoorsFx.keyhole(sees(you, eye.level()), from, corner, rides);
                starts = corner;
            }
            if (sequence > 4 || you instanceof ServerPlayer) DoorsFx.keyhole(sees(you, eye.level()), starts, body, rides);
            hits(you, target, starts, DoorGrowth.KEYHOLE.floatAt(sequence), rides, true);
            if (sequence <= 5) outOfDoors(you, target, sequence, rides);
        }
    }

    /** From Sequence 4 on nobody sees it coming but you. */
    private static Eyes sees(LivingEntity you, ServerLevel sl) {
        return DoorPathway.sequenceOf(you) <= 4 && you instanceof ServerPlayer player && player.level() == sl ? Eyes.only(player) : Eyes.all(sl);
    }

    private static void outOfDoors(LivingEntity you, LivingEntity target, int sequence, DoorsFx.Rides rides) {
        int doors = 0;
        Vec3 body = target.getBoundingBox().getCenter();
        for (Passages.Passage door : StandingDoors.of(you)) {
            if (doors >= MOST_DOORS || door.level != target.level() || door.middle().distanceTo(body) > DOORS_NEAR) continue;
            if (door.level.clip(new ClipContext(door.middle(), body, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() != HitResult.Type.MISS) continue;
            doors++;
            Later.run(door.level, 2 * doors, () -> {
                if (!target.isAlive() || target.level() != door.level) return;
                DoorsFx.keyhole(sees(you, door.level), door.middle(), target.getBoundingBox().getCenter(), rides);
                hits(you, target, door.middle(), DoorGrowth.KEYHOLE.floatAt(sequence) / 3, rides, false);
            });
        }
    }

    /** One ray strikes somebody. */
    static void hits(LivingEntity you, LivingEntity target, Vec3 from, float damage, DoorsFx.Rides rides, boolean teaches) {
        ServerLevel sl = (ServerLevel) target.level();
        int sequence = DoorPathway.sequenceOf(you);
        Vec3 body = target.getBoundingBox().getCenter();
        boolean unknown = sequence <= 4 && target instanceof Mob mob && mob.getTarget() != you;
        if (sequence <= 4) target.stopUsingItem();
        DoorsFx.keyholeHits(Eyes.all(sl), body, from, rides);
        DoorPathway.strike(you, target, damage, sequence <= 3);
        if (!target.isAlive()) return;
        DoorLocks.open(you, target, Authority.DOOR);
        if (sequence == 0 && teaches) DoorLocks.openNext(you, target);
        if (unknown) {
            Mob mob = (Mob) target;
            mob.setLastHurtByMob(null);
            mob.setTarget(null);
            Forgotten.apply(mob, you, 40);
        }
        if (sequence <= 3 && !OnceBitten.safeFrom(target, "door/pin")) {
            OnceBitten.bitten(target, "door/pin", PIN, PIN_AFTER - PIN);
            Root.applyOwned(target, "door_pin", PIN, java.util.Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
        }
        switch (rides) {
            case FROST -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
            case FIRE -> target.igniteForSeconds(3);
            case SHOCK -> {
                LivingEntity next = Spells.nearest(Spells.enemiesAround(you, sl, body, 5).stream().filter(one -> one != target).toList(), body);
                if (next != null && teaches) {
                    TricksFx.shock(Eyes.all(sl), body, next.getBoundingBox().getCenter());
                    DoorPathway.strike(you, next, damage / 2, false);
                }
            }
            default -> {}
        }
    }

    // ---------- the way it takes ----------

    /** It fits through any gap: glass, leaves, bars, fences, gates. */
    static boolean gap(BlockState state) {
        if (state.isAir() || state.is(BlockTags.LEAVES) || state.is(BlockTags.FENCES) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.WALLS) || state.is(BlockTags.TRAPDOORS)) return true;
        return !state.is(BlockTags.DOORS) && (!state.canOcclude() || !state.blocksMotion());
    }

    /** Where the ray ends if nobody is in its way. 'wall': it goes through one of them. */
    static Vec3 far(Eye eye, LivingEntity you, double reach, boolean wall) {
        Vec3 at = eye.at(), end = eye.at().add(eye.look().scale(reach));
        for (int i = 0; i < 64; i++) {
            BlockHitResult hit = eye.level().clip(new ClipContext(at, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, you));
            if (hit.getType() == HitResult.Type.MISS) return end;
            BlockPos pos = hit.getBlockPos();
            if (!gap(eye.level().getBlockState(pos))) {
                if (!wall) return hit.getLocation();
                wall = false;
                Vec3 out = hit.getLocation();
                int deep = 0;
                while (deep <= THICK * 4 && !gap(eye.level().getBlockState(BlockPos.containing(out)))) {
                    out = out.add(eye.look().scale(.25));
                    deep++;
                }
                if (deep > THICK * 4) return hit.getLocation();
                at = out;
                continue;
            }
            Vec3 out = hit.getLocation();
            while (BlockPos.containing(out).equals(pos) || out.equals(hit.getLocation())) out = out.add(eye.look().scale(.1));
            if (out.distanceToSqr(eye.at()) >= reach * reach) return end;
            at = out;
        }
        return at;
    }

    private static @Nullable LivingEntity met(Eye eye, LivingEntity you, Vec3 end) {
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity one : eye.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye.at(), end).inflate(1), one -> one != you && Spells.isEnemy(you, one) && Spells.canBeChosen(you, one))) {
            AABB body = one.getBoundingBox().inflate(.3);
            Vec3 meets = body.contains(eye.at()) ? eye.at() : body.clip(eye.at(), end).orElse(null);
            if (meets == null || meets.distanceToSqr(eye.at()) >= least) continue;
            least = meets.distanceToSqr(eye.at());
            best = one;
        }
        return best;
    }

    /** From where on your line of sight it can turn to them: your eye itself, or the corner it goes round. Null: from nowhere. */
    private static @Nullable Vec3 bends(Eye eye, LivingEntity you, LivingEntity target, double reach) {
        Vec3 body = target.getBoundingBox().getCenter(), stop = eye.point(you, reach);
        double room = stop.distanceTo(eye.at()) - .3;
        for (double far = 0; far <= room; far += 1) {
            Vec3 at = eye.at().add(eye.look().scale(far));
            if (at.distanceTo(body) + far > reach + 2) continue;
            if (eye.level().clip(new ClipContext(at, body, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, you)).getType() == HitResult.Type.MISS) return at;
        }
        return null;
    }

    private static Vec3 beside(LivingEntity target, Vec3 body, Eye eye) {
        Vec3 way = eye.at().subtract(body).multiply(1, 0, 1);
        way = way.lengthSqr() < .01 ? new Vec3(1, 0, 0) : way.normalize();
        return body.add(way.scale(target.getBbWidth() / 2 + 1.5)).add(0, .3, 0);
    }

    static void forget(UUID who) { RAYS.remove(who); }
}
