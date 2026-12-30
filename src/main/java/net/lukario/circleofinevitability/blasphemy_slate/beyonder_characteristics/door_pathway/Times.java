package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.combat.History;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Position in Time, in Destiny and of the Mind: the three of Sequence 0. */
final class Times {

    static final int BACK = 200, WAITS = 200, MIND = 160, MIND_PLAYER = 80, MIND_BOSS = 60, OWN_MIND = 600;
    static final double REACH = 64, KNOWS = 64;

    private record Marked(LivingEntity who, long until) {}
    private record Kept(long at, float spirituality) {}

    private static final Map<UUID, Marked> WILL = new HashMap<>();
    private static final Map<UUID, Deque<Kept>> SPIRIT = new HashMap<>();
    /** Whoever a Door at Sequence 0 is near enough to turn back, this tick. */
    private static final Set<LivingEntity> KNOWN = new HashSet<>();
    /** Whose body is safe behind a Door while their mind is out. */
    private static final Map<UUID, DetachedCamera.Handle> OUT = new HashMap<>();

    private Times() {}

    // ---------- it is remembered ----------

    /** Every tick for a Door at Sequence 0: what is near may be turned back later. */
    static void remembers(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 20 == 0) {
            KNOWN.removeIf(one -> !one.isAlive() || one.isRemoved() || one.level() == sl && sl.players().stream().noneMatch(near -> one.distanceTo(near) <= KNOWS * 1.5 && DoorPathway.isDoor(near, 0)));      // two of them must not forget for each other
            KNOWN.addAll(Spells.livingAround(player, sl, player.position(), KNOWS));
            KNOWN.add(player);
        }
    }

    static void tick(long tick) {
        if (KNOWN.isEmpty()) return;
        for (LivingEntity one : KNOWN) {
            if (!one.isAlive()) continue;
            if (!(one instanceof ServerPlayer)) History.write(one);
            if (tick % 20 != 0) continue;
            Rewind.remember(one, 11);
            if (one instanceof ServerPlayer player) {
                Deque<Kept> kept = SPIRIT.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
                kept.addLast(new Kept(player.level().getGameTime(), SoulCore.getSpirituality(player)));
                while (kept.size() > 12) kept.removeFirst();
            }
        }
    }

    // ---------- Where It Was ----------

    static AbilityWheel.Result was(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        LivingEntity aimed = eye.anybody(player, REACH), one = aimed == null ? player : aimed;
        ServerLevel sl = (ServerLevel) one.level();
        History.Moment then = History.ago(one, BACK - 10);
        if (then == null) then = History.asFarAs(one, BACK - 10);
        Rewind.Moment how = Rewind.moment(one, 10);
        if (then == null || how == null) return DoorPathway.refuse(player, "You have not known it for long enough.");
        if (one != player && net.lukario.circleofinevitability.combat.Rewind.isImmune(one)) return DoorPathway.refuse(player, "Time does not find it.");
        Vec3 place = then.position();
        PositionFx.whereItWas(Eyes.all(sl), one, place, PositionFx.Stance.STANDS);
        boolean foe = Spells.isEnemy(player, one);
        Later.run(sl, PositionFx.TURNED_BACK, () -> {
            if (!one.isAlive() || one.level() != sl) return;
            float now = one.getHealth();
            DoorLocks.moves(one, () -> Teleport.of(one).ignoringTeleportRoots().fallGuard(40).go(sl, place));
            Rewind.put(one, how);
            // an enemy loses its healing, a friend the wound
            one.setHealth(Math.max(1, foe ? Math.min(now, one.getHealth()) : Math.max(now, one.getHealth())));
            if (one instanceof ServerPlayer other) {
                Deque<Kept> kept = SPIRIT.get(other.getUUID());
                if (kept != null && !kept.isEmpty()) {
                    float had = kept.peekFirst().spirituality, has = SoulCore.getSpirituality(other);
                    if (other != player && (foe ? had < has : had > has)) SoulCore.setSpirituality(other, had);
                }
            }
            History.forget(one);
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- Where It Will Be ----------

    static AbilityWheel.Result willBe(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        Marked before = WILL.get(player.getUUID());
        LivingEntity aimed = eye.enemy(player, REACH);
        if (before == null || before.until <= sl.getGameTime() || !before.who.isAlive() || before.who.level() != sl || aimed != null && aimed != before.who) {
            if (aimed == null) return DoorPathway.refuse(player, "Point at an enemy first.");
            WILL.put(player.getUUID(), new Marked(aimed, sl.getGameTime() + WAITS));
            player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("And where will " + aimed.getName().getString() + " be?"));
            return AbilityWheel.Result.FREE;
        }
        WILL.remove(player.getUUID());
        LivingEntity who = before.who;
        Vec3 wanted = eye.ground(player, REACH), spot = Teleport.fits(who, sl, wanted) ? wanted : Teleport.standNear(who, sl, wanted, 4);
        if (spot == null) return DoorPathway.refuse(player, "It has no room there.");
        String tag = "door_will_be_" + who.getId();
        PositionFx.whereItWillBe(Eyes.all(sl), who, spot, who.getYRot(), tag);
        int ticks = PositionFx.ARRIVES_AFTER * 20;
        Later.repeat(sl, 10, ticks, tick -> {
            if (!who.isAlive() || who.level() != sl) return false;
            if (who instanceof Mob mob) mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.2);
            return true;
        });
        Later.run(sl, ticks, () -> {
            PositionFx.arrives(Eyes.all(sl), spot, tag);
            if (!who.isAlive()) return;
            DoorLocks.moves(who, () -> Teleport.of(who).ignoringTeleportRoots().fallGuard(40).goTo(sl, spot));
            if (player.isAlive()) DoorLocks.openAll(player, who);
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- Where Its Mind Is ----------

    static AbilityWheel.Result mind(ServerPlayer player, ServerLevel level) {
        DetachedCamera.Handle out = OUT.remove(player.getUUID());
        if (out != null && out.view().isPresent()) {
            out.stop();
            PositionFx.mindReturns(Eyes.all(level), player, tag(player));
            return AbilityWheel.Result.FREE;
        }
        Eye eye = Eye.of(player);
        LivingEntity one = eye.enemy(player, REACH);
        if (one == null) return ownMind(player, level);
        ServerLevel sl = eye.level();
        int ticks = DoorPathway.holdFor(player, one, "mind", Spells.isBoss(one) ? MIND_BOSS : one instanceof ServerPlayer ? MIND_PLAYER : MIND);
        if (ticks == 0) return AbilityWheel.Result.REFUSED;
        Vec3 to = one.getEyePosition().add((sl.getRandom().nextDouble() - .5) * 60, 24, (sl.getRandom().nextDouble() - .5) * 60);
        PositionFx.whereItsMindIs(Eyes.all(sl), one, to, ticks, tag(one));
        Later.run(sl, PositionFx.MIND_THERE, () -> {
            if (!one.isAlive()) return;
            Root.applyOwned(one, "door_mind", ticks, RootRestriction.EVERYTHING);
            if (one instanceof Mob mob) mob.setTarget(null);
            if (one instanceof ServerPlayer victim) DetachedCamera.atHandle(victim, "door_mind", to).ifPresent(view -> Later.run(sl, ticks, view::stop));
        });
        Later.run(sl, PositionFx.MIND_THERE + ticks, () -> PositionFx.mindReturns(Eyes.all(sl), one, tag(one)));
        return AbilityWheel.Result.DONE;
    }

    private static String tag(LivingEntity one) { return "door_mind_" + one.getId(); }

    private static AbilityWheel.Result ownMind(ServerPlayer player, ServerLevel sl) {
        var view = DetachedCamera.atHandle(player, "door_mind", player.getEyePosition());
        if (view.isEmpty()) return AbilityWheel.Result.REFUSED;
        view.get().letsCast();
        OUT.put(player.getUUID(), view.get());
        PositionFx.whereItsMindIs(Eyes.all(sl), player, player.getEyePosition().add(player.getLookAngle().scale(6)), OWN_MIND, tag(player));
        return AbilityWheel.Result.DONE;
    }

    /** Their body is behind a Door: nothing reaches it. */
    static boolean isSafe(LivingEntity one) {
        DetachedCamera.Handle out = OUT.isEmpty() ? null : OUT.get(one.getUUID());
        return out != null && out.view().isPresent();
    }

    static void second(ServerPlayer player, ServerLevel sl) {
        if (OUT.containsKey(player.getUUID()) && !isSafe(player)) {
            OUT.remove(player.getUUID());
            PositionFx.mindReturns(Eyes.all(sl), player, tag(player));
        }
    }

    static void stops() {
        WILL.clear();
        SPIRIT.clear();
        KNOWN.clear();
        OUT.clear();
    }
}
