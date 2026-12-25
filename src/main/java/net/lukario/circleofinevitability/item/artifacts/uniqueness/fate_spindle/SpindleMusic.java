package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictBorrowed;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLoom;
import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.LatentFates;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.KeyHold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Music and bending (part 7): what FateSymphony, GrandSymphony, SpindleWords, Fatebender and SpindleFutures have in common, and
 * where they are joined to the spindle. docs/FATE_SPINDLE_MUSIC.md says what each of them does.
 */
public final class SpindleMusic {

    static final int SILVER = 0xD8E2EE;

    /** What a press casts that is only the keyboard repeating a held R: nothing, and without a word. */
    private static final UniquePower HELD = UniquePower.of(SpindlePowers.key("held"), "R held", FateSpindle.ICON, 9, 0,
            "One press casts once, however long it is held.", (player, sl) -> CastCheck.refuseQuietly(player));

    private SpindleMusic() {}

    /** Once, from SpindleWiring. */
    static void connect(Uniqueness spindle) {
        // R held for half a second sends press after press. For the spindle that is one press: otherwise holding it for the
        // Symphony would end in "recovers in 15 s", and a second press that ends or takes something back would come by itself.
        spindle.redirect((player, power) -> KeyHold.repeats(player) ? HELD : power);
        spindle.guard((player, power) -> SpindleWords.refusal(player));
        spindle.whenLocked(SpindleWords::refusal);
        KeyHold.onRelease((player, ticks) -> FateSymphony.letGo(player));
        FateSpindle.onEnd((player, why) -> {
            if (why != FateSpindle.End.SEALED) FateSymphony.stop(player);
            GrandSymphony.stop(player);
            SpindleFutures.end(player);
            if (why == FateSpindle.End.DEATH) SpindleWords.died(player);
        });
    }

    /** What R casts of this part. Once, from SpindlePowers. */
    static void powers() {
        SpindlePowers.sealedChoice("fate_symphony", "Fate Symphony", 8, SpindleTuning.SYMPHONY_EVERY_SECONDS, "Look at a creature and hold R for "
                + SpindleTuning.SYMPHONY_TICKS / 20 + " s: its own fate is played back at it, in two phrases and an end. The wounded (below " + percent(SpindleTuning.SYMPHONY_WOUNDED)
                + ") lose " + Math.round(SpindleTuning.SYMPHONY_DAMAGE) + " and " + percent(SpindleTuning.SYMPHONY_MISSING) + " of the health they miss (a boss "
                + percent(SpindleTuning.SYMPHONY_BOSS_SHARE) + " of its health at most). What ails it grows a level worse and lasts longer. Where there is nothing of either, ill luck finds it or its mind slips."
                + " You gather a thread. Let go early and only a last chord is left; a heavy blow breaks it off.", FateSymphony::press);
        SpindlePowers.sealed("words_of_fate", "Words of Fate", 6, 0, "Tell the creature you look at (" + Math.round(SpindleTuning.WORDS_RANGE) + " blocks) how it ends: it freezes in fear for "
                + SpindleTuning.WORDS_HOLD / 20 + " s, less if it is a boss, a player or of a stronger Sequence. Then you are silent for " + SpindleTuning.WORDS_SILENCE / 20
                + " s: neither the spindle nor any ability answers you.", SpindleWords::cast);
        SpindlePowers.sealed("fatebender", "Fatebender", 4, SpindleTuning.BENDER_EVERY_SECONDS, "Change fates with the creature you look at (" + Math.round(SpindleTuning.BENDER_RANGE)
                + " blocks): the share of health each of you has left, and every effect on you, good and bad. A boss or a player wins or loses " + percent(SpindleTuning.BENDER_GREAT_SHARE)
                + " of its health at most, and nobody dies of it. Then it costs you health, and Fate Debt.", Fatebender::cast);
        SpindlePowers.unsealedChoice("grand_symphony", "Grand Symphony", 8, SpindleTuning.GRAND_EVERY_SECONDS, "The Symphony plays by itself for " + SpindleTuning.GRAND_MOVEMENTS[SpindleTuning.GRAND_MOVEMENTS.length - 1] / 20
                + " s on every foe within " + Math.round(SpindleTuning.GRAND_RADIUS) + " blocks while you walk: four movements, each louder, the last a crescendo. The woman who leads colours each of them: the Gatherer takes threads and heals your side,"
                + " the Weaver lays weaves, the Judge cuts blessings and goes past armour. Press again to end on a last chord.", GrandSymphony::press);
        SpindlePowers.unsealedChoice("new_fate", "New Fate", 2, SpindleTuning.NEW_FATE_EVERY_SECONDS, "Three futures lie open to you. Choose one, with its gift and its price, and live it for "
                + SpindleTuning.NEW_FATE_TICKS / 1200 + " minutes, or until the eye closes. Closing the list costs nothing.", SpindleFutures::open);
    }

