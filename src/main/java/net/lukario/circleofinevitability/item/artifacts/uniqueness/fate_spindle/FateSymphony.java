package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBorrowed;
import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.LatentFates;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.KeyHold;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Fate Symphony (part 7): hold R for 3 seconds and a creature's own fate is played back at it. After one and two seconds
 * a phrase: a small cut and one of the fates that wait in it (combat/LatentFates), at half strength. At the end, by what it carries:
 *
 *   wounded (below 70%)      every wound hurts again: 15 and half of all the health it misses (a boss loses 8% of its health at most, a player 35%)
 *   harmful effects on it    each is a level stronger and lasts half as long again
 *   both                     both
 *   either                   two of the fates that wait in it wake as well
 *   neither                  ill luck finds it, or its mind slips and it turns on whatever is nearest
 *
 * and it gives up a thread. Good effects of an enemy are never made stronger.
 *
 * Let go before the first phrase: nothing. After it: a last chord, half of the end. A blow for a fifth of the
 * bearer's health breaks it off. The creature stays the target, wherever they look, until it dies or gets SYMPHONY_LOSES
 * blocks away: then the music ends. The wait for the next one begins only when it was played back.
 *
 * It is a combat/Performance under a KeyHold. Cast without the key held (a test, another power that casts it), it plays to the end.
 */
public final class FateSymphony {
    static final String PLAYING = "fate_spindle_symphony";
    private static final int LOOKS_EVERY = 5;

    private static final class Piece {
        final ServerPlayer player;
        final LivingEntity foe;
        /** The key is what keeps it going. */
        final boolean held;
        /** It counts as cast: the wait begins (UniquePower.Chooser). */
        final Runnable done;
        final WhatHit.Use use;

        Piece(ServerPlayer player, LivingEntity foe, Runnable done) {
            this.player = player;
            this.foe = foe;
            this.held = KeyHold.isDown(player);
            this.done = done;
            this.use = SpindleMusic.use(player, "fate_symphony", "Fate Symphony");
        }
    }

    private static final PlayerMap<Piece> PIECES = PlayerMap.untilLogout();

    private FateSymphony() {}

    // =========================
    // Playing
    // =========================

    /** R. */
    static void press(ServerPlayer player, ServerLevel sl, Runnable done) {
        if (isPlaying(player)) {
            CastCheck.refuseQuietly(player);
            return;
        }
        LivingEntity foe = Spells.aimEnemy(player, sl, SpindleTuning.SYMPHONY_RANGE);
        if (foe == null) SpindleMusic.refuse(player, "Look at the creature whose fate you want to play back.");
        else play(player, foe, sl, done);
    }

    static boolean isPlaying(ServerPlayer player) {
        return Performance.isPlaying(player, PLAYING);
    }

    /** The music begins. False, with a word why, when it can't. done: runs when the fate was played back. */
    static boolean play(ServerPlayer player, LivingEntity foe, ServerLevel sl, Runnable done) {
        if (LatentFates.isImmune(player, foe, sl)) return SpindleMusic.refuse(player, "Nothing you play reaches " + SpindleMusic.name(foe) + ".");
        String busy = SpindleMusic.handsBusy(player);
        if (busy != null) return SpindleMusic.refuse(player, busy);
        Piece piece = new Piece(player, foe, done);
        boolean begun = WhatHit.during(piece.use, () -> Performance.of(player, PLAYING).stages(SpindleTuning.SYMPHONY_PHRASES).finale(SpindleTuning.SYMPHONY_TICKS)
                .slow(SpindleTuning.SYMPHONY_SLOW).heavyBlow(SpindleTuning.SYMPHONY_BROKEN_BY)
                .onStage(phrase -> phrase(piece, sl))
                .onFinale(() -> end(piece, sl, 1f))
                .onEnd(end -> over(piece, end))
                .start());
        if (!begun) return SpindleMusic.refuse(player, "You cannot play now.");
        PIECES.put(player, piece);
        HudTimer.show(player, PLAYING, "Fate Symphony", SpindleTuning.SYMPHONY_TICKS, SpindleMusic.SILVER);
        FateSpindleFx.symphonyBegins(player, SpindleTuning.SYMPHONY_TICKS);
        if (foe instanceof ServerPlayer they) SpindleMusic.say(they, "Somebody plays the music of your fate. Get away from it, or strike them hard.");
        Later.repeat(sl, LOOKS_EVERY, SpindleTuning.SYMPHONY_TICKS + LOOKS_EVERY, tick -> follow(piece));
        return true;
    }

