package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.artifacts.MeterTooltip;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;

/**
 * The Wheel of Fortune: the Uniqueness of the Snake Of Mercury (Wheel of Fortune) Pathway, a 3D die of old bone with
 * glowing pips (luka, 2026-12-19). docs/SEALED_ARTIFACTS.md describes it for players; the shared plan is
 * /mnt/project-files/wheel-of-fortune/CONTRACT.md.
 *
 * Four bars live in fate/FortuneBars (part 2): Luck 0-200, Hex 0-200 (the "unluck" bar), Fortune 0-100, Misfortune 0-100.
 * This class is the core (part 1): the item, awake or dormant, and the die rolling itself.
 *
 *  - Awake: held in either hand. Dormant: anywhere else on you. Dormant, the bars fill at a quarter of the speed
 *    (rate) and its effects work at half strength (power). Not on you at all: both are 0.
 *  - While it is on you the die rolls itself every ROLL_SECONDS (WheelOfFortuneCore): 4 or 5 adds Luck, 6 adds Fortune,
 *    1 or 2 adds Hex, 3 does nothing. The amounts are scaled by rate. It cannot be stopped (downside 1).
 *  - R goes through Hooks.pressR (part 9 sets it in WheelOfFortuneWiring): the wheel of Give away / Cash in / Cast.
 *  - Every roll, natural or forced (roll), tells the roll listeners (onRoll): the model's roll animation (part 7) and the
 *    HUD's face popup (part 8) hang off that.
 */
public final class WheelOfFortune {
    public static final String ID = "wheel_of_fortune";
    public static final String NAME = "The Wheel of Fortune";
    /** As the tooltip names it ("the Uniqueness of ..."). */
    public static final String PATHWAY = "the Snake Of Mercury (Wheel of Fortune) Pathway";

    /** How strong its effects are: held, elsewhere on you. */
    public static final float AWAKE_POWER = (float) WheelOfFortuneTuning.AWAKE_POWER, DORMANT_POWER = (float) WheelOfFortuneTuning.CARRIED_POWER;
    /** How fast its bars fill: held, elsewhere on you. */
    public static final float AWAKE_RATE = (float) WheelOfFortuneTuning.AWAKE_RATE, DORMANT_RATE = (float) WheelOfFortuneTuning.CARRIED_RATE;

    /** The die rolls itself this often while it is on you. */
    public static final int ROLL_SECONDS = WheelOfFortuneTuning.ROLL_EVERY_SECONDS;
    /**
     * Copies of the tuning numbers as they start, kept for older callers and tests. power(), rate(), gift() and the
     * roll clock read WheelOfFortuneTuning live, so a change there takes effect at once.
     */
    public static final double LUCK_ON_4 = WheelOfFortuneTuning.LUCK_ON_4, LUCK_ON_5 = WheelOfFortuneTuning.LUCK_ON_5,
            FORTUNE_ON_6 = WheelOfFortuneTuning.FORTUNE_ON_6, HEX_ON_2 = WheelOfFortuneTuning.HEX_ON_2, HEX_ON_1 = WheelOfFortuneTuning.HEX_ON_1;

    /** The die itself: the first line of its powers in the tooltip, and its rolling. */
    public static final WheelOfFortuneCore CORE = new WheelOfFortuneCore();

    /** Hooks the other parts fill in WheelOfFortuneWiring. Defaults do nothing, so the core works alone. */
    public static final class Hooks {
        /** R: opens the die's wheel (Give away / Cash in / Cast, part 9). False when nothing happened (no cooldown). */
        public static BiPredicate<ServerPlayer, ServerLevel> pressR = (player, level) -> false;

        private Hooks() {}
    }