    // =========================
    // How strong
    // =========================

    /** How strong this bearer's music is on that foe: the spindle, the threads held of it, and what a stronger Sequence resists. */
    static float strength(ServerPlayer player, LivingEntity foe) {
        return FateSpindle.power(player) * Executions.resisted(player, foe) * (1 + SpindleTuning.MUSIC_PER_THREAD * SpindleThreads.count(player, foe));
    }

    /** Up to 'most' of the fates that wait in the foe wake, each with its sign over it. Never "silence": where nothing waits, nothing wakes. */
    static List<String> wake(ServerPlayer player, LivingEntity foe, ServerLevel sl, int most, float strength) {
        if (!foe.isAlive() || foe.level() != sl || LatentFates.waiting(foe, sl).getFirst().id().equals(LatentFates.SILENCE)) return List.of();
        List<String> woken = LatentFates.magnify(player, foe, sl, most, strength);
        for (String id : woken) EternalEdictBorrowed.sign(sl, foe, id);
        return woken;
    }

    /** A power without a blow was used on it: with a foe that is a fight too. */
    static void fights(ServerPlayer player, LivingEntity one) {
        if (SpindleFoes.isFoe(player, one)) SpindleFoes.fought(player);
    }

    /** What runs inside is one use of this ability of the spindle: whoever asks WhatHit, or wards off a use, sees it as that. */
    static <T> T as(ServerPlayer player, String id, String name, Supplier<T> action) {
        return WhatHit.during(use(player, id, name), action);
    }

    static WhatHit.Use use(ServerPlayer player, String id, String name) {
        return WhatHit.cast(player, "cast/" + SpindlePowers.key(id), name);
    }

    /** A boss or a player: nothing here takes more than a share of their health. A boss whose full health was cut down is one still. */
    static boolean isGreat(LivingEntity one) {
        return one instanceof Player || Executions.isBoss(one);
    }

    // =========================
    // Words
    // =========================

    /** Says why it does not go off. Always false. */
    static boolean refuse(ServerPlayer player, String why) {
        FateSpindleFx.fails(player);
        return CastCheck.refuse(player, why);
    }

    static void say(ServerPlayer player, String text) {
        player.sendOverlayMessage(Component.literal(text).withStyle(ChatFormatting.GRAY));
    }

    /** They can't play now: another piece is being played, or something holds their hands. Null when they can. */
    static @Nullable String handsBusy(ServerPlayer player) {
        return Performance.of(player) != null ? "Your hands are busy with another piece." : null;
    }

    static String name(LivingEntity one) {
        return EternalEdictLoom.nameOf(one);
    }

    static String capital(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    static String lower(String text) {
        return text.isEmpty() ? text : Character.toLowerCase(text.charAt(0)) + text.substring(1);
    }

    static String percent(float share) {
        return Math.round(share * 100) + "%";
    }
}
