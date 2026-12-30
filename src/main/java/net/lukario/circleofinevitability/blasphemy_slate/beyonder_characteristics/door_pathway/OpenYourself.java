package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Open Yourself: a Door in your own body, and whatever would strike it goes through. */
final class OpenYourself {

    static final float BY_ITSELF = .25f;
    static final double FRIEND = 16;
    private static final Map<UUID, Long> OPEN = new HashMap<>();
    /** Whose body is open and may not strike meanwhile. */
    private static final Map<UUID, Long> IDLE = new HashMap<>();

    private OpenYourself() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        LivingEntity who = player;
        if (sequence <= 2) {
            LivingEntity friend = Spells.aimAlly(player, sl, FRIEND);
            if (friend != null) who = friend;
        }
        float wound = DoorGrowth.WOUND.floatAt(sequence);
        if (wound > 0) {
            player.invulnerableTime = 0;
            player.hurtServer(sl, player.damageSources().indirectMagic(player, player), wound);
            if (!player.isAlive()) return AbilityWheel.Result.DONE;
        }
        int ticks = DoorGrowth.OPEN_BODY.intAt(sequence);
        OPEN.put(who.getUUID(), sl.getGameTime() + ticks);
        if (sequence > 1) IDLE.put(who.getUUID(), sl.getGameTime() + ticks);
        DoorsFx.openYourself(Eyes.all(sl), who, ticks, "door_open_body_" + who.getId());
        Unbound.free(who, ticks, false);
        who.setTicksFrozen(0);
        if (sequence <= 3) {
            Spells.cleanse(who);
            who.clearFire();
        }
        DoorsFx.fallsOut(Eyes.all(sl), who);
        return AbilityWheel.Result.DONE;
    }

    static boolean isOpen(LivingEntity who) { return !OPEN.isEmpty() && OPEN.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime(); }

    static boolean cannotStrike(LivingEntity who) { return !IDLE.isEmpty() && IDLE.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime(); }

    /** True: it went right through them. */
    static boolean goesThrough(LivingEntity who, DamageSource source, ServerLevel sl) {
        if (source.getEntity() == null && source.getDirectEntity() == null) return false;       // a fall, hunger, the void
        if (source.getEntity() == who) return false;
        boolean open = isOpen(who);
        if (!open && !(who instanceof ServerPlayer && DoorPathway.isDoor(who, 0) && who.getRandom().nextFloat() < BY_ITSELF)) return false;
        Vec3 from = source.getSourcePosition() == null ? who.position().add(who.getLookAngle()) : source.getSourcePosition(), body = who.getBoundingBox().getCenter();
        Vec3 way = body.subtract(from).normalize().scale(.8);
        DoorsFx.goesThrough(Eyes.all(sl), body.subtract(way), body.add(way));
        if (open && source.getDirectEntity() instanceof Projectile shot && source.getEntity() instanceof LivingEntity shooter) back(who, shot, shooter, sl);
        return true;
    }

    /** From Sequence 4 on what flies through you comes out of your nearest Door, at whoever sent it. */
    private static void back(LivingEntity who, Projectile shot, LivingEntity shooter, ServerLevel sl) {
        if (!DoorPathway.isDoor(who, 4)) return;
        Passages.Passage door = null;
        for (Passages.Passage one : StandingDoors.of(who)) if (one.level == sl && (door == null || one.at.distanceToSqr(who.position()) < door.at.distanceToSqr(who.position()))) door = one;
        if (door == null) return;
        Vec3 way = shooter.getBoundingBox().getCenter().subtract(door.middle()).normalize();
        double speed = Math.max(.8, shot.getDeltaMovement().length());
        shot.teleportTo(door.middle().x + way.x, door.middle().y + way.y, door.middle().z + way.z);
        shot.setDeltaMovement(way.scale(speed));
        shot.setOwner(who);
        shot.hurtMarked = true;
        Passages.swing(door);
    }

    static void sweep(long now) {
        OPEN.values().removeIf(until -> until <= now);
        IDLE.values().removeIf(until -> until <= now);
    }
}
