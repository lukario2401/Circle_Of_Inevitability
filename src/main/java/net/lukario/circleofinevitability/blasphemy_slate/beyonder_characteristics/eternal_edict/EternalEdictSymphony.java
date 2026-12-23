package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.LatentFates;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.LuckUse;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.lukario.circleofinevitability.status.Blind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Key 2 of the Eternal Edict Pathway, Fate Symphony (Musician, Sequence 8): music that makes what already waits in a
 * creature happen (combat/LatentFates), played in movements up to a crescendo (combat/Performance), gentle music for
 * friends, scores written ahead, and eyes closed to hear better.
 */
final class EternalEdictSymphony {

    static final int SYMPHONY_COST = 150;
    static final double RADIUS = 16;
    static final int[] MOVEMENTS = {20, 60, 100};
    static final int CRESCENDO = 140;
    static final float PLAYING_SLOW = 0.35f;
    static final float BROKEN_BY = 0.2f;                        // one blow for this share of max health
    static final float MOVEMENT_DAMAGE = 3, CRESCENDO_DAMAGE = 8;
    static final int CRESCENDO_FATES = 4;
    static final float LAST_CHORD = 0.5f;                       // of a crescendo
    static final String PLAYING = "blade_of_fate_symphony";

    static final int PHRASE_COST = 60;
    static final double PHRASE_RANGE = 20;
    static final float PHRASE_DAMAGE = 6;
    static final int PHRASE_FATES = 2;

    static final int GENTLE_COST = 90;
    static final double GENTLE_RADIUS = 12;
    static final float GENTLE_HEAL = 5;
    static final int GENTLE_LONGEST = 12000;                    // 10 minutes
    static final double GENTLE_FORTUNE = 3;                     // Fortune is brought up to this
    static final String LENGTHENED = "blade_of_fate_lengthened_";       // + the effect: until when it cannot be again

    static final int SCORE_COST = 100;
    static final int SCORE_TICKS = 60;
    static final double SCORE_STILL = 1;
    static final String WRITING = "blade_of_fate_score";
    private static final String SCORES = "blade_of_fate_scores";

    static final double HEARING = 32;
    static final float EYES_CLOSED = 1.3f;
    static final String DARK = "blade_of_fate_eyes_closed";

    private static final int RGB = EternalEdictFx.SILVER & 0xFFFFFF;

    /** Whose eyes are closed, and the world their cloth and darkness were last put on in. */
    private static final PlayerMap<ServerLevel> CLOSED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    static {
        Blind.addImmunity(EternalEdictSymphony::eyesClosed);
    }

    private EternalEdictSymphony() {}

    /** How strong this one's music is on that one. */
    static float strength(LivingEntity performer, LivingEntity target) {
        return ear(performer) * EternalEdict.growth(performer, EternalEdict.MUSICIAN) * EternalEdict.grip(performer, target);
    }

    private static float ear(LivingEntity performer) {
        return eyesClosed(performer) ? EYES_CLOSED : 1f;
    }

    // =========================
    // Fate Symphony
    // =========================

    static AbilityWheel.Result symphony(ServerPlayer player, ServerLevel sl) {
        if (isPlaying(player)) {
            endOnAChord(player, sl);
            return AbilityWheel.Result.FREE;
        }
        if (Performance.of(player) != null) return EternalEdict.refuse(player, "Your hands are busy.");
        boolean prepared = scores(player) > 0;
        if (!play(player, sl, prepared)) return EternalEdict.refuse(player, "You cannot play now.");
        if (prepared) setScores(player, scores(player) - 1);
        return AbilityWheel.Result.DONE;
    }

    static boolean isPlaying(ServerPlayer player) {
        return Performance.isPlaying(player, PLAYING);
    }

    /** The violin begins (any creature can play). Prepared: it opens with its crescendo. False when it cannot play now. */
    static boolean play(LivingEntity performer, ServerLevel sl, boolean prepared) {
        boolean begun = Performance.of(performer, PLAYING).stages(MOVEMENTS).finale(CRESCENDO).slow(PLAYING_SLOW).heavyBlow(BROKEN_BY)
                .onStage(movement -> movement(performer, sl, movement))
                .onFinale(() -> crescendo(performer, sl, 1f, false))
                .onEnd(end -> {
                    EternalEdictFx.musicEnds(sl, performer, end == Performance.End.BROKEN);
                    if (!(performer instanceof ServerPlayer player)) return;
                    HudTimer.hide(player, PLAYING);
                    if (end == Performance.End.BROKEN) say(player, "Your music is broken off.");
                })
                .start();
        if (!begun) return false;
        EternalEdictFx.musicStarts(sl, performer, CRESCENDO);
        if (performer instanceof ServerPlayer player) HudTimer.show(player, PLAYING, "Crescendo", CRESCENDO, RGB);
        if (prepared) crescendo(performer, sl, 1f, true);
        return true;
    }

