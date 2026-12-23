package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.Command;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.DoubleSupplier;

/**
 * The Words of Order of the Mist Sphere (Chaos Mist round 2, part C; luka, 2026-12-21: "abilities that hold aspects
 * of ... Words of Order"). The Broker speaks and the Hand of Order's words bind: every Word is a passive or a trigger,
 * nothing new on a key. Each one is spoken at someone, and how it lands is a combat/Command judged by the Sequence gap
 * (SequenceGap.of): a target of a lower Sequence than you obeys almost always and in full; one of your own Sequence
 * sometimes strains against it (half as strong, half as long) or defies it; one above you defies it more and more.
 * What an obeyed Word does is also scaled by SequenceGap.scale(gap) and by ChaosMist.power (half while carried).
 *
 *   Halt!          WordHalt      3+ mobs hunting you within 5 blocks: those who heed are held still
 *   Silence!       WordSilence   a Beyonder about to cast at you: the cast is refused and its powers locked
 *   Exile!         WordExile     the same foe strikes you 3 times within 6 s: it is thrown far away
 *   Guilty!        WordGuilty    a foe reaches the most guilt it can carry toward you: the Verdict falls on it
 *   Edict of Peace WordEdict     a blow takes you under half health (25 Gray): No Raised Hand, No Passage round you
 *   Release!       WordRelease   an enemy's root or silence holds you: you speak yourself free
 *   Broken Word    BrokenWordDrawback (downside): break a deal and every Word falls silent for a minute
 *
 * Every Word that lands pays a little Gray (WORDS_GRAY_PER_HEEDED, x rate). Bosses defy more (WORDS_BOSS_DEFY_ADD).
 * A mob you have a deal with is never spoken at (Contracts.isBound). Every number is in ChaosMistTuning (WORDS_*,
 * HALT_*, SILENCE_*, EXILE_*, GUILTY_*, EDICT_*, RELEASE_*, BROKEN_WORD_*); docs/CHAOS_MIST_TUNING.md lists them.
 *
 * Joined by connect() from ChaosMistWiring (part C's section). The boon WordsOfOrderBoon carries the tooltip and the
 * per-second / per-hit triggers (Halt, Exile, Release); the others are listeners (Silence: a MobCasting blocker,
 * Guilty: Guilt.onChange, Edict: HealthDrop, Broken Word: Contracts.onBroken).
 */
public final class WordsOfOrder {

    private WordsOfOrder() {}

    /** The Words, for listeners, the HUD line and tests. */
    public enum Word {
        HALT("Halt!"), SILENCE("Silence!"), EXILE("Exile!"), GUILTY("Guilty!"), EDICT("Edict of Peace"), RELEASE("Release!");

        public final String spoken;

        Word(String spoken) {
            this.spoken = spoken;
        }