    /** Now and then: is there still someone to play for, and something to play on. False when it is over. */
    private static boolean follow(Piece piece) {
        if (PIECES.get(piece.player) != piece) return false;
        if (!FateSpindle.awake(piece.player)) {
            stop(piece.player);
            SpindleMusic.say(piece.player, "The music ends: the spindle is not in your hand.");
        } else if (isLost(piece)) {
            stop(piece.player);
            SpindleMusic.say(piece.player, "The music ends: there is nobody left to hear it.");
        } else return true;
        return false;
    }

    private static boolean isLost(Piece piece) {
        LivingEntity foe = piece.foe;
        return !foe.isAlive() || foe.isRemoved() || foe.level() != piece.player.level() || foe.distanceTo(piece.player) > SpindleTuning.SYMPHONY_LOSES;
    }

    /** It is over, however that came about. The end itself has been played by now. */
    private static void over(Piece piece, Performance.End how) {
        PIECES.remove(piece.player.getUUID(), piece);
        HudTimer.hide(piece.player, PLAYING);
        if (how != Performance.End.BROKEN) return;
        FateSpindleFx.symphonyBroken(piece.player);
        SpindleMusic.say(piece.player, "Your music is broken off.");
    }

    /** The music stops without an end (the spindle is gone). Nothing happens when none plays. */
    static void stop(ServerPlayer player) {
        if (!isPlaying(player)) return;
        Performance.of(player).stop();
        FateSpindleFx.symphonyBroken(player);
    }

    /** R is up again. After a phrase a last chord is still heard. */
    static void letGo(ServerPlayer player) {
        Piece piece = PIECES.get(player);
        if (piece == null || !piece.held || !isPlaying(player) || !(player.level() instanceof ServerLevel sl)) return;
        Performance music = Performance.of(player);
        boolean chord = music.stagesDone() > 0 && !isLost(piece);
        music.stop();
        if (chord) WhatHit.during(piece.use, () -> end(piece, sl, SpindleTuning.LAST_CHORD));
        else {
            FateSpindleFx.symphonyBroken(player);
            SpindleMusic.say(player, "Hold R for " + Math.round(SpindleTuning.SYMPHONY_TICKS / 20f) + " seconds to play its fate back.");
        }
    }

    // =========================
    // What it does
    // =========================

    /** A few notes: a small cut, and one of the fates that wait in it, softly. */
    private static void phrase(Piece piece, ServerLevel sl) {
        if (isLost(piece)) return;                              // follow(...) ends it
        LivingEntity foe = piece.foe;
        EternalEdictBorrowed.phrase(sl, piece.player, foe);
        float strength = SpindleMusic.strength(piece.player, foe);
        SpindleMusic.wake(piece.player, foe, sl, 1, strength * SpindleTuning.PHRASE_STRENGTH);
        if (foe.isAlive()) Spells.strike(piece.player, foe, SpindleTuning.PHRASE_DAMAGE * strength);
    }

    private static void end(Piece piece, ServerLevel sl, float share) {
        if (isLost(piece)) return;
        FateSpindleFx.symphonyPlays(piece.player, piece.foe);
        String name = SpindleMusic.capital(SpindleMusic.name(piece.foe));
        List<String> what = playBack(piece.player, piece.foe, sl, share);
        SpindleMusic.say(piece.player, (share < 1 ? "A last chord. " : "") + name + ": " + (what.isEmpty() ? "it does not hear you" : String.join(", ", what)) + ".");
        piece.done.run();
    }

    static boolean isWounded(LivingEntity foe) {
        return foe.getHealth() < foe.getMaxHealth() * SpindleTuning.SYMPHONY_WOUNDED;
    }

