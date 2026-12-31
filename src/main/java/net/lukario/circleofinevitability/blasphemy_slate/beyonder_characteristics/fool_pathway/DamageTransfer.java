package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Damage Transfer: the wound you have just got is moved to an arm or a leg, a puppet, a paper figure, and in the end to whoever made it. Each wound can be moved once. */
final class DamageTransfer {

    static final int REST = 40, FRESH = 200;
    static final double TOUCHES = 4, FAR = 16, NEAR = 24;

    private static final class Wound {
        final float amount;
        final long tick;
        final @Nullable LivingEntity by;
        Wound(float amount, long tick, @Nullable LivingEntity by) { this.amount = amount; this.tick = tick; this.by = by; }
    }

    private static final Map<UUID, Wound> WOUNDS = new HashMap<>();
    private static final Until RESTS = new Until(), BEFORE = new Until();

    private DamageTransfer() {}

    static @Nullable String waits(ServerPlayer player) { return RESTS.is(player) ? "Your hand is still on the last one" : null; }

    /** Every wound is remembered as long as it is fresh: the largest of the last few. */
    static void wounded(LivingEntity who, @Nullable Entity by, float amount) {
        if (amount < 1 || !(who instanceof Player || Marionette.isMarionette(who) || FoolPathway.isFool(who, 7))) return;
        Wound last = WOUNDS.get(who.getUUID());
        long now = who.level().getGameTime();
        if (last != null && now - last.tick < 40 && last.amount > amount) return;
        WOUNDS.put(who.getUUID(), new Wound(amount, now, by instanceof LivingEntity one && one != who ? one : null));
    }

    private static @Nullable Wound fresh(LivingEntity who) { return WOUNDS.get(who.getUUID()) instanceof Wound wound && who.level().getGameTime() - wound.tick <= FRESH ? wound : null; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, FoolPathway.sequenceOf(player) <= 2 ? FAR : TOUCHES);
        LivingEntity one = friend != null && fresh(friend) != null ? friend : player;
        String no = moves(player, one, sl);
        return no == null ? AbilityWheel.Result.DONE : FoolPathway.refuse(player, no);
    }

    /** Null when it has been moved, or why not. */
    static @Nullable String moves(LivingEntity you, LivingEntity one, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(you);
        Wound wound = fresh(one);
        boolean sick = sequence <= 4 && !Spells.harmfulEffects(one).isEmpty() || sequence <= 3 && Misfortune.level(one) > 0;
        if (wound == null && !sick) return "There is no fresh wound";
        if (sequence == 0 && wound != null && wound.amount > one.getMaxHealth() / 2) return "That one is too big for your hand";
        WOUNDS.remove(one.getUUID());
        RESTS.set(you, REST);
        Eyes all = Eyes.all(sl);
        float amount = wound == null ? 0 : wound.amount, back = amount * (sequence <= 6 ? .6f : .5f);
        LivingEntity takes = null;
        float gives = 0;
        if (sequence == 0 && wound != null && wound.by != null && wound.by.isAlive() && wound.by.level() == sl) {
            takes = wound.by;
            gives = back = amount;
        } else if (sequence <= 5 && carrier(you, sl, sequence) instanceof LivingEntity carrier) {
            takes = carrier;
            gives = back = amount;
        } else if (sequence <= 1) {
            takes = wound != null && wound.by != null && wound.by.isAlive() && wound.by.level() == sl ? wound.by : Spells.nearest(FoolPathway.foes(you, sl, you.position(), NEAR), you.position());
            gives = amount / 2;
        }
        LivingEntity to = takes;
        float heals = back, hurts = gives;
        if (to != null) GraftFx.woundGiven(all, one, to);
        else GraftFx.woundMoves(all, one, you.getRandom().nextBoolean());
        List<MobEffectInstance> bad = sequence <= 4 ? List.copyOf(Spells.harmfulEffects(one)) : List.of();
        Later.run(sl, GraftFx.WOUND_MOVED, () -> {
            if (!one.isAlive()) return;
            if (heals > 0) Healing.apply(you, one, heals);
            for (MobEffectInstance effect : bad) {
                one.removeEffect(effect.getEffect());
                if (to != null && to.isAlive()) to.addEffect(new MobEffectInstance(effect), you);
            }
            if (sequence <= 3) {
                Misfortune.clear(one);
                Cleansing.cleanseStatuses(one);
            }
            if (to == null || !to.isAlive() || hurts <= 0) return;
            if (Spells.isEnemy(you, to)) FoolPathway.strikeFlat(you, to, hurts, FoolPathway.How.TRUE);
            else to.setHealth(Math.max(0, to.getHealth() - hurts));
        });
        return null;
    }

    /** A puppet (Sequence 5) or a paper figurine (4) that can carry it. */
    private static @Nullable LivingEntity carrier(LivingEntity you, ServerLevel sl, int sequence) {
        for (Mob puppet : Marionette.of(you)) if (puppet.isAlive() && puppet.level() == sl && !Construct.isBuilt(puppet) && puppet.distanceTo(you) <= NEAR) return puppet;
        if (sequence <= 4) for (Lies.Lie lie : Lies.of(you)) if (lie.kind.equals("figurine") && lie.sl == sl && lie.body != null && lie.body.isAlive() && lie.at().distanceTo(you.position()) <= NEAR) return lie.body;
        return null;
    }

    /** From Sequence 3 on a third of a blow is moved before it lands, as often as the hand can: every two seconds. */
    static float before(LivingEntity you, float amount) {
        if (amount < 3 || BEFORE.is(you) || !FoolPathway.isFool(you, 3)) return amount;
        BEFORE.set(you, REST);
        GraftFx.woundMoves(Eyes.all((ServerLevel) you.level()), you, true);
        return amount * 2 / 3;
    }

    static void sweep(long now) { WOUNDS.values().removeIf(wound -> now - wound.tick > FRESH); }

    static void forget(UUID who) {
        WOUNDS.remove(who);
        RESTS.end(who);
        BEFORE.end(who);
    }

    static void stops() {
        WOUNDS.clear();
        RESTS.clear();
        BEFORE.clear();
    }
}
