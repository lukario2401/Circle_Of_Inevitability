package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBlade;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Grand Symphony (part 7, unsealed): one press, and the Symphony plays by itself on every foe within 24 blocks while the bearer
 * walks. Four movements (GRAND_MOVEMENTS), each louder than the last, the fourth the crescendo: damage, and fates that wait in each
 * foe wake (combat/LatentFates). The woman who leads as a movement begins gives it her colour, so a piece can change
 * in the middle:
 *
 *   the Gatherer   a thread of each foe comes to the bearer, and friends and the bearer heal
 *   the Weaver     a random weave is laid on some of the foes (SpindleWeaves.random: three on one foe at most)
 *   the Judge      one blessing or ward of each foe is cut, and half of the movement goes past armour (never the last of a boss)
 *   nobody         it is only music
 *
 * Her work is counted by the parts that count it (threads, weaves, harm); nothing here calls Turning.worked. Her gift makes her colour stronger
 * round by round (Turning.gift).
 *
 * Pressed again it ends on a last chord, half of a crescendo, if a movement was heard. A blow for a quarter of the bearer's
 * health breaks it off, and so does a silence. It ends with the open eye in the hand: sealed, put away, dead, gone. The wait for the next one
 * begins when it is over, if anything of it was heard. Its first movement adds to the Fate Debt (DEBT_SYMPHONY).
 */
public final class GrandSymphony {
    static final String PLAYING = "fate_spindle_grand_symphony";
    private static final int LOOKS_EVERY = 5;

    private static final class Piece {
        final ServerPlayer player;
        final ServerLevel sl;
        /** It counts as cast: the wait begins (UniquePower.Chooser). */
        final Runnable done;
        final WhatHit.Use use;
        boolean heard;

        Piece(ServerPlayer player, ServerLevel sl, Runnable done) {
            this.player = player;
            this.sl = sl;
            this.done = done;
            this.use = SpindleMusic.use(player, "grand_symphony", "Grand Symphony");
        }
    }

    private static final PlayerMap<Piece> PIECES = PlayerMap.untilLogout();

    private GrandSymphony() {}

    // =========================
    // Playing
    // =========================

    /** R: it begins, or ends on a last chord. */
    static void press(ServerPlayer player, ServerLevel sl, Runnable done) {
        if (isPlaying(player)) lastChord(player);
        else play(player, sl, done);
    }

    static boolean isPlaying(ServerPlayer player) {
        return Performance.isPlaying(player, PLAYING);
    }

    /** It begins. False, with a word why, when it can't. done: runs when it is over and something of it was heard. */
    static boolean play(ServerPlayer player, ServerLevel sl, Runnable done) {
        String busy = SpindleMusic.handsBusy(player);
        if (busy != null) return SpindleMusic.refuse(player, busy);
        Piece piece = new Piece(player, sl, done);
        int[] all = SpindleTuning.GRAND_MOVEMENTS;
        int last = all.length - 1;
        int[] before = new int[last];
        System.arraycopy(all, 0, before, 0, last);
        boolean begun = WhatHit.during(piece.use, () -> Performance.of(player, PLAYING).stages(before).finale(all[last])
                .slow(SpindleTuning.GRAND_SLOW).heavyBlow(SpindleTuning.GRAND_BROKEN_BY)
                .onStage(movement -> movement(piece, movement, 1f))
                .onFinale(() -> movement(piece, last, 1f))
                .onEnd(end -> over(piece, end))
                .start());
        if (!begun) return SpindleMusic.refuse(player, "You cannot play now.");
        PIECES.put(player, piece);
        HudTimer.show(player, PLAYING, "Grand Symphony", all[last], SpindleMusic.SILVER);
        FateSpindleFx.grandBegins(player, SpindleTuning.GRAND_RADIUS);
        Later.repeat(sl, LOOKS_EVERY, all[last] + LOOKS_EVERY, tick -> follow(piece));
        return true;
    }

    /** Now and then: is the open spindle still in the hand. False when the piece is over. */
    private static boolean follow(Piece piece) {
        if (PIECES.get(piece.player) != piece) return false;
        if (goesOn(piece.player)) return true;
        stop(piece.player);
        return false;
    }

    private static boolean goesOn(ServerPlayer player) {
        return FateSpindle.awake(player) && FateSpindle.unsealed(player);
    }

    /** It ends without a last chord. Nothing happens when none plays. */
    static void stop(ServerPlayer player) {
        if (isPlaying(player)) Performance.of(player).stop();
    }

    /** Ended by its own player: half a crescendo, if a movement was heard before. */
    static void lastChord(ServerPlayer player) {
        Piece piece = PIECES.get(player);
        if (piece == null || !isPlaying(player)) return;
        if (piece.heard) WhatHit.during(piece.use, () -> movement(piece, SpindleTuning.GRAND_MOVEMENTS.length - 1, SpindleTuning.LAST_CHORD));
        stop(player);
    }

