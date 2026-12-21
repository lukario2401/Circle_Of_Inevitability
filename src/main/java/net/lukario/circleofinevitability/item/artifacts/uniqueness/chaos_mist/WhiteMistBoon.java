package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;

/**
 * The tooltip line of White Mist form (system 8) and its catch of a killing blow. The low-health trigger itself is
 * WhiteMist's own event, so it works even before this boon is on the sphere. Goes on ChaosMist.UNIQUENESS as
 * .boon(new WhiteMistBoon()).
 */
public final class WhiteMistBoon implements UniquenessBoon {

    @Override
    public Component describe() {
        return Component.literal("White Mist: below " + percent(ChaosMistTuning.WHITE_MIST_BELOW) + " health you come apart into white mist for "
                + seconds(ChaosMistTuning.WHITE_MIST_SECONDS) + ": untouchable, through every body, then you reform within "
                + (int) ChaosMistTuning.WHITE_MIST_REFORM_RADIUS + " blocks, where you look or wherever is safest. Once every "
                + seconds(ChaosMistTuning.WHITE_MIST_COOLDOWN_SECONDS) + ".");
    }

    @Override
    public boolean savesFromDeath(Wielder wielder, DamageSource source) {
        return WhiteMist.catchKillingBlow(wielder.player(), source);
    }

    static String percent(double share) {
        return Math.round(share * 100) + "%";
    }

    static String seconds(double seconds) {
        return seconds == Math.floor(seconds) ? (long) seconds + " s" : seconds + " s";
    }
}
