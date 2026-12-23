package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Overruled: from 'minLevel', once every 'cooldownTicks', a blow from someone that would take more than 'share' of
 * the wielder's maximum health (after its protection) is struck from the record: it does nothing, and the one who
 * struck it is Halted for 'haltTicks'.
 */
public final class OverruledBoon implements UniquenessBoon {
    private static final String AT = "overruled_at";

    private final int minLevel, cooldownTicks, haltTicks;
    private final float share;
    private final String levelName;

    public OverruledBoon(int minLevel, String levelName, float share, int cooldownTicks, int haltTicks) {
        this.minLevel = minLevel;
        this.levelName = levelName;
        this.share = share;
        this.cooldownTicks = cooldownTicks;
        this.haltTicks = haltTicks;
    }

    @Override
    public int minLevel() { return minLevel; }

    @Override
    public Component describe() {
        return Component.literal("Overruled (from " + levelName + "): once every " + cooldownTicks / 20 + " s, a blow that would take more than "
                + Math.round(share * 100) + "% of your health does nothing, and the attacker is Halted for " + haltTicks / 20.0 + " s.");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == w.player()) return amount;
        if (amount <= w.player().getMaxHealth() * share) return amount;
        long now = w.level().getGameTime();
        if (now - w.state().getLongOr(AT, Long.MIN_VALUE / 2) < cooldownTicks) return amount;
        w.state().putLong(AT, now);
        JusticiarPathwayFx.halt(w.level(), w.player(), attacker);
        JusticiarPathwayFx.halted(w.level(), attacker, haltTicks, "justiciar_overruled");
        Root.apply(attacker, haltTicks, RootRestriction.EVERYTHING);
        w.player().sendOverlayMessage(Component.literal("Overruled.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        return 0f;
    }
}
