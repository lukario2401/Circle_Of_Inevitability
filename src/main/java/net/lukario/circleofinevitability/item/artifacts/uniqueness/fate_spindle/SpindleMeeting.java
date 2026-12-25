package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBending;
import net.lukario.circleofinevitability.combat.Escapes;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fated Meeting (part 2, unsealed, in the hand): a foe that flees with the bearer's threads on it is brought back before them, for one
 * thread. It arrives on a safe spot where they look and is held there for MEETING_HELD ticks.
 *
 * WHO FLEES (combat/Escapes): it was within MEETING_CLOSE blocks in this fight, and now it is past MEETING_FAR and walking away, or fear
 * drives it off, or it has teleported away; up to MEETING_REACH blocks. Not one that still hunts them, one that fights from afar
 * by nature, or one that a blow or a law has thrown. And nobody flees from a bearer who is hidden (False Death) or out of the world
 * (Eternal Life): a foe that lost them is not called back to them.
 *
 * WHO COMES: an enemy (SpindleFoes.isFoe: never a friend, a pet or a servant) that a meeting can move (EternalEdictBending.canBeBrought:
 * no boss, nothing that is held) and that was not made to forget them (forgiven by The Last Edict). A mob of a stronger Sequence than
 * theirs may tear loose, a player always may (SequenceGap); then no thread is used, but the wait begins. The same mob at most every
 * MEETING_EVERY ticks, the same player every MEETING_EVERY_PLAYER, and one foe a second, the one with the most threads first.
 */
public final class SpindleMeeting implements UniquenessBoon {
    static final SpindleMeeting BOON = new SpindleMeeting();

    /** No room for it right now: looked for again after this long (ticks). */
    private static final int NO_ROOM = 60;
    private static final String HELD = "fate_spindle_meeting";

    private static final Escapes WATCH = new Escapes(SpindleTuning.MEETING_CLOSE, SpindleTuning.MEETING_FAR, SpindleTuning.MEETING_REACH);
    /** Until when each foe of each bearer is left alone. The eye can close and open again meanwhile. */
    private static final PlayerMap<Map<UUID, Long>> WAITS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private SpindleMeeting() {}

    @Override
    public int minLevel() {
        return FateSpindle.UNSEALED;
    }

    @Override
    public Component describe() {
        return Component.literal("Fated Meeting: a foe that flees from you with your threads on it is brought back before you, from up to " + Math.round(SpindleTuning.MEETING_REACH)
                + " blocks away, for 1 thread. The same one at most every " + SpindleTuning.MEETING_EVERY / 20 + " s. No boss comes, and a player or a stronger Sequence may tear loose. Only while you hold the spindle.");
    }

    @Override
    public void second(Wielder w) {
        look(w.player());
    }

    // =========================
    // Once a second
    // =========================

    /** Looks after everyone they hold threads of. Returns the foe that was brought back, or null. */
    static @Nullable LivingEntity look(ServerPlayer player) {
        if (!FateSpindle.awake(player) || !FateSpindle.unsealed(player) || !player.isAlive() || player.isSpectator() || isHidden(player)) {
            ended(player);
            return null;
        }
        List<LivingEntity> held = SpindleThreads.held(player);
        WATCH.keepOnly(player, held);
        LivingEntity first = null;
        for (LivingEntity foe : held)                                   // every one is looked at, or the next look could not tell how it moved
            if (WATCH.see(player, foe, isFighting(player, foe)) != Escapes.How.NO && first == null && canBring(player, foe)) first = foe;
        return first != null && bring(player, first, player.getRandom().nextDouble()) ? first : null;
    }

    /** Unseen, or on the way back to life: who walks off then has only lost them. */
    private static boolean isHidden(ServerPlayer player) {
        return EternalLife.isAway(player) || Unnoticed.isUnnoticed(player) || Concealment.isHidden(player);
    }

    /** In a fight with someone, or this one hunts them or is afraid of them. */
    private static boolean isFighting(ServerPlayer player, LivingEntity foe) {
        return SpindleFoes.inFight(player) || foe instanceof Mob mob && LoseTrack.isTargeting(mob, player) || Fear.sourceOf(foe) == player;
    }

    static boolean canBring(ServerPlayer player, LivingEntity foe) {
        return SpindleFoes.isFoe(player, foe) && Spells.canBeChosen(player, foe) && EternalEdictBending.canBeBrought(foe) && !Forgotten.isForgotten(foe, player)
                && !waits(player, foe);
    }

    /** How likely it comes: a mob always unless it is of a stronger Sequence, a player by the gap between them. */
    static double chance(ServerPlayer player, LivingEntity foe) {
        return SequenceGap.chance(foe instanceof Player ? SpindleTuning.MEETING_PLAYER : 1, SequenceGap.of(player, foe));
    }

    /** Fate brings it back, if 'roll' (0..1) is under its chance and there is room. */
    static boolean bring(ServerPlayer player, LivingEntity foe, double roll) {
        String name = foe.getDisplayName().getString();
        int every = foe instanceof Player ? SpindleTuning.MEETING_EVERY_PLAYER : SpindleTuning.MEETING_EVERY;
        if (roll >= chance(player, foe)) {
            leaveAlone(player, foe, every);
            SpindlePowers.say(player, name + " tears loose from your thread.");
            return false;
        }
        Vec3 from = foe.position(), to = EternalEdictBending.bring(foe, player);
        if (to == null) {
            leaveAlone(player, foe, NO_ROOM);
            return false;
        }
        SpindleThreads.spend(player, foe, 1);
        leaveAlone(player, foe, every);
        WATCH.forget(player, foe);                                      // it did not walk here
        Root.applyOwned(foe, HELD, Spells.holdLength(foe, SpindleTuning.MEETING_HELD), RootRestriction.MOVEMENT);
        if (foe instanceof Player) Spells.tell(foe, Component.literal("Fate brings you back to " + player.getDisplayName().getString() + "."));
        else Spells.faceNow(foe, player.getEyePosition());
        FateSpindleFx.fatedMeeting(player, foe, from, to);
        SpindlePowers.say(player, name + " was fated to meet you again.");
        return true;
    }

    // =========================
    // Waiting
    // =========================

    static boolean waits(ServerPlayer player, LivingEntity foe) {
        Map<UUID, Long> mine = WAITS.get(player);
        Long until = mine == null ? null : mine.get(foe.getUUID());
        return until != null && until > player.level().getGameTime();
    }

    private static void leaveAlone(ServerPlayer player, LivingEntity foe, int ticks) {
        long now = player.level().getGameTime();
        Map<UUID, Long> mine = WAITS.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        mine.values().removeIf(until -> until <= now);
        mine.put(foe.getUUID(), now + ticks);
    }

    /** The eye closed, or the spindle is out of the hand or gone: nobody is watched any more. */
    static void ended(ServerPlayer player) {
        WATCH.forget(player);
    }
}
