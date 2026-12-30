package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Creatures of the Door Pathway, for keys 1 to 5 and 7: they open your locks one after the other, shut the Door on you, from
 * Sequence 4 on throw you out of the world, and from 3 on put you in a cage with one open side. Each can be beaten by noticing one thing (DOOR.md says which). */
public final class DoorMobs {

    static final int SLAM_AT = 3, EXILES = 80, NINE = 200, REMEMBERS = 200;
    static final float TEARS = 8;

    private DoorMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        MobAutoKit.handMadeOnly(DoorPathway.PATHWAY);
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 1, false, "Keyhole", 9, 50, 24).sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            Vec3 from = mob.getEyePosition(), body = target.getBoundingBox().getCenter();
            int sequence = DoorPathway.sequenceOf(mob);
            DoorsFx.keyhole(Eyes.all(sl), from.add(body.subtract(from).normalize().scale(.9)), body, sequence <= 8 ? Tricks.rides(mob) : DoorsFx.Rides.NOTHING);
            Keyhole.hits(mob, target, from, DoorGrowth.KEYHOLE.floatAt(sequence), sequence <= 8 ? Tricks.rides(mob) : DoorsFx.Rides.NOTHING, true);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 1, true, "Door Opening", 9, 140, 24).when((mob, target, sl) -> mob.distanceTo(target) > 8 || !mob.hasLineOfSight(target)).cast(DoorMobs::comesThrough));
        trick("flash", 200, 8);
        trick("freezing", 120, 10);
        trick("electric_shock", 160, 4);
        trick("tumble", 260, 10);
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 3, false, "Slam the Door", 7, 200, 24).sight().when((mob, target, sl) -> DoorLocks.count(mob, target) >= SLAM_AT || target.getHealth() < 8)
                .cast((mob, target, sl) -> {
                    Slam.shuts(mob, target);
                    return true;
                }));
        // it reads back what you have just done: do not open with your best
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 4, false, "Read a Page", 6, 240, 24).entry("read_a_page").sight().when((mob, target, sl) -> page(mob, target, sl) != null).cast((mob, target, sl) -> {
            MobAbility page = page(mob, target, sl);
            if (page == null) return false;
            MobSpells.face(mob, target);
            ReplicationFx.readPage(Eyes.all(sl), mob, Book.colour(page.sequence()), true);
            return page.cast().run(mob, target, sl);
        }));
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 5, false, "Blink", 5, 100, 24).entry("blink").cast((mob, target, sl) -> {
            Vec3 from = mob.position(), to = Blink.behind(mob, sl, target);
            if (to == null) return false;
            StandingDoors.leave(mob, sl, from, mob.getYRot());
            SpaceFx.blink(Eyes.all(sl), from, to);
            Blink.blinks(mob, sl, to);
            MobSpells.face(mob, target);
            return true;
        }));
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 5, false, "Exile", 4, 400, 24).entry("exile").sight().when((mob, target, sl) -> DoorLocks.count(mob, target) >= 3).cast((mob, target, sl) ->
                ExileDoors.falls(mob, sl, target, SpaceFx.ExileDoor.values()[mob.getRandom().nextInt(SpaceFx.ExileDoor.values().length)], DoorPathway.holdFor(mob, target, "exile", EXILES))));
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 4, false, "A Warden steps out", 2, 600, 24).entry("replicate_a_person").cast((mob, target, sl) -> {
            Vec3 spot = mob.position().add(Spells.flatLook(mob).yRot((float) Math.PI / 2).scale(2.5));
            ReplicationFx.person(Eyes.all(sl), spot, mob.getYRot(), 1.5f);
            Later.run(sl, ReplicationFx.PERSON_STANDS + 10, () -> {
                if (!mob.isAlive() || !target.isAlive() || target.level() != sl) return;
                Vec3 from = spot.add(0, 2, 0);
                Deeds.itself(mob, sl, EntityTypes.WARDEN, from, target.getBoundingBox().getCenter().subtract(from).normalize(), target, 1);
                ReplicationFx.personGone(Eyes.all(sl), spot, 1.5f);
            });
            return true;
        }));
        // the open side faces it: walk at it and you are out
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 7, false, "Spatial Cage", 3, 400, 24).entry("spatial_cage").sight().when((mob, target, sl) -> Cages.of(target) == null).cast((mob, target, sl) -> Cages.set(mob, sl, target)));
        // what you used last is gone: do not end on the one you need
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 7, false, "Seal Away", 1, 700, 24).entry("seal_away").sight().when((mob, target, sl) -> lately(target, sl) != null).cast((mob, target, sl) -> {
            Casts.Cast last = lately(target, sl);
            int ticks = last == null ? 0 : DoorPathway.holdFor(mob, target, "seal_away", DoorLocks.great(target) ? SealAway.GREAT_ABILITY : SealAway.ABILITY);
            if (ticks == 0) return false;
            SealsFx.sealAway(Eyes.all(sl), target, mob, SealsFx.Away.ABILITY);
            Later.run(sl, SealsFx.LOCKED, () -> { if (mob.isAlive() && target.isAlive()) SealAway.takes(target, last, false, ticks); });
            return true;
        }));
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 5, false, "Nine Planets", 1, 900, 20).entry("nine_planets").cast(DoorMobs::nine));
    }

    private static Casts.@Nullable Cast lately(LivingEntity target, ServerLevel sl) {
        Casts.Cast last = Casts.last(target);
        return last == null || last.age(sl) > REMEMBERS || !net.lukario.circleofinevitability.status.SpellSeal.canSeal(last) ? null : last;
    }

    private static @Nullable MobAbility page(Mob mob, LivingEntity target, ServerLevel sl) {
        Casts.Cast last = Casts.last(target);
        MobAbility one = last == null || last.age(sl) > REMEMBERS || !last.copyable() ? null : MobAbilities.forCast(last);
        return one == null || one.pathway().equals(DoorPathway.PATHWAY) ? null : one;
    }

    /** Nine of it with nine planets. The real one's has the ring. */
    private static boolean nine(Mob mob, LivingEntity target, ServerLevel sl) {
        Eyes eyes = Eyes.all(sl);
        SpaceFx.ninePlanets(eyes, mob, 6, NINE, Space.tag("nine", mob));
        SpaceFx.planetBehind(eyes, mob, 8, NINE, Space.tag("planet", mob));
        for (int i = 0; i < 8; i++) {
            Vec3 wanted = mob.position().add(Vec3.directionFromRotation(0, i * 45).scale(4)), spot = Teleport.standNear(mob, sl, wanted, 2);
            if (spot == null || !(Projection.summon(sl, mob, mob.getType(), spot, mob.getYRot(), NINE) instanceof Mob other)) continue;
            other.setNoAi(true);
            other.setHealth(1);
            SpaceFx.planetBehind(eyes, other, i, NINE, Space.tag("planet", other));
        }
        Later.repeat(sl, 5, NINE, tick -> {
            if (!mob.isAlive()) return false;
            for (LivingEntity one : Spells.enemiesAround(mob, sl, mob.position(), 12)) {
                Tempo.apply(one, "door_planets", .5, 10);
                Spells.pull(one, mob.position(), .2, 0);
                if (tick % 20 == 0) DoorPathway.strike(mob, one, TEARS, true);
            }
            return true;
        });
        return true;
    }

    /** From Sequence 2 on a pearl lands in front of it. */
    static @Nullable Vec3 pearl(ServerPlayer thrower, ServerLevel sl, Vec3 lands) {
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(lands, lands).inflate(48), mob -> mob.isAlive() && mob.getTarget() == thrower && DoorPathway.isDoor(mob, 2)))
            return Teleport.standNear(thrower, sl, mob.position().add(Spells.flatLook(mob).scale(2)), 3);
        return null;
    }

    private static void trick(String id, int cooldown, double range) {
        Tricks.Trick trick = Tricks.named(id);
        MobAbilities.register(MobKit.ability(DoorPathway.PATHWAY, 2, false, trick.name(), 8, cooldown, range).entry(id).sight().cast((mob, target, sl) -> {
            MobSpells.face(mob, target);
            return Tricks.does(mob, trick);
        }));
    }

    /** Through whatever is between you: a Door here, a Door behind your back. */
    static boolean comesThrough(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 spot = Teleport.standNear(mob, sl, target.position().subtract(Spells.flatLook(target).scale(2.5)), 3), from = mob.position();
        if (spot == null || !Teleport.of(mob).fallGuard(40).go(sl, spot)) return false;
        DoorsFx.opening(Eyes.all(sl), DoorsFx.standing(DoorPathway.sequenceOf(mob), mob.getId()), from, spot, mob.getYRot());
        return true;
    }
}
