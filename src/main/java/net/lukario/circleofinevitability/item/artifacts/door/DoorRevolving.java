package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Revolving Door: the unsealed key's sweep (KEY form only, an R entry that core wires in DoorUnsealed).
 *
 * The bearer turns the key once in the air and a ring of small starlight doors stands up all round them. The ring
 * revolves, and as a band of starlight sweeps round once, each door it passes swings open: every creature within
 * RADIUS blocks is struck through a little door that opens right beside it, at the moment the sweep reaches it, and is
 * spun on round the ring and out. Then the doors swing shut and fade.
 *
 *   cast(p)          the R entry: true if the doors opened (KEY form, not swapping, not in the spirit world, rested,
 *                    something to hit). False costs nothing.
 *   targets(p, sl, at)  who the doors open on: every enemy (Spells.isEnemy) whose body is within RADIUS, not sealed away.
 *   damage(p)        BASE_DAMAGE + ATTACK_SHARE x the bearer's attack damage, so the key form's +20 counts.
 *   restLeft(p) / rested(p)  its own wait (REST ticks after a cast; creative waits nothing).
 *
 * Its price is the Door's price: when the bearer pays the Door's downsides (DoorWatcher.suffers), each little door can
 * open off target (Lost Coordinates: DoorLostCoordinates.missChance x MISS_SHARE, which rises with the stars'
 * attention), and the ring counts as one opened door for Someone Is Watching (DoorWatcher.doorOpened).
 * How it looks and sounds: DoorRevolvingFx.
 */
public final class DoorRevolving {
    private DoorRevolving() {}

    // ---- the numbers (balance)
    /** Reach: a creature is struck if its body is this close to the bearer when the sweep starts. */
    public static final double RADIUS = 4.0;
    /** How far a creature may have drifted (from the bearer's current place) by the time the sweep reaches it. */
    public static final double LEASH = RADIUS + 1.5;
    /** Damage per creature: this, plus ATTACK_SHARE of the bearer's attack damage attribute. */
    public static final float BASE_DAMAGE = 8f, ATTACK_SHARE = .5f;
    /** No single creature takes more than this from one sweep. */
    public static final float MAX_DAMAGE = 40f;
    /** The wait after a sweep: 8 s. */
    public static final int REST = DoorRests.of(160);
    /** Each door's miss chance is this share of Lost Coordinates' own (a door this close rarely goes astray). */
    public static final float MISS_SHARE = .5f;
    /** The push round and out: sideways (with the sweep), outward and up, in blocks per tick before knockback resistance. */
    public static final double PUSH_ROUND = .45, PUSH_OUT = .35, PUSH_UP = .22;

    // ---- the timing (ticks; DoorRevolvingFx draws to the same numbers)
    /** The sweep starts this many ticks after the cast (the doors stand up first). */
    public static final int SWEEP_START = 5;
    /** One full turn of the sweep takes this long. */
    public static final int SWEEP_TICKS = 8;
    /** Doors in the ring. */
    public static final int DOORS = 8;

    // ---- the R entry (core wires it into DoorUnsealed's KEY list; its only wait is REST, like Open a Door's rest)
    public static final String ID = "door/unsealed/revolving_door";
    public static final String NAME = "Revolving Door";
    public static final String ICON = "door/revolving_door";
    public static final int SEQUENCE = 4;
    public static final String DESCRIPTION = "Turn the key once and a ring of small starlight doors opens all round you: "
            + "every creature within " + (int) RADIUS + " blocks is struck through a door that opens beside it, and spun out of the ring. "
            + "Key form only." + DoorRests.text(REST, "turn again");
    public static final UniquePower POWER = UniquePower.of(ID, NAME, ICON, SEQUENCE, 0, DESCRIPTION,
            (player, level) -> cast(player));

    static final String REST_UNTIL = "circle_of_inevitability_door_revolving_until";

    // =========================
    // The R entry
    // =========================

    /** Revolving Door: true if the ring opened. Refusals tell the bearer why and cost nothing. */
    public static boolean cast(ServerPlayer p) {
        if (p == null || !(p.level() instanceof ServerLevel sl) || !p.isAlive() || p.isSpectator()) return false;
        if (CastCheck.check(p).fx(DoorTeleportFx::refused)
                .unless(DoorUnsealed.swapping(p), "The key is still changing its form.")
                .form(DoorUnsealed.form(p) == DoorUnsealed.Form.KEY, "The Revolving Door turns only for the key in its key form.")
                .notHidden(DoorHidden.isHidden(p), "In the spirit world your doors open onto nothing: step out first.")
                .rested(restLeft(p), "The Revolving Door turns again in %s s.")
                .refused()) return false;
        Vec3 center = p.position();
        List<LivingEntity> targets = targets(p, sl, center);
        if (targets.isEmpty()) return refuse(p, "Nothing stands within " + (int) RADIUS + " blocks for the doors to open on.");
        sweep(p, sl, targets);
        if (!p.isCreative()) p.getPersistentData().putLong(REST_UNTIL, sl.getGameTime() + REST);
        return true;
    }

