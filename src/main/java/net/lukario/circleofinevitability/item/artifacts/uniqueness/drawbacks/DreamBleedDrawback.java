package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.sounds.SoundEvents;

/**
 * Dream Bleed: the wielder can no longer tell a dream from waking. Now and then they are struck by nothing at all
 * (the flinch, the sound, no wound: 'fakeChance' a second, by mode), and now and then a real wound opens without a
 * sound or a flinch ('silentChance', up to 'silentMax' health; it never kills).
 */
public final class DreamBleedDrawback implements UniquenessDrawback {
    private final float[] fakeChance, silentChance, silentMax;

    public DreamBleedDrawback(float[] fakeChance, float[] silentChance, float[] silentMax) {
        this.fakeChance = fakeChance;
        this.silentChance = silentChance;
        this.silentMax = silentMax;
    }

    @Override
    public Component describe() {
        return Component.literal("Dream Bleed: you can't tell dreams from waking. Some blows that land on you are not real, "
                + "and some real wounds open without a sound.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering()) return;
        var player = w.player();
        if (w.roll(w.at(fakeChance))) {
            player.connection.send(new ClientboundHurtAnimationPacket(player));
            w.hear(SoundEvents.PLAYER_HURT, 1f, .9f + player.getRandom().nextFloat() * .2f);
            w.reveal(this);
        }
        if (w.roll(w.at(silentChance)) && player.getHealth() > 2) {
            float wound = 1 + player.getRandom().nextFloat() * (w.scaled(w.at(silentMax)) - 1);
            player.setHealth(Math.max(1, player.getHealth() - wound));
            w.reveal(this);
        }
    }
}
