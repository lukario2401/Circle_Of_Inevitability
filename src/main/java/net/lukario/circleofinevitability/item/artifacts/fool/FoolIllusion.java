package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Lure;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Illusion (Fool pathway, Sequence 7). When the wielder is hurt down to low health while mobs hunt them, a copy of
 * them steps out of the fog beside them (the hooded cape and the white mask, all anyone sees of the Fool) and every
 * mob nearby that was after them goes after the copy instead (combat/Lure). It lasts a few seconds or until it is
 * struck down, then tears like paper and is gone.
 */
public final class FoolIllusion extends FoolFightBoon {
    public static final int SEQUENCE = 7;

    /** Low health: at or below this share of their max health. */
    static final float HEALTH_SHARE = 0.35f;
    /** Ticks after a copy before the next one can appear. */
    static final int COOLDOWN_TICKS = 20 * 60;
    /** How long the copy stands (ticks), its health, and how far from it mobs are drawn (blocks). */
    static final int LASTS = 20 * 8;
    static final float COPY_HEALTH = 30f;
    static final double RADIUS = 16;
    /** How far beside them it appears (blocks). */
    static final double DISTANCE = 2.0;
    /** Ticks between two wisps of fog off the copy. */
    static final int BREATH_EVERY = 8;

    static final String READY = "fool_illusion_ready";
    /** A hit was just taken: the health is looked at next tick, once (several blows in one tick ask once). */
    static final String PENDING = "fool_illusion_pending";
    static final String GROUP = "fool_illusion";

    public static final UniquenessBoon BOON = new FoolIllusion();

    @Override
    int sequence() { return SEQUENCE; }

    @Override
    public Component describe() {
        return Component.literal("Illusion: hurt below " + Math.round(HEALTH_SHARE * 100) + "% health while mobs hunt you, a copy of you "
                + "appears and the mobs nearby go after it for " + LASTS / 20 + " s (once a minute).");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (amount <= 0 || !w.isReady(READY) || !w.isReady(PENDING)) return amount;
        w.cooldown(PENDING, 2);
        // the blow has not landed yet (armour, absorption): look at what it left next tick
        Later.run(w.level(), 1, () -> tryAppear(w));
        return amount;
    }

    @Override
    public void second(Wielder w) {
        tryAppear(w);          // already low when the hunt starts, or worn down by what is not a blow
    }

    private void tryAppear(Wielder w) {
        ServerPlayer player = w.player();
        ServerLevel sl = w.level();
        if (!Spells.casterStillHere(player, sl) || !w.isReady(READY) || !low(player) || !hunted(player, sl)) return;
        if (appear(player, sl) != null) {
            w.cooldown(READY, COOLDOWN_TICKS);
            w.reveal(this);
        }
    }

    static boolean low(ServerPlayer player) {
        return player.getHealth() > 0 && player.getHealth() <= player.getMaxHealth() * HEALTH_SHARE;
    }

    /** Some mob within RADIUS has them as its target. */
    static boolean hunted(ServerPlayer player, ServerLevel sl) {
        double r2 = RADIUS * RADIUS;
        return !sl.getEntitiesOfClass(Mob.class, new AABB(player.position(), player.position()).inflate(RADIUS),
                mob -> mob.isAlive() && mob.getTarget() == player && mob.distanceToSqr(player) <= r2).isEmpty();
    }

    /** The copy, beside them (where they stand if they are walled in). Null if it could not be made. */
    public static Mob appear(ServerPlayer player, ServerLevel sl) {
        Vec3 from = player.position();
        Vec3 side = player.getRandom().nextBoolean() ? Spells.rightOf(player) : Spells.rightOf(player).scale(-1);
        Vec3 spot = Spells.freeSpotNear(player, sl, from, side, DISTANCE);
        if (spot == null) spot = from;
        Mob copy = Lure.of(EntityTypes.HUSK).health(COPY_HEALTH).lasts(LASTS).radius(RADIUS).group(GROUP, 1)
                .onEnd((made, why) -> FoolFightFx.doubleBursts(sl, made, made.position()))
                .spawn(player, sl, spot, player.getYRot());
        if (copy == null) return null;
        FoolFightFx.doubleAppears(sl, copy, from, LASTS);
        Later.repeat(sl, BREATH_EVERY, LASTS, tick -> {
            if (!Lure.isLure(copy)) return false;
            FoolFightFx.doubleBreathes(sl, copy);
            return true;
        });
        return copy;
    }
}
