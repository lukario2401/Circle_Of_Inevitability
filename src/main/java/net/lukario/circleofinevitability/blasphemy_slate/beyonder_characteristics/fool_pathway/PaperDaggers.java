package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Paper Daggers: a row of them, one after the other. A cane when somebody is close, bricks from above, and what they have learnt since. */
final class PaperDaggers {

    static final double REACH = 24, CANE = 3, HIGH = 4, LIES = 48;
    static final int STICK = 200, DAZE = 10, OPENS_AGAIN = 60;

    private record Stuck(UUID owner, ServerLevel sl, Vec3 at, long until) {}
    private static final List<Stuck> STUCK = new ArrayList<>();

    private PaperDaggers() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        throwsThem(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void throwsThem(LivingEntity you, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(you), many = FoolGrowth.DAGGERS.intAt(sequence);
        float damage = FoolGrowth.DAGGER.floatAt(sequence);
        double reach = FoolPathway.grownReach(you, 8, REACH);
        Eyes all = Eyes.all(sl);
        LivingEntity target = Spells.aimEnemy(you, sl, reach);
        if (sequence <= 7 && target != null && target.distanceTo(you) <= CANE) {
            PaperFx.cane(all, you, target);
            Later.run(sl, PaperFx.CANE_STRIKES, () -> {
                cuts(you, target, sl, damage * many, sequence);
                Spells.push(target, you.position(), .95, .3);
            });
            return;
        }
        boolean above = sequence <= 7 && target != null && you.getY() - target.getY() >= HIGH;
        PaperFx.outOfTheSleeve(all, you);
        if (sequence <= 1 && target != null) PaperFx.circle(all, target);
        List<LivingEntity> flock = new ArrayList<>();
        if (sequence <= 4 && sequence > 1 && !above) {
            List<LivingEntity> seen = Spells.enemiesInSight(you, sl, reach, 60);
            seen.removeIf(one -> FoolPathway.onlyLivesHere(you, one));
            for (int n = 0; n < many && !seen.isEmpty(); n++) flock.add(seen.get(n % seen.size()));
            if (!flock.isEmpty()) PaperFx.birds(all, you, flock, 14);
        }
        for (int n = 0; n < many; n++) {
            int number = n;
            if (!flock.isEmpty()) Later.run(sl, 14 + n * PaperFx.APART / 2, () -> cuts(you, flock.get(number), sl, damage, sequence));
            else if (sequence <= 1 && target != null) Later.run(sl, PaperFx.CIRCLE_CLOSES + n / 3, () -> cuts(you, target, sl, damage, sequence));
            else if (above) {
                double blocks = you.getY() - target.getY();
                Later.run(sl, n * PaperFx.APART, () -> PaperFx.brick(all, target, blocks, 10));
                Later.run(sl, n * PaperFx.APART + 10, () -> {
                    cuts(you, target, sl, damage, sequence);
                    int ticks = FoolPathway.holdFor(target, "brick", DAZE);
                    if (ticks > 0) Root.applyOwned(target, "fool_dazed", ticks, RootRestriction.EVERYTHING);
                });
            } else Later.run(sl, 1 + n * PaperFx.APART, () -> flies(you, sl, reach, damage, sequence, number));
        }
        if (sequence == 0) {                                                                       // every Lie of yours throws one more
            int more = 0;
            for (Lies.Lie lie : Lies.of(you)) if (more < 5 && lie.sl == sl && lie.at().distanceTo(you.position()) <= LIES) {
                LivingEntity one = target != null ? target : Spells.nearest(FoolPathway.foes(you, sl, lie.at(), reach), lie.at());
                if (one == null) break;
                more++;
                Vec3 from = lie.at().add(0, 1.4, 0), way = one.getBoundingBox().getCenter().subtract(from);
                PaperFx.sheet(all, from, way.normalize(), way.length(), 0);
                Later.run(sl, PaperFx.ticks(way.length()), () -> cuts(you, one, sl, damage, sequence));
            }
        }
    }

    /** One of them, where you look at this moment. */
    private static void flies(LivingEntity you, ServerLevel sl, double reach, float damage, int sequence, int n) {
        if (!you.isAlive() || you.level() != sl) return;
        Eyes all = Eyes.all(sl);
        Vec3 from = you.getEyePosition().add(0, -.3, 0), end = FoolPathway.aimedEnd(you, sl, from, reach);
        LivingEntity hit = Spells.firstEnemyOnLine(you, sl, from, end, .4);
        boolean through = sequence <= 2 && n == 0;                                                  // one of them always gets through
        if (hit == null && through) hit = Spells.aimLiving(you, sl, reach, true, one -> Spells.isEnemy(you, one));
        Vec3 to = hit == null ? end : hit.getBoundingBox().getCenter(), way = to.subtract(from);
        double blocks = Math.max(.5, way.length());
        if (sequence <= 6) PaperFx.sheet(all, from, way.normalize(), blocks, 0);
        else PaperFx.dagger(all, from, way.normalize(), blocks, 0);
        LivingEntity target = hit;
        Later.run(sl, PaperFx.ticks(blocks), () -> {
            if (target != null) {
                if (sequence > 6 && target.isBlocking() && !through) return;                         // a shield is a shield, as long as one sees a dagger
                cuts(you, target, sl, damage, sequence, through);
            } else sticks(you, sl, to, way.normalize());
            if (sequence > 5) return;
            PaperFx.back(all, to, you);
            for (LivingEntity one : Spells.enemiesOnLine(you, sl, to, you.getEyePosition(), .4)) if (one != target) FoolPathway.strike(you, one, damage / 2, FoolPathway.How.PLAIN);
        });
    }

    private static void cuts(LivingEntity you, LivingEntity target, ServerLevel sl, float damage, int sequence) { cuts(you, target, sl, damage, sequence, false); }

    private static void cuts(LivingEntity you, LivingEntity target, ServerLevel sl, float damage, int sequence, boolean through) {
        if (!target.isAlive() || target.level() != sl || FoolMatchups.stealsIt(you, target)) return;
        if (sequence <= 6) target.stopUsingItem();
        PaperFx.cuts(Eyes.all(sl), target, you.getEyePosition());
        target.invulnerableTime = 0;                                                                // each of them cuts
        FoolPathway.strike(you, target, damage, through ? FoolPathway.How.TRUE : FoolPathway.How.PLAIN);
        if (sequence <= 3) Later.run(sl, OPENS_AGAIN, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            PaperFx.opensAgain(Eyes.all(sl), target);
            target.invulnerableTime = 0;
            FoolPathway.strikeFlat(you, target, damage / 3, FoolPathway.How.TRUE);
        });
    }

