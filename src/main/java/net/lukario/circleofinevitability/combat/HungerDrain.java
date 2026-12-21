package net.lukario.circleofinevitability.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/**
 * Hunger taken at once, in food points (one drumstick on the hunger bar = 2 points), instead of the slow vanilla
 * exhaustion that only lands over the next ticks. Saturation goes first, then the food bar, the way eating it away
 * would go. A fraction of a point is left to vanilla as exhaustion (4 exhaustion = 1 point), so 0.3 a second still
 * adds up.
 *
 *   double missing = HungerDrain.take(player, 2.5);   // 2.5 points now; what could not be taken (they were starving)
 *   if (missing > 0) ...                              // the price for an empty stomach (health, a status, ...)
 *
 * Peaceful difficulty never starves anyone: there only saturation is taken and nothing is ever missing. Creative and
 * spectator players are left alone (their hunger does not move). Server only; does nothing on the client.
 * First user: the Chaos Mist's downside 4 (ChaosMistHunger), where mist form and the Vortex eat your hunger fast.
 */
public final class HungerDrain {

    private HungerDrain() {}

    /** Exhaustion vanilla turns into one point of saturation or food. */
    public static final float EXHAUSTION_PER_POINT = 4f;

    /**
     * Takes 'points' of hunger from 'player' now: saturation first, then whole points of food, the last fraction as
     * exhaustion. Returns the points that could not be taken because the food bar was empty (0 when all of it was
     * taken, and always 0 in peaceful or for creative and spectator players).
     */
    public static double take(Player player, double points) {
        if (!(player instanceof ServerPlayer sp) || points <= 0 || spared(sp)) return 0;
        FoodData food = sp.getFoodData();

        // Saturation first
        float saturation = food.getSaturationLevel();
        double fromSaturation = Math.min(saturation, points);
        if (fromSaturation > 0) food.setSaturation((float) (saturation - fromSaturation));
        double left = points - fromSaturation;
        if (left <= 1.0E-6) return 0;
        if (sp.level().getDifficulty() == Difficulty.PEACEFUL) return 0;     // peaceful: never the food bar

        // Then whole points of food; the fraction goes in as exhaustion while there is food left to eat it from
        int level = food.getFoodLevel();
        int whole = (int) Math.floor(left + 1.0E-6);
        int fromFood = Math.min(level, whole);
        if (fromFood > 0) food.setFoodLevel(level - fromFood);
        double missing = whole - fromFood;
        double fraction = Math.max(0, left - whole);
        if (fraction > 1.0E-6) {
            if (food.getFoodLevel() > 0) sp.causeFoodExhaustion((float) (fraction * EXHAUSTION_PER_POINT));
            else missing += fraction;
        }
        return missing;
    }

    /** True when 'player' has nothing left on the food bar (they are starving). */
    public static boolean starving(Player player) {
        return player != null && player.getFoodData().getFoodLevel() <= 0;
    }

    /** Saturation plus food: all the points take(...) could take before anything is missing. */
    public static double reserve(Player player) {
        if (player == null) return 0;
        return player.getFoodData().getFoodLevel() + player.getFoodData().getSaturationLevel();
    }

    /** Creative and spectator players: their hunger is never taken. */
    public static boolean spared(Player player) {
        return player.isCreative() || player.isSpectator();
    }
}
