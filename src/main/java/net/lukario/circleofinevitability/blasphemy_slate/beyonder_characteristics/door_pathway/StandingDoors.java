package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Passages.Passage;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Doors that stay: whatever a Door Beyonder does with space leaves a Door of starlight for 20 seconds (combat/Passages does the walking and
 * the shooting through). Every key leaves its own with StandingDoors.leave(player, sl, feet, yaw).
 */
public final class StandingDoors {

    static final String KIND = "door_standing", WAY = "door_way", FAR = "door_far";
    static final int LASTS = 400, WAY_LASTS = Integer.MAX_VALUE / 2, FAR_LASTS = 200;
    static final GrowthList.Numbers MOST = GrowthList.from(9, 2, 2, 3, 3, 5, 7, 9, 12, 16, 22), HEALTH = GrowthList.from(9, 20, 20, 20, 20, 40, 60, 100, 200, 400, 0);

    private static final Passages.Kind STANDING = Passages.kind(KIND).lasts(LASTS)
            .most(owner -> MOST.intAt(DoorPathway.sequenceOf(owner)))
            .health(owner -> HEALTH.at(DoorPathway.sequenceOf(owner)))
            .turnsEnemyShots(owner -> DoorPathway.isDoor(owner, 5))
            .onPass(StandingDoors::passed)
            .look(new Passages.Look() {
                @Override public void swings(Passage door) { DoorsFx.swings(eyes(door), model(door), door.at, door.yaw, door.ticksLeft(), door.tag); }
                @Override public void glows(ServerPlayer viewer, Passage door) { DoorsFx.glows(Eyes.only(viewer), door.at, door.yaw); }
                @Override public void ends(Passage door) { DoorsFx.ends(eyes(door), model(door), door.at, door.yaw, door.tag); }
                @Override public void breaks(Passage door) { DoorsFx.breaks(eyes(door), model(door), door.at, door.yaw, door.tag); }
            });

    /** Sequence 2: a way through a wall that stays open. Both ends lead into each other and into nothing else. */
    private static final Passages.Kind OPEN_WAY = Passages.kind(WAY).lasts(WAY_LASTS).most(owner -> 6)
            .onPass(StandingDoors::passed)
            .look(new Passages.Look() {
                @Override public void beat(Passage door) { DoorsFx.passage(eyes(door), door.at, door.yaw, 24, door.tag); }
                @Override public void ends(Passage door) { eyes(door).clear(door.at, door.tag); }
            });

    /** A Door to somewhere far away, in another world too: the Star Key's, for you and your friends. */
    private static final Passages.Kind FAR_DOOR = Passages.kind(FAR).lasts(FAR_LASTS).most(owner -> 1)
            .carries((door, one) -> !(one instanceof LivingEntity body) || !Spells.isEnemy(door.owner, body)).onPass(StandingDoors::passed).look(farLook());

    private static Passages.Look farLook() {
        return new Passages.Look() {
            @Override public void stands(Passage door) { DoorsFx.stands(eyes(door), model(door), door.at, door.yaw, door.ticksLeft(), door.tag); }
            @Override public void swings(Passage door) { DoorsFx.swings(eyes(door), model(door), door.at, door.yaw, door.ticksLeft(), door.tag); }
            @Override public void ends(Passage door) { DoorsFx.ends(eyes(door), model(door), door.at, door.yaw, door.tag); }
        };
    }

    private StandingDoors() {}

    private static Eyes eyes(Passage door) { return Eyes.all(door.level); }

    private static String model(Passage door) {
        if (!(door.data instanceof String)) door.data = DoorsFx.standing(DoorPathway.sequenceOf(door.owner), door.at.hashCode() * 31L + door.level.getGameTime());
        return (String) door.data;
    }

    /** One more Door stays here. The oldest goes when there are too many. */
    public static Passage leave(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw) {
        for (Passage near : of(owner)) if (near.level == sl && near.at.distanceToSqr(feet) < .6) near.close();      // not two in one place
        Passage door = STANDING.open(owner, sl, feet, yaw);
        DoorsFx.stands(eyes(door), model(door), feet, yaw, LASTS, door.tag);
        return door;
    }

    /** A Door that leads far away: for friends too, never for enemies. */
    static Passage far(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw, ServerLevel to, Vec3 there) {
        return FAR_DOOR.open(owner, sl, feet, yaw).leadsTo(to, there);
    }

    static void way(LivingEntity owner, ServerLevel sl, Vec3 from, Vec3 to, float yaw) {
        Passage in = OPEN_WAY.open(owner, sl, from, yaw + 180), out = OPEN_WAY.open(owner, sl, to, yaw);
        in.leadsTo(sl, out.at.add(out.front().scale(.9)));
        out.leadsTo(sl, in.at.add(in.front().scale(.9)));
        in.data = out;
        out.data = in;
        for (Passage one : List.of(in, out)) DoorsFx.passage(eyes(one), one.at, one.yaw, 24, one.tag);
    }

    static void closeWay(Passage one) {
        if (one.data instanceof Passage other) other.close();
        one.close();
    }

    public static List<Passage> of(LivingEntity owner) { return Passages.of(owner, KIND); }

    private static void passed(Passage door, Entity who, Passage exit) {
        if (!(who instanceof LivingEntity one)) return;
        DoorsFx.comesOut(Eyes.all((ServerLevel) one.level()), one.position());
        if (Spells.isEnemy(door.owner, one)) DoorLocks.open(door.owner, one, Authority.SPACE);
        else if (DoorPathway.isDoor(door.owner, 5)) FallGuard.protect(one, 100);        // stepping out of a Door never hurts
    }
}