    /** In stone: a step for you. */
    private static void sticks(LivingEntity you, ServerLevel sl, Vec3 at, Vec3 way) {
        if (!(you instanceof ServerPlayer player) || sl.getBlockState(BlockPos.containing(at.add(way.scale(.3)))).isAir()) return;
        STUCK.add(new Stuck(you.getUUID(), sl, at, sl.getGameTime() + STICK));
        PaperFx.sticks(Eyes.all(sl), player, at, way, STICK, "fool_stuck_" + BlockPos.containing(at).asLong());
    }

    /** Whoever presses against the wall beside one of theirs steps up on it. */
    static void tick(ServerPlayer you, ServerLevel sl) {
        if (STUCK.isEmpty()) return;
        STUCK.removeIf(one -> one.until <= one.sl.getGameTime());
        if (!you.horizontalCollision && !you.getLastClientInput().jump()) return;
        for (Stuck one : STUCK) if (one.sl == sl && one.owner.equals(you.getUUID()) && Math.abs(one.at.x - you.getX()) < 1.3 && Math.abs(one.at.z - you.getZ()) < 1.3 && one.at.y - you.getY() > -.6 && one.at.y - you.getY() < 2.4) {
            you.setDeltaMovement(you.getDeltaMovement().x, .32, you.getDeltaMovement().z);
            you.hurtMarked = true;
            FallGuard.protect(you, 60);
            return;
        }
    }

    static int stuck(LivingEntity you) { return (int) STUCK.stream().filter(one -> one.owner.equals(you.getUUID())).count(); }

    static void stops() { STUCK.clear(); }
}
