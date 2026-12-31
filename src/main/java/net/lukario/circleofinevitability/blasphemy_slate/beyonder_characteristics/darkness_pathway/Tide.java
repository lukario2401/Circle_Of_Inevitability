package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToDoubleFunction;

/**
 * The Tide is theirs: black water that rises on a body, 0 to 10, and takes something away with every two points. At 10 they are under. Any Pathway and
 * any sealed artifact can use it:
 *
 *   Tide.raise(you, target, 2)          // 2 points, more or less by rank, half on players and bosses. Friends are never drowned
 *   Tide.of(target)                     // where it stands, 0 to 10
 *   Tide.lower(target, 5)               // it runs off
 *   Tide.goesUnder(you, target)         // under at once
 *   Tide.isUnder(target)     Tide.touched(you, target)      // it does not fall for 10 seconds from now
 *   Tide.addFlow(one -> isMyDesertHeat(one) ? -1 : 0)      // once: something that makes it rise or fall, in points a second
 *   Tide.addFloor(one -> isMyMachine(one))                  // once: whoever does not sleep sinks to the mouth and no deeper
 *
 * What each step takes: 2 the feet (no jumping, no flying), 4 the knees (a third slower), 6 the hands (a quarter weaker, no shield; creatures walk to
 * the nearest light), 8 the mouth (no voice, no ability), 10 the eyes (asleep, see Sleepers). The whole table: docs/pathways/darkness_pathway/DARKNESS.md
 */
public final class Tide {

    static final int MOST = 10, MOUTH = 8, EVERY = 5, AFTER = 4, AGAIN = 160, TOUCH = 200;
    static final int SHORT = 80, LONG = 160;
    static final float WEAKER = .25f, MELT_PLAYER = .25f, MELT_BOSS = .1f;
    private static final double SLOWER = 2 / 3.0, LAMP = 24;
    private static final int STEP = EVERY * 3 + 2;

    static final class Water {
        final LivingEntity who;
        LivingEntity by;
        double points;
        long touched, shutUntil;                                               // shutUntil: they cannot go under before that
        int shown = -1;
        @Nullable BlockPos lamp;

        Water(LivingEntity who) { this.who = who; }
    }

    private static final Map<UUID, Water> WATERS = new HashMap<>();
    private static final List<ToDoubleFunction<LivingEntity>> FLOWS = new ArrayList<>();
    private static final List<java.util.function.Predicate<LivingEntity>> FLOORS = new ArrayList<>();

    static {
        addFloor(one -> BodyKind.of(one) == BodyKind.CONSTRUCT);
        addFloor(one -> Slumber.isImmune(one));
    }

    private Tide() {}

    public static void addFlow(ToDoubleFunction<LivingEntity> rule) { FLOWS.add(rule); }

    public static void addFloor(java.util.function.Predicate<LivingEntity> rule) { FLOORS.add(rule); }

    // ---------- asking ----------

    public static int of(Entity who) {
        Water water = WATERS.isEmpty() ? null : WATERS.get(who.getUUID());
        return water == null ? 0 : (int) Math.floor(water.points + 1e-6);
    }

    /** Exactly, for whatever counts in halves. */
    public static double points(Entity who) {
        Water water = WATERS.get(who.getUUID());
        return water == null ? 0 : water.points;
    }

    public static boolean isUnder(Entity who) { return Sleepers.isUnder(who); }

    /** Whose water it is, or null. */
    public static @Nullable LivingEntity whose(Entity who) {
        Water water = WATERS.get(who.getUUID());
        return water == null ? null : water.by;
    }

    /** They can lose their eyes to it as well as their voice. */
    static boolean canGoUnder(LivingEntity who) {
        for (var floor : FLOORS) if (floor.test(who)) return false;
        return true;
    }

    /** What has no body has nothing to stand in the water with, until Sequence 6. */
    static boolean canSink(LivingEntity you, LivingEntity who) { return BodyKind.of(who) != BodyKind.SPIRIT || DarknessPathway.sequenceOf(you) <= 6; }

    // ---------- rising and falling ----------

    /** How much of a point reaches them: 15% more for each Sequence they stand below you, half on players and bosses, twice on the undead from 6 on. */
    static double share(LivingEntity you, LivingEntity who) {
        double share = SequenceGap.scale(SequenceGap.of(you, who), .15, .25, 2);
        if (DarknessPathway.great(who)) share /= 2;
        if (BodyKind.of(who) == BodyKind.UNDEAD && DarknessPathway.sequenceOf(you) <= 6) share *= 2;
        return share;
    }

    /** It rises by this much, rank and all. How much it rose. Never on a friend. */
    public static double raise(LivingEntity you, LivingEntity who, double points) { return Spells.isEnemy(you, who) ? raiseAnybody(you, who, points) : 0; }