    /** What R does: the die's wheel. */
    public static final UniquePower WHEEL = UniquePower.of("wheel_of_fortune/wheel", "Turn the Wheel",
            "wheel_of_fortune/die", 9, 0,
            "Open the die's wheel: give your Luck, Hex, Fortune or Misfortune away to a creature, cash in your Fortune "
                    + "or your Misfortune, or cast the die now.",
            (player, level) -> Hooks.pressR.test(player, level));

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, NAME)
            .power(WHEEL)                                              // R: the wheel (Hooks.pressR, part 9)
            .picker(WheelOfFortuneWheel::openFromPicker)               // sneak + R (and the chooser's own list): the wheel too
            .keyFromInventory()                                        // R reaches it from anywhere on you
            .castsOnlyFromKey()                                        // a plain right-click does nothing
            .corruption(0, sequence -> 0, 0)                          // no meter: the four bars are its meter
            .noMeter("Its powers come from its four bars: Luck, Hex, Fortune and Misfortune.")
            .cooldown(0)                                              // Cast keeps its own cooldown (part 9)
            .potency(WheelOfFortune::power)
            .hudIcon("wheel_of_fortune/die")
            .boon(CORE)
            // ---- part 4 (Luck and Hex in combat): boons go here, if any
            // (end of part 4)
            // ---- part 10 (downsides): 2 (envy) lives in FortuneDisasters, 3 (debt) in the R wheel
            .drawback(new CantStopRollingDrawback())                  // 1: Hex creeps in every roll, never stops
            .drawback(new DeathFlipsItDrawback())                     // 4: on death half your Luck turns into Hex
            // (end of part 10)
            .effects(new Uniqueness.Effects() {
                @Override
                public void cast(ServerLevel level, ServerPlayer player, UniquePower power) {
                    Vec3 at = diePos(player);
                    level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 6, .1, .1, .1, .2);
                    Spells.sound(level, at, SoundEvents.BONE_BLOCK_BREAK, .5f, 1.8f);
                }
            });

    private WheelOfFortune() {}

    // =========================
    // Where it is
    // =========================

    /** True if this stack is the die. */
    public static boolean isDie(ItemStack stack) {
        return UNIQUENESS.is(stack);
    }

    /** True while the die is in either hand: it acts at full strength. Client and server. */
    public static boolean awake(@Nullable Player player) {
        return player != null && (isDie(player.getMainHandItem()) || isDie(player.getOffhandItem()));
    }

    /** True while the die is anywhere on the player (hands, inventory, armour slots). Server. */
    public static boolean carries(@Nullable ServerPlayer player) {
        return player != null && (awake(player) || !SealedArtifacts.carried(player, ID).isEmpty());
    }

    /** True while the die is anywhere on the player. Client and server (looks through the inventory itself). */
    public static boolean onPlayer(@Nullable Player player) {
        if (player == null) return false;
        if (awake(player)) return true;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (isDie(inventory.getItem(i))) return true;
        return false;
    }

    /** How strong its effects are: 1 held, 0.5 elsewhere on you, 0 not on you. */
    public static float power(@Nullable Player player) {
        if (awake(player)) return (float) WheelOfFortuneTuning.AWAKE_POWER;
        return onPlayer(player) ? (float) WheelOfFortuneTuning.CARRIED_POWER : 0f;
    }

    /** How fast its bars fill: 1 held, 0.25 elsewhere on you, 0 not on you. */
    public static float rate(@Nullable Player player) {
        if (awake(player)) return (float) WheelOfFortuneTuning.AWAKE_RATE;
        return onPlayer(player) ? (float) WheelOfFortuneTuning.CARRIED_RATE : 0f;
    }

    /** Roughly where the die is: the hand that holds it, or the main hand. For particles. */
    public static Vec3 diePos(Player player) {
        boolean offhand = isDie(player.getOffhandItem()) && !isDie(player.getMainHandItem());
        HumanoidArm arm = offhand ? player.getMainArm().getOpposite() : player.getMainArm();
        double side = arm == HumanoidArm.RIGHT ? 1 : -1;
        double yaw = Math.toRadians(player.yBodyRot);
        return player.position().add(-Math.cos(yaw) * .35 * side, player.getBbHeight() * .55, -Math.sin(yaw) * .35 * side);
    }

    /** The hand the die is in, or null when it is not held. */
    public static @Nullable InteractionHand hand(Player player) {
        if (isDie(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        if (isDie(player.getOffhandItem())) return InteractionHand.OFF_HAND;
        return null;
    }

    // =========================
    // Rolling
    // =========================

    /** What one face gives at full rate: a bar and an amount, or null (face 3). */
    public record Gift(FortuneBars.Bar bar, double amount) {}

    /** What 'face' (1-6) gives at full rate, or null when it gives nothing. */
    public static @Nullable Gift gift(int face) {
        return gift(face, false);
    }

    /** What 'face' gives; in Frenzy (luka 2026-12-19) a 1 gives Misfortune and a 6 Fortune directly, a level at a time. */
    public static @Nullable Gift gift(int face, boolean frenzy) {
        if (frenzy && face == 1) return new Gift(FortuneBars.Bar.MISFORTUNE, WheelOfFortuneTuning.FRENZY_MISFORTUNE_ON_1);
        if (frenzy && face == 6) return new Gift(FortuneBars.Bar.FORTUNE, WheelOfFortuneTuning.FRENZY_FORTUNE_ON_6);
        return switch (face) {
            case 1 -> new Gift(FortuneBars.Bar.HEX, WheelOfFortuneTuning.HEX_ON_1);
            case 2 -> new Gift(FortuneBars.Bar.HEX, WheelOfFortuneTuning.HEX_ON_2);
            case 4 -> new Gift(FortuneBars.Bar.LUCK, WheelOfFortuneTuning.LUCK_ON_4);
            case 5 -> new Gift(FortuneBars.Bar.LUCK, WheelOfFortuneTuning.LUCK_ON_5);
            case 6 -> new Gift(FortuneBars.Bar.FORTUNE, WheelOfFortuneTuning.FORTUNE_ON_6);
            default -> null;
        };
    }

    /** Hears every roll of a die. */
    @FunctionalInterface
    public interface RollListener {
        /** 'player''s die showed 'face' (1-6). forced: Cast (or a test) made it roll, not its own clock. */
        void rolled(ServerPlayer player, int face, boolean forced);
    }

    private static final List<RollListener> ROLL_LISTENERS = new CopyOnWriteArrayList<>();

    /** Adds a listener for every roll (part 7's animation, part 8's popup, anything else). */
    public static void onRoll(RollListener listener) {
        ROLL_LISTENERS.add(listener);
    }

    /**
     * Rolls the die now: a random face, its gift added to the bars at the player's rate, the listeners told. Its own
     * clock calls it every ROLL_SECONDS; Cast (part 9) calls it with forced = true. Returns the face, or 0 if the
     * player has no die (nothing happens then).
     */
    public static int roll(ServerPlayer player, boolean forced) {
        return roll(player, 1 + player.getRandom().nextInt(6), forced);
    }

    /** Rolls a given face (tests and anything that loads the die). Same as roll(player, forced) otherwise. */
    public static int roll(ServerPlayer player, int face, boolean forced) {
        float rate = rate(player);
        if (rate <= 0 || face < 1 || face > 6) return 0;
        Gift gift = gift(face, WheelOfFortuneFrenzy.on(player));
        if (gift != null) FortuneBars.add(player, gift.bar(), gift.amount() * rate);
        for (RollListener listener : ROLL_LISTENERS) listener.rolled(player, face, forced);
        if (player.level() instanceof ServerLevel level) {
            Vec3 at = diePos(player);
            Spells.sound(level, at, SoundEvents.BONE_BLOCK_BREAK, awake(player) ? .45f : .15f, 1.6f + face * .05f);
            if (awake(player)) level.sendParticles(faceParticle(face), at.x, at.y + .1, at.z, 3, .08, .08, .08, .01);
        }
        return face;
    }

    private static net.minecraft.core.particles.SimpleParticleType faceParticle(int face) {
        return face >= 4 ? ParticleTypes.HAPPY_VILLAGER : face <= 2 ? ParticleTypes.SMOKE : ParticleTypes.ENCHANT;
    }

    // Last in the class on purpose: connect() registers listeners into the lists above, so every static field
    // must already be assigned when this runs (it crashed the game at startup when it sat higher up).
    static {
        UNIQUENESS.tooltip(MeterTooltip.of(UNIQUENESS, PATHWAY));
        WheelOfFortuneWiring.connect();                             // the parts' hooks
    }
}