    private static void over(Piece piece, Performance.End how) {
        PIECES.remove(piece.player.getUUID(), piece);
        HudTimer.hide(piece.player, PLAYING);
        boolean broken = how == Performance.End.BROKEN;
        FateSpindleFx.grandEnds(piece.player, broken);
        if (broken) SpindleMusic.say(piece.player, "Your music is broken off.");
        if (piece.heard) piece.done.run();
    }

    // =========================
    // A movement
    // =========================

    /** One movement (0 to 3), or a 'share' of it. Who leads is asked anew for each. */
    private static void movement(Piece piece, int movement, float share) {
        ServerPlayer player = piece.player;
        if (!goesOn(player)) return;                            // sealed in this very tick: follow(...) ends it
        if (!piece.heard) FateDebt.add(player, SpindleTuning.DEBT_SYMPHONY);
        piece.heard = true;
        perform(player, piece.sl, movement, share, Turning.leads(player));
    }

    /** The movement itself. Returns how many foes heard it. */
    static int perform(ServerPlayer player, ServerLevel sl, int movement, float share, Turning.@Nullable Lady lady) {
        double radius = SpindleTuning.GRAND_RADIUS;
        boolean crescendo = movement == SpindleTuning.GRAND_MOVEMENTS.length - 1;
        int colour = lady == null ? -1 : lady.ordinal();
        if (crescendo) FateSpindleFx.grandCrescendo(player, radius, colour);
        else FateSpindleFx.grandMovement(player, movement + 1, radius, colour);
        float gift = Turning.gift(player);                      // before the first thread: that may turn it
        List<LivingEntity> foes = new ArrayList<>(SpindleFoes.near(player, radius));
        if (foes.size() > SpindleTuning.GRAND_FOES_MOST) foes = foes.subList(0, SpindleTuning.GRAND_FOES_MOST);
        for (LivingEntity foe : foes) if (foe.isAlive()) hears(player, foe, sl, movement, share, lady, gift);
        if (lady == Turning.Lady.GATHERER) heal(player, sl, SpindleTuning.GRAND_HEALS[movement] * share * gift);
        if (lady == Turning.Lady.WEAVER) weave(player, foes, Math.round(SpindleTuning.GRAND_WEAVES[movement] * share));
        SpindleMusic.say(player, (share < 1 ? "Last chord" : crescendo ? "Crescendo" : switch (movement) {
            case 0 -> "First movement";
            case 1 -> "Second movement";
            case 2 -> "Third movement";
            default -> "Movement " + (movement + 1);
        }) + (lady == null ? "" : ", " + SpindleMusic.lower(lady.title()) + " leads") + (foes.isEmpty() ? ": nobody hears it." : "."));
        return foes.size();
    }

    /** One foe hears it: threads and blessings first, for the music may be the end of it. */
    private static void hears(ServerPlayer player, LivingEntity foe, ServerLevel sl, int movement, float share, Turning.@Nullable Lady lady, float gift) {
        float strength = SpindleMusic.strength(player, foe) * share;
        if (lady == Turning.Lady.GATHERER) SpindleThreads.gather(player, foe, SpindleTuning.GRAND_THREADS[movement]);
        float resisted = Executions.resisted(player, foe);
        if (lady == Turning.Lady.JUDGE && player.getRandom().nextFloat() < resisted && EternalEdictBlade.cutBranch(foe)) FateSpindleFx.blessingsCut(foe, 1);
        SpindleMusic.wake(player, foe, sl, Math.round(SpindleTuning.GRAND_FATES[movement] * share), strength);
        if (!foe.isAlive()) return;
        float damage = SpindleTuning.GRAND_DAMAGE[movement] * strength;
        if (lady != Turning.Lady.JUDGE) {
            Spells.strike(player, foe, damage);
            return;
        }
        float past = damage * SpindleTuning.GRAND_PAST_ARMOUR;
        Spells.strike(player, foe, damage - past);
        // resisted already (strength), and Executions would resist it once more: what it is given makes up for that
        if (foe.isAlive()) Executions.stroke(player, foe, past * gift / FateSpindle.power(player) / resisted, SpindleTuning.GRAND_JUDGE_BOSS_SHARE);
    }

    private static void heal(ServerPlayer player, ServerLevel sl, float health) {
        List<LivingEntity> friends = Spells.alliesAround(player, sl, player.position(), SpindleTuning.GRAND_RADIUS);
        friends.removeIf(one -> !Spells.isFriend(player, one) || Support.blocked(player, one));          // (a hidden enemy is among them)
        friends.add(player);
        for (LivingEntity one : friends) Healing.apply(player, one, health);
    }

    /** A random weave on so many of them, whoever chance picks. One that holds nothing more gives its turn to the next. */
    private static int weave(ServerPlayer player, List<LivingEntity> foes, int most) {
        List<LivingEntity> among = new ArrayList<>(foes);
        for (int i = among.size() - 1; i > 0; i--) Collections.swap(among, i, player.getRandom().nextInt(i + 1));
        int laid = 0;
        for (LivingEntity foe : among) {
            if (laid >= most) break;
            if (foe.isAlive() && SpindleWeaves.random(player, foe) != null) laid++;
        }
        return laid;
    }
}
