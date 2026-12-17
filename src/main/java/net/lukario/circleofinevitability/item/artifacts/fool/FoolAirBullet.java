package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Later;
import java.util.List;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.lukario.circleofinevitability.combat.CurrentFoe;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Air Bullet (Fool pathway, Sequence 7). Now and then, while the wielder is fighting, a bullet of compressed air
 * snaps from their fingertips at the foe they are fighting (combat/CurrentFoe): almost invisible, a shimmer and a
 * crack, it strikes hard and shoves a little.
 */
public final class FoolAirBullet extends FoolFightBoon {
    public static final int SEQUENCE = 7;

    /** Seconds between two shots, drawn at random each time (longer when the mask is only carried). */
    static final int MIN_SECONDS = 4, MAX_SECONDS = 9;
    /** How far away the foe may be (blocks), and how recent the fight must be (ticks: hit or was hit). */
    static final double RANGE = 24;
    static final int RECENT_TICKS = 200;
    /** Damage, and the shove (strength, lift). */
    static final float DAMAGE = 12f;
    static final double PUSH = 0.45, LIFT = 0.12;

    static final String NEXT = "fool_air_bullet_next";

    public static final UniquenessBoon BOON = new FoolAirBullet();

    @Override
    int sequence() { return SEQUENCE; }

    @Override
    public Component describe() {
        return Component.literal("Air Bullet: every " + MIN_SECONDS + " to " + MAX_SECONDS + " seconds of a fight, an all but invisible "
                + "bullet of air snaps at the foe you are fighting (" + (int) DAMAGE + " damage).");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        LivingEntity foe = CurrentFoe.of(player, RANGE, RECENT_TICKS);
        if (foe == null || !w.randomly(NEXT, MIN_SECONDS, MAX_SECONDS, true)) return;
        if (shoot(player, w.level(), foe)) {
            w.reveal(this);
            FoolUnsealed.echo(player, w.level(), () -> {
                if (foe.isAlive()) shoot(player, w.level(), foe);
            });
        }
    }

    /** Unsealed (FoolUnsealed): a bullet that hits jumps to one more foe within this many blocks of it (once). */
    public static final double CHAIN_RANGE = 8;

    /** One air bullet from the wielder's hand at 'foe'. False when there is no clear line to it. */
    public static boolean shoot(ServerPlayer player, ServerLevel sl, LivingEntity foe) {
        Vec3 from = SpellFx.handOf(player, sl);
        if (from == null) return false;
        return shoot(player, sl, from, foe, FoolUnsealed.unsealed(player));
    }

    /** One air bullet from 'from' at 'foe'; if 'chains', on a hit it jumps on to the next foe near it. */
    static boolean shoot(ServerPlayer player, ServerLevel sl, Vec3 from, LivingEntity foe, boolean chains) {
        Vec3 aim = foe.getBoundingBox().getCenter().subtract(from);
        if (aim.lengthSqr() < 1.0E-4 || !Spells.clearLine(player, sl, from, foe.getBoundingBox().getCenter())) return false;
        Vec3 direction = aim.normalize();
        boolean[] hit = {false};
        FoolFightFx.AIR_SHOT.range(aim.length() + 3)
                .onHit((target, at) -> {
                    hit[0] = true;
                    Spells.strike(player, target, DAMAGE);
                    Spells.push(target, from, PUSH, LIFT);
                    FoolFightFx.airHit(sl, at);
                    if (chains) chain(player, sl, at, target);
                })
                .onEnd((at, hitBlock) -> {
                    if (!hit[0]) FoolFightFx.airMissed(sl, at);
                })
                .fire(player, sl, from, direction);
        FoolFightFx.airFired(sl, from, direction);
        return true;
    }

    /** The bullet jumps from 'at' (where it hit 'struck') to the nearest other foe within CHAIN_RANGE. */
    static void chain(ServerPlayer player, ServerLevel sl, Vec3 at, Entity struck) {
        List<Mob> next = FoolUnsealed.foesNear(player, sl, at, CHAIN_RANGE, struck);
        if (next.isEmpty()) return;
        Mob foe = next.getFirst();
        Later.run(sl, 2, () -> {
            if (foe.isAlive()) shoot(player, sl, at, foe, false);
        });
    }
}
