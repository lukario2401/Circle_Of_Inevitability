package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Transformed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/** Wipe the Face: a direct attack that also takes something away. What a Sequence adds is one line in takes(...). */
final class WipeTheFace {

    static final int TICKS = 60, ITSELF = 200;
    static final double REACH = 16, SEES = 3, NEIGHBOUR = 6;

    private static final Until NO_HANDS = new Until();

    private WipeTheFace() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, FoolPathway.grownReach(player, 6, REACH));
        if (target == null) return FoolPathway.refuse(player, "Look at an enemy");
        wipes(player, sl, target, true);
        return AbilityWheel.Result.DONE;
    }

    static void wipes(LivingEntity you, ServerLevel sl, LivingEntity target, boolean neighbour) {
        int sequence = FoolPathway.sequenceOf(you), ticks = FoolPathway.hold(you, target, "wiped", 6, TICKS);
        FacesFx.wipes(Eyes.all(sl), target, you, FacesFx.Wiped.of(sequence), Math.max(20, ticks), FoolPathway.tag("wiped", target));
        Later.run(sl, FacesFx.WIPED, () -> {
            if (!target.isAlive() || !you.isAlive() || target.level() != sl) return;
            FoolPathway.strike(you, target, FoolGrowth.WIPES.floatAt(sequence), FoolPathway.How.PLAIN);
            FiveEyes.fallsFor(you, target, "wiped");
            if (ticks > 0 && target.isAlive()) takes(you, sl, target, sequence, ticks);
        });
        LivingEntity other = neighbour && sequence <= 1 ? FoolPathway.nextTo(you, target, sl, NEIGHBOUR) : null;
        if (other != null) wipes(you, sl, other, false);
    }

    private static void takes(LivingEntity you, ServerLevel sl, LivingEntity target, int sequence, int ticks) {
        Blind.apply(target, ticks, SEES);                                                              // its eyes
        if (sequence <= 5) {                                                                              // its mouth
            Silence.apply(target, ticks);
            Intentions.breakOff(target, sl, ticks);
        }
        if (sequence <= 4) unknown(you, sl, target, ticks);                                          // its name
        if (sequence <= 3) shape(you, target);                                                          // its shape
        if (sequence <= 2) {                                                                              // its hands
            NO_HANDS.set(target, ticks);
            target.stopUsingItem();
            for (String deed : new String[]{Deeds.DRAWS, Deeds.BLOCKS, Deeds.CONSUMES}) DeedBans.forbid(target, deed, ticks);
        }
        if (sequence == 0) itself(target);
    }

    /** Its own friends don't know it any more. */
    static void unknown(LivingEntity you, ServerLevel sl, LivingEntity target, int ticks) {
        if (target instanceof ServerPlayer player) FalseName.show(player, "?", ticks);
        for (Mob friend : sl.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(12), one -> one != target && one.isAlive() && !Spells.isFriend(you, one)))
            if (friend.getType() == target.getType() || Spells.isFriend(target, friend) || target instanceof Mob mob && mob.getTarget() != null && friend.getTarget() == mob.getTarget()) Taunt.apply(friend, target, ticks);
    }

    /** Disguises fall off, and so does the Mythical Form of anybody who isn't stronger than you. */
    static void shape(LivingEntity you, LivingEntity target) {
        TakeAFace.off(target, false);
        Guise.takeOff(target);
        Transformed.end(target);
        if (target instanceof Mob mob) Likeness.takeOff(mob);
        if (target instanceof ServerPlayer player && Form.current(player) != null && SequenceGap.sequenceOf(target) >= FoolPathway.sequenceOf(you)) Form.end(player);
    }

    /** It forgets who it is: the strongest thing it can do is gone for ten seconds. */
    private static void itself(LivingEntity target) {
        if (!(target instanceof ServerPlayer player)) {
            AbilityLock.apply(target, ITSELF);
            return;
        }
        PathwayAbilities.Ability best = strongest(player);
        if (best != null) KeySeal.seal(player, best.key(), ITSELF);
    }

    static PathwayAbilities.@Nullable Ability strongest(LivingEntity who) {
        PathwayAbilities.Ability best = null;
        for (PathwayAbilities.Ability one : Beyonders.abilitiesOf(who)) if (best == null || one.sequence() < best.sequence()) best = one;
        return best;
    }

    /** Their hands are empty for a moment. */
    static void emptyHands(LivingEntity who, int ticks) {
        NO_HANDS.set(who, ticks);
        who.stopUsingItem();
    }

    static boolean noHands(LivingEntity who) { return NO_HANDS.is(who); }

    static void stops() { NO_HANDS.clear(); }
}
