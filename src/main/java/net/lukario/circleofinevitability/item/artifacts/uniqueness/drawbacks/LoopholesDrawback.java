package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMausoleums;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.DeathWard;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Loopholes cut both ways: the protections the wielder relies on have holes too. From minLevel a share of hits
 * (pierce[level]) ignores the uniqueness's protection; from totemFrom a totem of undying fails half the time; from
 * rebirthFrom a mausoleum's Rebirth fails half the time.
 */
public final class LoopholesDrawback implements UniquenessDrawback {
    private final int minLevel, totemFrom, rebirthFrom;
    private final float[] pierce;
    private final String[] names;

    /** names: the level names, for the tooltip. */
    public LoopholesDrawback(int minLevel, float[] pierce, int totemFrom, int rebirthFrom, String... names) {
        this.minLevel = minLevel;
        this.pierce = pierce;
        this.totemFrom = totemFrom;
        this.rebirthFrom = rebirthFrom;
        this.names = names;
    }

    @Override public int minLevel() { return minLevel; }

    private String name(int level) {
        return level < names.length ? names[level] : "level " + level;
    }

    @Override
    public Component describe() {
        return Component.literal("Loopholes cut both ways: from " + name(minLevel) + " some hits ignore its protection ("
                + Math.round(pierce[pierce.length - 1] * 100) + "% at worst); at " + name(totemFrom)
                + " totems fail half the time; at " + name(rebirthFrom) + " so does a mausoleum's Rebirth.");
    }

    @Override
    public boolean piercesProtection(Wielder w, DamageSource source) {
        if (w.player().getRandom().nextFloat() >= w.at(pierce)) return false;
        w.player().sendOverlayMessage(Component.literal("A loophole: the blow finds its way through.").withStyle(ChatFormatting.DARK_PURPLE));
        return true;
    }

    @Override
    public boolean failsTotem(Wielder w) {
        if (w.corruptionLevel() < totemFrom || !w.player().getRandom().nextBoolean()) return false;
        w.player().sendSystemMessage(Component.literal("The totem's promise had a loophole. It does not hold.").withStyle(ChatFormatting.DARK_PURPLE));
        return true;
    }

    @Override
    public void lethalHit(Wielder w, DamageSource source) {
        if (w.corruptionLevel() < rebirthFrom || !PrinceOfAbolitionMausoleums.rebirthArmed(w.player())
                || !w.player().getRandom().nextBoolean()) return;
        DeathWard.disarm(w.player());
        w.player().sendSystemMessage(Component.literal("Your mausoleums find a loophole in their own law. No one rises.").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
