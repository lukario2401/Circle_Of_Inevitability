package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Undertow: the water in everybody near a spot begins to pull, and closes over that spot. The deeper they stood, the harder it hits. */
final class Undertow {

    static final double LOOKS = 24, SPIT = 32, CLOSES = 3.5;
    static final int LIT = 12, KEPT = 20;

    private Undertow() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        double reach = DarknessPathway.grownReach(player, 7, LOOKS);
        LivingEntity aimed = Spells.aimEnemy(player, sl, reach);                                                        // looking at somebody means the ground under them
        Vec3 spot = Spells.groundAt(player, sl, aimed != null ? aimed.position() : Spells.aimPoint(player, sl, reach));
        pulls(player, sl, spot);
        return AbilityWheel.Result.DONE;
    }

    static void pulls(LivingEntity you, ServerLevel sl, Vec3 spot) {
        int sequence = DarknessPathway.sequenceOf(you);
        double radius = DarknessGrowth.UNDERTOW_REACH.at(sequence);
        Set<LivingEntity> all = new LinkedHashSet<>(Spells.enemiesAround(you, sl, spot, radius));
        if (sequence <= 4) all.addAll(NightDomain.enemiesIn(you));
        all.removeIf(one -> !Tide.canSink(you, one));
        List<LivingEntity> dragged = List.copyOf(all);
        Eyes eyes = sequence <= 2 && you instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all(sl);           // from Sequence 2 on nobody else sees or hears it
        DreamsFx.undertow(eyes, spot, radius, dragged);
        Map<LivingEntity, Vec3> goals = new HashMap<>();
        for (LivingEntity one : dragged) goals.put(one, one.isCrouching() && !Sleepers.isAsleep(one) ? one.position().lerp(spot, .5) : spot);
        Later.repeat(sl, 1, DreamsFx.SHUTS - 1, tick -> {
            for (LivingEntity one : dragged) if (one.isAlive() && one.level() == sl && (!Spells.cannotBeMoved(one) || Sleepers.isAsleep(one))) drags(one, goals.get(one), DreamsFx.SHUTS - tick);
            return true;
        });
        Later.run(sl, DreamsFx.SHUTS, () -> shuts(you, sl, spot, dragged, sequence));
    }

    private static void drags(LivingEntity one, Vec3 goal, int left) {
        Vec3 way = goal.subtract(one.position());
        if (way.length() < .5) return;
        Vec3 step = way.scale(1.0 / Math.max(1, left));
        if (one instanceof Player) {
            one.setDeltaMovement(step.x, Math.max(step.y, .02), step.z);
            one.hurtMarked = true;
        } else {
            one.move(MoverType.SELF, step.y < 0 ? step : step.add(0, .1, 0));
            one.fallDistance = 0;
        }
    }

    private static void shuts(LivingEntity you, ServerLevel sl, Vec3 spot, List<LivingEntity> dragged, int sequence) {
        if (!you.isAlive() || you.level() != sl) return;
        Vec3 out = sequence <= 2 && you instanceof ServerPlayer player ? Spells.aimPoint(player, sl, SPIT) : null;
        if (out != null && out.distanceTo(spot) < 4) out = null;
        for (LivingEntity one : dragged) {
            if (!one.isAlive() || one.level() != sl || one.position().distanceTo(spot) > CLOSES + one.getBbWidth() / 2) continue;
            boolean asleep = Sleepers.isAsleep(one);
            if (!asleep && LightsOut.light(one) >= LIT && !NightDomain.holds(you, one)) continue;                      // they stepped into the light
            double tide = Tide.points(one);
            float damage = (float) (DarknessGrowth.UNDERTOW.at(sequence) + DarknessGrowth.UNDERTOW_TIDE.at(sequence) * tide);
            Vec3 at = one.position();
            boolean last = sequence <= 1 && Endings.REAPED.add(one.getUUID());                                         // no totem saves anybody in it
            try {
                BlackHair.quietly(() -> DarknessPathway.strike(you, one, damage, DarknessPathway.How.TRUE));
                if (sequence == 0 && one.isAlive() && one.getHealth() < one.getMaxHealth() * (one instanceof Player ? .25f : Spells.isBoss(one) ? .1f : .5f)) Spells.execute(you, one);
            } finally {
                if (last) Endings.REAPED.remove(one.getUUID());
            }
            if (!one.isAlive()) {
                if (sequence <= 3) for (LivingEntity near : Spells.enemiesAround(you, sl, at, 5)) if (near != one) {
                    TideFx.runsOver(Eyes.all(sl), at, near);
                    Later.run(sl, TideFx.RUNS_OVER, () -> { if (near.isAlive()) Tide.raise(you, near, 3); });
                }
                continue;
            }
            if (sequence <= 1) Misfortune.add(one, you, 2, Misfortune.MAX_LEVEL, 600);
            if (!asleep && !(tide >= Tide.MOUTH && Tide.goesUnder(you, one))) Tide.lower(one, 3);
            if (sequence <= 5) {
                int ticks = DarknessPathway.holdFor(one, "undertow", DarknessPathway.great(one) ? KEPT / 2 : KEPT);
                if (ticks > 0) {                                                                                  // your spirits keep them down
                    Root.applyOwned(one, "darkness_undertow", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
                    SpiritsFx.handsHold(sequence <= 2 && you instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all(sl), one, ticks, DarknessPathway.tag("undertow", one));
                }
            }
            if (out != null && Teleport.of(one).go(sl, out)) DreamsFx.spitsOut(Eyes.all(sl), out);
        }
    }
}
