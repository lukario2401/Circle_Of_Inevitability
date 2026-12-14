package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

/**
 * Fated Step: in mode 'mode' (the Process) the wielder has danced this before. A blow from a creature has 'chance' to
 * have been seen coming: it does not land at all, and a pale afterimage stays where it would have struck. At most
 * once every 'cooldownTicks'.
 */
public final class FatedStepBoon implements UniquenessBoon {
    public static final String READY = "fated_step_ready";

    private final int mode, cooldownTicks;
    private final float chance;

    public FatedStepBoon(int mode, float chance, int cooldownTicks) {
        this.mode = mode;
        this.chance = chance;
        this.cooldownTicks = cooldownTicks;
    }

    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("Fated Step: " + Math.round(chance * 100) + "% of the blows aimed at you were seen coming "
                + "and miss, leaving a pale afterimage (once every " + cooldownTicks / 20.0 + " s).");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (w.corruptionLevel() != mode || amount <= 0 || source.is(w.uniqueness().damageType())
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        Entity attacker = source.getEntity();
        if (attacker == null || attacker == w.player()) return amount;
        long now = w.level().getGameTime();
        if (now < w.state().getLongOr(READY, 0L) || !w.roll(chance)) return amount;
        w.state().putLong(READY, now + cooldownTicks);
        ServerPlayer player = w.player();
        AngelOfRedemptionFx.flash(w.level(), AngelOfRedemptionFx.PAST_SELF, player.position(), player.getYRot(),
                AngelOfRedemptionFx.SLATE_LIGHT, player.getBbHeight() / 1.8f, 18);
        AngelOfRedemptionFx.loopLook(w.level(), player);
        AngelOfRedemptionFx.sound(w.level(), player.position(), "memory_glimpse", .9f, 1.2f);
        player.sendOverlayMessage(Component.literal("You saw it coming.").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
        w.reveal(this);
        return 0f;
    }
}