    /** Friends as well: only what drowns everybody (the Destination of All Things). */
    static double raiseAnybody(LivingEntity you, LivingEntity who, double points) {
        if (points <= 0 || you == who || !who.isAlive() || !(who.level() instanceof ServerLevel sl) || who instanceof Player p && (p.isCreative() || p.isSpectator()) || !canSink(you, who)) return 0;
        Water water = WATERS.computeIfAbsent(who.getUUID(), id -> new Water(who));
        water.by = you;
        water.touched = sl.getGameTime();
        double before = water.points;
        if (Sleepers.isUnder(who)) return 0;
        boolean shut = sl.getGameTime() < water.shutUntil || !canGoUnder(who);
        water.points = Math.clamp(before + points * share(you, who), before, Math.max(before, shut ? MOST - 1 : MOST));
        if (!canGoUnder(who)) water.points = Math.min(water.points, Math.max(before, MOUTH));
        if ((int) water.points > (int) before) TideFx.rises(Eyes.all(sl), who, (int) water.points);
        if (water.points >= MOST) goesUnder(you, who);
        else steps(water, sl);
        return water.points - before;
    }

    /** You have done something to them: for 10 seconds the water stays where it is. */
    public static void touched(LivingEntity you, LivingEntity who) {
        Water water = WATERS.get(who.getUUID());
        if (water != null) water.touched = who.level().getGameTime();
    }

    public static void lower(LivingEntity who, double points) {
        Water water = WATERS.get(who.getUUID());
        if (water == null || points <= 0) return;
        int before = (int) water.points;
        water.points = Math.max(0, water.points - points);
        if (!(who.level() instanceof ServerLevel sl)) return;
        if ((int) water.points < before) TideFx.falls(Eyes.all(sl), who);
        if (water.points <= 0) dries(who);
        else shows(water, sl);
    }

    static void dries(LivingEntity who) {
        if (WATERS.remove(who.getUUID()) == null || !(who.level() instanceof ServerLevel sl)) return;
        TideFx.dries(Eyes.all(sl), who, tag(who));
        for (String step : List.of("tide_feet", "tide_mouth")) Root.removeOwned(who, step);
        Tempo.remove(who, "darkness_tide");
        Enfeebled.remove(who, "darkness_tide");
        if (who instanceof ServerPlayer player) DarknessHud.water(player, 0, Config.darknessWaterOnScreen);
    }

    // ---------- under ----------

    /** Under, now. False: they cannot (whoever does not sleep, or has only just come up). */
    public static boolean goesUnder(LivingEntity you, LivingEntity who) {
        if (!Spells.isEnemy(you, who) && !(you instanceof Player) || Sleepers.isUnder(who) || !canGoUnder(who) || !canSink(you, who) || !(who.level() instanceof ServerLevel sl)) return false;
        Water water = WATERS.computeIfAbsent(who.getUUID(), id -> new Water(who));
        if (sl.getGameTime() < water.shutUntil) return false;
        int sequence = DarknessPathway.sequenceOf(you), ticks = SHORT + (LONG - SHORT) * (9 - sequence) / 9;
        if (DarknessPathway.great(who)) ticks /= 2;
        water.by = you;
        if (DarknessMatchups.paperGoesUnder(who, sl)) {
            water.points = AFTER;
            water.shutUntil = sl.getGameTime() + AGAIN;
            shows(water, sl);
            return false;
        }
        if (!Sleepers.under(you, who, ticks)) return false;
        water.points = MOST;
        DreamShapes.lulled(you, who);
        TideFx.goesUnder(Eyes.all(sl), who, ticks, tag(who));
        if (who instanceof ServerPlayer player) DarknessHud.under(player, ticks, Config.darknessBlackScreen);
        return true;
    }

    /** They come up with 4 left, and cannot go under again for 8 seconds. */
    static void comesUp(LivingEntity who) {
        Water water = WATERS.get(who.getUUID());
        if (water == null || !(who.level() instanceof ServerLevel sl)) return;
        water.points = Math.min(water.points, AFTER);
        water.shutUntil = sl.getGameTime() + AGAIN;
        water.shown = -1;
        TideFx.comesUp(Eyes.all(sl), who, tag(who));
        if (who instanceof ServerPlayer player) DarknessHud.surfaces(player);
        shows(water, sl);
    }

    /** From Sequence 3 on nobody who sinks comes up again by themselves. */
    static void neverComesUp(LivingEntity you, LivingEntity who, ServerLevel sl) {
        if (DarknessPathway.great(who)) {
            comesUp(who);
            boolean player = who instanceof Player;
            Spells.strikeTrue(you, who, who.getMaxHealth() * (player ? MELT_PLAYER : MELT_BOSS));
            return;
        }
        melts(you, who, sl);
    }

    /** An ordinary creature becomes part of the water: 3 more for everybody within 5 blocks, and what it carried stays on the ground. */
    static void melts(LivingEntity you, LivingEntity who, ServerLevel sl) {
        Vec3 at = who.position();
        List<LivingEntity> near = Spells.enemiesAround(you, sl, at, 5);
        near.remove(who);
        dries(who);
        TideFx.melts(Eyes.all(sl), at, who.getYRot(), net.lukario.circleofinevitability.particles.fx.FxPlaces.bodySize(who));
        Spells.execute(you, who);
        if (who.isAlive()) return;
        who.setInvisible(true);
        for (LivingEntity one : near) {
            TideFx.runsOver(Eyes.all(sl), at, one);
            net.lukario.circleofinevitability.combat.Later.run(sl, TideFx.RUNS_OVER, () -> { if (one.isAlive()) raise(you, one, 3); });
        }
    }

