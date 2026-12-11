package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;

/**
 * Wings: no fall ever hurts the wielder, and (with Uniqueness.glides(), worn on the chest) they glide like an elytra.
 * While gliding, every 'boostSeconds' seconds the wings beat once on their own and push them along.
 */
public final class WingsBoon implements UniquenessBoon {
    static final String BEAT = "wings_beat";
    private final String name;
    private final int boostSeconds;
    private final double push;

    public WingsBoon(String name, int boostSeconds, double push) {
        this.name = name;
        this.boostSeconds = boostSeconds;
        this.push = push;
    }

    @Override
    public Component describe() {
        return Component.literal(name + ": you glide like an elytra and no fall can hurt you; while gliding, the wings beat by themselves every "
                + boostSeconds + " s.");
    }

    @Override
    public boolean landed(Wielder w, double distance) { return true; }

    @Override
    public void second(Wielder w) {
        var player = w.player();
        if (!player.isFallFlying()) {
            w.state().putInt(BEAT, 0);
            return;
        }
        int beat = w.state().getIntOr(BEAT, 0) + 1;
        if (beat >= boostSeconds) {
            beat = 0;
            player.setDeltaMovement(player.getDeltaMovement().add(player.getLookAngle().scale(push)));
            player.hurtMarked = true;
            w.hear(net.minecraft.sounds.SoundEvents.ENDER_DRAGON_FLAP, .5f, 1.6f);
        }
        w.state().putInt(BEAT, beat);
    }
}
