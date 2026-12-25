package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.EffectSwap;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.LatentFates;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Fatebender (part 7): the bearer and the creature they look at change fates. The share of health each has left goes over to the
 * other, and so do the potion effects on them, the good and the bad (combat/EffectSwap: none without an end, no ambient ones).
 *
 *  - It kills nobody: whoever comes down keeps at least one health point, the bearer two hearts. It is no blow and no healing, but
 *    health that moves (Healing.transfer).
 *  - A boss or a player wins or loses 15% of its health at most, and the bearer's side moves by the same share.
 *  - A creature of a stronger Sequence lets only a part of it through: of the health, and of the effects.
 *  - It may be a bad bargain. The bearer chooses that, and reads afterwards what each of them has now.
 *
 * The price comes after the swap, out of what they have then: Backlash and Fate Debt. Where there is not enough health to
 * pay with, that is owed as well.
 */
public final class Fatebender {
    /** Names of effects in one line, on each side. */
    private static final int NAMED = 3;
    /** Two shares of health nearer than this are the same. */
    private static final float SAME = .01f;

    /** What each had and has now, as shares of their health, and which effects changed sides. */
    record Swap(float mineBefore, float mineNow, float theirsBefore, float theirsNow, EffectSwap.Swapped effects) {}

    private Fatebender() {}

    /** R: the one they look at. */
    static boolean cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity foe = Spells.aimEnemy(player, sl, SpindleTuning.BENDER_RANGE);
        if (foe == null) return SpindleMusic.refuse(player, "Look at the creature you want to change fates with.");
        if (LatentFates.isImmune(player, foe, sl)) return SpindleMusic.refuse(player, SpindleMusic.capital(SpindleMusic.name(foe)) + " has a fate that nobody can take.");
        if (Math.abs(share(player) - share(foe)) < SAME && EffectSwap.movable(player).isEmpty() && EffectSwap.movable(foe).isEmpty())
            return SpindleMusic.refuse(player, "Your fate and that of " + SpindleMusic.name(foe) + " are the same already.");
        Swap swap = SpindleMusic.as(player, "fatebender", "Fatebender", () -> swap(player, foe));
        FateSpindleFx.fatesSwapped(player, foe);
        SpindleMusic.fights(player, foe);
        if (foe instanceof ServerPlayer they) SpindleMusic.say(they, player.getDisplayName().getString() + " has changed fates with you.");
        SpindleMusic.say(player, told(foe, swap));
        pay(player, SpindleFoes.isBoss(foe) ? SpindleTuning.BENDER_PRICE_BOSS : SpindleTuning.BENDER_PRICE);
        return true;
    }

    /** How much of it this creature lets through, 0..1. */
    static float through(ServerPlayer player, LivingEntity foe) {
        return (float) Math.clamp(SequenceGap.scale(SequenceGap.of(player, foe)) * FateSpindle.power(player), 0, 1);
    }

    /** The swap itself, without its price. */
    static Swap swap(ServerPlayer player, LivingEntity foe) {
        float through = through(player, foe), mine = share(player), theirs = share(foe), moves = (mine - theirs) * through;
        if (Spells.isGreat(foe)) moves = Math.clamp(moves, -SpindleTuning.BENDER_GREAT_SHARE, SpindleTuning.BENDER_GREAT_SHARE);
        // the effects first: one of them may change how much health there can be, and it is the share that goes over
        EffectSwap.Swapped effects = EffectSwap.swap(player, foe, through);
        float before = foe.getHealth();
        set(player, mine - moves, SpindleTuning.BENDER_KEEPS);
        set(foe, theirs + moves, 1);
        if (SpindleFoes.isBoss(foe)) JudgesHand.lost(player, foe, before - foe.getHealth());       // it was no blow: the Judge would not see it
        foe.setLastHurtByMob(player);                           // it knows who did that
        return new Swap(mine, share(player), theirs, share(foe), effects);
    }

    static float share(LivingEntity one) {
        return Math.clamp(one.getHealth() / one.getMaxHealth(), 0f, 1f);
    }

    /** Health goes to this share of the most there can be, down to 'least' at the lowest (or to what little there was). */
    private static void set(LivingEntity one, float share, float least) {
        float now = one.getHealth(), goal = Math.max(share * one.getMaxHealth(), Math.min(now, least));
        if (goal > now) Healing.transfer(one, goal - now);
        else if (goal < now) one.setHealth(goal);
    }

    /** After the swap, out of what they have now. It never kills; what cannot be paid is owed. */
    static void pay(ServerPlayer player, float health) {
        float owed = Backlash.pay(player, health) ? 0 : SpindleTuning.BENDER_OWED;
        FateDebt.add(player, SpindleTuning.BENDER_DEBT + owed);
    }

    // =========================
    // What it says
    // =========================

    static String told(LivingEntity foe, Swap swap) {
        String name = SpindleMusic.capital(SpindleMusic.name(foe));
        List<String> parts = new ArrayList<>();
        parts.add("You " + SpindleMusic.percent(swap.mineBefore) + " to " + SpindleMusic.percent(swap.mineNow));
        parts.add(name + " " + SpindleMusic.percent(swap.theirsBefore) + " to " + SpindleMusic.percent(swap.theirsNow));
        if (!swap.effects.toFirst().isEmpty()) parts.add("you take " + names(swap.effects.toFirst()));
        if (!swap.effects.toSecond().isEmpty()) parts.add("it takes " + names(swap.effects.toSecond()));
        return String.join(" · ", parts);
    }

    private static String names(List<MobEffectInstance> effects) {
        List<String> names = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            if (names.size() == NAMED) {
                names.add((effects.size() - NAMED) + " more");
                break;
            }
            names.add(effect.getEffect().value().getDisplayName().getString() + (effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : ""));
        }
        return String.join(", ", names);
    }
}
