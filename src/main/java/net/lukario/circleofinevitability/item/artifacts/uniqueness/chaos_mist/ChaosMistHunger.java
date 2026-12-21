package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.HungerDrain;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * Downside 4 of the Mist Sphere, the mist is hungry (plan, 2026-12-21): mist form and the Vortex drain your hunger fast.
 * The rules, in food points (a drumstick on the bar = 2), all in ChaosMistTuning's part 10 section:
 *
 *  - White Mist form (part 5): MIST_ENTRY_FOOD the moment you turn to mist, then MIST_FOOD_PER_SECOND while you are mist.
 *  - The Vortex (part 6): VORTEX_ENTRY_FOOD the moment the web is woven, then VORTEX_FOOD_PER_SECOND while you are inside
 *    it, and VORTEX_BLINK_FOOD for every blink (tap R) inside it. Mist inside your own Vortex pays both.
 *  - Saturation goes first, then the food bar (HungerDrain). On an empty stomach the mist feeds on you instead:
 *    STARVED_HEALTH_PER_POINT health for each point it could not take (the sphere's own damage),
 *    never below STARVED_HEALTH_FLOOR (default: it never kills you by itself).
 *  - Dormant rule: carried but not held, everything is at ChaosMist.power (half).
 *  - Creative and spectator players (and whoever the downsides spare, Wielder.exempt) pay nothing.
 *
 * How it knows: HungryMistDrawback looks every second at Hooks.inMist and Hooks.inVortex (set in ChaosMistWiring from
 * part 5's MistForm and part 6's VortexWeb) and charges the entry price the first second it sees one start, so neither
 * part has to call anything. A blink is a single moment, so part 6 calls blinked(player) for it (or the wiring does).
 */
public final class ChaosMistHunger {

    private ChaosMistHunger() {}

    /** What is eating: mist form or the Vortex. */
    public enum Drain {
        MIST_FORM("mist form"), VORTEX("the Vortex");

        public final String label;

        Drain(String label) { this.label = label; }

        /** Food points the moment it starts, at full strength. */
        public double entry() {
            return this == MIST_FORM ? ChaosMistTuning.MIST_ENTRY_FOOD : ChaosMistTuning.VORTEX_ENTRY_FOOD;
        }

        /** Food points every second it lasts, at full strength. */
        public double perSecond() {
            return this == MIST_FORM ? ChaosMistTuning.MIST_FOOD_PER_SECOND : ChaosMistTuning.VORTEX_FOOD_PER_SECOND;
        }

        /** True while it is on for 'player' (Hooks). */
        public boolean on(ServerPlayer player) {
            return (this == MIST_FORM ? Hooks.inMist : Hooks.inVortex).test(player);
        }

        /** Its key in the sphere's saved state: was it on last second? */
        String wasKey() {
            return this == MIST_FORM ? "chaos_mist/hunger_was_mist" : "chaos_mist/hunger_was_vortex";
        }
    }

    /** Set in ChaosMistWiring by parts 5 and 6. Defaults: never in mist; inside the Vortex as R's routing sees it. */
    public static final class Hooks {
        /** True while 'player' is White Mist (part 5, MistForm). */
        public static Predicate<ServerPlayer> inMist = player -> false;
        /** True while 'player' is inside their own Vortex web (part 6, VortexWeb). Defaults to the R routing's hook. */
        public static Predicate<ServerPlayer> inVortex = player -> ChaosMistKeys.Hooks.inVortex.test(player);

        private Hooks() {}
    }

    // =========================
    // Called by the downside every second
    // =========================

    /**
     * One second of the downside for 'w': for each drain that is on, its entry price if it just started (it was off last
     * second), then its price per second. Returns the food points it asked for this second (before HungerDrain).
     */
    public static double second(Wielder w) {
        ServerPlayer player = w.player();
        double asked = 0;
        for (Drain drain : Drain.values()) {
            boolean on = drain.on(player);
            boolean was = w.state().getBooleanOr(drain.wasKey(), false);
            if (on != was) w.state().putBoolean(drain.wasKey(), on);
            if (!on) continue;
            double points = (was ? 0 : drain.entry()) + drain.perSecond();
            asked += eat(w, points, drain);
        }
        return asked;
    }

    // =========================
    // Called by the parts
    // =========================

    /** A blink inside the Vortex (part 6): VORTEX_BLINK_FOOD at the sphere's strength. Returns the points asked. */
    public static double blinked(ServerPlayer player) {
        Wielder w = wielder(player);
        return w == null ? 0 : eat(w, ChaosMistTuning.VORTEX_BLINK_FOOD, Drain.VORTEX);
    }

    /**
     * 'points' of hunger, at full strength, eaten by 'drain' from w's player: scaled by the sphere's strength (half
     * carried), taken by HungerDrain, an empty stomach paid in health. Returns the points asked after scaling (0 when the
     * downsides spare them).
     */
    public static double eat(Wielder w, double points, Drain drain) {
        if (w == null || !w.suffering() || points <= 0) return 0;
        double scaled = points * w.strength();
        if (scaled <= 0) return 0;
        double missing = HungerDrain.take(w.player(), scaled);
        if (missing > 0) starved(w, missing, drain);
        return scaled;
    }

    /** How much health 'missing' food points cost a player at 'health' (never below the floor). Pure, for tests. */
    public static float starvedDamage(float health, double missing) {
        double want = Math.max(0, missing) * ChaosMistTuning.STARVED_HEALTH_PER_POINT;
        double room = Math.max(0, health - ChaosMistTuning.STARVED_HEALTH_FLOOR);
        return (float) Math.min(want, room);
    }

    /** The mist feeds on their health: what an empty stomach could not give. */
    private static void starved(Wielder w, double missing, Drain drain) {
        ServerPlayer player = w.player();
        float damage = starvedDamage(player.getHealth(), missing);
        if (damage <= 0) return;
        w.hurt(damage);
        player.sendOverlayMessage(Component.literal("Starving, " + drain.label + " feeds on you.")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    /** The Wielder the sphere's downsides would see for 'player' now, or null without the sphere on them. */
    static Wielder wielder(ServerPlayer player) {
        if (player == null || !(player.level() instanceof ServerLevel level)) return null;
        ItemStack stack = SealedArtifacts.carried(player, ChaosMist.ID);
        if (stack.isEmpty()) return null;
        return ChaosMist.UNIQUENESS.wielder(level, player, stack);
    }
}
