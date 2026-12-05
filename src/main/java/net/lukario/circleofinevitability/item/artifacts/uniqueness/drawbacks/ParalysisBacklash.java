package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Sleep paralysis, as a backlash (DemandsDrawback): the wielder freezes for 'seconds' (plus one per broken demand in
 * a row, at most 'maxSeconds'), blind, every input swallowed, a dark veil over the screen, and takes 'damage' (times
 * the streak, at most 'maxDamage'). Weaker while it is only carried (Wielder.strength).
 */
public final class ParalysisBacklash implements DemandsDrawback.Backlash {
    static final String UNTIL = "paralysis_until";
    private static final Identifier FREEZE = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "sleep_paralysis");

    private final int seconds, maxSeconds;
    private final float damage, maxDamage;
    private final String veil;

    public ParalysisBacklash(int seconds, int maxSeconds, float damage, float maxDamage, String veil) {
        this.seconds = seconds;
        this.maxSeconds = maxSeconds;
        this.damage = damage;
        this.maxDamage = maxDamage;
        this.veil = veil;
    }

    @Override
    public String describe() {
        return "you freeze in sleep paralysis and something sits on your chest (" + (int) (damage / 2) + "+ hearts)";
    }

    @Override
    public void strike(Wielder w, int streak) {
        var player = w.player();
        int ticks = Math.round(Math.min(maxSeconds, seconds + streak - 1) * 20 * Math.max(.5f, w.strength()));
        float hurt = w.scaled(Math.min(maxDamage, damage * streak));
        long until = w.level().getGameTime() + ticks;
        w.state().putLong(UNTIL, until);
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        var jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(FREEZE, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (jump != null) jump.addOrUpdateTransientModifier(new AttributeModifier(FREEZE, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks + 20, 0, false, false));
        ScreenImages.showFullScreen(player, w.key("paralysis"), veil, ticks);
        w.hear(SoundEvents.WARDEN_HEARTBEAT, 1f, .6f);
        player.sendSystemMessage(Component.literal("You cannot move. Something heavy sits on your chest.").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        if (hurt > 0) player.hurtServer(w.level(), w.uniqueness().damage(w.level()), hurt);
        Later.run(w.level(), ticks, () -> release(player));
    }

    private static void release(net.minecraft.server.level.ServerPlayer player) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        var jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (speed != null) speed.removeModifier(FREEZE);
        if (jump != null) jump.removeModifier(FREEZE);
    }

    @Override
    public boolean swallows(Wielder w) {
        boolean frozen = w.state().getLongOr(UNTIL, 0L) > w.level().getGameTime();
        if (!frozen) release(w.player());                 // a relog or an unload lost the release: let them go
        return frozen;
    }
}
