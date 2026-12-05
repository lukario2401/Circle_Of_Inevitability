package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Sleepless: no bed takes the wielder. And sleep takes them anyway, a little at a time: about once every 'everySeconds'
 * (by mode; twice as often at night, less often from the inventory) a microsleep blacks out their screen for 1 to
 * 'maxSeconds' seconds.
 */
public final class SleeplessDrawback implements UniquenessDrawback {
    private final int[] everySeconds;
    private final int maxSeconds;
    private final String image;

    public SleeplessDrawback(int[] everySeconds, int maxSeconds, String image) {
        this.everySeconds = everySeconds;
        this.maxSeconds = maxSeconds;
        this.image = image;
    }

    @Override
    public Component describe() {
        return Component.literal("Sleepless: no bed will take you, yet sleep takes you anyway. About every " + everySeconds[0] / 60.0
                + " minutes (Active " + everySeconds[everySeconds.length - 1] + " s, twice as often at night) a microsleep blacks out the world for up to "
                + maxSeconds + " s.");
    }

    @Override
    public Component refusesSleep(Wielder w) {
        w.reveal(this);
        return Component.literal("Your eyes will not close. They have not closed since you put them on.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering()) return;
        float chance = 1f / w.at(everySeconds) * (w.level().isDarkOutside() ? 2 : 1);
        if (!w.roll(chance)) return;
        var player = w.player();
        int ticks = 20 + player.getRandom().nextInt(Math.max(1, Math.round((maxSeconds - 1) * 20 * w.strength())) + 1);
        ScreenImages.showFullScreen(player, w.key("microsleep"), image, ticks);
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 2, false, false));
        w.hear(SoundEvents.AMBIENT_CAVE.value(), .5f, .5f);
        player.sendOverlayMessage(Component.literal("...").withStyle(ChatFormatting.DARK_GRAY));
        w.reveal(this);
    }
}