    /** The bad things on it that will end by themselves. */
    static List<MobEffectInstance> ailments(LivingEntity foe) {
        List<MobEffectInstance> all = new ArrayList<>();
        for (MobEffectInstance effect : foe.getActiveEffects())
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && !effect.isInfiniteDuration()) all.add(effect);
        return all;
    }

    /** Its fate is played back at it, or a 'share' of that. Returns what happened, in words. */
    static List<String> playBack(ServerPlayer player, LivingEntity foe, ServerLevel sl, float share) {
        List<String> what = new ArrayList<>();
        boolean wounded = isWounded(foe), ails = !ailments(foe).isEmpty();
        float strength = SpindleMusic.strength(player, foe) * share;
        SpindleMusic.fights(player, foe);
        SpindleThreads.gather(player, foe, SpindleTuning.SYMPHONY_GATHERS);
        if (ails && worsen(player, foe, strength, share >= 1) > 0) what.add("what ails it grows worse");
        if (wounded || ails) for (String id : SpindleMusic.wake(player, foe, sl, Math.round(SpindleTuning.SYMPHONY_FATES * share), strength)) what.add(LatentFates.words(id));
        else unsettle(player, foe, sl, strength, what);
        if (wounded && foe.isAlive()) {                         // last: it may be the end of it
            what.add("every wound it bears hurts again");
            hurtAgain(player, foe, strength, share);
        }
        return what;
    }

    /** What the wounded one suffers, before armour. A boss and a player have a most (hurtAgain). */
    static float woundDamage(LivingEntity foe, float strength) {
        return (SpindleTuning.SYMPHONY_DAMAGE + SpindleTuning.SYMPHONY_MISSING * Math.max(0, foe.getMaxHealth() - foe.getHealth())) * strength;
    }

    private static void hurtAgain(ServerPlayer player, LivingEntity foe, float strength, float share) {
        float damage = woundDamage(foe, strength);
        if (SpindleMusic.isGreat(foe)) {
            float most = foe.getMaxHealth() * share * (foe instanceof Player ? SpindleTuning.SYMPHONY_PLAYER_SHARE : SpindleTuning.SYMPHONY_BOSS_SHARE);
            DamageLimit.run(foe, most, () -> Spells.strike(player, foe, damage));
        } else Spells.strike(player, foe, damage);
    }

    /** The bad things on it last longer, and are a level stronger if the whole piece was played (a stronger Sequence may resist that). Returns how many. */
    static int worsen(ServerPlayer player, LivingEntity foe, float strength, boolean whole) {
        int worse = 0;
        for (MobEffectInstance effect : ailments(foe)) {
            int level = effect.getAmplifier();
            if (whole && level + 1 < SpindleTuning.SYMPHONY_LEVEL_MOST && foe.getRandom().nextFloat() < strength) level++;
            int ticks = Math.max(effect.getDuration(), Math.min(SpindleTuning.SYMPHONY_LONGEST, Math.round(effect.getDuration() * (1 + SpindleTuning.SYMPHONY_LONGER * strength))));
            if (foe.addEffect(new MobEffectInstance(effect.getEffect(), ticks, level, effect.isAmbient(), effect.isVisible(), effect.showIcon()), player)) worse++;
        }
        return worse;
    }

    /** Nothing of it is out of joint yet: ill luck, or its mind slips. Where neither takes hold, a heavy silence. */
    private static void unsettle(ServerPlayer player, LivingEntity foe, ServerLevel sl, float strength, List<String> what) {
        boolean madness = player.getRandom().nextBoolean() && somebodyNear(player, foe, sl);
        if (madness ? slips(player, foe, sl, strength) : unlucky(player, foe, strength)) what.add(madness ? "its mind slips" : "ill luck finds it");
        else if (madness ? unlucky(player, foe, strength) : slips(player, foe, sl, strength)) what.add(madness ? "ill luck finds it" : "its mind slips");
        else if (LatentFates.happen(LatentFates.SILENCE, player, foe, sl, strength)) what.add(LatentFates.words(LatentFates.SILENCE));
    }

    /** Someone it could turn on. */
    private static boolean somebodyNear(ServerPlayer player, LivingEntity foe, ServerLevel sl) {
        return Spells.enemiesAround(player, sl, foe.position(), LatentFates.NEIGHBOUR).stream().anyMatch(one -> one != foe);
    }

    /** Misfortune, and one mishap of it at once. */
    static boolean unlucky(ServerPlayer player, LivingEntity foe, float strength) {
        int levels = Math.max(1, Math.round(SpindleTuning.SYMPHONY_BAD_LUCK * strength));
        if (Misfortune.isImmune(foe) || Misfortune.add(foe, player, levels, SpindleTuning.SYMPHONY_BAD_LUCK_MOST, 400) <= 0) return false;
        Misfortune.trigger(foe, false);
        return true;
    }

    /** It turns on whatever is nearest; a player's blows go wide. */
    static boolean slips(ServerPlayer player, LivingEntity foe, ServerLevel sl, float strength) {
        if (!LatentFates.happen("mind", player, foe, sl, strength)) return false;
        EternalEdictBorrowed.sign(sl, foe, "mind");
        return true;
    }
}
