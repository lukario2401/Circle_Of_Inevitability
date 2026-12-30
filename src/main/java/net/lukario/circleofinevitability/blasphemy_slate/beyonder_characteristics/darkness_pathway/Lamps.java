package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lights Out: a light goes out, and everything near it (combat/LightsOut). From Sequence 5 on something keeps watch that it stays so. */
final class Lamps {

    static final double REACH = 24, NEXT_TO_IT = 4, PATCH = 3, WATCHED = 24, SUN = 12;
    static final int OUT = 1200, HANDS = 100, DARK = 200, WATCH = 600, HORROR = 60, MOST = 64, TOWN = 1024;
    static final float BURNT = 10;
    private static final double OFF = Math.cos(Math.toRadians(9));

    private Lamps() {}

    static void init() {
        LightsOut.addListener((sl, pos) -> NightFx.lightReturns(Eyes.all(sl), Vec3.atCenterOf(pos)));
        // where somebody of the Sun Pathway stands, the lamps are theirs until you are the night yourself
        LightsOut.addWard((sl, pos, cause) -> {
            if (cause == null || !DarknessPathway.isDarkness(cause, 9) || DarknessPathway.isDarkness(cause, 0)) return false;
            for (LivingEntity one : Spells.enemiesAround(cause, sl, Vec3.atCenterOf(pos), SUN)) if ("Sun".equals(DarknessPathway.pathwayOf(one))) return true;
            return false;
        });
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        Vec3 middle = null;
        BlockPos lamp = aimed(player, sl);
        if (lamp != null) middle = Vec3.atCenterOf(lamp);
        else if (sequence <= 7 && Spells.aimEnemy(player, sl, REACH) instanceof LivingEntity one && shines(one)) middle = one.getBoundingBox().getCenter();
        else if (sequence == 0) middle = player.position();
        if (middle == null) return DarknessPathway.refuse(player, "Look at a light within 24 blocks" + (sequence <= 7 ? ", or at somebody who carries one." : "."));
        goesDark(player, sl, middle, sequence);
        return AbilityWheel.Result.DONE;
    }

    /** Somebody who is a light: a torch in the hand, on fire, a Blaze. */
    static boolean shines(LivingEntity one) { return LightsOut.holdsLight(one) || one.isOnFire() || one.getType() == EntityTypes.BLAZE; }

    /** The light nearest to where you look. */
    static @Nullable BlockPos aimed(LivingEntity you, ServerLevel sl) {
        BlockPos best = null;
        double most = OFF;
        Vec3 eye = you.getEyePosition(), look = you.getLookAngle();
        for (BlockPos pos : LightsOut.near(sl, eye, REACH, 512)) {
            Vec3 at = Vec3.atCenterOf(pos);
            double on = at.subtract(eye).normalize().dot(look);
            if (on <= most || !sees(you, sl, eye, pos)) continue;
            most = on;
            best = pos;
        }
        return best;
    }

    private static boolean sees(LivingEntity you, ServerLevel sl, Vec3 from, BlockPos lamp) {
        var hit = sl.clip(new ClipContext(from, Vec3.atCenterOf(lamp), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, you));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(lamp) || hit.getLocation().distanceToSqr(Vec3.atCenterOf(lamp)) < 1;
    }

