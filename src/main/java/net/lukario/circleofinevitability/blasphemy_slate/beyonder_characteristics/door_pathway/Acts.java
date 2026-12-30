package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Acts: two tricks within four seconds on the same target or place. The second one costs half, does its normal work, and this on top. From
 * Sequence 6 on there is an Encore, from 2 on they play out of your standing Doors as well. One more Act is one line in PAIRS (and a word
 * in TricksFx.Act for its bill).
 */
final class Acts {

    static final int WITHIN = 80, STARES = 80, VANISHES = 120, ENCORE = 20, DOORS = 4;
    static final double SAME_PLACE = 16, DOORS_NEAR = 32;
    static final float FROM_BEHIND = 1.5f;

    /** What an Act works with. 'share': 1, or a half for the Encore and the Doors. 'from' and 'look': where a flame comes from. */
    record Scene(LivingEntity you, ServerLevel sl, Vec3 first, Vec3 at, @Nullable LivingEntity target, Vec3 from, Vec3 look, float share) {
        float damage(float amount) { return Tricks.damage(you, amount) * share; }
        void strike(LivingEntity one, float amount) { DoorPathway.strike(you, one, damage(amount), false); }
        List<LivingEntity> near(Vec3 spot, double radius) { return Spells.enemiesAround(you, sl, spot, radius); }
        boolean whole() { return share >= 1; }
    }

    @FunctionalInterface
    interface Plays { void play(Scene scene); }

    record Pair(String first, String then, TricksFx.Act act, String text, Plays plays) {}

    static final List<Pair> PAIRS = List.of(
            new Pair("freezing", "loud_noise", TricksFx.Act.SHATTER, "The ice bursts: 12 damage, and 5 to everything within 3 blocks.", Acts::shatter),
            new Pair("fog", "ignition", TricksFx.Act.BURNING_MIST, "The fog burns up at once: 10 damage to everybody in it.", Acts::burningMist),
            new Pair("fog", "electric_shock", TricksFx.Act.STORM_IN_A_JAR, "The shock jumps through all of the fog: 8 damage and 1 second stunned.", Acts::storm),
            new Pair("gas_transfer", "ignition", TricksFx.Act.FIREDAMP, "The gas goes off where you put it: 12 damage within 3 blocks. No blocks break.", Acts::firedamp),
            new Pair("wind", "ignition", TricksFx.Act.FIRE_BREATH, "A flame 8 blocks long: 8 damage and 5 seconds of fire.", Acts::fireBreath),
            new Pair("tumble", "ignition", TricksFx.Act.GREASE_FIRE, "The slick burns for 6 seconds, 3 damage a second.", Acts::greaseFire),
            new Pair("object_manipulation", "wind", TricksFx.Act.GRAPESHOT, "Gravel, sand and whatever lies about fly: 10 damage in a line of 12 blocks.", Acts::grapeshot),
            new Pair("flash", "black_screen", TricksFx.Act.CURTAIN_CALL, "Creatures within 16 blocks stare at the curtain for 4 seconds, and your blows from behind do half as much again.", Acts::curtainCall),
            new Pair("black_screen", "escape_trick", TricksFx.Act.VANISHING_ACT, "Nobody sees you for 6 seconds and creatures forget you. Your first blow ends it.", Acts::vanishes));

    /** Who stares at a curtain, until when. */
    private static final Map<UUID, Long> STARING = new HashMap<>(), VANISHED = new HashMap<>();

    private Acts() {}

    private static @Nullable Pair pair(String first, String then) {
        for (Pair one : PAIRS) if (one.first.equals(first) && one.then.equals(then)) return one;
        return null;
    }

    /** The Act this trick would make now, or null. */
    static @Nullable Pair follows(LivingEntity you, String then) {
        Tricks.Last last = Tricks.last(you);
        return last == null || you.level().getGameTime() - last.at() > WITHIN ? null : pair(last.id(), then);
    }

