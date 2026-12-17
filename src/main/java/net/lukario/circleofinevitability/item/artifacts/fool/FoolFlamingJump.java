package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.FireSpots;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Flaming Jump (Fool pathway, Sequence 7). When the wielder catches fire, they sometimes sink into the flames and step
 * out of another fire within 30 blocks (fire, soul fire or a lit campfire, combat/FireSpots), unharmed by burning for
 * a few seconds. It picks a fire away from the foes around them when it can. One roll each time they catch fire.
 */
public final class FoolFlamingJump extends FoolFightBoon {
    public static final int SEQUENCE = 7;

    /** Chance each time they catch fire (worn; less when the mask is only carried). */
    static final float CHANCE = 0.5f;
    /** Ticks after a jump before the next one can happen. */
    static final int COOLDOWN_TICKS = 20 * 15;
    /** Where a fire is looked for: blocks sideways, and up or down. */
    static final int REACH = 30, HEIGHT = 12;
    /** A fire nearer than this is not worth the jump (the one they stand in, its neighbours). */
    static final double MIN_DISTANCE = 5;
    /** At most this many of the nearest fires are weighed (a forest fire has hundreds). */
    static final int CANDIDATES = 48;
    /** Foes this near are what it jumps away from; a fire this far from every foe counts as safe as any further one. */
    static final double FOE_RADIUS = 16, SAFE_DISTANCE = 20;
    /** Ticks they cannot burn after the jump, and of fall protection. */
    static final int IMMUNE_TICKS = 100, FALL_GUARD_TICKS = 60;

    static final String READY = "fool_flaming_jump_ready";
    /** True while the burning that was already rolled for lasts. */
    static final String ROLLED = "fool_flaming_jump_rolled";

    public static final UniquenessBoon BOON = new FoolFlamingJump();

    @Override
    int sequence() { return SEQUENCE; }

    @Override
    public Component describe() {
        return Component.literal("Flaming Jump: when you catch fire you sometimes leap through the flames to another fire within "
                + REACH + " blocks, and cannot burn for " + IMMUNE_TICKS / 20 + " s.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.player().isOnFire()) {
            w.state().remove(ROLLED);
            return;
        }
        if (roll(w)) jumpNow(w);
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        // the burn itself: react on the tick it catches, not up to a second later (the jump itself waits a tick,
        // so the body is not moved while the blow is still landing)
        if (source.is(DamageTypeTags.IS_FIRE) && roll(w)) Later.run(w.level(), 1, () -> jumpNow(w));
        return amount;
    }

    /** One roll per burning: true when this burning is the one that jumps. Marks the burning as rolled either way. */
    private boolean roll(Wielder w) {
        if (w.state().getBooleanOr(ROLLED, false)) return false;
        w.state().putBoolean(ROLLED, true);
        return w.isReady(READY) && w.roll(CHANCE);
    }

    private void jumpNow(Wielder w) {
        ServerPlayer player = w.player();
        ServerLevel sl = w.level();
        if (!Spells.casterStillHere(player, sl) || !Teleport.canGo(player)) return;
        Vec3 there = pickFlame(player, sl);
        if (there == null) return;
        if (jump(player, sl, there)) {
            w.cooldown(READY, COOLDOWN_TICKS);
            w.reveal(this);
        }
    }

    /**
     * A fire to step out of: one of the CANDIDATES nearest fires that is at least MIN_DISTANCE away and has room to
     * stand, picked at random with fires further from the foes around more likely. Null when there is none.
     */
    public static Vec3 pickFlame(ServerPlayer player, ServerLevel sl) {
        Vec3 here = player.position();
        List<LivingEntity> foes = Spells.foesAround(player, sl, here, FOE_RADIUS);
        List<Vec3> fit = new ArrayList<>();
        for (Vec3 spot : FireSpots.around(sl, here, REACH, HEIGHT)) {
            if (fit.size() >= CANDIDATES) break;
            if (spot.distanceToSqr(here) < MIN_DISTANCE * MIN_DISTANCE || spot.distanceToSqr(here) > REACH * REACH) continue;
            if (Teleport.fits(player, sl, spot)) fit.add(spot);
        }
        if (fit.isEmpty()) return null;
        return Weighted.pickAt(fit, spot -> 1.0 + safety(spot, foes), player.getRandom().nextDouble());
    }

    /** How far 'spot' is from the nearest foe, up to SAFE_DISTANCE (SAFE_DISTANCE when there are none). */
    private static double safety(Vec3 spot, List<LivingEntity> foes) {
        double nearest = SAFE_DISTANCE;
        for (LivingEntity foe : foes) nearest = Math.min(nearest, Math.sqrt(foe.distanceToSqr(spot)));
        return nearest;
    }

    /** Through the flames to 'there': unburnable for IMMUNE_TICKS, the fire on them put out. False if it could not go. */
    public static boolean jump(ServerPlayer player, ServerLevel sl, Vec3 there) {
        Vec3 from = player.position();
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, IMMUNE_TICKS, 0, false, false, true));
        if (!Teleport.of(player).fallGuard(FALL_GUARD_TICKS).go(sl, there)) return false;
        player.setRemainingFireTicks(0);
        FoolFightFx.flameLeave(sl, from);
        FoolFightFx.flameArc(sl, from, there);
        FoolFightFx.flameArrive(sl, there);
        return true;
    }
}
