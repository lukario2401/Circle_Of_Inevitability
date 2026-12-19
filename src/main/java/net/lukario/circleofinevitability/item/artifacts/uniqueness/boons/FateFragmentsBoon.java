package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.OnlyInMode;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Luck;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Fate Fragments: in mode 'gatherMode', each creature the wielder kills (at least 'minVictimHealth' maximum health)
 * leaves a fragment of its fate, drawn into the uniqueness by itself (at most 'max' held). When a turning uniqueness
 * turns into mode 'spendMode', every fragment is spent at once: each one gives 'luckPerFragment' luck (status/Luck)
 * and makes every blow of that mode 'damagePerFragment' stronger (0.1 = +10% each). Leaving that mode forgets them.
 *
 * With gatherMode == spendMode each fragment is spent the moment it is gathered, and all are forgotten as the mode ends.
 *
 * Others read the fragments with held(w) / spent(w).
 */
public final class FateFragmentsBoon implements UniquenessBoon, OnlyInMode.Bound {
    public static final String HELD = "fate_fragments", SPENT = "fate_fragments_spent";

    private final int gatherMode, spendMode, max;
    private final float minVictimHealth, damagePerFragment;
    private final double luckPerFragment;

    public FateFragmentsBoon(int gatherMode, int spendMode, int max, float minVictimHealth, float damagePerFragment, double luckPerFragment) {
        this.gatherMode = gatherMode;
        this.spendMode = spendMode;
        this.max = max;
        this.minVictimHealth = minVictimHealth;
        this.damagePerFragment = damagePerFragment;
        this.luckPerFragment = luckPerFragment;
    }

    /** The mode it gathers fragments in (for tooltips). */
    public int gatherMode() { return gatherMode; }

    /** The mode its power belongs to (OnlyInMode.Bound): gatherMode. */
    @Override public int mode() { return gatherMode; }

    @Override
    public Component describe() {
        if (gatherMode == spendMode)
            return Component.literal("Fate Fragments: in the End, every creature you kill leaves a fragment of its fate (at most " + max
                    + "): each gives " + (int) luckPerFragment + " luck and +" + Math.round(damagePerFragment * 100)
                    + "% to every blow until the End is over.");
        return Component.literal("Fate Fragments: in the Process, every creature you kill leaves a fragment of its fate (at most " + max
                + "). When the End begins they are spent: each gives " + (int) luckPerFragment + " luck and +"
                + Math.round(damagePerFragment * 100) + "% to every blow until the End is over.");
    }

    public static int held(Wielder w) { return w.state().getIntOr(HELD, 0); }

    public static int spent(Wielder w) { return w.state().getIntOr(SPENT, 0); }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        if (!OnlyInMode.in(w, gatherMode) || victim.getMaxHealth() < minVictimHealth) return;
        int held = held(w);
        if (held >= max) return;
        w.state().putInt(HELD, held + 1);
        if (gatherMode == spendMode) {                                    // spent at once
            w.state().putInt(SPENT, held + 1);
            net.lukario.circleofinevitability.fate.LuckUse.bless(w.player(), luckPerFragment);
        }
        var level = w.level();
        Vec3 a = victim.position().add(0, victim.getBbHeight() / 2, 0), b = w.player().position().add(0, 1.2, 0);
        for (int s = 0; s <= 10; s++) {
            Vec3 p = a.lerp(b, s / 10.0);
            level.sendParticles(ParticleTypes.ENCHANT, p.x, p.y, p.z, 2, .05, .05, .05, 0);
        }
        AngelOfRedemptionFx.flash(level, AngelOfRedemptionFx.FATE_SYMBOL, a, w.player().getYRot(), AngelOfRedemptionFx.LUCK_GOLD, .8f, 20);
        w.hear(SoundEvents.AMETHYST_CLUSTER_BREAK, .7f, 1.6f);
        w.player().sendOverlayMessage(Component.literal("A fragment of its fate is yours. (" + (held + 1) + "/" + max + ")"
                        + (gatherMode == spendMode ? " +" + Math.round(damagePerFragment * (held + 1) * 100) + "% to every blow" : ""))
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
        w.reveal(this);
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (from == spendMode) w.state().remove(SPENT);
        if (gatherMode == spendMode) {                                    // nothing carries over from one End to the next
            if (from == spendMode || to == spendMode) w.state().remove(HELD);
            if (to == spendMode) w.state().remove(SPENT);
            return;
        }
        if (to != spendMode) return;
        int held = held(w);
        w.state().remove(HELD);
        if (held <= 0) return;
        w.state().putInt(SPENT, held);
        var player = w.player();
        net.lukario.circleofinevitability.fate.LuckUse.bless(player, luckPerFragment * held);
        w.level().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 12 * held, .5, .8, .5, .15);
        AngelOfRedemptionFx.flash(w.level(), AngelOfRedemptionFx.FATE_GLYPHS, player.position().add(0, 2.4, 0), player.getYRot(),
                AngelOfRedemptionFx.LUCK_GOLD, 1.4f, 30);
        w.hear(SoundEvents.BEACON_POWER_SELECT, .7f, 1.8f);
        player.sendSystemMessage(Component.literal("You spend " + held + " fragment" + (held == 1 ? "" : "s") + " of fate: +"
                + Math.round(damagePerFragment * held * 100) + "% to every blow until the End is over.").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        int spent = spent(w);
        if (spent <= 0 || !OnlyInMode.in(w, spendMode)) return amount;
        return amount * (1 + damagePerFragment * spent);
    }

    @Override
    public void idle(Wielder w) {
        if (spent(w) > 0 && !OnlyInMode.in(w, spendMode)) w.state().remove(SPENT);
    }
}