    static void play(LivingEntity you, Tricks.Last first, Tricks.Last then, Eye eye) {
        Pair pair = pair(first.id(), then.id());
        if (pair == null || then.at() - first.at() > WITHIN || first.sl() != then.sl()) return;
        boolean same = first.target() != null && first.target() == then.target();
        if (!same && first.where().distanceTo(then.where()) > SAME_PLACE && you.position().distanceTo(first.where()) > SAME_PLACE) return;
        int sequence = DoorPathway.sequenceOf(you);
        ServerLevel sl = then.sl();
        TricksFx.bill(Eyes.all(sl), then.where(), Spells.yawOf(you.getEyePosition().subtract(then.where())), pair.act);
        LivingEntity target = then.target() != null ? then.target() : first.target();
        Scene scene = new Scene(you, sl, first.where(), then.where(), target, eye.hand(), eye.look(), 1);
        pair.plays.play(scene);
        if (you instanceof ServerPlayer player && !sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16), one -> one != player && one.isAlive() && (one instanceof net.minecraft.world.entity.npc.villager.AbstractVillager || one instanceof net.minecraft.world.entity.player.Player) && one.hasLineOfSight(player)).isEmpty())
            net.lukario.circleofinevitability.advancing.Acting.did(player, "act_seen");
        if (you instanceof net.minecraft.world.entity.Mob mob) DoorMobs.bows(mob, sl);
        if (sequence <= 2) outOfDoors(pair, scene);
        if (sequence <= 6) Later.run(sl, ENCORE, () -> {
            if (!you.isAlive() || you.level() != sl && !eye.away()) return;
            TricksFx.encore(Eyes.all(sl), scene.at, Spells.yawOf(you.getEyePosition().subtract(scene.at)));
            pair.plays.play(new Scene(you, sl, scene.first, scene.at, scene.target, scene.from, scene.look, .5f));
        });
    }

    private static void outOfDoors(Pair pair, Scene scene) {
        int doors = 0;
        for (Passages.Passage door : StandingDoors.of(scene.you)) {
            if (door.level != scene.sl || door.middle().distanceTo(scene.at) > DOORS_NEAR) continue;
            LivingEntity near = Spells.nearest(scene.near(door.middle(), 8), door.middle());
            if (near == null) continue;
            if (++doors > DOORS) return;
            Vec3 way = near.getBoundingBox().getCenter().subtract(door.middle()).normalize();
            Later.run(scene.sl, 2 * doors, () -> pair.plays.play(new Scene(scene.you, scene.sl, door.at, door.at, near, door.middle(), way, .5f)));
        }
    }

    private static void shatter(Scene s) {
        LivingEntity target = s.target != null && s.target.isAlive() ? s.target : Spells.nearest(s.near(s.first, 4), s.first);
        Vec3 at = target == null ? s.first : target.getBoundingBox().getCenter();
        TricksFx.shatter(Eyes.all(s.sl), at, target == null ? 1 : Math.max(1, target.getBbWidth()));
        if (target != null) {
            Freeze.thaw(target);
            s.strike(target, 12);
        }
        for (LivingEntity one : s.near(at, 3)) if (one != target) s.strike(one, 5);
    }

    private static double foggy(Scene s) { return s.whole() && Zone.isOpen(s.you, "door_fog") ? Zone.radiusOf(s.you, "door_fog") : DoorPathway.grownReach(s.you, 8, 15); }

    private static void burningMist(Scene s) {
        double radius = foggy(s);
        TricksFx.burningMist(Eyes.all(s.sl), s.first, radius);
        for (LivingEntity one : s.near(s.first, radius)) {
            s.strike(one, 10);
            one.igniteForSeconds(2);
        }
        if (s.whole()) Zone.close(s.you, "door_fog");
    }

    private static void storm(Scene s) {
        double radius = foggy(s);
        TricksFx.stormInAJar(Eyes.all(s.sl), s.first, radius);
        for (LivingEntity one : s.near(s.first, radius)) {
            net.lukario.circleofinevitability.status.OnceBitten.forget(one);                 // the shock just now was the same trick
            Tricks.shocks(s.you, one, s.sl, s.damage(8), s.whole() ? 20 : 10);
        }
    }

    private static void firedamp(Scene s) {
        TricksFx.firedamp(Eyes.all(s.sl), s.first, 3);
        for (LivingEntity one : s.near(s.first, 3)) s.strike(one, 12);
        if (s.whole()) Zone.close(s.you, "door_gas");
    }

    private static void fireBreath(Scene s) {
        double far = DoorPathway.grownReach(s.you, 8, 8);
        TricksFx.fireBreath(Eyes.all(s.sl), s.you, far);
        for (LivingEntity one : Spells.enemiesInCone(s.you, s.sl, s.from, s.look, far, 30)) {
            s.strike(one, 8);
            one.igniteForSeconds(5);
        }
    }

    private static void greaseFire(Scene s) {
        String name = s.whole() ? "door_grease_fire" : "door_grease_fire_again", tag = name + s.you.getId();
        TricksFx.greaseFire(Eyes.all(s.sl), s.first, 5, 120, tag);
        Zone.at(s.first, 5).height(2).lasts(120).every(20).onInside((one, inside) -> {
            s.strike(one, 3);
            one.igniteForSeconds(1);
        }).onEnd(() -> Eyes.all(s.sl).clear(s.first, tag)).open(s.you, s.sl, name);
    }

    private static void grapeshot(Scene s) {
        double far = DoorPathway.grownReach(s.you, 8, 12);
        TricksFx.grapeshot(Eyes.all(s.sl), s.you, far);
        for (LivingEntity one : Spells.enemiesOnLine(s.you, s.sl, s.from, s.from.add(s.look.scale(far)), 1.2)) s.strike(one, 10);
    }

    private static void curtainCall(Scene s) {
        TricksFx.curtainCall(Eyes.all(s.sl), s.at, Spells.yawOf(s.you.getEyePosition().subtract(s.at)), STARES, "door_curtain_call_" + s.you.getId());
        for (LivingEntity one : s.near(s.at, 16)) if (one instanceof Mob mob) {
            int ticks = s.whole() ? STARES : STARES / 2;
            STARING.put(mob.getUUID(), s.sl.getGameTime() + ticks);
            LoseTrack.forget(mob, s.you);
            Forgotten.apply(mob, s.you, ticks);
            Later.repeat(s.sl, 4, ticks, tick -> {
                if (!mob.isAlive() || !stares(mob)) return false;
                mob.getNavigation().stop();
                mob.getLookControl().setLookAt(s.at.x, s.at.y + 2, s.at.z);
                return true;
            });
        }
    }

    static boolean stares(LivingEntity one) { return !STARING.isEmpty() && STARING.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime(); }

    /** Your blow at somebody who stares, from behind. */
    static float strikes(LivingEntity you, LivingEntity who) {
        if (!stares(who)) return 1;
        Vec3 to = you.position().subtract(who.position()).multiply(1, 0, 1);
        return to.lengthSqr() > .01 && to.normalize().dot(Vec3.directionFromRotation(0, who.yBodyRot)) < 0 ? FROM_BEHIND : 1;
    }

    private static void vanishes(Scene s) {
        if (!s.whole()) return;
        TricksFx.vanishingAct(Eyes.all(s.sl), s.at, s.you.getYRot());
        Unnoticed.hide(s.you, VANISHES);
        s.you.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, VANISHES, 0, false, false, true));
        VANISHED.put(s.you.getUUID(), s.sl.getGameTime() + VANISHES);
        for (Mob mob : Forgotten.huntersOf(s.sl, s.you, 32)) {
            LoseTrack.forget(mob, s.you);
            Forgotten.apply(mob, s.you, VANISHES);
        }
    }

    /** Their first blow brings them back. */
    static void struck(LivingEntity you) {
        if (VANISHED.isEmpty() || VANISHED.remove(you.getUUID()) == null) return;
        you.removeEffect(MobEffects.INVISIBILITY);
        Unnoticed.end(you);
    }

    static void sweep(long now) {
        STARING.values().removeIf(until -> until <= now);
        VANISHED.values().removeIf(until -> until <= now);
    }
}
