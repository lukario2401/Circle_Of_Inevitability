package net.lukario.circleofinevitability.combat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * Why a power will not go off, said once and kept on the action bar.
 *
 * The checks a power runs before it acts (the right form, not hidden, rested, free to move...) in one line each, in
 * the order written; the first that fails is the one said, and ok() is false:
 *
 *   if (!CastCheck.check(p).style(ChatFormatting.GRAY).fx(DoorKeyAbilitiesFx::refused)
 *           .form(keyForm(p), "Ambush Door needs the key in your hand.")
 *           .notHidden(hidden(p), "In the spirit world you touch nothing: step out first.")
 *           .rested(restLeft(p, REST_UNTIL), "The Ambush Door rests for %s s more.")   // %s: whole seconds left
 *           .canMove("Something holds you where you are: the door will not open.")
 *           .ok()) return false;
 *
 * A refusal found later (nothing to aim at, too poor...) is one line too:
 *
 *   if (target == null) return CastCheck.refuse(p, "Look at a creature to come out behind it.");
 *
 * Every refusal said through here is remembered for the cast going on (begin / explained), so the Uniqueness and a
 * stored artifact do not add their own "found nothing to act on" over it (UniquenessItem.castPower,
 * StoringArtifactItem): a power's own reason stays on screen. A power that returns false without saying why still
 * gets the generic line.
 *
 * Every argument is read when the line runs (Java), so keep them cheap and free of side effects; the lazy forms
 * (require(BooleanSupplier, Supplier)) are there for a costly one.
 */
public final class CastCheck {
    /** Players who were told why during the cast going on (begin clears, explained reads and clears). */
    private static final Set<UUID> REFUSED = new HashSet<>();

    private CastCheck() {}

    // =========================
    // The cast going on
    // =========================

    /** A cast of 'player' starts: forget any refusal said before it. */
    public static void begin(Player player) {
        REFUSED.remove(player.getUUID());
    }

    /** Whether the power cast since begin told 'player' itself why it did not go off. Reading it forgets it. */
    public static boolean explained(Player player) {
        return REFUSED.remove(player.getUUID());
    }

    // =========================
    // Refusing
    // =========================

    /** Tells 'player' why (on the action bar) and remembers it was said. Always false, so a power can return it. */
    public static boolean refuse(ServerPlayer player, Component why) {
        player.sendOverlayMessage(why);
        REFUSED.add(player.getUUID());
        return false;
    }

    /** refuse with plain words. */
    public static boolean refuse(ServerPlayer player, String why) {
        return refuse(player, Component.literal(why));
    }

    /** refuse with words in a style ("The scales already lean your way." in grey). */
    public static boolean refuse(ServerPlayer player, String why, ChatFormatting... style) {
        return refuse(player, Component.literal(why).withStyle(style));
    }

    /**
     * Refuses without a word: the power has already shown why in its own way (a Door half open, a flicker), and the
     * generic line would only cover it. Always false.
     */
    public static boolean refuseQuietly(Player player) {
        REFUSED.add(player.getUUID());
        return false;
    }

    // =========================
    // The checks before a cast
    // =========================

    /** The checks for a cast of 'player', run in the order written (see the class comment). */
    public static Check check(ServerPlayer player) {
        return new Check(player);
    }

    /** One power's checks. Nothing is said until ok() (or refused()). */
    public static final class Check {
        private final ServerPlayer player;
        private ChatFormatting[] style = new ChatFormatting[0];
        private Consumer<ServerPlayer> fx;
        private boolean failed, quiet;
        private Component why;
        private Boolean answer;

        private Check(ServerPlayer player) {
            this.player = player;
        }

        /** The style every refusal of this check is said in (none: as given). */
        public Check style(ChatFormatting... style) {
            this.style = style;
            return this;
        }

        /** What else a refusal of this check shows ('player' flickers, a barred door...), besides the words. */
        public Check fx(Consumer<ServerPlayer> fx) {
            this.fx = fx;
            return this;
        }

        /** Goes on only if 'ok'; otherwise 'why'. */
        public Check require(boolean ok, Component why) {
            if (!failed && !ok) fail(why);
            return this;
        }

        public Check require(boolean ok, String why) {
            if (!failed && !ok) fail(Component.literal(why));
            return this;
        }

        /** require, but 'ok' is asked (and 'why' made) only if every earlier check passed. */
        public Check require(BooleanSupplier ok, Supplier<Component> why) {
            if (!failed && !ok.getAsBoolean()) fail(why.get());
            return this;
        }

        /** Stops if 'bad'; otherwise goes on. */
        public Check unless(boolean bad, String why) {
            return require(!bad, why);
        }

        public Check unless(boolean bad, Component why) {
            return require(!bad, why);
        }

        /** The uniqueness (or the caster) is in the form this power needs. */
        public Check form(boolean inForm, String why) {
            return require(inForm, why);
        }

        public Check form(boolean inForm, Component why) {
            return require(inForm, why);
        }

        /** Not hidden away (the spirit world, a shadow...) where nothing they cast can reach out. */
        public Check notHidden(boolean hidden, String why) {
            return require(!hidden, why);
        }

        public Check notHidden(boolean hidden, Component why) {
            return require(!hidden, why);
        }

        /**
         * Rested: 'ticksLeft' of its own wait are left (0 or less: ready). 'format' has one %s, filled with the whole
         * seconds left, rounded up: "The Revolving Door turns again in %s s."
         */
        public Check rested(int ticksLeft, String format) {
            if (!failed && ticksLeft > 0) fail(Component.literal(String.format(format, seconds(ticksLeft))));
            return this;
        }

        /** Rested, with the refusal made from the ticks left (for a translated line or Cooldowns.seconds). */
        public Check rested(int ticksLeft, IntFunction<Component> why) {
            if (!failed && ticksLeft > 0) fail(why.apply(ticksLeft));
            return this;
        }

        /** Free to move: nothing roots them against being moved (Teleport.canGo). */
        public Check canMove(String why) {
            return require(() -> Teleport.canGo(player), () -> Component.literal(why));
        }

        public Check canMove(Component why) {
            return require(() -> Teleport.canGo(player), () -> why);
        }

        /** Goes on only if 'ok'; otherwise stops without a word (something else already shows why). */
        public Check quietly(boolean ok) {
            if (!failed && !ok) {
                failed = true;
                quiet = true;
            }
            return this;
        }

        private void fail(Component why) {
            failed = true;
            this.why = why;
        }

        /** True if every check passed. Otherwise the first refusal is said (once) and remembered, and it is false. */
        public boolean ok() {
            if (answer != null) return answer;
            answer = !failed;
            if (failed) {
                if (quiet) {
                    refuseQuietly(player);
                } else {
                    refuse(player, style.length == 0 ? why : why.copy().withStyle(style));
                    if (fx != null) fx.accept(player);
                }
            }
            return answer;
        }

        /** !ok(): "if (check....refused()) return false;" */
        public boolean refused() {
            return !ok();
        }

        /** The refusal that ok() says, or null if every check passed so far (tests, tooltips). Says nothing. */
        public Component why() {
            return failed && !quiet ? (style.length == 0 ? why : why.copy().withStyle(style)) : null;
        }
    }

    /** Whole seconds in 'ticks', rounded up: 1..20 ticks is 1 s. */
    public static int seconds(int ticks) {
        return (ticks + 19) / 20;
    }
}