    private static void movement(LivingEntity performer, ServerLevel sl, int movement) {
        EternalEdictFx.movement(sl, performer, movement, RADIUS);
        int woken = 0;
        for (LivingEntity target : Spells.enemiesAround(performer, sl, performer.position(), RADIUS))
            woken += touch(performer, target, sl, 1, MOVEMENT_DAMAGE, 1f).size();
        say(performer, switch (movement) {
            case 0 -> "First movement: ";
            case 1 -> "Second movement: ";
            default -> "Third movement: ";
        } + fates(woken));
    }

    /** Everything that waits in everyone near, at once. 'share' is how much of a crescendo it is. */
    static void crescendo(LivingEntity performer, ServerLevel sl, float share, boolean prepared) {
        EternalEdictFx.crescendo(sl, performer, RADIUS, prepared);
        int woken = 0;
        for (LivingEntity target : Spells.enemiesAround(performer, sl, performer.position(), RADIUS)) {
            woken += touch(performer, target, sl, Math.round(CRESCENDO_FATES * share), CRESCENDO_DAMAGE, share).size();
            if (share >= 1 && target.isAlive()) EternalEdict.gather(performer, target, 1);
        }
        say(performer, (share < 1 ? "Last chord: " : "Crescendo: ") + fates(woken));
    }

    private static void endOnAChord(ServerPlayer player, ServerLevel sl) {
        Performance playing = Performance.of(player);
        if (playing == null) return;
        boolean chord = playing.stagesDone() > 0;
        playing.stop();
        if (chord) crescendo(player, sl, LAST_CHORD, false);
    }

    /** The music reaches one creature: what waits in it happens, and the sound itself cuts. Returns what happened. */
    private static List<String> touch(LivingEntity performer, LivingEntity target, ServerLevel sl, int most, float damage, float share) {
        if (!target.isAlive()) return List.of();                // an earlier one's fate took it along
        float strength = strength(performer, target);
        List<String> woken = LatentFates.magnify(performer, target, sl, most, strength);
        for (String id : woken) EternalEdictFx.fateMagnified(sl, target, id);
        if (target.isAlive()) Spells.strike(performer, target, damage * share * strength);
        return woken;
    }

    private static String fates(int woken) {
        return woken == 0 ? "nobody hears it." : woken == 1 ? "one fate is called up." : woken + " fates are called up.";
    }

    // =========================
    // A Phrase for One
    // =========================

