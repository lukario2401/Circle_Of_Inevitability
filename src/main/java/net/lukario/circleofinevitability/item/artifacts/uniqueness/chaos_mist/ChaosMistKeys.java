package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.KeyTaps;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Everything on R (luka: no new keys), routed for the Mist Sphere. The Uniqueness framework sends R here through the
 * sphere's one power (ChaosMist.BROKER) and sneak + R through its picker; R reaches it from anywhere on you.
 *
 *   tap R          inside your own Vortex web: blink where you look in it (Hooks.blink, part 6)
 *                  else, looking at a mob with an item in your other hand: Under the Table (Hooks.underTheTable, part 2)
 *   double-tap R   looking at a mob: broker (Hooks.broker, part 8): the first double tap marks mob A, a second on mob B
 *                  within 5 s sets them on each other
 *   sneak + R      an enemy within ChaosMistTuning.VORTEX_SNEAK_RANGE (24): weave the Vortex (Hooks.vortex, part 6)
 *                  none: open the Gray Ledger (Hooks.openLedger, part 7)
 *   chooser        with several Uniquenesses on you, sneak + R opens the "which one does R use?" chooser
 *                  (UniquenessKey); clicking the Mist Sphere there opens the Ledger (fromChooser), never the Vortex
 *
 * A single tap waits KeyTaps' window (0.4 s) for a second one, so a double tap never also makes an offer. The sphere's
 * power reports nothing to the framework (no cooldown, no cast effects there); each action that goes off calls
 * done(player) for the shared puff of mist and chime. Every hook says what happened itself (overlay line) when it
 * refuses; the defaults only say which part is missing, so the core works alone.
 */
public final class ChaosMistKeys {

    /** The KeyTaps key of R. */
    public static final String R = "chaos_mist_r";

    /** Under the Table: 'player' offers 'stack' (from their other hand) to 'mob'. True when an offer was made. */
    @FunctionalInterface
    public interface Offer {
        boolean offer(ServerPlayer player, LivingEntity mob, ItemStack stack);
    }

    /** The parts' hooks, set in ChaosMistWiring. Defaults do nothing (and say so), so the core works alone. */
    public static final class Hooks {
        /** Tap R on a mob with an item in the other hand (part 2: Contracts.offer). */
        public static Offer underTheTable = (player, mob, stack) -> missing(player, "Under the Table");
        /** True while 'player' is inside their own Vortex web, so tap R blinks (part 6). */
        public static Predicate<ServerPlayer> inVortex = player -> false;
        /** Tap R inside the Vortex: blink where you look inside the web (part 6). True if it went off. */
        public static Predicate<ServerPlayer> blink = player -> missing(player, "the Vortex blink");
        /** Double-tap R on 'mob': pick it as A, or as B to start the brokered fight (part 8). True if something happened. */
        public static BiPredicate<ServerPlayer, LivingEntity> broker = (player, mob) -> missing(player, "brokering");
        /** Double-tap R looking at nothing (part 8 may drop a half-made pick). True if something happened. */
        public static Predicate<ServerPlayer> brokerNothing = player -> false;
        /** Sneak + R with an enemy near: weave the Vortex (part 6). True if it went off. */
        public static Predicate<ServerPlayer> vortex = player -> missing(player, "Weave the Vortex");
        /** Sneak + R with no enemy near, or the sphere picked in the chooser: open the Gray Ledger (part 7). */
        public static Consumer<ServerPlayer> openLedger = ChaosMistKeys::ledgerLine;
        /**
         * Who counts as an enemy for sneak + R (Vortex or Ledger). Default: Spells.isFoe (monsters, mobs hunting you,
         * players not on your team). Part 4 may widen it to guilty mobs, part 2 narrow it by truces.
         */
        public static BiPredicate<ServerPlayer, LivingEntity> isEnemy = Spells::isFoe;
        /** Which creatures R aims at (Under the Table, brokering). Default: any mob, never a player. */
        public static BiPredicate<ServerPlayer, LivingEntity> aimable = (player, e) -> e instanceof Mob;

        private Hooks() {}
    }

    private ChaosMistKeys() {}

    // =========================
    // R
    // =========================

    /** R (not sneaking), from the sphere's power. Always false to the framework: the actions report for themselves. */
    public static boolean pressR(ServerPlayer player, ServerLevel level) {
        if (!ChaosMist.carries(player)) return false;
        KeyTaps.tap(player, R, Math.max(1, ChaosMistTuning.DOUBLE_TAP_TICKS), () -> tap(player), () -> doubleTap(player));
        return false;
    }