    // ---------- what it takes, and how it looks ----------

    static String tag(Entity who) { return "tide_" + who.getId(); }

    private static void shows(Water water, ServerLevel sl) {
        int tide = (int) water.points;
        if (water.shown != tide || water.who.tickCount % 40 < EVERY) {
            TideFx.stands(Eyes.all(sl), water.who, TideFx.Level.of(tide), 60, tag(water.who));
            if (water.who instanceof ServerPlayer player && water.shown != tide) DarknessHud.water(player, tide, Config.darknessWaterOnScreen);
        }
        water.shown = tide;
    }

    private static void steps(Water water, ServerLevel sl) {
        LivingEntity who = water.who;
        int tide = (int) water.points;
        shows(water, sl);
        if (tide >= 2) {
            Root.applyOwned(who, "tide_feet", STEP, Set.of(RootRestriction.JUMP));
            who.setSprinting(false);
            if (who instanceof Player player && player.isFallFlying()) player.stopFallFlying();
            if (!who.onGround() && !who.isInWater() && !Spells.cannotBeMoved(who) && (!(who instanceof Player player) || player.getAbilities().flying || who.onClimbable())) {
                who.setDeltaMovement(who.getDeltaMovement().add(0, -.35, 0));
                who.hurtMarked = true;
            }
        }
        if (tide >= 4) Tempo.apply(who, "darkness_tide", SLOWER, STEP);
        if (tide >= 6) {
            Enfeebled.apply(who, "darkness_tide", WEAKER, STEP);
            if (who.isBlocking()) who.stopUsingItem();
            if (who instanceof Mob mob && !DarknessPathway.great(mob)) toTheLight(water, mob, sl);
        }
        if (tide >= MOUTH) {
            if (!Root.has(who, RootRestriction.ABILITIES)) net.lukario.circleofinevitability.combat.Intentions.breakOff(who, sl, 0);
            Root.applyOwned(who, "tide_mouth", STEP, Set.of(RootRestriction.ABILITIES));
        }
    }

    /** Creatures leave everything and walk to the nearest light. */
    private static void toTheLight(Water water, Mob mob, ServerLevel sl) {
        if (water.lamp == null || mob.tickCount % 40 < EVERY) water.lamp = LightsOut.near(sl, mob.position(), LAMP, 1).stream().findFirst().orElse(null);
        if (water.lamp == null) return;
        mob.setTarget(null);
        if (water.lamp.distToCenterSqr(mob.position()) > 4) mob.getNavigation().moveTo(water.lamp.getX() + .5, water.lamp.getY(), water.lamp.getZ() + .5, 1);
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % EVERY != 0 || WATERS.isEmpty()) return;
        for (Water water : List.copyOf(WATERS.values())) {
            LivingEntity who = water.who;
            if (!who.isAlive() || who.isRemoved() || !(who.level() instanceof ServerLevel sl)) {
                WATERS.remove(who.getUUID());
                continue;
            }
            if (Sleepers.isUnder(who)) continue;
            double flow = flow(water, sl) * EVERY / 20;
            if (flow < 0) lower(who, -flow);
            if (WATERS.get(who.getUUID()) == water) steps(water, sl);
        }
    }

    /** Points a second: light and fire take it, the dark holds it for a while. */
    private static double flow(Water water, ServerLevel sl) {
        LivingEntity who = water.who, you = water.by;
        double flow = 0;
        for (var rule : FLOWS) flow += rule.applyAsDouble(who);
        if (NightDomain.holds(you, who) || ConcealedWorld.holds(who)) return Math.max(0, flow);
        if ("Sun".equals(DarknessPathway.pathwayOf(who))) return flow - 1;
        boolean noShore = DarknessPathway.isDarkness(you, 0) && you.level() == sl && you.distanceTo(who) <= 48;
        if (!noShore) {
            int light = LightsOut.light(who);
            if (who.isOnFire() || light >= 14 || Nocturnality.inDaySun(who)) return flow - 1;
            if (light >= 8 || LightsOut.holdsLight(who)) return flow - .5;
        }
        return sl.getGameTime() - water.touched < TOUCH ? flow : flow - .25;
    }

    /** You see how high it stands on the one you look at. */
    static void gauge(ServerPlayer you, ServerLevel sl) {
        LivingEntity one = Spells.aimEnemy(you, sl, 24);
        if (one != null && of(one) > 0) TideFx.gauge(you, one, of(one));
    }

    static void forget(LivingEntity who) { WATERS.remove(who.getUUID()); }

    static void stops() { WATERS.clear(); }
}
