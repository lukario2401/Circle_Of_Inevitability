package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Black Charge: the ground trembles for half a second, and then you ride 32 blocks straight ahead, through everybody and everything. At Sequence 0 one price is for
 * three charges, each where you look.
 */
final class BlackCharge {

    static final double FAR = 32, WIDE = 2.5, HIGH = 4;
    static final int MORE = 2, WAITS = 160;

    private record Rest(int charges, long until) {}

    private static final Map<UUID, Rest> RESTS = new HashMap<>();
    private static final Set<UUID> RIDING = new HashSet<>();

    private BlackCharge() {}

    static boolean isRiding(LivingEntity who) { return RIDING.contains(who.getUUID()); }

    /** One of the two that are still paid for. */
    static boolean again(ServerPlayer player) { return RESTS.get(player.getUUID()) instanceof Rest rest && rest.until > player.level().getGameTime(); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (isRiding(player)) return DarknessPathway.refuse(player, "You are riding.");
        boolean paid = again(player);
        if (!paid && DarknessPathway.sequenceOf(player) == 0) RESTS.put(player.getUUID(), new Rest(MORE, sl.getGameTime() + WAITS));
        else if (paid) {
            Rest rest = RESTS.get(player.getUUID());
            if (rest.charges > 1) RESTS.put(player.getUUID(), new Rest(rest.charges - 1, sl.getGameTime() + WAITS));
            else RESTS.remove(player.getUUID());
        }
        if (again(player)) player.sendOverlayMessage(Component.literal(RESTS.get(player.getUUID()).charges == 1 ? "Once more." : "Twice more."));
        charges(player, sl, null);
        return paid ? AbilityWheel.Result.FREE : AbilityWheel.Result.DONE;
    }

    /** 'way' null: wherever you look when you start. A creature says at once where it will ride, so that you can step aside. */
    static void charges(LivingEntity you, ServerLevel sl, @Nullable Vec3 way) {
        RIDING.add(you.getUUID());
        Unbound.free(you, MisfortuneFx.CHARGES + MisfortuneFx.chargeTicks(FAR) + 10, true);
        MisfortuneFx.trembles(Eyes.all(sl), you);
        Later.run(sl, MisfortuneFx.CHARGES, () -> {
            if (!you.isAlive() || you.level() != sl || !Teleport.canGo(you)) RIDING.remove(you.getUUID());
            else rides(you, sl, way == null ? Spells.flatLook(you) : way);
        });
    }

    private static void rides(LivingEntity you, ServerLevel sl, Vec3 way) {
        Vec3 from = you.position(), end = arrives(you, sl, from, way);
        int ticks = MisfortuneFx.chargeTicks(FAR);
        Invulnerable.grant(you, ticks + 4);
        HiddenBody.hide(you, ticks + 2);
        FallGuard.protect(you, ticks + 60);
        MisfortuneFx.charge(Eyes.all(sl), from, from.add(way.scale(FAR)));
        Set<UUID> met = new HashSet<>();
        Later.repeat(sl, 1, ticks, tick -> {
            if (!you.isAlive() || you.level() != sl) return false;
            double now = Math.min(FAR, (tick + 1) * MisfortuneFx.CHARGE_SPEED);
            for (LivingEntity one : Spells.enemiesAround(you, sl, from.add(way.scale(now - MisfortuneFx.CHARGE_SPEED / 2)), 6)) {
                double along = one.position().subtract(from).dot(way);
                Vec3 beside = from.add(way.scale(along));
                if (along < -1 || along > now + 1 || Math.abs(one.getY() - from.y) > HIGH || one.position().subtract(beside).horizontalDistance() > WIDE + one.getBbWidth() / 2 || !met.add(one.getUUID())) continue;
                ridesDown(you, sl, one, beside, way);
            }
            Vec3 at = from.add(way.scale(now));
            you.teleportTo(at.x, Math.max(at.y, end.y), at.z);
            you.setDeltaMovement(Vec3.ZERO);
            return true;
        }, () -> {
            RIDING.remove(you.getUUID());
            HiddenBody.show(you);
            if (!you.isAlive() || you.level() != sl) return;
            you.setDeltaMovement(Vec3.ZERO);
            you.hurtMarked = true;
            Teleport.of(you).ignoringTeleportRoots().fallGuard(60).go(sl, end);
        });
    }

    private static void ridesDown(LivingEntity you, ServerLevel sl, LivingEntity one, Vec3 beside, Vec3 way) {
        MisfortuneFx.riddenDown(Eyes.all(sl), one, way);
        DarknessPathway.strike(you, one, DarknessGrowth.CHARGE.floatAt(DarknessPathway.sequenceOf(you)), DarknessPathway.How.PLAIN);
        if (!one.isAlive()) return;
        if (one.position().subtract(beside).horizontalDistance() < .1) beside = beside.add(way.z * .5, 0, -way.x * .5);        // right in the middle: to one side
        Spells.push(one, beside, 1.3, .5);
        Curse.happens(one, 0);
    }

    /** Solid ground near the end if there is any, else the air there; inside a mountain the last place that has room for you. */
    static Vec3 arrives(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 way) {
        for (int back = 0; back <= 8; back++) {
            Vec3 ground = Spells.groundNear(you, sl, from.add(way.scale(FAR - back)), 6);
            if (ground != null && Teleport.fits(you, sl, ground)) return ground;
        }
        for (int back = 0; back < FAR; back++) for (int up = 0; up <= 3; up++) {
            Vec3 spot = from.add(way.scale(FAR - back)).add(0, up, 0);
            if (Teleport.fits(you, sl, spot)) return spot;
        }
        return from;
    }

    static void forget(LivingEntity who) {
        RIDING.remove(who.getUUID());
        RESTS.remove(who.getUUID());
    }

    static void stops() {
        RIDING.clear();
        RESTS.clear();
    }
}
