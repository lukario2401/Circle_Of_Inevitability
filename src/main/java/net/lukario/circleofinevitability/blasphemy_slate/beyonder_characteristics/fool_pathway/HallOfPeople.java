package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What a creature of Sequence 0 does: a hall full of people who all look like it, and all of them attack you except one. The one who doesn't is the Fool.
 * Strike that one, and the hall is empty and it stands there dazed. Whoever strikes the others only loses an eye.
 */
final class HallOfPeople {

    static final int PEOPLE = 8, LASTS = 240, DAZED = 80;
    static final double ROUND = 5;
    static final float HEALTH = 12;
    private static final String ROOT = "fool_hall";

    private record Hall(Mob fool, ServerLevel sl, List<Lies.Lie> people, long until) {}
    private static final Map<UUID, Hall> ALL = new HashMap<>();

    private HallOfPeople() {}

    static boolean stands(LivingEntity who) { return ALL.containsKey(who.getUUID()); }

    static List<Lies.Lie> people(LivingEntity who) { return ALL.get(who.getUUID()) instanceof Hall hall ? hall.people : List.of(); }

    static boolean fills(Mob fool, LivingEntity target, ServerLevel sl) {
        List<Vec3> spots = new ArrayList<>();
        for (int i = 0; i <= PEOPLE; i++) {
            Vec3 at = Teleport.standNear(fool, sl, target.position().add(Vec3.directionFromRotation(0, 360f / (PEOPLE + 1) * i).scale(ROUND)), 3);
            if (at != null) spots.add(at);
        }
        if (spots.size() < 4) return false;                                                              // no room for a hall
        Collections.shuffle(spots, new java.util.Random(fool.getRandom().nextLong()));
        Teleport.of(fool).go(sl, spots.removeFirst());
        Spells.faceNow(fool, target.getEyePosition());
        Root.applyOwned(fool, ROOT, LASTS, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        List<Lies.Lie> people = new ArrayList<>();
        ALL.put(fool.getUUID(), new Hall(fool, sl, people, sl.getGameTime() + LASTS));
        for (Vec3 at : spots) {
            Lies.Lie one = Images.stands(fool, sl, at, Spells.yawOf(target.position().subtract(at)), "hall", PEOPLE, LASTS, HEALTH, true, null);
            if (one == null) continue;
            people.add(one.free().onEnd(lie -> Images.gone(lie.body)).put());
            Figurines.fights(one, target);
        }
        FoolingFx.applause(Eyes.all(sl), target.position(), ROUND + 1, 40);
        return true;
    }

    /** Somebody has struck the one that does nothing. */
    static void struck(LivingEntity who) {
        Hall hall = ALL.get(who.getUUID());
        if (hall == null) return;
        ends(hall);
        Root.applyOwned(who, "fool_dazed", DAZED, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        Vulnerable.add(who, .25f, .5f, DAZED);
    }

    private static void ends(Hall hall) {
        ALL.remove(hall.fool.getUUID());
        Root.removeOwned(hall.fool, ROOT);
        for (Lies.Lie one : List.copyOf(hall.people)) one.end();
    }

    static void tick(long time) {
        if (ALL.isEmpty() || time % 10 != 0) return;
        for (Hall hall : List.copyOf(ALL.values())) {
            if (!hall.fool.isAlive() || hall.fool.isRemoved() || hall.sl.getGameTime() >= hall.until) {
                ends(hall);
                continue;
            }
            hall.fool.getNavigation().stop();
            LivingEntity target = hall.fool.getTarget();
            if (target != null) for (Lies.Lie one : hall.people) if (!one.over && one.body instanceof Mob body && body.getTarget() == null) body.setTarget(target);
        }
    }

    static void stops() { ALL.clear(); }
}
