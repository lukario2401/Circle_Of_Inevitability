package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxPlaces;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Black Crescent, the basic attack: a silent black moon that goes through everybody in its way. Every Sequence teaches it something. */
final class BlackCrescent {

    static final double REACH = 16, EACH = 2, BEND = 45, SHADOW = 6, EVERYWHERE = 64;
    static final int WRONG_SIDE = 60, WOUNDS_OPEN = 160, HORROR = 40, BENDS = 4;
    static final float WOUND = 1.25f, BACK = .5f;

    /** The hits nobody has felt yet. */
    private static final class Wounds {
        final LivingEntity you, target;
        final long opens;
        float damage;
        int many;

        Wounds(LivingEntity you, LivingEntity target, long opens) {
            this.you = you;
            this.target = target;
            this.opens = opens;
        }
    }

    private static final Map<UUID, Map<UUID, Wounds>> HIDDEN = new HashMap<>();

    private BlackCrescent() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        throwsOne(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static double reach(LivingEntity you) { return REACH + EACH * (9 - DarknessPathway.sequenceOf(you)); }

    static void throwsOne(LivingEntity you, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(you), night = Night.of(you);
        if (sequence == 0) {
            List<LivingEntity> seen = new ArrayList<>(Spells.enemiesInSight(you, sl, EVERYWHERE, 60));
            if (!seen.isEmpty()) {
                NightFx.crescentsEverywhere(Eyes.all(sl), seen);
                for (LivingEntity one : seen) strikesLater(you, one, sl, NightFx.CRESCENT_RISES, one.getBoundingBox().getCenter().subtract(you.getEyePosition()), 1);
                return;
            }
        }
        if (sequence <= 4 && Spells.aimEnemy(you, sl, reach(you) + SHADOW) instanceof LivingEntity target && darkSpot(sl, target, you) instanceof Vec3 spot) {
            NightFx.crescentRises(Eyes.all(sl), spot, target, night);
            strikesLater(you, target, sl, NightFx.CRESCENT_RISES, target.position().subtract(spot), 1);
            return;
        }
        flies(you, sl, you.getEyePosition().add(0, -.3, 0), you.getLookAngle(), reach(you), night);
    }

    /** From a hand along a way, and back again from Sequence 8 on. */
    static void flies(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 way, double reach, int night) {
        int sequence = DarknessPathway.sequenceOf(you);
        double half = NightFx.crescentWidth(night) / 2.0;
        List<Vec3> path = new ArrayList<>();
        path.add(from);
        Vec3 at = from, end = stops(you, sl, from, way, reach);
        double left = reach;
        if (sequence <= 5) {                                                    // it bends toward the next one, again and again
            Set<LivingEntity> met = new HashSet<>();
            for (int i = 0; i < BENDS && left > 1; i++) {
                LivingEntity next = next(you, sl, at, way, left, met);
                if (next == null) break;
                met.add(next);
                Vec3 body = next.getBoundingBox().getCenter();
                left -= at.distanceTo(body);
                way = body.subtract(at).normalize();
                path.add(body);
                at = body;
            }
            end = stops(you, sl, at, way, Math.max(0, left));
        }
        if (end.distanceToSqr(at) > .25) path.add(end);
        if (path.size() == 1) path.add(from.add(way.scale(.6)));
        if (path.size() == 2) NightFx.crescent(Eyes.all(sl), from, path.get(1).subtract(from).normalize(), path.get(1).distanceTo(from), night);
        else {
            NightFx.crescentLed(Eyes.all(sl), path, night);
            if (you instanceof ServerPlayer player && Teeth.total(player) > 0) led(player, sl, path);
        }
        int tick = goes(you, sl, path, half, 0, 1);
        if (sequence > 8) return;
        Vec3 turned = path.getLast();
        Later.run(sl, tick, () -> { if (you.isAlive()) NightFx.crescentBack(Eyes.all(sl), turned, from, night); });
        goes(you, sl, List.of(turned, from), half, tick, BACK);
    }

    /** One of your spirits flies behind it and steers. */
    private static void led(ServerPlayer you, ServerLevel sl, List<Vec3> path) {
        String tag = DarknessPathway.tag("leads", you);
        Eyes eyes = DarknessPathway.sequenceOf(you) <= 2 ? Eyes.only(you) : Eyes.all(sl);
        SpiritsFx.Spirit spirit = Spirits.helper(you, 0);
        int tick = 0;
        for (int i = 1; i < path.size(); i++) {
            Vec3 to = path.get(i).add(0, -1, 0), way = path.get(i).subtract(path.get(i - 1));
            if (i == 1) SpiritsFx.spiritAt(eyes, to, Spells.yawOf(way), spirit, 10 + path.size() * 4, tag);
            else {
                int at = tick;
                Later.run(sl, at, () -> eyes.move(tag, to, way));
            }
            tick += NightFx.crescentTicks(way.length());
        }
    }

    /** Strikes everybody on the way when it is there. When it arrives. */
    private static int goes(LivingEntity you, ServerLevel sl, List<Vec3> path, double half, int begins, float share) {
        Set<UUID> hit = new HashSet<>();
        int tick = begins;
        for (int i = 1; i < path.size(); i++) {
            Vec3 from = path.get(i - 1), to = path.get(i), way = to.subtract(from).normalize();
            double length = from.distanceTo(to);
            for (double far = 0; far < length; far += NightFx.CRESCENT_SPEED) {
                Vec3 a = from.add(way.scale(far)), b = from.add(way.scale(Math.min(length, far + NightFx.CRESCENT_SPEED)));
                Later.run(sl, tick + (int) (far / NightFx.CRESCENT_SPEED), () -> {
                    if (!you.isAlive() || you.level() != sl) return;
                    for (LivingEntity one : Spells.enemiesOnLine(you, sl, a, b, half)) if (hit.add(one.getUUID())) hits(you, one, way, share);
                });
            }
            tick += NightFx.crescentTicks(length);
        }
        return tick;
    }

    private static void strikesLater(LivingEntity you, LivingEntity target, ServerLevel sl, int ticks, Vec3 way, float share) {
        Later.run(sl, ticks, () -> { if (you.isAlive() && target.isAlive() && target.level() == sl) hits(you, target, way.normalize(), share); });
    }

    /** It goes through somebody. */
    static void hits(LivingEntity you, LivingEntity target, Vec3 way, float share) {
        ServerLevel sl = (ServerLevel) target.level();
        int sequence = DarknessPathway.sequenceOf(you);
        if (sequence > 6 && BodyKind.of(target) == BodyKind.SPIRIT) return;
        boolean unnoticed = !hasNoticed(target, you), asleep = Sleepers.isAsleep(target);
        float damage = DarknessGrowth.CRESCENT.floatAt(sequence) * share * Night.times(you) * (unnoticed || asleep && sequence <= 7 ? 2 : 1);
        if (sequence <= 2) hides(you, target, damage, sl);
        else {
            NightFx.crescentHits(Eyes.all(sl), target, way);
            boolean before = DarknessPathway.quiet;
            DarknessPathway.quiet = before || asleep && sequence <= 7;
            try {
                DarknessPathway.strikeFlat(you, target, damage, sequence <= 6 ? DarknessPathway.How.HALF_TRUE : DarknessPathway.How.PLAIN);
            } finally {
                DarknessPathway.quiet = before;
            }
        }
        if (!target.isAlive()) return;
        Tide.raise(you, target, 1);
        if (sequence <= 3) Moods.horror(you, target, HORROR);
        if (sequence <= 1) Misfortune.add(target, you, 1, Misfortune.MAX_LEVEL, 600);
        if (unnoticed && target instanceof Mob mob) looksWrong(mob, you, way);
    }

    /** They look for you on the wrong side. */
    private static void looksWrong(Mob mob, LivingEntity you, Vec3 way) {
        mob.setLastHurtByMob(null);
        mob.setTarget(null);
        Forgotten.apply(mob, you, WRONG_SIDE);
        Vec3 there = mob.position().add(way.multiply(1, 0, 1).scale(6));
        mob.getLookControl().setLookAt(there.x, mob.getEyeY(), there.z);
        mob.getNavigation().moveTo(there.x, there.y, there.z, 1);
    }

    /** They know that you are there: they hunt you, you have struck them lately, or a player who has you before their eyes. */
    static boolean hasNoticed(LivingEntity target, LivingEntity you) {
        if (Provoked.within(target, you, 200) && !Forgotten.isForgotten(target, you)) return true;
        if (target instanceof Mob mob) return mob.getTarget() == you || mob.getLastHurtByMob() == you;
        return Threats.inView(target, you.getEyePosition()) && target.hasLineOfSight(you) && !net.lukario.circleofinevitability.status.Concealment.isHidden(you);
    }

    private static @Nullable LivingEntity next(LivingEntity you, ServerLevel sl, Vec3 at, Vec3 way, double left, Set<LivingEntity> met) {
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        for (LivingEntity one : Spells.enemiesInCone(you, sl, at, way, left, BEND)) {
            if (met.contains(one)) continue;
            double far = one.getBoundingBox().getCenter().distanceToSqr(at);
            if (far >= least || far < .5 || !Spells.clearLine(you, sl, at, one.getBoundingBox().getCenter())) continue;
            least = far;
            best = one;
        }
        return best;
    }

    private static Vec3 stops(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 way, double far) {
        return sl.clip(new ClipContext(from, from.add(way.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, you)).getLocation();
    }

    /** A dark spot near them, on the side their shield is not. Their own shadow will do at night. */
    static @Nullable Vec3 darkSpot(ServerLevel sl, LivingEntity target, LivingEntity you) {
        Vec3 back = FxPlaces.ahead(target.getYRot() + 180, 1);
        for (double far = 2; far <= SHADOW; far += 1.3) for (float turn : new float[]{0, 40, -40, 80, -80, 130, -130}) {
            Vec3 spot = Spells.groundNear(target, sl, target.position().add(back.yRot((float) Math.toRadians(turn)).scale(far)), 3);
            if (spot == null || LightsOut.light(sl, BlockPos.containing(spot.add(0, .5, 0))) >= 8) continue;
            if (Spells.clearLine(target, sl, spot.add(0, .7, 0), target.getBoundingBox().getCenter())) return spot;
        }
        return null;
    }

    // ---------- hidden wounds ----------

    private static void hides(LivingEntity you, LivingEntity target, float damage, ServerLevel sl) {
        Wounds wounds = HIDDEN.computeIfAbsent(you.getUUID(), id -> new HashMap<>()).computeIfAbsent(target.getUUID(), id -> new Wounds(you, target, sl.getGameTime() + WOUNDS_OPEN));
        wounds.damage += damage * WOUND;
        wounds.many++;
        if (you instanceof ServerPlayer player) NightFx.hiddenWound(player, target, wounds.many, (int) (wounds.opens - sl.getGameTime()), DarknessPathway.tag("wound", target));
    }

    static float hidden(LivingEntity you, LivingEntity target) { return HIDDEN.getOrDefault(you.getUUID(), Map.of()).get(target.getUUID()) instanceof Wounds one ? one.damage : 0; }

    /** Your next other attack, on whomever: every wound you have hidden opens. */
    static void opens(LivingEntity you, @Nullable LivingEntity target) {
        Map<UUID, Wounds> all = HIDDEN.remove(you.getUUID());
        if (all != null) all.values().forEach(BlackCrescent::open);
    }

    private static void open(Wounds wounds) {
        if (!wounds.target.isAlive() || !(wounds.target.level() instanceof ServerLevel sl)) return;
        NightFx.woundsOpen(Eyes.all(sl), wounds.target, wounds.you, wounds.many);
        DarknessPathway.strikeFlat(wounds.you, wounds.target, wounds.damage, DarknessPathway.sequenceOf(wounds.you) <= 1 ? DarknessPathway.How.TRUE : DarknessPathway.How.HALF_TRUE);
    }

    static void tick() {
        if (HIDDEN.isEmpty()) return;
        for (Map<UUID, Wounds> all : List.copyOf(HIDDEN.values())) for (Wounds one : List.copyOf(all.values()))
            if (one.target.level().getGameTime() >= one.opens || !one.target.isAlive()) {
                all.remove(one.target.getUUID());
                open(one);
            }
        HIDDEN.values().removeIf(Map::isEmpty);
    }

    static void forget(UUID who) { HIDDEN.remove(who); }

    static void stops() { HIDDEN.clear(); }
}