    /** Every enemy whose body is within RADIUS of 'at', not sealed away behind a door, nearest first. */
    public static List<LivingEntity> targets(ServerPlayer p, ServerLevel sl, Vec3 at) {
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity e : Spells.enemiesAround(p, sl, at.add(0, p.getBbHeight() * .5, 0), RADIUS)) {
            if (e == p || sealed(e)) continue;
            found.add(e);
        }
        found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        return found;
    }

    /** What each creature takes: BASE_DAMAGE + ATTACK_SHARE of the bearer's attack damage, at most MAX_DAMAGE. */
    public static float damage(Player p) {
        double attack = 1.0;
        try {
            attack = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        } catch (RuntimeException ignored) {
            // no attribute map yet (a half-built test player): the bare hand's 1 will do
        }
        return Math.min(MAX_DAMAGE, BASE_DAMAGE + ATTACK_SHARE * (float) Math.max(0, attack));
    }

    // =========================
    // The sweep
    // =========================

    /**
     * The ring opens round the bearer, starting where they face; the sweep goes round once (yaw rising, the way
     * SlashFx arcs draw) and strikes each target when it reaches the target's bearing.
     */
    static void sweep(ServerPlayer p, ServerLevel sl, List<LivingEntity> targets) {
        Vec3 center = p.position();
        float start = p.getYRot();
        float damage = damage(p);
        boolean pays = DoorWatcher.suffers(p);

        DoorRevolvingFx.ring(sl, p, center, start);
        if (pays) DoorWatcher.doorOpened(p, sl, center, 0);                   // the whole ring is one door to the stars

        for (LivingEntity target : targets) {
            float bearing = Spells.yawOf(target.position().subtract(center));
            int at = SWEEP_START + hitTick(start, bearing);
            float chance = pays ? DoorLostCoordinates.missChance(p, target.distanceTo(p)) * MISS_SHARE : 0f;
            boolean miss = chance > 0 && p.getRandom().nextFloat() < chance;
            Later.run(sl, Math.max(1, at), () -> strike(p, sl, target, damage, miss));
        }
    }

    /** Ticks into the sweep at which it reaches 'bearing', sweeping from 'start' with rising yaw (0 .. SWEEP_TICKS). */
    static int hitTick(float start, float bearing) {
        float turned = ((bearing - start) % 360f + 360f) % 360f;
        return Math.round(turned / 360f * SWEEP_TICKS);
    }

    /** The sweep reaches one creature: a little door opens beside it and the blow comes through (or the door goes astray). */
    private static void strike(ServerPlayer p, ServerLevel sl, LivingEntity target, float damage, boolean miss) {
        if (!Spells.casterStillHere(p, sl) || DoorHidden.isHidden(p)) return;
        if (!target.isAlive() || target.isRemoved() || target.level() != sl || sealed(target)) return;
        if (!Spells.isEnemy(p, target) || target.distanceTo(p) > LEASH) return;      // stepped out of the ring, or hid
        Vec3 out = flat(target.position().subtract(p.position()));
        if (out == null) out = Spells.flatLook(p);
        Vec3 round = new Vec3(-out.z, 0, out.x);                               // rising yaw = turning this way
        if (miss) {
            DoorRevolvingFx.astray(sl, p, target, out, round);
            return;
        }
        DoorRevolvingFx.hit(sl, p, target, out);
        Spells.strike(p, target, damage);
        push(target, out, round);
    }

    /** Spins the creature on round the ring and out of it, as much as its knockback resistance lets it. */
    static void push(LivingEntity target, Vec3 out, Vec3 round) {
        double resist = 0;
        try {
            resist = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        } catch (RuntimeException ignored) {
            // no such attribute on it: it moves freely
        }
        double free = Math.max(0, 1 - resist);
        if (free <= 0) return;
        Vec3 push = round.scale(PUSH_ROUND).add(out.scale(PUSH_OUT)).scale(free);
        target.setDeltaMovement(target.getDeltaMovement().add(push.x, PUSH_UP * free, push.z));
        target.hurtMarked = true;                                              // makes players' clients take it
    }

    // =========================
    // Its wait
    // =========================

    public static int restLeft(Player p) {
        long until = p.getPersistentData().getLongOr(REST_UNTIL, 0L);
        return (int) Math.max(0, until - p.level().getGameTime());
    }

    /** It may turn again at once (tests, an admin). */
    public static void rested(Player p) {
        p.getPersistentData().remove(REST_UNTIL);
    }

    // =========================
    // Small pieces
    // =========================

    private static boolean sealed(LivingEntity e) {
        try {
            return DoorSeal.isSealed(e);
        } catch (RuntimeException | LinkageError ignored) {
            return false;                                                      // sealing is not there yet: nothing is sealed
        }
    }

    private static boolean refuse(ServerPlayer p, String why) {
        CastCheck.refuse(p, why);
        DoorTeleportFx.refused(p);
        return false;
    }

    /** The horizontal part of a direction, unit length, or null if it has none. */
    static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-6 ? null : f.normalize();
    }
}
