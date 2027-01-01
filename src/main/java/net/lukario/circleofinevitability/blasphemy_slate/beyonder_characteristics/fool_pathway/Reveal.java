package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Reveal, the finisher: they see through everything at once, and that is what hurts. */
final class Reveal {

    static final double REACH = 24, FARTHER = 64, WATCH = 16, AROUND = 6;
    static final int UP_AGAIN = 200;
    /** Whom it hits now: no totem and no ward saves them (Sequence 2). */
    private static @Nullable LivingEntity certain;
    private static final Until BOWS = new Until();

    static { DeathSaves.addForfeit(who -> certain == who); }

    private Reveal() {}

    static void init() {}

    static boolean bows(LivingEntity who) { return BOWS.is(who); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = target(player, sl);
        if (target == null) return FoolPathway.refuse(player, "Look at an enemy");
        reveals(player, sl, target);
        return AbilityWheel.Result.DONE;
    }

    static @Nullable LivingEntity target(LivingEntity you, ServerLevel sl) {
        return FoolPathway.sequenceOf(you) <= 1 ? Spells.aimLiving(you, sl, FARTHER, true, one -> Spells.isEnemy(you, one)) : Spells.aimEnemy(you, sl, FoolPathway.grownReach(you, 7, REACH));
    }

    static void reveals(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = FoolPathway.sequenceOf(you);
        Eyes all = Eyes.all(sl);
        FoolingFx.bows(all, you);
        BOWS.set(you, FoolingFx.BOW);
        if (you instanceof ServerPlayer player) FoolDeeds.reveals(player, target);
        if (sequence <= 6 && you instanceof ServerPlayer player) stepsOutElsewhere(player, sl);
        Later.run(sl, FoolingFx.BOW, () -> {
            if (!you.isAlive() || !target.isAlive() || target.level() != sl) return;
            int shut = FiveEyes.of(target, you);
            FoolingFx.reveal(all, target, you, shut);
            Later.run(sl, FoolingFx.SEES, () -> lands(you, sl, target, sequence, shut));
        });
    }

    private static void lands(LivingEntity you, ServerLevel sl, LivingEntity target, int sequence, int shut) {
        if (!you.isAlive() || !target.isAlive()) return;
        float damage = (FoolGrowth.REVEAL.floatAt(sequence) + FoolGrowth.REVEAL_EYE.floatAt(sequence) * shut) * Deck.next(you);
        FiveEyes.open(target, sequence == 0 ? 1 : FiveEyes.ALL);
        Smile.revealed(you, target);
        hits(you, target, damage, sequence);
        for (LivingEntity one : FoolPathway.foes(you, sl, target.position(), WATCH)) if (one != target) {
            if (sequence <= 4 && one.distanceTo(target) <= AROUND && FiveEyes.of(one, you) > 0) hits(you, one, damage / 2, sequence);
            if (one.hasLineOfSight(target)) FiveEyes.fallsFor(you, one, "reveal");
        }
        if (sequence <= 4) FoolingFx.applause(Eyes.all(sl), target.position(), AROUND, 40);
    }

    private static void hits(LivingEntity you, LivingEntity target, float damage, int sequence) {
        ServerLevel sl = (ServerLevel) target.level();
        certain = sequence <= 2 ? target : null;
        target.invulnerableTime = 0;
        try {
            if (sequence <= 3) FoolPathway.blaming(target, () -> FoolPathway.strikeFlat(you, target, damage, FoolPathway.How.TRUE));                     // nobody remembers that it was you
            else FoolPathway.strikeFlat(you, target, damage, FoolPathway.How.TRUE);
        } finally {
            certain = null;
        }
        if (sequence <= 5 && !target.isAlive() && target instanceof Mob mob && !Spells.isBoss(mob)) Later.run(sl, 10, () -> {                                // it gets up once more
            if (you.isAlive() && you.level() == sl) Projection.summon(sl, you, mob.getType(), mob.position(), mob.getYRot(), UP_AGAIN);
        });
    }

    /** The one who bows is a Lie, and you step out of another one of yours. */
    private static void stepsOutElsewhere(ServerPlayer you, ServerLevel sl) {
        for (Lies.Lie lie : Lies.of(you)) if (lie.sl == sl && lie.body != null && lie.body != you && lie.body.isAlive() && lie.at().distanceTo(you.position()) <= 48) {
            Vec3 was = you.position(), to = lie.at();
            float yaw = you.getYRot();
            if (!Teleport.of(you).fallGuard(40).go(sl, to)) return;
            Lies.Lie bows = Images.stands(you, sl, was, yaw, "image", 9, 40, 1, false, null);
            if (bows != null) {
                FoolingFx.bows(Eyes.all(sl), bows.body);
                bows.sound().onEnd(one -> Images.gone(one.body)).put();
            }
            return;
        }
    }

    static void stops() { BOWS.clear(); }
}
