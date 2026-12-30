package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAutoKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Creatures of the Door Pathway, as far as keys 1 to 3 go: they open your locks one after the other, and then they shut the Door on you. */
public final class DoorMobs {

    static final int SLAM_AT = 3;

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