    /** One tap of R (after the double-tap window passed). Public for tests. */
    public static boolean tap(ServerPlayer player) {
        if (!ChaosMist.carries(player) || !(player.level() instanceof ServerLevel level)) return false;
        if (Hooks.inVortex.test(player)) return report(player, Hooks.blink.test(player));
        LivingEntity mob = aimed(player, level, ChaosMistTuning.UNDER_THE_TABLE_RANGE);
        if (mob == null) {
            say(player, "Look at a creature to deal with it under the table.");
            return false;
        }
        ItemStack stack = ChaosMist.offered(player);
        if (stack.isEmpty()) {
            say(player, "Hold something in your other hand to offer it.");
            return false;
        }
        return report(player, Hooks.underTheTable.offer(player, mob, stack));
    }

    /** A double tap of R. Public for tests. */
    public static boolean doubleTap(ServerPlayer player) {
        if (!ChaosMist.carries(player) || !(player.level() instanceof ServerLevel level)) return false;
        LivingEntity mob = aimed(player, level, ChaosMistTuning.BROKER_RANGE);
        if (mob == null) {
            if (Hooks.brokerNothing.test(player)) return report(player, true);
            say(player, "Look at a creature to broker a deal between it and another.");
            return false;
        }
        return report(player, Hooks.broker.test(player, mob));
    }

    // =========================
    // Sneak + R
    // =========================

    /** Sneak + R (the sphere's picker): the Vortex if an enemy is near, else the Ledger. */
    public static void sneakR(ServerPlayer player, ItemStack stack) {
        if (!ChaosMist.carries(player)) return;
        KeyTaps.cancel(player);                                       // a waiting tap of R never goes off after this
        if (enemyNear(player)) report(player, Hooks.vortex.test(player));
        else Hooks.openLedger.accept(player);
    }

    /** The sphere was clicked in the multi-Uniqueness chooser: the Ledger, never the Vortex. */
    public static void fromChooser(ServerPlayer player, ItemStack stack) {
        if (ChaosMist.carries(player)) Hooks.openLedger.accept(player);
    }

    /** True when an enemy (Hooks.isEnemy) stands within ChaosMistTuning.VORTEX_SNEAK_RANGE. */
    public static boolean enemyNear(ServerPlayer player) {
        return !enemies(player, ChaosMistTuning.VORTEX_SNEAK_RANGE).isEmpty();
    }

    /** Every live enemy (Hooks.isEnemy) within 'range' blocks of the player. */
    public static List<LivingEntity> enemies(ServerPlayer player, double range) {
        if (!(player.level() instanceof ServerLevel level)) return List.of();
        double r2 = range * range;
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(player.position(), player.position()).inflate(range),
                e -> e != player && e.isAlive() && !e.isSpectator() && e.distanceToSqr(player) <= r2 && Hooks.isEnemy.test(player, e));
    }

    // =========================
    // Shared bits
    // =========================

    /** The creature R aims at within 'range' (Hooks.aimable, line of sight), or null. */
    public static @Nullable LivingEntity aimed(ServerPlayer player, ServerLevel level, double range) {
        return Spells.aimLiving(player, level, range, false, e -> Hooks.aimable.test(player, e));
    }

    /** An action went off: the shared puff of mist and chime at the sphere (ChaosMist's cast effects). */
    public static void done(ServerPlayer player) {
        if (player.level() instanceof ServerLevel level) ChaosMist.UNIQUENESS.effects().cast(level, player, ChaosMist.BROKER);
    }

    /** A line over the hotbar, the sphere's name first. */
    public static void say(ServerPlayer player, String text) {
        player.sendOverlayMessage(Component.literal(ChaosMist.NAME + ": " + text));
    }

    private static boolean report(ServerPlayer player, boolean wentOff) {
        if (wentOff) done(player);
        return wentOff;
    }

    /** What a hook says while its part is not joined yet. */
    private static boolean missing(ServerPlayer player, String what) {
        say(player, what + " is not woven into the sphere yet.");
        return false;
    }

    /** The Ledger before part 7 joins: one line with the Gray bar. */
    private static void ledgerLine(ServerPlayer player) {
        say(player, "Gray " + (int) Math.floor(GrayBar.get(player)) + " / " + (int) GrayBar.max() + ".");
    }

    /** The power R casts, for code that needs to name it. */
    public static UniquePower power() {
        return ChaosMist.BROKER;
    }
}
