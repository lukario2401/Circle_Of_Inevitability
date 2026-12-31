package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Construct;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Somersault: over somebody's head, or wherever you want, and an image of you stays and laughs. */
final class Somersault {

    static final double FAR = 6, FARTHER = 12, LOOKS = 24, OVER = 5;
    static final int TURNS = 10, IMAGE = 40, BACK = 80;

    private record Began(ServerLevel sl, Vec3 at, float yaw, long until) {}
    private static final Map<UUID, Began> BEGAN = new HashMap<>();
    private static final Map<UUID, Integer> IN_THE_AIR = new HashMap<>();
    private static final Until TURNING = new Until();

    private Somersault() {}

    /** Nothing hits you while you turn. */
    static boolean turns(LivingEntity who) { return TURNING.is(who); }

    /** Sequence 3: you can go back, for free. */
    static boolean goesBack(ServerPlayer player) {
        Began began = BEGAN.get(player.getUUID());
        return began != null && FoolPathway.sequenceOf(player) <= 3 && began.sl == player.level() && began.until > began.sl.getGameTime() && player.position().distanceTo(began.at) > 1.5 && player.getXRot() > 60;
    }

    static void back(ServerPlayer player) {
        Began began = BEGAN.remove(player.getUUID());
        if (began == null) return;
        Eyes all = Eyes.all(began.sl);
        FoolingFx.somersault(all, player);
        TURNING.set(player, TURNS);
        Teleport.of(player).fallGuard(60).go(began.sl, began.at);
        FoolingFx.somersault(all, player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (goesBack(player)) {
            back(player);
            return AbilityWheel.Result.FREE;
        }
        int sequence = FoolPathway.sequenceOf(player), air = player.onGround() ? 0 : IN_THE_AIR.getOrDefault(player.getUUID(), 0);
        if (air >= (sequence <= 4 ? 2 : 1)) return FoolPathway.refuse(player, "You need ground under your feet");
        Vec3 was = player.position();
        float yaw = player.getYRot();
        LivingEntity target = Spells.aimEnemy(player, sl, sequence <= 1 ? FoolPathway.grownReach(player, 8, LOOKS) : OVER);
        boolean strikes = sequence <= 1 && target != null;
        Vec3 to = strikes ? was : where(player, sl, sequence, target);
        if (to == null) return FoolPathway.refuse(player, "There is no room to land");
        if (!strikes && !Teleport.canGo(player)) return FoolPathway.refuse(player, "Something holds you here");
        IN_THE_AIR.put(player.getUUID(), air + 1);
        Eyes all = Eyes.all(sl);
        FoolingFx.somersault(all, player);
        TURNING.set(player, FoolPathway.grownTime(player, 8, TURNS));
        if (strikes) {                                                        // there, strike, and never left
            Spells.push(target, was, .4, .2);
            FoolPathway.strike(player, target, FoolGrowth.CARD.floatAt(sequence) + (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), FoolPathway.How.PLAIN);
            Vec3 there = target.position().add(target.position().subtract(was).normalize().scale(1.5));
            FoolingFx.image(all, there, yaw + 180, 1, 12, FoolPathway.tag("was_there", target));
            leaves(player, sl, was, yaw, sequence, target);
            return AbilityWheel.Result.DONE;
        }
        if (!Teleport.of(player).fallGuard(40).go(sl, to)) return FoolPathway.refuse(player, "Something holds you here");
        player.setDeltaMovement(to.subtract(was).multiply(1, 0, 1).normalize().scale(.15).add(0, .1, 0));
        player.hurtMarked = true;
        FoolingFx.somersault(all, player);
        BEGAN.put(player.getUUID(), new Began(sl, was, yaw, sl.getGameTime() + BACK));
        leaves(player, sl, was, yaw, sequence, target);
        return AbilityWheel.Result.DONE;
    }

    private static @Nullable Vec3 where(ServerPlayer player, ServerLevel sl, int sequence, @Nullable LivingEntity target) {
        if (target != null) {                                                                         // over their head, behind them
            Vec3 over = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            Vec3 behind = Teleport.standNear(player, sl, target.position().add(over.scale(1.2 + target.getBbWidth())), 2);
            if (behind != null) return behind;
        }
        if (sequence <= 2) return Teleport.standNear(player, sl, Spells.aimGround(player, sl, LOOKS), 2);
        var input = player.getLastClientInput();
        Vec3 look = player.getLookAngle(), ahead = Spells.flatLook(player), right = Spells.rightOf(player);
        Vec3 way = Vec3.ZERO.add(ahead.scale((input.forward() ? 1 : 0) - (input.backward() ? 1 : 0))).add(right.scale((input.right() ? 1 : 0) - (input.left() ? 1 : 0)));
        if (way.lengthSqr() < .01) way = look;
        double far = sequence <= 4 ? FARTHER : FAR;
        for (double blocks = far; blocks >= 1; blocks -= .5) {
            Vec3 spot = player.position().add(way.normalize().scale(blocks));
            if (Teleport.fits(player, sl, spot) && Spells.clearLine(player, sl, player.getEyePosition(), spot.add(0, 1, 0))) return spot;
        }
        return Teleport.standNear(player, sl, player.position().add(way.normalize().scale(2)), 2);
    }

    private static void leaves(ServerPlayer player, ServerLevel sl, Vec3 was, float yaw, int sequence, @Nullable LivingEntity target) {
        int many = sequence == 0 ? Math.clamp(FoolPathway.foes(player, sl, was, 24).stream().filter(one -> one.hasLineOfSight(player)).count(), 2, 8) : sequence <= 5 ? 2 : 1;
        LivingEntity face = null;
        if (sequence <= 6 && Dreams.lastSeen(player) instanceof UUID seen && sl.getEntity(seen) instanceof Mob mob && !Spells.isBoss(mob) && !Construct.isBuilt(mob)) face = mob;
        for (int i = 0; i < many; i++) {
            Vec3 at = i == 0 ? was : Spells.groundNear(player, sl, Spells.spotAround(was, yaw + 360f * i / many, 2), 3);
            if (at != null) image(player, sl, at, yaw, i == 0 ? null : face, sequence);
        }
    }

    private static void image(LivingEntity you, ServerLevel sl, Vec3 at, float yaw, @Nullable LivingEntity face, int sequence) {
        int ticks = FoolPathway.grownTime(you, 8, IMAGE);
        Lies.Lie lie = Images.stands(you, sl, at, yaw, "image", 9, ticks, 1, false, face);
        if (lie == null) return;
        if (!(you instanceof ServerPlayer)) FoolingFx.image(Eyes.all(sl), at, yaw, 1, ticks, FoolPathway.tag("image", lie.body));
        FoolingFx.laughs(Eyes.all(sl), lie.body);
        lie.sound().every((one, level) -> { if (one.age() % FoolingFx.LAUGHS == FoolingFx.LAUGHS - 1) FoolingFx.laughs(Eyes.all(level), one.body); })
                .whenTrue((one, who) -> {
                    if (sequence > 7) return;
                    FoolingFx.imageBursts(Eyes.all(sl), one.at(), yaw, 1);                              // it was confetti
                    if (one.body.distanceTo(who) < 8) Blind.apply(who, 20);
                    Later.run(sl, 1, () -> Images.gone(one.body));
                }).onEnd(one -> Images.gone(one.body)).put();
    }

    static void tick(ServerPlayer you) {
        if (you.onGround()) IN_THE_AIR.remove(you.getUUID());
        if (!you.onGround() && you.isShiftKeyDown() && BEGAN.get(you.getUUID()) instanceof Began began && FoolPathway.sequenceOf(you) <= 3 && began.sl == you.level() && began.until > began.sl.getGameTime()
                && began.until - began.sl.getGameTime() < BACK - 10) back(you);
    }

    static void forget(UUID who) {
        BEGAN.remove(who);
        IN_THE_AIR.remove(who);
        TURNING.end(who);
    }

    static void stops() {
        BEGAN.clear();
        IN_THE_AIR.clear();
        TURNING.clear();
    }
}
