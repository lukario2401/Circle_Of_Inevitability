package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeedBans;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The Edicts (part 5), the heart of the unsealed Fate Spindle: the bearer writes a sentence, WHO + WHEN + THEN, and for a minute it is
 * law round them. "Whoever of my enemies jumps shall be struck by lightning."
 *
 *   String why = Edicts.write(player, new Edict(Edict.Who.ENEMIES, "jumps", "lightning"));    // null: it is law now
 *   Edicts.refusal(player, edict)                 // the same answer without writing it (null: they could)
 *   Edicts.whyNot(edict)                          // only whether there can be such a law at all; works on the client too
 *   Edicts.sentence(edict)                        // its words, for every Who, When and Then
 *   for (Edicts.Standing law : Edicts.standing(player)) ...      // id, slot, words, ticks left, breaches
 *   Edicts.strikeOut(player, law.id())            // the bearer takes one back
 *   Edicts.close(player)                          // all of them
 *   Edicts.cooldownLeft(player)                   // ticks until they can write again
 *
 * A new When is one line, once (EdictWhens shows them all): its words with "whoever ..." before them and with "when I ..." before them,
 * a tooltip, an icon under textures/gui/. Its id is the deed (combat/Deeds) that breaks the law; how one is kept from it is
 * combat/DeedBans' to know, so a deed of your own takes two lines more, Deeds.tell and DeedBans.add:
 *
 *   Edicts.addWhen(new When("prays", "prays", "pray", "At any altar.", "my_pathway/when_prays"));
 *
 * A new Then is one line too (EdictThens): what comes after "shall" ({their}: "their" or "my"; {do}: the When again), whether it is
 * harm, whether one can write it for oneself, and what happens:
 *
 *   Edicts.addThen(new Then("burn", "burn", "Fire for 5 seconds.", "my_pathway/then_burn", true, false, b -> {
 *       b.who.igniteForSeconds(5 * b.strength); return true; }));
 *
 * What a Then does is never a deed itself, for no law of anybody's (Deeds.quietly): two laws can't feed each other. Harm goes through
 * b.harm(amount), which knows friend from foe; lengths through b.length(ticks).
 *
 * To hear of it, once, in SpindleWiring: onWritten, onBroken (harm: a breach, and the how manieth of this creature's), onKept (a blessing
 * came true), onEnded (and why). Looks and sounds go through FateSpindleFx.
 *
 * Who is bound, who has heard it, what counts, and how it ends: EdictRules. The numbers: SpindleTuning, part 5. Server only, but for the
 * words, whens() and thens(). In memory only: a server that stops ends every law.
 */
public final class Edicts {

    // =========================
    // The two halves
    // =========================

    /** Whether this deed breaks the law, beyond being the deed it names. 'other': who else had a part in it. */
    @FunctionalInterface
    public interface Counts {
        boolean counts(ServerPlayer writer, LivingEntity who, @Nullable LivingEntity other);
    }

    /** What the law does. False when it could not take hold. (A breach is one all the same.) */
    @FunctionalInterface
    public interface Action {
        boolean happen(Breach breach);
    }

    /**
     * One "when". they: "strikes" (whoever strikes); i: "strike" (when I strike; shall not strike again); deed: the name combat/Deeds
     * tells it by, also what DeedBans keeps somebody from; counts: null, or what else must be so.
     */
    public record When(String id, String they, String i, String tip, String icon, String deed, @Nullable Counts counts) {
        public When(String id, String they, String i, String tip, String icon) {
            this(id, they, i, tip, icon, id, null);
        }

        /** This one can't do it for so many ticks. False when it can't be kept from it. */
        public boolean forbid(LivingEntity who, int ticks) { return DeedBans.forbid(who, deed, ticks); }
    }

    /**
     * One "then". words: what follows "shall"; harm: whoever makes it come true has broken the law (three times: the Judge), else it is a
     * blessing and nobody is punished; forMe: one can write it for oneself alone.
     */
    public record Then(String id, String words, String tip, String icon, boolean harm, boolean forMe, Action action) {}

