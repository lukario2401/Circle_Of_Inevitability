package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Reserve;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Chaos Primogenitor: Life, the second pool from Sequence 7 on (combat/Reserve). A third of what this Pathway does to somebody alive
 * comes in, and something from everything alive that dies close by. Spells and children take it out, and what is missing is paid in
 * blood. Golems, the undead, spirits and summoned things have none to give. Out of a fight it leaks away to half,
 * until Sequence 4: from there on it never leaks, and grows by itself.
 */
final class PrimogenitorLife implements PrimogenitorPart {

    // =========================
    // Numbers
    // =========================

    /** What the pool holds, by Sequence (0 to 7). */
    private static final int[] HOLDS = {440, 340, 260, 200, 160, 120, 90, 60};
    /** The share of the Pathway's damage that is Life. */
    static final float TAKEN = 1 / 3f;
    /** Something alive dies within so many blocks: this much, and for a Beyonder. */
    static final double DEATH_REACH = 16;
    static final int DEATH = 5, DEATH_BEYONDER = 15;
    /** One health pays for so much Life, and so much health is never touched. */
    static final float BLOOD_WORTH = 3, BLOOD_LEAVES = 4;
    /** Out of a fight it falls to this share, within so many seconds. */
    static final double RESTS_AT = 0.5, RESTS_IN = 60;
    /** From Sequence 4 on nothing leaks. Instead this much comes by itself every second, by Sequence (0 to 4), in a fight and out of one. */
    private static final double[] GROWS = {4, 2.5, 1.5, 1, 0.5};

    private static final Reserve LIFE = Reserve.of("chaos_primogenitor_life")
            .cap(PrimogenitorLife::holds)
            .counter("Life", 0xD9EE7A, PrimogenitorFx.SMALL + "life")
            .pictures(PrimogenitorFx.SMALL + "life_full", PrimogenitorFx.SMALL + "life_low", 0.2)
            .restsAt(who -> growth(who) > 0 ? 1 : RESTS_AT, RESTS_IN)
            .perSecond(PrimogenitorLife::growth)
            .bloodPays(BLOOD_WORTH, BLOOD_LEAVES)
            .onBlood((who, health) -> {
                if (who.level() instanceof ServerLevel sl) PrimogenitorFx.bloodPays(who, sl);
            })
            .register();

    private static int holds(LivingEntity who) {
        if (!(who instanceof Player) || !ChaosPrimogenitor.isPrimogenitor(who, ChaosPrimogenitor.SPELLMASTER)) return 0;
        return HOLDS[ChaosPrimogenitor.sequenceOf(who)];
    }

    /** One second of the pool (tests: nothing ticks a test player). */
    static void second(LivingEntity who) { LIFE.second(who); }

    /** How much Life comes to them by itself every second: 0 before Sequence 4. */
    static double growth(LivingEntity who) { return cap(who) == 0 ? 0 : growthAt(ChaosPrimogenitor.sequenceOf(who)); }

    static double growthAt(int sequence) { return sequence < GROWS.length ? GROWS[sequence] : 0; }

    // =========================
    // The pool
    // =========================

    /** What the pool holds now, and what it can hold at this Sequence (0 without this Pathway or before Sequence 7). */
    static int amount(LivingEntity who) { return (int) LIFE.amount(who); }

    static int cap(LivingEntity who) { return LIFE.cap(who); }

    /** Life comes in (a mob of this Pathway is healed by it instead: it has no pool). */
    static void give(LivingEntity who, int life) { give(who, (float) life); }

    private static void give(LivingEntity who, float life) {
        if (life <= 0) return;
        if (who instanceof Player) LIFE.give(who, life);
        else if (ChaosPrimogenitor.isPrimogenitor(who, ChaosPrimogenitor.SPELLMASTER)) who.heal(life / BLOOD_WORTH);
    }

    /** What an entry costs this player in Life right now, by its key: nothing for key 3 on their own ground, nothing for whoever only borrows the ability. */
    static int price(Player player, String key) {
        int price = ChaosPrimogenitor.LIFE.getOrDefault(key, 0);
        if (price == 0 || cap(player) == 0) return 0;
        return ChaosPrimogenitor.SPELLMASTER_KEY.entry(key) != null && PrimogenitorLands.onGround(player) ? 0 : price;
    }

    /** Why this player cannot pay that, or "". The pool pays first, then blood (1 health for 3 Life), never the last two hearts. */
    static String lacks(Player player, int life) { return LIFE.lacks(player, life); }

    /** Pays: the pool, then blood. Whoever has less of both than that pays with what there is (what a cast took from them meanwhile). */
    static void pay(LivingEntity who, int life) {
        if (life <= 0 || cap(who) == 0) return;
        if (!LIFE.pay(who, life)) LIFE.drain(who, life);
    }

    /** Takes that much out of the pool alone, or nothing: what the children eat. False: it is not there. */
    static boolean feed(LivingEntity who, int life) {
        if (LIFE.amount(who) < life) return false;
        LIFE.drain(who, life);
        return true;
    }

    // =========================
    // What fills it
    // =========================

    /** This Pathway did that much damage to someone: a third of it is Life, if they are alive (status/BodyKind). */
    static void taken(LivingEntity caster, LivingEntity target, float damage) {
        if (damage <= 0 || !hasLife(target)) return;
        give(caster, damage * TAKEN);
        if (damage * TAKEN >= 1 && target.level() instanceof ServerLevel sl)
            PrimogenitorFx.lifeDrawn(sl, target.getBoundingBox().getCenter(), caster, Math.round(damage * TAKEN));
    }

    /** Has it a life to take? Not a golem, the undead, a spirit, or something that was only called up for a while. */
    static boolean hasLife(LivingEntity one) {
        return BodyKind.isLiving(one) && !Marionette.isSummoned(one) && !Offspring.wasOffspring(one) && !CALLED_UP.contains(one.getUUID());
    }

    /** Summoned things that were struck a moment ago: a dead one does not say any more that it was one. */
    private static final Set<UUID> CALLED_UP = new HashSet<>();

    @Override public void damaged(LivingDamageEvent event) {
        if (event.getAmount() >= event.getEntity().getHealth() && Marionette.isSummoned(event.getEntity())) CALLED_UP.add(event.getEntity().getUUID());
    }

    @Override public void serverTick(long time) {
        if (time % 100 == 0) CALLED_UP.clear();
    }

    @Override public void stops() { CALLED_UP.clear(); }

    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl) || !hasLife(dead)) return;
        int life = Offspring.natureOf(dead) != null ? DEATH_BEYONDER : DEATH;
        for (ServerPlayer near : sl.players()) {
            if (near == dead || !near.isAlive() || near.distanceToSqr(dead) > DEATH_REACH * DEATH_REACH || cap(near) == 0) continue;
            give(near, life);
            PrimogenitorFx.lifeDrawn(sl, dead.getBoundingBox().getCenter(), near, life);
        }
    }

    /** A blow between them and an enemy in the last 8 seconds. */
    static boolean inFight(LivingEntity who) { return Reserve.inFight(who); }
}