        /** Its cooldown key in the sphere's saved state. */
        String key() {
            return "words_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Told when a Word was spoken: 'heard' is how 'target' took it (for the player themselves: Release). */
    @FunctionalInterface
    public interface Listener {
        void spoken(ServerPlayer player, Word word, LivingEntity target, Command.Heard heard);
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    /** Once, in a static block or ChaosMistWiring. */
    public static void onSpoken(Listener listener) {
        LISTENERS.add(listener);
    }

    /** Test seams. */
    public static final class Hooks {
        private Hooks() {}

        /** The roll a Word is judged by, in [0, 1). A test sets it to 0.99 (everyone obeys) or 0 (everyone defies). */
        public static DoubleSupplier roll = () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble();
    }

    // =========================
    // Joining
    // =========================

    private static boolean connected;

    /** Puts every listener in place. Safe to call more than once. From ChaosMistWiring. */
    public static synchronized void connect() {
        if (connected) return;
        connected = true;
        WordSilence.connect();
        WordGuilty.connect();
        WordEdict.connect();
        BrokenWordDrawback.connect();
    }

    // =========================
    // How a Word lands
    // =========================

    /** The odds every Word is judged by, from ChaosMistTuning (read fresh, so a test can change them). */
    public static Command.Odds odds(@Nullable LivingEntity target) {
        double add = target != null && Contracts.isBoss(target) ? ChaosMistTuning.WORDS_BOSS_DEFY_ADD : 0;
        return Command.Odds.of(ChaosMistTuning.WORDS_DEFY_BASE + add, ChaosMistTuning.WORDS_DEFY_PER_SEQUENCE,
                ChaosMistTuning.WORDS_DEFY_MIN, ChaosMistTuning.WORDS_DEFY_MAX);
    }

    /** The Sequence gap between the player and the target (> 0: the player is the stronger, lower-numbered Sequence). */
    public static int gap(ServerPlayer player, LivingEntity target) {
        return SequenceGap.of(player, target);
    }

    /** What an obeyed Word does at this gap for this player: the gap's scale times the sphere's power. */
    public static double strength(ServerPlayer player, int gap) {
        return SequenceGap.scale(gap) * ChaosMist.power(player);
    }

    /** Judges one Word spoken by 'player' at 'target' (rolls Hooks.roll). */
    public static Command.Heard hear(ServerPlayer player, LivingEntity target) {
        int gap = gap(player, target);
        return Command.give(gap, strength(player, gap), odds(target), Hooks.roll.getAsDouble());
    }

    /** As hear, at a gap worked out by the caller (Release: the strongest enemy near). */
    public static Command.Heard hear(ServerPlayer player, int gap, @Nullable LivingEntity target) {
        return Command.give(gap, strength(player, gap), odds(target), Hooks.roll.getAsDouble());
    }

    /** Tells the listeners, pays the Gray for a Word that landed. */
    static void spoken(ServerPlayer player, Word word, LivingEntity target, Command.Heard heard) {
        if (heard.heeds() && target != player) GrayBar.add(player, ChaosMistTuning.WORDS_GRAY_PER_HEEDED);
        for (Listener listener : LISTENERS) listener.spoken(player, word, target, heard);
    }

    /** A target the Words may be spoken at: alive, an enemy of the player, not one they have a deal with. */
    static boolean speakable(ServerPlayer player, @Nullable LivingEntity target) {
        return target != null && target != player && target.isAlive() && target.level() == player.level()
                && Spells.isEnemy(player, target) && !Contracts.isBound(player, target);
    }

    /** True when the player can speak at all now: the sphere is on them and the Broken Word is not on them. */
    public static boolean canSpeak(@Nullable ServerPlayer player) {
        return player != null && player.isAlive() && ChaosMist.carries(player) && !BrokenWordDrawback.silenced(player);
    }

    /** Says what happened over the hotbar: "Halt! The zombie defies it." */
    static void tell(ServerPlayer player, Word word, LivingEntity target, Command.Heard heard) {
        ChaosMistKeys.say(player, word.spoken + " " + target.getDisplayName().getString() + " " + heard.words() + ".");
    }

    /** The look for one who defied a Word: the red seal of a refusal over it. */
    static void defiedFx(ServerLevel sl, LivingEntity target) {
        JusticiarPathwayFx.refused(sl, target);
    }

    // =========================
    // Cooldowns (kept in the sphere's saved state, so they survive relog)
    // =========================

    static CompoundTag state(ServerPlayer player) {
        return SealedArtifactItem.state(player, ChaosMist.ID);
    }

    /** True when the Word is ready for this player now. */
    public static boolean ready(ServerPlayer player, Word word) {
        return player.level().getGameTime() >= state(player).getLongOr(word.key(), 0L);
    }

    /** Ticks before the Word is ready again (0: ready). */
    public static int cooldownLeft(ServerPlayer player, Word word) {
        return (int) Math.max(0L, state(player).getLongOr(word.key(), 0L) - player.level().getGameTime());
    }

    /** Starts the Word's wait: 'seconds' held, longer while carried (divided by the power, at least a quarter). */
    static void cooldown(ServerPlayer player, Word word, double seconds) {
        double power = Math.max(.25, ChaosMist.power(player));
        state(player).putLong(word.key(), player.level().getGameTime() + Math.round(seconds * 20 / power));
    }

    /** Every Word ready at once (tests, a fair start). */
    public static void refresh(ServerPlayer player) {
        CompoundTag state = state(player);
        for (Word word : Word.values()) state.remove(word.key());
    }
}