    // (above everything that adds to them)
    private static final Map<String, When> WHENS = new LinkedHashMap<>();
    private static final Map<String, Then> THENS = new LinkedHashMap<>();

    static {
        EdictWhens.addAll();
        EdictThens.addAll();
    }

    private Edicts() {}

    /** Once. The same id again replaces the old one. */
    public static void addWhen(When when) { WHENS.put(when.id, when); }

    /** Once. The same id again replaces the old one. */
    public static void addThen(Then then) { THENS.put(then.id, then); }

    public static Collection<When> whens() { return Collections.unmodifiableCollection(WHENS.values()); }
    public static Collection<Then> thens() { return Collections.unmodifiableCollection(THENS.values()); }
    public static @Nullable When when(String id) { return WHENS.get(id); }
    public static @Nullable Then then(String id) { return THENS.get(id); }

    // =========================
    // Words
    // =========================

    private static final String[] NUMBERS = {"no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve"};

    /** "Whoever of my enemies jumps shall be thrown back." "When I strike, I shall be healed." Empty when a half is not known. */
    public static String sentence(Edict edict) {
        When when = when(edict.when());
        Then then = then(edict.then());
        if (when == null || then == null) return "";
        boolean me = edict.who() == Edict.Who.ME;
        String shall = then.words.replace("{their}", me ? "my" : "their").replace("{do}", when.i).replace("{seconds}", seconds(SpindleTuning.EDICT_BAN_TICKS));
        return switch (edict.who()) {
            case ENEMIES -> "Whoever of my enemies " + when.they + " shall " + shall + ".";
            case FRIENDS -> "Whoever of my friends " + when.they + " shall " + shall + ".";
            case EVERYONE -> "Whoever " + when.they + ", myself included, shall " + shall + ".";
            case ME -> "When I " + when.i + ", I shall " + shall + ".";
        };
    }

    private static String seconds(int ticks) {
        int seconds = Math.round(ticks / 20f);
        return (seconds < NUMBERS.length ? NUMBERS[seconds] : String.valueOf(seconds)) + (seconds == 1 ? " second" : " seconds");
    }

    /** Null when there can be such a law; else why not. Client and server. */
    public static @Nullable String whyNot(@Nullable Edict edict) {
        if (edict == null || edict.who() == null || when(edict.when()) == null) return "Fate does not know these words.";
        Then then = then(edict.then());
        if (then == null) return "Fate does not know these words.";
        if (edict.who() == Edict.Who.ME && !then.forMe) return "A law for yourself alone can only bless you.";
        return null;
    }

    // =========================
    // The laws of one bearer
    // =========================

    /**
     * A law that stands, as it is now. id: strikeOut wants it; slot: 0 to 2, its place among the three (FateSpindleFx.edictSpoken);
     * ticksLeft of ticks; breaches: how often anybody broke it (0 for a blessing).
     */
    public record Standing(int id, int slot, Edict edict, String words, int ticksLeft, int ticks, int breaches) {}

    /** Why a law stands no longer. */
    public enum End {
        /** Its minute is over. */
        TIME,
        /** The bearer took it back, or closed them all. */
        STRUCK_OUT,
        /** The same words were spoken again. */
        REPLACED,
        /** The bearer broke it three times. */
        UNMADE,
        /** Something that ends zones ended theirs. */
        TORN,
        SEALED, PUT_AWAY, DEATH, LOGOUT, DIMENSION, SERVER_STOPS
    }

    /**
     * Speaks it: from now on it is law, and it costs its Fate Debt (DEBT_LAW). The same words as one that stands replace that one. Null when
     * it is written, else why not, in a sentence for the bearer; then nothing was spent.
     */
    public static @Nullable String write(ServerPlayer player, Edict edict) { return EdictRules.write(player, edict); }

    /** Why they could not write this now; null when they could. */
    public static @Nullable String refusal(ServerPlayer player, Edict edict) { return EdictRules.refusal(player, edict); }

