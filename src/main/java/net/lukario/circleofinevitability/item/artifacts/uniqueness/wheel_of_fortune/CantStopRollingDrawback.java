package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Downside 1 of the Wheel of Fortune, can't stop rolling (approved by luka, 2026-12-19): the die never stops rolling
 * while it is on you, so Hex always creeps in. Every WheelOfFortuneTuning.ROLL_EVERY_SECONDS, whatever the roll shows,
 * WheelOfFortuneTuning.HEX_CREEP Hex is added on top, at the die's rate (full in either hand, a quarter carried, the
 * dormant rule). Nothing turns it off but putting the die down: there is no pause, and Cast (R) only adds a roll.
 *
 * Creative and spectator players are spared, like every downside (Wielder.suffering).
 */
public final class CantStopRollingDrawback implements UniquenessDrawback {
    /** Its every(...) clock in the wielder's state. */
    static final String CLOCK = "wheel_of_fortune/hex_creep";

    @Override
    public Component describe() {
        return Component.literal("Can't Stop Rolling: the die never stops rolling while it is on you, so Hex always creeps in.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering()) return;
        // Frenzy rolls faster, so Hex creeps in faster too
        if (!w.every(CLOCK, WheelOfFortuneTuning.rollEverySeconds(WheelOfFortuneFrenzy.on(w.player())))) return;
        creep(w.player());
    }

    /** One creep of Hex for 'player' at the die's rate now. Returns the Hex added. Server only. */
    public static double creep(Player player) {
        if (player == null || player.level().isClientSide()) return 0;
        double amount = WheelOfFortuneTuning.hexCreep(WheelOfFortune.rate(player));
        if (amount <= 0) return 0;
        double before = FortuneBars.get(player, FortuneBars.Bar.HEX);
        FortuneBars.add(player, FortuneBars.Bar.HEX, amount);
        return FortuneBars.get(player, FortuneBars.Bar.HEX) - before;
    }
}
