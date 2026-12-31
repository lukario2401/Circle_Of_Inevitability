package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Paces;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Something in the Dark: for 20 seconds something is there around you, and nobody sees it, not even you. Whoever walks where the light is below 7 is
 * touched by it. There is one of it, so it touches one after the other; at Sequence 0 there are as many as there are enemies.
 */
final class InTheDark {

    static final double REACH = 24, STEP = .15, LAMP = 12;
    static final int LASTS = 400, EVERY = 5, NEXT = 10, REST = 40, DARK = 7, OUT = 1200, CARRIES = 3;
    private static final double CLOSE = 12, FAR = 18;

    private static final class Thing {
        final LivingEntity you;
        final ServerLevel sl;
        final long begun, until;
        final Paces paces = new Paces();
        final Map<UUID, Long> rests = new HashMap<>();
        final Map<UUID, Integer> touched = new HashMap<>();
        long next;

        Thing(LivingEntity you, ServerLevel sl, int ticks) {
            this.you = you;
            this.sl = sl;
            begun = sl.getGameTime();
            until = begun + ticks;
        }
    }

    private static final Map<UUID, Thing> ALL = new HashMap<>();

    private InTheDark() {}

    static boolean isThere(LivingEntity you) { return ALL.containsKey(you.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (isThere(player)) return DarknessPathway.refuse(player, "It is already there.");
        comes(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void comes(LivingEntity you, ServerLevel sl) {
        ALL.put(you.getUUID(), new Thing(you, sl, DarknessPathway.grownTime(you, 3, LASTS)));
        HorrorFx.unseenStep(Eyes.all(sl), you.position().subtract(Spells.flatLook(you)), you.getYRot());
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Thing thing : List.copyOf(ALL.values())) {
            long now = thing.sl.getGameTime(), age = now - thing.begun;
            if (now >= thing.until || !thing.you.isAlive() || thing.you.isRemoved() || thing.you.level() != thing.sl) {
                ALL.remove(thing.you.getUUID(), thing);
                continue;
            }
            if (age % EVERY == 0) hunts(thing, now, age);
        }
    }

    private static void hunts(Thing thing, long now, long age) {
        LivingEntity you = thing.you;
        int sequence = DarknessPathway.sequenceOf(you);
        List<LivingEntity> near = Spells.enemiesAround(you, thing.sl, you.position(), DarknessPathway.grownReach(you, 3, REACH));
        near.removeIf(one -> DarknessPathway.onlyLivesHere(you, one));
        for (LivingEntity one : near) {
            boolean walks = thing.paces.walked(one) > STEP;                                       // asked of everybody at every beat, or it would not know
            if (!walks || LightsOut.light(one) >= DARK || thing.rests.getOrDefault(one.getUUID(), 0L) > now || sequence > 0 && thing.next > now) continue;
            thing.next = now + NEXT;
            thing.rests.put(one.getUUID(), now + REST);
            touches(thing, one, sequence);
        }
        if (near.isEmpty()) return;
        LivingEntity any = near.get(thing.sl.getRandom().nextInt(near.size()));
        if (sequence <= 2 && age > 0 && age % REST == 0) putsOut(thing, near);
        // all that is ever noticed of it
        if (age % 30 == 0) HorrorFx.unseenStep(Eyes.all(thing.sl), any.position().subtract(Spells.flatLook(any).scale(1.6)), any.getYRot());
        if (age % 100 == 50) HorrorFx.unseenEyes(Eyes.all(thing.sl), any.position().add(Spells.flatLook(any).scale(5)).add(0, 1.6, 0), any);
    }

    private static void touches(Thing thing, LivingEntity one, int sequence) {
        LivingEntity you = thing.you;
        HorrorFx.unseenTouch(Eyes.all(thing.sl), one);
        DarknessPathway.strike(you, one, DarknessGrowth.UNSEEN.floatAt(sequence), DarknessPathway.How.PLAIN);
        if (!one.isAlive()) return;
        Tide.raise(you, one, 1);
        if (sequence > 1 || thing.touched.merge(one.getUUID(), 1, Integer::sum) < CARRIES) return;
        thing.touched.remove(one.getUUID());
        carries(you, thing.sl, one);
    }

    /** The light does not stay safe: one lamp that an enemy stands beside goes out. */
    private static void putsOut(Thing thing, List<LivingEntity> near) {
        if (!Config.darknessPutsOutLights) return;
        for (LivingEntity one : near) {
            if (LightsOut.light(one) < DARK) continue;
            for (BlockPos lamp : LightsOut.near(thing.sl, one.position(), LAMP, 8)) if (LightsOut.out(thing.you, thing.sl, lamp, OUT)) {
                NightFx.lightOut(Eyes.all(thing.sl), Vec3.atCenterOf(lamp));
                return;
            }
        }
    }

    // ---------- carried off ----------

    /** Sixteen blocks away, alone. */
    static void carries(LivingEntity you, ServerLevel sl, LivingEntity one) {
        if (Spells.isBoss(one) || Spells.cannotBeMoved(one) || !Teleport.canGo(one) || DarknessPathway.holdFor(one, "carried_off", 20) == 0) return;
        HorrorFx.carriesOff(Eyes.all(sl), one);
        Later.run(sl, HorrorFx.CARRIED, () -> {
            if (!one.isAlive() || one.level() != sl) return;
            Vec3 there = loneliest(you, sl, one);
            if (there != null) Teleport.of(one).fallGuard(40).go(sl, there);
        });
    }

    /** Of a few spots about so far away the one with the fewest friends around it. */
    private static @Nullable Vec3 loneliest(LivingEntity you, ServerLevel sl, LivingEntity one) {
        List<LivingEntity> others = Spells.livingAround(one, sl, one.position(), FAR * 2);
        others.remove(you);
        Vec3 best = null;
        double most = -1;
        for (int i = 0; i < 6; i++) {
            Vec3 spot = SafeSpots.randomStandSpot(sl, one.position(), i < 4 ? CLOSE : CLOSE / 2, FAR, sl.getRandom());
            if (spot == null) continue;
            double alone = FAR * 2;
            for (LivingEntity other : others) alone = Math.min(alone, other.position().distanceTo(spot));
            if (alone <= most) continue;
            most = alone;
            best = spot;
        }
        return best;
    }

    static void forget(LivingEntity who) { ALL.remove(who.getUUID()); }

    static void stops() { ALL.clear(); }
}
