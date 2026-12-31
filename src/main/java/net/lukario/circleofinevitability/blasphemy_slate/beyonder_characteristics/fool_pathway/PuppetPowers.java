package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Which of your own abilities a puppet can use: with a Worm of Spirit in it, or when it is told to be you (Sequence 1). Half as strong, for your spirituality.
 * One more: a line in the static block, with the id of the entry on your key, from which Sequence, how far, how long until it does it again, and what it does.
 */
final class PuppetPowers {

    interface Does { boolean does(Mob puppet, LivingEntity target, ServerLevel sl); }
    record Power(String id, int from, double range, int rest, Does does) {}
    static final List<Power> POWERS = new ArrayList<>();
    static final float SHARE = .5f;
    /** Below this part of your spirituality they use nothing of yours by themselves. */
    static final float LEAVES = .2f;

    static {
        power("reveal", 7, 24, 200, (puppet, target, sl) -> {
            if (FiveEyes.of(target, puppet) < 2) return false;
            Reveal.reveals(puppet, sl, target);
            return true;
        });
        power("false_thought", 4, 24, 400, (puppet, target, sl) -> FiveEyes.of(target, puppet) >= 1 && FalseThought.thinks(puppet, target, FoolingFx.Thought.SAVE_MYSELF));
        power("struck_by_a_miracle", 2, 32, 240, (puppet, target, sl) -> {
            StruckByAMiracle.strikes(puppet, sl, target, MysteriesFx.Miracle.any(puppet.getRandom()));
            return true;
        });
        power("let_them_out", 4, 8, 120, (puppet, target, sl) -> {
            LetThemOut.out(puppet, sl);
            return true;
        });
        power("old_wounds", 3, 32, 160, (puppet, target, sl) -> {
            if (OldWounds.counts(target, FoolPathway.sequenceOf(puppet)) <= 0) return false;
            OldWounds.opens(puppet, sl, target);
            return true;
        });
        power("no_distance", 1, 64, 160, (puppet, target, sl) -> {
            NoDistance.strikes(puppet, sl, target);
            return true;
        });
        power("pull_a_thread", 5, 24, 120, (puppet, target, sl) -> {
            PullAThread.pulls(puppet, sl, target);
            return true;
        });
        power("wipe_the_face", 6, 16, 140, (puppet, target, sl) -> {
            WipeTheFace.wipes(puppet, sl, target, true);
            return true;
        });
        power("air_bullet", 7, 32, 80, (puppet, target, sl) -> {
            AirBullet.snaps(puppet, sl, AirBullet.STRENGTHS.get(2));
            return true;
        });
        power("paper_daggers", 8, 18, 100, (puppet, target, sl) -> {
            PaperDaggers.throwsThem(puppet, sl);
            return true;
        });
        power("throw_a_card", 9, 24, 60, (puppet, target, sl) -> {
            CardsFx.Card card = Deck.first(puppet);
            Deck.next(puppet);
            Deck.throwsOne(puppet, sl, card, 1);
            return true;
        });
    }

    private PuppetPowers() {}

    private static void power(String id, int from, double range, int rest, Does does) { POWERS.add(new Power(id, from, range, rest, does)); }

    /** It has something of yours in it. */
    static boolean borrows(@Nullable LivingEntity who) {
        return who instanceof Mob mob && Puppets.is(mob) && (WormOfSpirit.has(mob) || Orders.of(mob) == ThreadsFx.Order.BE_ME);
    }

    /** What its blows do: half of yours, all of it at Sequence 0. */
    static float share(LivingEntity puppet) { return borrows(puppet) && FoolPathway.sequenceOf(puppet) > 0 ? SHARE : 1; }

    /** What a puppet may use: up to Sequence 5, up to 4 from Sequence 3 on, everything as soon as you are Sequence 1. */
    static boolean may(LivingEntity you, Power power) {
        int sequence = FoolPathway.sequenceOf(you);
        return sequence <= power.from && power.from >= (sequence <= 1 ? 0 : sequence <= 3 ? 4 : 5);
    }

    static @Nullable Power of(String id) {
        for (Power power : POWERS) if (power.id.equals(id)) return power;
        return null;
    }

    /** It is fighting: the best it can do now. */
    static void uses(LivingEntity you, Mob puppet, ServerLevel sl) {
        LivingEntity target = puppet.getTarget();
        if (target == null || !borrows(puppet)) return;
        long now = sl.getGameTime();
        if (now < puppet.getPersistentData().getLongOr("fool_power_next", 0)) return;
        if (you instanceof Player player && Spells.spiritualityOf(player) < Spells.maxSpiritualityOf(player) * LEAVES) return;
        for (Power power : POWERS) if (may(you, power) && now >= puppet.getPersistentData().getLongOr("fool_power_" + power.id, 0) && one(you, puppet, target, power, sl)) {
            puppet.getPersistentData().putLong("fool_power_" + power.id, now + power.rest);
            puppet.getPersistentData().putLong("fool_power_next", now + 40);
            return;
        }
    }

    /** This one, now, for your spirituality. */
    static boolean one(LivingEntity you, Mob puppet, LivingEntity target, Power power, ServerLevel sl) {
        if (!target.isAlive() || target.level() != sl || puppet.distanceTo(target) > power.range || !puppet.hasLineOfSight(target)) return false;
        int price = you instanceof Player player ? price(player, power.id) : 0;
        if (you instanceof Player player && Spells.spiritualityOf(player) < price) return false;
        MobSpells.face(puppet, target);
        if (!power.does.does(puppet, target, sl)) return false;
        if (you instanceof Player player) Spells.paySpirituality(player, price);
        return true;
    }

    private static int price(Player player, String id) {
        for (var wheel : FoolPathway.keys()) if (wheel.entry(id) != null) return FoolPathway.price(player, id, wheel.entry(id).cost());
        return 0;
    }
}
