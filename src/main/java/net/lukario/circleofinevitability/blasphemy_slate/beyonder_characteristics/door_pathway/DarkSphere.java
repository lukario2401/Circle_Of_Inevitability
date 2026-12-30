package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Exile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Dark Sphere: they are a ball in your hand (status/Exile), and it bursts, in your hand after 3 seconds or where you throw it. */
final class DarkSphere {

    static final double REACH = 32, NEAR = 4, BURSTS = 8, THROWN = 48;
    static final int HELD = 60, FLIGHT = 45;
    static final float INSIDE = 300, AROUND = 100;

    private static final class Ball {
        final List<LivingEntity> in = new ArrayList<>();
        final ServerLevel sl;
        boolean thrown, ready;

        Ball(ServerLevel sl) { this.sl = sl; }
    }

    private static final Map<UUID, Ball> BALLS = new HashMap<>();

    private DarkSphere() {}

    static boolean holds(Player player) { return BALLS.get(player.getUUID()) instanceof Ball ball && !ball.thrown; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        if (BALLS.get(player.getUUID()) instanceof Ball ball) return ball.thrown ? AbilityWheel.Result.REFUSED : throwsIt(player, ball);
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        LivingEntity target = eye.enemy(player, REACH);
        if (target == null) return DoorPathway.refuse(player, "Look at an enemy.");
        if (!DoorLocks.control(player, target)) return DoorPathway.refuse(player, "You have no control over it yet. Open three of its locks: " + DoorLocks.count(player, target) + " of 3.");
        if (sl != player.level()) return DoorPathway.refuse(player, "It is in another world. Your hand does not reach it.");
        List<LivingEntity> all = new ArrayList<>(List.of(target));
        for (LivingEntity one : Spells.enemiesAround(player, sl, target.position(), NEAR)) if (!all.contains(one) && Spells.canBeChosen(player, one)) all.add(one);
        all.removeIf(one -> DoorPathway.holdFor(player, one, "sphere", HELD) == 0);
        if (all.isEmpty()) return AbilityWheel.Result.REFUSED;
        Ball ball = new Ball(sl);
        BALLS.put(player.getUUID(), ball);
        SealsFx.darkSphere(Eyes.all(sl), player, all);
        for (LivingEntity one : all) Root.applyOwned(one, "door_sphere", SealsFx.IN_THE_BALL + 2, RootRestriction.EVERYTHING);
        Later.run(sl, SealsFx.IN_THE_BALL, () -> {
            if (BALLS.get(player.getUUID()) != ball) return;
            for (LivingEntity one : all) if (one.isAlive() && one.level() == sl && Exile.banish(one, HELD + FLIGHT, one.position(), null)) ball.in.add(one);
            if (ball.in.isEmpty()) {
                BALLS.remove(player.getUUID());
                return;
            }
            ball.ready = true;
            SealsFx.sphereHeld(Eyes.all(sl), player, HELD, Space.tag("sphere", player));
            Later.run(sl, HELD, () -> { if (BALLS.get(player.getUUID()) == ball && !ball.thrown) bursts(player, ball, player.getEyePosition().add(player.getLookAngle())); });
        });
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result throwsIt(ServerPlayer player, Ball ball) {
        if (!ball.ready) return AbilityWheel.Result.REFUSED;
        ball.thrown = true;
        Eyes eyes = Eyes.all(ball.sl);
        eyes.clear(player, Space.tag("sphere", player));
        LivingEntity hit = Spells.aimEnemy(player, ball.sl, THROWN);
        Vec3 from = player.getEyePosition().add(player.getLookAngle()), to = hit != null ? hit.getBoundingBox().getCenter() : Eye.of(player).point(player, THROWN).subtract(player.getLookAngle().scale(.5));
        SealsFx.sphereThrown(eyes, from, to);
        Later.run(ball.sl, SealsFx.sphereFlies(from, to), () -> { if (BALLS.get(player.getUUID()) == ball) bursts(player, ball, to); });
        return AbilityWheel.Result.DONE;
    }

    private static void bursts(ServerPlayer player, Ball ball, Vec3 at) {
        BALLS.remove(player.getUUID());
        for (LivingEntity one : ball.in) comesOut(one, ball.sl, at);
        if (player.level() != ball.sl) return;
        SealsFx.sphereBursts(Eyes.all(ball.sl), at, BURSTS);
        List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(player, ball.sl, at, BURSTS));
        for (LivingEntity one : ball.in) if (one.isAlive() && one.level() == ball.sl) DoorPathway.strike(player, one, INSIDE, true);
        for (LivingEntity one : near) if (!ball.in.contains(one) && one.isAlive()) DoorPathway.strike(player, one, AROUND, true);
    }

    /** Back in the world, at this place. */
    private static void comesOut(LivingEntity one, ServerLevel sl, Vec3 at) {
        if (!one.isAlive() || !Exile.isExiled(one)) return;
        Vec3 spot = Teleport.standNear(one, sl, Spells.groundAt(one, sl, at), 4);
        if (spot != null) Exile.banish(one, 1, spot, null);
        Exile.bringBack(one);
        one.invulnerableTime = 0;
    }

    static void forget(LivingEntity who) {
        if (BALLS.remove(who.getUUID()) instanceof Ball ball) for (LivingEntity one : ball.in) if (one.isAlive()) Exile.bringBack(one);
    }

    static void stops() { BALLS.clear(); }
}
