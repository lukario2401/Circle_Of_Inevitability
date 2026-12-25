package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Every THEN of the Edicts, a line each, and what it does. The words follow "shall" ({their}: "their" or "my"; {do}: the When once more;
 * {seconds}: how long a ban lasts). Icons: textures/gui/fate_spindle/then_<id>.png. Numbers: SpindleTuning, part 5. See Edicts for adding one.
 *
 * All of it runs inside Deeds.quietly: whatever happens to them here, and later because of it, is nobody's deed.
 */
final class EdictThens {
    /** On whoever a law has healed, and on a boss that a law has held, whoever's it was. */
    static final String MENDED = "circle_of_inevitability_fate_spindle_edict_mended", HELD = "circle_of_inevitability_fate_spindle_edict_held";

    private EdictThens() {}

    static void addAll() {
        harm("hurt", "be wounded", "Hurt, the more the greater its health.", b -> {
            b.harm(SpindleTuning.EDICT_HURT + Math.min(SpindleTuning.EDICT_HURT_MOST, b.who.getMaxHealth() * SpindleTuning.EDICT_HURT_SHARE));
            return true;
        });
        harm("thrown", "be thrown back", "Away from you. What can't be moved is hurt instead.", EdictThens::thrown);
        harm("silenced", "fall silent", "What it had begun breaks off, and it has no powers for 6 seconds. A creature without a Pathway can't attack at all.", b -> holds(b, () -> {
            Intentions.breakOff(b.who, b.level, b.length(SpindleTuning.EDICT_SILENCE_TICKS));
            return true;
        }));
        harm("slowed", "be slowed", "Slowness III for 8 seconds.", b ->
                b.who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, b.length(SpindleTuning.EDICT_SLOW_TICKS), SpindleTuning.EDICT_SLOW)));
        blessing("healed", "be healed", "Three hearts, once in two seconds however many laws say so.", EdictThens::mends);
        harm("thread", "give up a thread of {their} fate", "You hold one thread more of it. If it is you, you lose one you hold.", EdictThens::thread);
        harm("bad_luck", "meet with ill luck", "Two levels of Misfortune for 30 seconds, and a Hex.", EdictThens::illLuck);
        blessing("good_luck", "meet with good luck", "A little Fortune and Luck, up to a point.", b ->
                fill(b, FortuneBars.Bar.FORTUNE, SpindleTuning.EDICT_FORTUNE, SpindleTuning.EDICT_FORTUNE_MOST)
                        | fill(b, FortuneBars.Bar.LUCK, SpindleTuning.EDICT_LUCK, SpindleTuning.EDICT_LUCK_MOST));
        harm("lightning", "be struck by lightning", "Half a second later, wherever it is then, and it burns. Your own side does not burn.", b -> {
            Later.run(b.level, SpindleTuning.EDICT_BOLT_TICKS, () -> bolt(b));
            return true;
        });
        harm("not_again", "not {do} again for {seconds}", "It can't, however it tries. For a shorter time if it is a boss or a player, and a boss not again at once.", b ->
                holds(b, () -> b.when.forbid(b.who, Math.min(SpindleTuning.EDICT_BAN_TICKS, b.length(SpindleTuning.EDICT_BAN_TICKS)))));
    }

    /** Whoever makes it come true has broken the law. */
    private static void harm(String id, String words, String tip, Edicts.Action action) {
        Edicts.addThen(new Edicts.Then(id, words, tip, FateSpindle.ID + "/then_" + id, true, false, action));
    }

    /** Nobody is punished for it, and one can write it for oneself. */
    private static void blessing(String id, String words, String tip, Edicts.Action action) {
        Edicts.addThen(new Edicts.Then(id, words, tip, FateSpindle.ID + "/then_" + id, false, true, action));
    }

    // =========================
    // What they do
    // =========================

    /** A boss that a law has just held is held by none again for a while. For anyone else it is as the law says. */
    private static boolean holds(Breach b, BooleanSupplier hold) {
        boolean boss = SpindleFoes.isBoss(b.who);
        if (boss && Timers.active(b.who, HELD) || !hold.getAsBoolean()) return false;
        if (boss) Timers.start(b.who, HELD, SpindleTuning.EDICT_HOLDS_BOSS_EVERY);
        return true;
    }

    /** Three laws that heal, each for something done all the time, would make anyone immortal: so one of them at a time. */
    private static boolean mends(Breach b) {
        if (Timers.active(b.who, MENDED) || Support.blocked(b.writer, b.who) || Healing.apply(b.writer, b.who, SpindleTuning.EDICT_HEAL * b.strength) <= 0) return false;
        Timers.start(b.who, MENDED, SpindleTuning.EDICT_HEAL_EVERY);
        return true;
    }

    /** Away from the writer; the writer backwards. */
    private static boolean thrown(Breach b) {
        if (Spells.cannotBeMoved(b.who) || Spells.isNaturalBoss(b.who)) {
            b.harm(SpindleTuning.EDICT_THROW_INSTEAD);
            return true;
        }
        double share = Math.min(1.5, b.strength) * (Spells.isBoss(b.who) ? .5 : 1);
        Vec3 from = b.side == Breach.Side.ME ? b.who.position().add(Spells.flatLook(b.who)) : b.writer.position();
        if (b.who.isPassenger()) b.who.stopRiding();
        Spells.push(b.who, from, SpindleTuning.EDICT_THROW * share, SpindleTuning.EDICT_THROW_UP * Math.min(1, share));
        return true;
    }

    private static boolean thread(Breach b) {
        if (b.side != Breach.Side.ME) {
            int before = SpindleThreads.count(b.writer, b.who);
            return SpindleThreads.gather(b.writer, b.who, SpindleTuning.EDICT_THREADS) > before;
        }
        List<LivingEntity> held = SpindleThreads.held(b.writer);                // most threads first
        return !held.isEmpty() && SpindleThreads.spend(b.writer, held.getFirst(), SpindleTuning.EDICT_THREADS) > 0;
    }

    private static boolean illLuck(Breach b) {
        int levels = Math.max(1, Math.round(SpindleTuning.EDICT_MISFORTUNE * b.strength)), most = SpindleTuning.EDICT_MISFORTUNE_MOST, ticks = SpindleTuning.EDICT_MISFORTUNE_TICKS;
        boolean hexed = fill(b, FortuneBars.Bar.HEX, SpindleTuning.EDICT_HEX, SpindleTuning.EDICT_HEX_MOST);
        if (!b.isOwnSide()) return Misfortune.add(b.who, b.writer, levels, most, ticks) > 0 || hexed;
        // a law is an explicit word: it reaches friends and the writer too
        int room = most - Misfortune.level(b.who);
        return room > 0 && Misfortune.addDeliberate(b.who, b.writer, Math.min(levels, room), ticks) > 0 || hexed;
    }

    /** So much more of it, but never past 'most' by a law. */
    private static boolean fill(Breach b, FortuneBars.Bar bar, double amount, double most) {
        double more = Math.min(amount * b.strength, most - FortuneBars.get(b.who, bar));
        if (more <= 0) return false;
        FortuneBars.add(b.who, bar, more);
        return true;
    }

    /** Not when the writer is gone by then. */
    private static void bolt(Breach b) {
        if (!Spells.casterStillHere(b.who, b.level) || !Spells.casterStillHere(b.writer, b.level)) return;
        SpellFx.bolt(b.level, b.who.position());                                // for the eye and the ear; the harm is the law's
        FateSpindleFx.lightning(b.writer, b.who);
        b.harm(SpindleTuning.EDICT_BOLT);
        if (!b.who.isAlive()) return;
        if (!b.isOwnSide()) b.who.igniteForSeconds(SpindleTuning.EDICT_BOLT_BURNS);   // (fire would not stop before it kills)
        Deeds.excuse(b.who, SpindleTuning.EDICT_REELS);                         // it reels from this too
    }
}
