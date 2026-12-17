package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Supplies;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Paper Daggers (Fool pathway, Sequence 8). When something hurts the wielder, paper (from their inventory only if
 * FoolState.NEEDS_PAPER; the mask makes its own since 2026-12-17) sometimes
 * flies back at it: one to three sheets fold into daggers hard as steel over their shoulders and are thrown, one
 * after another, at whoever struck (the shooter, for an arrow). Each sheet is used up.
 */
public final class FoolPaperDaggers extends FoolFightBoon {
    public static final int SEQUENCE = 8;

    /** Chance per hit that the paper answers (worn; less when the mask is only carried). */
    static final float CHANCE = 0.4f;
    /** Ticks after a volley before paper can answer again. */
    static final int COOLDOWN_TICKS = 30;
    /** How far away the attacker may be (blocks). */
    static final double RANGE = 24;
    /** Daggers per volley: a random number in this range, never more than the paper they carry. */
    static final int MIN_DAGGERS = 1, MAX_DAGGERS = 3;
    /** Damage of each dagger. */
    static final float DAMAGE = 7f;
    /** Ticks a dagger hangs over the shoulder before it flies, and ticks between two daggers. */
    static final int WINDUP = 4, STAGGER = 3;
    /** How far apart the daggers hang over the shoulders (blocks). */
    static final double SPREAD = 0.55;

    static final String READY = "fool_paper_daggers_ready";

    public static final UniquenessBoon BOON = new FoolPaperDaggers();

    @Override
    int sequence() { return SEQUENCE; }

    @Override
    public Component describe() {
        return Component.literal("Paper Daggers: when something hurts you, paper sometimes flies back at it, "
                + MIN_DAGGERS + " to " + MAX_DAGGERS + " sheets folded into daggers hard as steel (" + (int) DAMAGE + " damage each).");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (amount <= 0) return amount;
        ServerPlayer player = w.player();
        LivingEntity attacker = attackerOf(source);
        if (attacker == null || attacker == player || !attacker.isAlive() || attacker.level() != player.level()) return amount;
        if (!Spells.isEnemy(player, attacker) || attacker.distanceToSqr(player) > RANGE * RANGE) return amount;
        if (!w.isReady(READY) || (FoolState.NEEDS_PAPER && !Supplies.has(player, Items.PAPER, 1)) || !w.roll(CHANCE)) return amount;
        int want = MIN_DAGGERS + player.getRandom().nextInt(MAX_DAGGERS - MIN_DAGGERS + 1);
        int daggers = FoolState.NEEDS_PAPER ? Supplies.take(player, Items.PAPER, want) : want;
        if (daggers <= 0) return amount;
        w.cooldown(READY, COOLDOWN_TICKS);
        w.reveal(this);
        volley(player, w.level(), attacker, daggers);
        FoolUnsealed.echo(player, w.level(), () -> {
            if (attacker.isAlive()) volley(player, w.level(), attacker, daggers);
        });
        return amount;
    }

    /** Whoever is behind the blow: the one who struck, or who shot what struck. Null for fire, a fall and the like. */
    static LivingEntity attackerOf(DamageSource source) {
        return source.getEntity() instanceof LivingEntity living ? living : null;
    }

    /** 'daggers' paper daggers rise over the wielder's shoulders and are thrown at 'target', one after another. */
    public static void volley(ServerPlayer player, ServerLevel sl, LivingEntity target, int daggers) {
        Vec3 chest = player.position().add(0, player.getBbHeight() * 0.65, 0);
        FoolFightFx.paperRises(sl, chest, daggers);
        for (int i = 0; i < daggers; i++) {
            int index = i;
            double side = (i - (daggers - 1) / 2.0) * SPREAD;
            Later.run(sl, i * STAGGER, () -> {
                if (!Spells.casterStillHere(player, sl) || !target.isAlive() || target.level() != sl) return;
                Vec3 right = Spells.rightOf(player);
                Vec3 from = player.position().add(0, player.getBbHeight() * 0.65 + 0.45, 0).add(right.scale(side));
                Vec3 aim = target.getBoundingBox().getCenter().subtract(from);
                if (aim.lengthSqr() < 1.0E-4) return;
                throwOne(player, sl, from, aim.normalize(), aim.length() + 4);
                FoolFightFx.daggerThrown(sl, from, index);
            });
        }
    }

    private static void throwOne(ServerPlayer player, ServerLevel sl, Vec3 from, Vec3 direction, double range) {
        FoolFightFx.DAGGER_SHOT.range(range).windup(WINDUP)
                .onHit((hit, at) -> {
                    Spells.strike(player, hit, DAMAGE);
                    FoolFightFx.daggerHit(sl, at);
                })
                .onEnd((at, hitBlock) -> {
                    if (hitBlock) FoolFightFx.daggerStuck(sl, at);
                })
                .fire(player, sl, from, direction);
    }
}