    /** Their laws that stand now, oldest first. */
    public static List<Standing> standing(ServerPlayer player) { return EdictRules.standing(player); }

    /** They take one of theirs back. False when it does not stand. */
    public static boolean strikeOut(ServerPlayer player, int id) { return EdictRules.strikeOut(player, id); }

    /** None of theirs stands any longer. */
    public static void close(ServerPlayer player) { EdictRules.close(player, End.STRUCK_OUT); }

    /** Ticks until they can write again, 0 when they can. */
    public static int cooldownLeft(ServerPlayer player) { return EdictRules.cooldownLeft(player); }

    /**
     * This one did what the law forbids, for a When that no deed tells: the law answers at the end of this tick. False when that does
     * not count: it has not heard the law, is out of its reach, or only just broke it.
     */
    public static boolean broken(ServerPlayer writer, int id, LivingEntity breaker, @Nullable LivingEntity other) {
        return EdictRules.broken(writer, id, breaker, other);
    }

    // =========================
    // Hearing of it
    // =========================

    @FunctionalInterface
    public interface WrittenListener {
        void written(ServerPlayer writer, Standing law);
    }

    /** times: how often this breaker has broken this law now (the third brings the Judge, and the count starts over). */
    @FunctionalInterface
    public interface BrokenListener {
        void broken(ServerPlayer writer, Edict edict, LivingEntity breaker, int times);
    }

    @FunctionalInterface
    public interface KeptListener {
        void kept(ServerPlayer writer, Edict edict, LivingEntity blessed);
    }

    /** law: as it was when it ended. */
    @FunctionalInterface
    public interface EndedListener {
        void ended(ServerPlayer writer, Standing law, End why);
    }

    private static final List<WrittenListener> WRITTEN = new CopyOnWriteArrayList<>();
    private static final List<BrokenListener> BROKEN = new CopyOnWriteArrayList<>();
    private static final List<KeptListener> KEPT = new CopyOnWriteArrayList<>();
    private static final List<EndedListener> ENDED = new CopyOnWriteArrayList<>();

    /** Told each time a law is spoken. Add it once, in SpindleWiring. */
    public static void onWritten(WrittenListener listener) { WRITTEN.add(listener); }

    /** Told each time someone breaks one, after the law answered. */
    public static void onBroken(BrokenListener listener) { BROKEN.add(listener); }

    /** Told each time one that blesses came true. */
    public static void onKept(KeptListener listener) { KEPT.add(listener); }

    /** Told once for each law that stands no longer. */
    public static void onEnded(EndedListener listener) { ENDED.add(listener); }

    static void tellWritten(ServerPlayer writer, Standing law) { tell(WRITTEN, listener -> listener.written(writer, law)); }
    static void tellBroken(ServerPlayer writer, Edict edict, LivingEntity breaker, int times) { tell(BROKEN, listener -> listener.broken(writer, edict, breaker, times)); }
    static void tellKept(ServerPlayer writer, Edict edict, LivingEntity blessed) { tell(KEPT, listener -> listener.kept(writer, edict, blessed)); }
    static void tellEnded(ServerPlayer writer, Standing law, End why) { tell(ENDED, listener -> listener.ended(writer, law, why)); }

    private static <T> void tell(List<T> listeners, Consumer<T> news) {
        for (T listener : listeners) {
            try {
                news.accept(listener);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Fate Spindle: a part failed on the news of an Edict", e);
            }
        }
    }

    // =========================
    // The price
    // =========================

    /** Unsealed price 1: its line in the tooltip, and whether it acts on them now (whoever is spared the prices is not bound by their own harm). */
    static final class BindsWriter implements UniquenessDrawback {
        private BindsWriter() {}

        @Override public int minLevel() { return FateSpindle.UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("The law binds its writer: an Edict for everyone holds for you too, and breaking your own costs you "
                    + Math.round(SpindleTuning.EDICT_OWN_PRICE * 100) + "% of your health besides. The third time it comes undone.");
        }
    }

    static final BindsWriter PRICE = new BindsWriter();
}
