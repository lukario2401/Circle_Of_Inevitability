package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/** Slam the Door: you shut the place somebody stands in, and every open lock in them with it. */
final class Slam {

    static final double REACH = 24, WITH_POSITION = 48, FAR = 64, CROWD = 48, NEAR = 3, FRAME = 1.4, LEAPS = 5;
    static final float WIDE_OPEN = 1.5f, AGAIN = .4f;
    static final int LOCKS = 7;
    private static final List<BiConsumer<LivingEntity, LivingEntity>> KILLED = new ArrayList<>();

    private Slam() {}

    /** Told (you, them) when a Slam has killed somebody: from Sequence 6 on that leaves a page (key 4). */
    static void addKilled(BiConsumer<LivingEntity, LivingEntity> action) { KILLED.add(action); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        int sequence = DoorPathway.sequenceOf(player);
        Eye eye = Eye.of(player);
        List<LivingEntity> targets = new ArrayList<>();
        LivingEntity aimed = aimed(player, eye, sequence);
        if (aimed != null) targets.add(aimed);
        if (sequence == 0) for (LivingEntity one : Spells.enemiesAround(player, eye.level(), eye.at(), CROWD)) if (!targets.contains(one) && DoorLocks.count(player, one) > 0) targets.add(one);
        if (targets.isEmpty()) return DoorPathway.refuse(player, "There is nobody to shut the Door on.");
        for (LivingEntity one : targets) shuts(player, one);
        return AbilityWheel.Result.DONE;
    }

    private static @Nullable LivingEntity aimed(LivingEntity you, Eye eye, int sequence) {
        LivingEntity one = eye.enemy(you, REACH);
        if (one == null) one = eye.first(you, REACH + 1, NEAR, other -> Spells.isEnemy(you, other) && Spells.canBeChosen(you, other) && eye.sees(you, other.getBoundingBox().getCenter()));
        if (one == null) for (LivingEntity other : eye.near(you, WITH_POSITION, 30, true)) if (DoorLocks.isOpen(you, other, Authority.POSITION)) return other;
        if (one == null && sequence <= 1) one = eye.near(you, FAR, 45, true).stream().findFirst().orElse(null);
        return one;
    }

    static void shuts(LivingEntity you, LivingEntity target) {
        ServerLevel sl = (ServerLevel) target.level();
        int sequence = DoorPathway.sequenceOf(you);
        boolean goesAlong = DoorLocks.isOpen(you, target, Authority.POSITION);
        float size = DoorsFx.slamSize(target), yaw = Spells.yawOf(you.level() == sl ? you.position().subtract(target.position()) : target.getLookAngle());
        Vec3 at = target.position();
        Eyes eyes = sees(you, target, sl, sequence);
        if (goesAlong) DoorsFx.slamOn(eyes, target, yaw, size);
        else DoorsFx.slam(eyes, at, yaw, size);
        if (sequence <= 3) Root.applyOwned(target, "door_slam", DoorLocks.great(target) ? DoorsFx.SLAM_SHUTS / 2 : DoorsFx.SLAM_SHUTS, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
        Vec3[] was = {at};
        boolean[] gone = {false};
        if (goesAlong) Later.repeat(sl, 1, DoorsFx.SLAM_SHUTS - 1, tick -> {
            if (target.level() != sl || target.position().distanceTo(was[0]) > LEAPS) gone[0] = true;                    // only a teleport gets it out
            was[0] = target.position();
            return !gone[0];
        });
        Later.run(sl, DoorsFx.SLAM_SHUTS, () -> {
            if (!you.isAlive()) return;
            Vec3 frame = goesAlong ? was[0] : at;
            if (sequence <= 5 && you.level() == sl) StandingDoors.leave(you, sl, frame, yaw);
            if (!target.isAlive() || target.level() != sl || gone[0] || !goesAlong && !inside(target, at, size)) return;
            float damage = lands(you, target, sequence);
            if (sequence <= 2 && target.isAlive()) Later.run(sl, 8, () -> {
                DoorsFx.slamAgain(eyes, frame, yaw, size);
                Later.run(sl, 5, () -> { if (you.isAlive() && target.isAlive() && target.level() == sl && (goesAlong || inside(target, at, size))) blow(you, target, damage * AGAIN); });
            });
        });
    }

    private static boolean inside(LivingEntity target, Vec3 at, float size) {
        Vec3 off = target.position().subtract(at);
        return off.horizontalDistance() <= FRAME * Math.max(1, size) && Math.abs(off.y) <= 3 * size;
    }

    private static float lands(LivingEntity you, LivingEntity target, int sequence) {
        int open = DoorLocks.count(you, target);
        float damage = DoorGrowth.SLAM.floatAt(sequence) + open * DoorGrowth.SLAM_LOCK.floatAt(sequence);
        if (open >= LOCKS) damage *= WIDE_OPEN;
        blow(you, target, damage);
        DoorLocks.bang(you, target);
        if (!target.isAlive()) for (BiConsumer<LivingEntity, LivingEntity> one : KILLED) one.accept(you, target);
        return damage;
    }

    private static void blow(LivingEntity you, LivingEntity target, float damage) {
        DoorLocks.slams = true;
        try {
            DoorPathway.strikeTrue(you, target, damage);
        } finally {
            DoorLocks.slams = false;
        }
    }

    /** From Sequence 4 on only the one who stands in it sees and hears it, and you. */
    private static Eyes sees(LivingEntity you, LivingEntity target, ServerLevel sl, int sequence) {
        if (sequence > 4 || !(you instanceof ServerPlayer)) return Eyes.all(sl);
        List<ServerPlayer> viewers = new ArrayList<>();
        if (you instanceof ServerPlayer one && one.level() == sl) viewers.add(one);
        if (target instanceof ServerPlayer one) viewers.add(one);
        return Eyes.only(sl, viewers);
    }
}