    static void goesDark(LivingEntity you, ServerLevel sl, Vec3 middle, int sequence) {
        double radius = DarknessGrowth.LIGHTS.at(sequence);
        List<BlockPos> lamps = Config.darknessPutsOutLights ? LightsOut.near(sl, middle, radius, sequence == 0 ? TOWN : MOST) : new ArrayList<>();
        if (sequence > 4) lamps.removeIf(pos -> !sees(you, sl, middle, pos));
        Eyes eyes = sequence <= 2 && you instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all(sl);
        if (!lamps.isEmpty()) NightFx.lightsOut(eyes, middle, lamps.stream().map(Vec3::atCenterOf).toList());
        List<LivingEntity> near = Spells.enemiesAround(you, sl, middle, Math.max(radius, NEXT_TO_IT) + 2);
        Map<LivingEntity, Integer> beside = new HashMap<>();
        int ticks = DarknessPathway.grownTime(you, 9, OUT);
        for (BlockPos pos : lamps) {
            Vec3 at = Vec3.atCenterOf(pos);
            for (LivingEntity one : near) if (one.getBoundingBox().distanceToSqr(at) <= NEXT_TO_IT * NEXT_TO_IT) beside.merge(one, 1, Integer::sum);
            Later.run(sl, NightFx.lightDelay(middle, at) + NightFx.LIGHT_GONE, () -> { if (sl.isLoaded(pos)) LightsOut.out(you, sl, pos, ticks); });
        }
        for (LivingEntity one : near) {
            boolean lit = LightsOut.light(one) >= 8;
            if (sequence <= 7 && shines(one) && one.position().distanceTo(middle) <= radius + 1) {
                if (LightsOut.holdsLight(one)) {
                    LightsOut.keepOut(one, DarknessPathway.grownTime(you, 7, HANDS));
                    NightFx.lightOut(eyes, net.lukario.circleofinevitability.particles.fx.FxPlaces.chest(one));
                }
                if (one.isOnFire() || one.getType() == EntityTypes.BLAZE) {
                    one.clearFire();
                    DarknessPathway.strike(you, one, DarknessPathway.grown(you, 7, BURNT), DarknessPathway.How.PLAIN);
                }
                beside.merge(one, 1, Integer::sum);
            }
            if (sequence <= 3 && lit && one.position().distanceTo(middle) <= radius + 1) Moods.horror(you, one, HORROR);
        }
        beside.forEach((one, many) -> {
            if (!one.isAlive()) return;
            Tide.raise(you, one, 1);
            if (sequence <= 1) Misfortune.add(one, you, Math.min(3, many), Misfortune.MAX_LEVEL, 600);
        });
        if (middle.equals(you.position())) return;                                                                  // a whole town at once: no patch and no watch at your own feet
        if (sequence <= 6) {
            int dark = DarknessPathway.grownTime(you, 6, DARK);
            NightFx.darkPatch(eyes, middle, dark, "darkness_patch_" + BlockPos.containing(middle).asLong());
            Night.deepAt(sl, middle, PATCH, dark, you);
        }
        if (sequence <= 5) watches(you, sl, middle, lamps);
    }

    /** Whatever is lit near it goes out again. */
    private static void watches(LivingEntity you, ServerLevel sl, Vec3 middle, List<BlockPos> gone) {
        int ticks = DarknessPathway.grownTime(you, 5, WATCH);
        NightFx.lightWatch(Eyes.all(sl), middle, ticks, "darkness_watch_" + BlockPos.containing(middle).asLong());
        SpiritsFx.spiritAt(Eyes.all(sl), middle.add(0, -.6, 0), Spells.yawOf(middle.subtract(you.position())), you instanceof ServerPlayer ? SpiritsFx.Spirit.LAMPLIGHTER : SpiritsFx.Spirit.SHADOW, Math.min(ticks, 60), "darkness_watcher_" + BlockPos.containing(middle).asLong());
        java.util.Set<BlockPos> known = new java.util.HashSet<>(LightsOut.near(sl, middle, WATCHED, 512));
        gone.forEach(known::remove);
        Later.repeat(sl, 10, ticks, tick -> {
            if (!you.isAlive()) return false;
            if (tick < 40 || !Config.darknessPutsOutLights) return true;
            for (BlockPos pos : LightsOut.near(sl, middle, WATCHED, 512)) {
                if (known.contains(pos) || LightsOut.isOut(sl, pos)) continue;          // what burned before and was left alone, burns
                NightFx.lightWatchLooks(Eyes.all(sl), middle, Vec3.atCenterOf(pos));
                NightFx.lightOut(Eyes.all(sl), Vec3.atCenterOf(pos));
                if (!LightsOut.out(you, sl, pos, OUT)) known.add(pos);
                for (LivingEntity one : Spells.enemiesAround(you, sl, Vec3.atCenterOf(pos), NEXT_TO_IT)) Tide.raise(you, one, 1);
            }
            return true;
        });
    }

}
