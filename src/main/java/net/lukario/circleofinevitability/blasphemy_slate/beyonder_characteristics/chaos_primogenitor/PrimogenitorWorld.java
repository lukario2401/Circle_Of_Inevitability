package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AttackTempo;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Chaos Primogenitor, always on from Sequence 2: the world strikes back. Whoever attacks one of them meets one of its laws, once every
 * 4 seconds for each attacker, and two at Sequence 0. The laws are the list LAWS: one entry adds one more.
 * (Not in ChaosPrimogenitor.PARTS: PrimogenitorReality hands its events on.)
 */
final class PrimogenitorWorld implements PrimogenitorPart {

    // =========================
    // Numbers
    // =========================

    /** One attacker meets a law again after so long. */
    static final int EVERY = 80;
    static final int LAWS_AT_ONCE = 1, LAWS_AT_ZERO = 2;

    static final double HEAVY = 0.6;
    static final int HEAVY_TICKS = 80, GROUND_TICKS = 30, EDGES_TICKS = 80, AIR_TICKS = 60;
    static final float AIR_DAMAGE = 3, BLUNT = 0.5f, SPIKE = 20;
    static final double AWAY = 12;
    private static final double AWAY_SEARCH = 3;

    private static final String NAME = "chaos_primogenitor_world";

    // =========================
    // The laws
    // =========================

    @FunctionalInterface
    interface Strike {
        /** False: it means nothing to this one here (nowhere to put it, nothing to breathe), and another law comes. */
        boolean at(LivingEntity victim, LivingEntity attacker, ServerLevel sl);
    }

    /** One law of the world, by the name its look and its picture have. */
    record Law(String id, Strike strike) {}

    static final List<Law> LAWS = new ArrayList<>(List.of(
            new Law("weight", PrimogenitorWorld::weight),
            new Law("ground", PrimogenitorWorld::ground),
            new Law("distance", PrimogenitorWorld::distance),
            new Law("air", PrimogenitorWorld::air),
            new Law("edges", PrimogenitorWorld::edges),
            new Law("stone", PrimogenitorWorld::stone)));

    /** Its weapon is as heavy as it looks. */
    private static boolean weight(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        AttackTempo.apply(attacker, NAME, HEAVY, HEAVY_TICKS);
        return true;
    }

    /** The ground closes around its feet. */
    private static boolean ground(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        if (!attacker.onGround() || Root.isImmune(attacker, RootRestriction.MOVE)) return false;
        Root.apply(attacker, Spells.holdLength(attacker, GROUND_TICKS), RootRestriction.MOVE, RootRestriction.JUMP);
        return true;
    }

    /** It is suddenly far away. */
    private static boolean distance(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        if (Spells.isNaturalBoss(attacker) || Spells.cannotBeMoved(attacker) || !Teleport.canGo(attacker)) return false;
        Vec3 way = attacker.position().subtract(victim.position()).multiply(1, 0, 1);
        if (way.lengthSqr() < 0.01) way = Spells.flatLook(victim);
        Vec3 there = Spells.groundAt(attacker, sl, victim.position().add(way.normalize().scale(AWAY)).add(0, 1, 0));
        Vec3 spot = Teleport.standNear(attacker, sl, there, AWAY_SEARCH);
        return spot != null && spot.distanceTo(victim.position()) > AWAY - AWAY_SEARCH && Teleport.of(attacker).go(sl, spot);
    }

    /** There is none. */
    private static boolean air(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        if (!BodyKind.isLiving(attacker)) return false;
        DeedBans.forbid(attacker, Deeds.RUNS, AIR_TICKS);
        Later.repeat(sl, 20, AIR_TICKS, tick -> {
            if (!attacker.isAlive() || attacker.level() != sl || !Spells.casterStillHere(victim, sl)) return false;
            strike(victim, attacker, AIR_DAMAGE);
            return true;
        });
        return true;
    }

    /** They are blunt. */
    private static boolean edges(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        Enfeebled.apply(attacker, NAME, BLUNT, EDGES_TICKS);
        return true;
    }

    /** A spike out of the ground. */
    private static boolean stone(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        strike(victim, attacker, SPIKE);
        return true;
    }

    /** True while the world itself strikes: two of this Pathway would else answer each other's worlds for ever. */
    private static boolean striking;

    private static void strike(LivingEntity victim, LivingEntity attacker, float damage) {
        striking = true;
        try {
            ChaosPrimogenitor.strike(victim, attacker, damage * ChaosPrimogenitor.might(victim, ChaosPrimogenitor.SUPREME));
        } finally {
            striking = false;
        }
    }

    // =========================
    // Who meets them
    // =========================

    private record Quarrel(UUID victim, UUID attacker) {}

    /** When each attacker met a law of theirs last. */
    private static final Map<Quarrel, Long> MET = new HashMap<>();

    @Override public void hurt(LivingHurtEvent event) {
        if (striking || event.getAmount() <= 0 || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || !isItsTurn(victim, attacker, sl)) return;
        MET.put(new Quarrel(victim.getUUID(), attacker.getUUID()), sl.getGameTime());
        Later.run(sl, 1, () -> {                                                    // not inside the blow it answers
            if (victim.isAlive() && attacker.isAlive() && attacker.level() == sl && victim.level() == sl) strikesBack(victim, attacker, sl);
        });
    }

    private static boolean isItsTurn(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        if (attacker == victim || !ChaosPrimogenitor.isPrimogenitor(victim, ChaosPrimogenitor.SUPREME) || !Spells.isEnemy(victim, attacker)) return false;
        Long last = MET.get(new Quarrel(victim.getUUID(), attacker.getUUID()));
        return last == null || sl.getGameTime() - last >= EVERY || sl.getGameTime() < last;
    }

    /** The world takes their side against that one now: one law, or two at Sequence 0. Which ones it was. */
    static List<String> strikesBack(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        int most = ChaosPrimogenitor.sequenceOf(victim) == ChaosPrimogenitor.PRIMOGENITOR ? LAWS_AT_ZERO : LAWS_AT_ONCE;
        List<Law> laws = new ArrayList<>(LAWS);
        Collections.shuffle(laws, new java.util.Random(victim.getRandom().nextLong()));
        List<String> met = new ArrayList<>();
        for (Law law : laws) {
            if (met.size() >= most || !attacker.isAlive()) break;
            if (!law.strike.at(victim, attacker, sl)) continue;
            met.add(law.id);
            PrimogenitorFxHighest.worldStrikesBack(victim, attacker, sl, law.id);
        }
        return met;
    }

    @Override public void serverTick(long time) {
        if (time % 200 == 0 && !MET.isEmpty()) MET.values().removeIf(last -> time - last >= EVERY || time < last);
    }

    @Override public void stops() { MET.clear(); }
}
