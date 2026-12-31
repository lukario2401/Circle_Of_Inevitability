package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

/** Let Them Out: worms out of your sleeve, over everybody in front of you, and back into you. */
final class LetThemOut {

    static final double IN_FRONT = 8, ALL_SIDES = 12, WIDE = 50, STANDS = 32;
    static final int BITES = 24, HOLDS = 20, STAND_UP = 60;
    static final float FEEDS = 1 / 3f;
    /** For a moment you can stand up where one of them is. */
    private static final Until OUT = new Until();
    /** While they bite: whose they are. */
    private static @Nullable LivingEntity biting;

    private LetThemOut() {}

    static double reach(int sequence) { return sequence >= 4 ? IN_FRONT : ALL_SIDES; }

    /** Sequence 0, a moment after you have let them out, and you look at the ground: you stand up there. */
    static boolean standsUp(ServerPlayer player) { return OUT.is(player) && FoolPathway.sequenceOf(player) == 0 && player.pick(STANDS, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (standsUp(player)) {
            Vec3 there = Teleport.standNear(player, sl, player.pick(STANDS, 1, false).getLocation(), 3);
            if (there == null) return FoolPathway.refuse(player, "There is no room for you");
            OUT.end(player.getUUID());
            MysteriesFx.youStandUp(Eyes.all(sl), player, there);
            Later.run(sl, MysteriesFx.YOU_STAND_UP, () -> { if (player.isAlive() && player.level() == sl) Teleport.of(player).fallGuard(20).go(sl, there); });
            return AbilityWheel.Result.FREE;
        }
        out(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void out(LivingEntity you, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(you);
        Eyes eyes = Eyes.all(sl);
        double reach = reach(sequence);
        Vec3 way = you.getLookAngle(), from = you.getEyePosition();
        if (sequence >= 4) MysteriesFx.outOfTheSleeve(eyes, you, way, reach);
        else MysteriesFx.allSides(eyes, you, reach);
        if (sequence == 0) OUT.set(you, STAND_UP);
        List<LivingEntity> all = sequence >= 4 ? Spells.enemiesInCone(you, sl, from, way, reach, WIDE) : FoolPathway.foes(you, sl, you.position(), reach);
        all.removeIf(one -> FoolPathway.onlyLivesHere(you, one));
        for (LivingEntity one : all) Later.run(sl, Math.max(2, (int) (MysteriesFx.WORMS_THERE * Math.min(1, one.distanceTo(you) / reach))), () -> { if (one.isAlive() && you.isAlive() && one.level() == sl) bites(you, sl, one, sequence); });
    }

    private static void bites(LivingEntity you, ServerLevel sl, LivingEntity one, int sequence) {
        MysteriesFx.bites(Eyes.all(sl), one, BITES, FoolPathway.tag("worms", one));
        LivingEntity before = biting;
        biting = you;
        float took;
        try {
            took = FoolPathway.strike(you, one, FoolGrowth.WORMS_BITE.floatAt(sequence), FoolPathway.How.PLAIN);
        } finally {
            biting = before;
        }
        if (took > 0) Healing.apply(you, took * FEEDS);
        if (!one.isAlive() || Puppets.isOf(one, you)) return;
        FiveEyes.fallsFor(you, one, "worms");
        if (sequence > 2) return;
        if (you instanceof ServerPlayer player) MysteriesFx.tentacleGrabs(Eyes.only(player), one, HOLDS + MysteriesFx.TENTACLE_HOLDS, FoolPathway.tag("tentacles", one));
        Later.repeat(sl, 2, 16, tick -> {
            if (!one.isAlive() || !you.isAlive() || one.level() != sl || one.distanceTo(you) < 3) return false;
            Spells.pull(one, you.position(), 1.4, .12);
            return true;
        });
        Later.run(sl, MysteriesFx.TENTACLE_HOLDS, () -> {
            int ticks = one.isAlive() ? FoolPathway.hold(you, one, "tentacles", 2, HOLDS) : 0;
            if (ticks > 0) Root.applyOwned(one, "fool_tentacles", ticks, Set.of(RootRestriction.ATTACK));
        });
    }

    /** From Sequence 1 on a creature that would die of them gets up as your puppet instead. */
    static boolean keeps(LivingEntity victim) {
        LivingEntity you = biting;
        if (you == null || !(victim instanceof Mob mob) || FoolPathway.sequenceOf(you) > 1 || Puppets.is(mob) || TakeThreads.why(you, mob) != null) return false;
        mob.setHealth(mob.getMaxHealth() / 2);
        if (!Puppets.takes(you, mob)) {
            mob.setHealth(0);
            return false;
        }
        mob.clearFire();
        return true;
    }

    static void stops() { OUT.clear(); }
}
