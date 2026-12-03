package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * The law catches up: every everySeconds[level] seconds the law the wielder keeps breaking passes its verdict. A black
 * gavel falls on them from above: damage[level] damage that nothing softens, and a moment's stagger.
 */
public final class LawCatchesUpDrawback implements UniquenessDrawback {
    private static final String CLOCK = "law_clock";

    private final int[] everySeconds;
    private final float[] damage;

    public LawCatchesUpDrawback(int[] everySeconds, float[] damage) {
        this.everySeconds = everySeconds;
        this.damage = damage;
    }

    @Override
    public Component describe() {
        return Component.literal("The law catches up: every " + everySeconds[0] + " s (every " + everySeconds[everySeconds.length - 1]
                + " s at worst) a gavel falls on you for " + damage[0] + " to " + damage[damage.length - 1] + " damage that nothing softens.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w)) {
            w.state().putInt(CLOCK, 0);
            return;
        }
        int clock = w.state().getIntOr(CLOCK, 0) + 1;
        if (clock == w.at(everySeconds) - 3)
            w.player().sendOverlayMessage(Component.literal("Somewhere, a court rises. The verdict is coming.").withStyle(ChatFormatting.GRAY));
        if (clock < w.at(everySeconds)) {
            w.state().putInt(CLOCK, clock);
            return;
        }
        w.state().putInt(CLOCK, 0);
        verdict(w);
    }

    /** The gavel falls now (the blow lands as it strikes). */
    public void verdict(Wielder w) {
        ServerPlayer player = w.player();
        float amount = w.at(damage);
        PrinceOfAbolitionFx.verdict(w.level(), player, player);
        Later.run(w.level(), PrinceOfAbolitionFx.VERDICT_LANDS, () -> {
            if (!player.isAlive()) return;
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), amount);
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 3));
            player.sendOverlayMessage(Component.literal("GUILTY.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        });
    }
}