    static AbilityWheel.Result phrase(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, PHRASE_RANGE);
        if (target == null) return EternalEdict.refuse(player, "Look at the enemy you want to play for.");
        phraseFor(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    static List<String> phraseFor(LivingEntity performer, LivingEntity target, ServerLevel sl) {
        EternalEdictFx.phrase(sl, performer, target);
        List<String> woken = touch(performer, target, sl, PHRASE_FATES, PHRASE_DAMAGE, 1f);
        if (target.isAlive()) EternalEdict.gather(performer, target, 1);
        if (!woken.isEmpty())
            say(performer, target.getDisplayName().getString() + ": " + String.join(", ", woken.stream().map(LatentFates::words).toList()) + ".");
        return woken;
    }

    // =========================
    // Gentle Movement
    // =========================

    static AbilityWheel.Result gentle(ServerPlayer player, ServerLevel sl) {
        gentleFor(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void gentleFor(LivingEntity performer, ServerLevel sl) {
        List<LivingEntity> friends = Spells.alliesAround(performer, sl, performer.position(), GENTLE_RADIUS);
        friends.add(performer);
        float heal = GENTLE_HEAL * ear(performer) * EternalEdict.growth(performer, EternalEdict.MUSICIAN);
        for (LivingEntity one : friends) {
            Healing.apply(performer, one, heal);
            lengthen(one);
            LuckUse.atLeast(one, FortuneBars.Bar.FORTUNE, GENTLE_FORTUNE);
        }
        EternalEdictFx.gentle(sl, performer, friends);
        say(performer, friends.size() == 1 ? "You play for yourself." : "You play for " + (friends.size() - 1) + (friends.size() == 2 ? " friend." : " friends."));
    }

    /** The good things on it last twice as long. Each of them only once: playing again does not add to what was added. */
    static void lengthen(LivingEntity one) {
        for (MobEffectInstance effect : new ArrayList<>(one.getActiveEffects())) {
            if (!effect.getEffect().value().isBeneficial() || effect.isInfiniteDuration()) continue;
            int longer = Math.min(GENTLE_LONGEST, effect.getDuration() * 2);
            String key = LENGTHENED + BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
            if (longer <= effect.getDuration() || Timers.active(one, key)) continue;
            one.addEffect(new MobEffectInstance(effect.getEffect(), longer, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
            Timers.start(one, key, longer);
        }
    }

    // =========================
    // Prepare a Score
    // =========================

    static String scoreDescription(@Nullable ServerPlayer player) {
        return "Stand still for 3 seconds and write a score. Your next Fate Symphony uses it and opens with its crescendo. "
                + "You can hold 1, 2 from Sequence 6 and 3 from Sequence 4."
                + (player == null ? "" : " You hold " + scores(player) + " of " + mostScores(player) + " now.");
    }

    static int mostScores(Player player) {
        return Beyonder.hasSequence(player, EternalEdict.FATEBENDER) ? 3 : Beyonder.hasSequence(player, EternalEdict.MUTE) ? 2 : 1;
    }

    /** Scores in the sleeve. Kept through death and restarts. */
    static int scores(Player player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getIntOr(SCORES, 0);
    }

    static void setScores(Player player, int scores) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        kept.putInt(SCORES, Math.max(0, scores));
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    /** It is paid for when it is written: a spoiled sheet costs nothing (so the cast itself is free). */
    static AbilityWheel.Result prepareScore(ServerPlayer player, ServerLevel sl) {
        if (Performance.of(player) != null) return EternalEdict.refuse(player, "Your hands are busy.");
        if (scores(player) >= mostScores(player))
            return EternalEdict.refuse(player, "Your sleeve is full: play one of your scores first.");
        boolean begun = Performance.of(player, WRITING).finale(SCORE_TICKS).still(SCORE_STILL).heavyBlow(BROKEN_BY)
                .onFinale(() -> {
                    if (!Spells.paySpirituality(player, SCORE_COST)) return;
                    setScores(player, scores(player) + 1);
                    EternalEdictFx.scoreWritten(sl, player, scores(player));
                    say(player, "You hold " + scores(player) + " of " + mostScores(player) + " scores.");
                })
                .onEnd(end -> {
                    HudTimer.hide(player, WRITING);
                    if (end == Performance.End.BROKEN) say(player, "The ink runs: your score is spoiled.");
                })
                .start();
        if (!begun) return EternalEdict.refuse(player, "You cannot write now.");
        HudTimer.show(player, WRITING, "Writing a score", SCORE_TICKS, RGB);
        say(player, "Stand still while you write.");
        return AbilityWheel.Result.FREE;
    }

    // =========================
    // Close Your Eyes
    // =========================

    static AbilityWheel.Result closeYourEyes(ServerPlayer player, ServerLevel sl) {
        if (eyesClosed(player)) {
            openEyes(player);
            say(player, "You open your eyes.");
            return AbilityWheel.Result.FREE;
        }
        Blind.remove(player);
        cover(player, sl);
        hear(player, sl);
        say(player, "You close your eyes and listen.");
        return AbilityWheel.Result.DONE;
    }

    static boolean eyesClosed(LivingEntity who) {
        return CLOSED.has(who);
    }

    private static void cover(ServerPlayer player, ServerLevel sl) {
        CLOSED.put(player, sl);
        ScreenImages.showFullScreen(player, DARK, EternalEdictFx.SMALL + "eyes_closed", ScreenImages.FOREVER);
        EternalEdictFx.eyesClosed(sl, player, true);
    }

    static void openEyes(Player player) {
        if (CLOSED.remove(player) == null) return;
        ScreenImages.hide(player, DARK);
        if (player.level() instanceof ServerLevel sl) EternalEdictFx.eyesClosed(sl, player, false);
    }

    /** Every living body near shows through walls, the invisible and the hidden too. */
    private static void hear(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity one : Spells.livingAround(player, sl, player.position(), HEARING)) EntitySight.show(player, one, 25);
    }

    private static void eyesTick(ServerPlayer player, ServerLevel sl) {
        if (!eyesClosed(player)) return;
        if (CLOSED.get(player) != sl) cover(player, sl);        // another world: its cloth and darkness stayed behind
        if (player.hasEffect(MobEffects.BLINDNESS)) player.removeEffect(MobEffects.BLINDNESS);
        if (player.hasEffect(MobEffects.DARKNESS)) player.removeEffect(MobEffects.DARKNESS);
        if (player.tickCount % 10 == 0) hear(player, sl);
    }

    // =========================
    // Every tick, and the end
    // =========================

    private static void say(LivingEntity who, String words) {
        if (who instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal(words).withStyle(ChatFormatting.GRAY));
    }

    static void tick(ServerPlayer player, ServerLevel sl) {
        eyesTick(player, sl);
        EntitySight.tick(player);
    }

    /** True stops the blow. */
    static boolean attacked(LivingAttackEvent event) {
        return false;
    }

    static void hurt(LivingHurtEvent event) {}              // a heavy blow ends the music in Performance itself

    static void clearState(Player player) {
        Performance playing = Performance.of(player);
        if (playing != null && (playing.name().equals(PLAYING) || playing.name().equals(WRITING))) playing.stop();
        openEyes(player);
    }
}
