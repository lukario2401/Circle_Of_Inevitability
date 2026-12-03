package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionMarks;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * The Loophole: once every cooldownTicks a killing blow finds a loophole. The wielder is left standing at 1 health,
 * untouchable for a second, and whoever struck it is Compromised for compromiseTicks.
 */
public final class LoopholeBoon implements UniquenessBoon {
    public static final String READY = "loophole_ready";

    private final int cooldownTicks, compromiseTicks;

    public LoopholeBoon(int cooldownTicks, int compromiseTicks) {
        this.cooldownTicks = cooldownTicks;
        this.compromiseTicks = compromiseTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("The Loophole: once every " + cooldownTicks / 20 / 60 + " minutes a killing blow leaves you at "
                + "1 health instead, and Compromises whoever dealt it.");
    }

    public boolean ready(Wielder w) {
        return w.level().getGameTime() >= w.state().getLongOr(READY, 0L);
    }

    @Override
    public boolean savesFromDeath(Wielder w, DamageSource source) {
        if (!ready(w) || source.is(w.uniqueness().damageType())) return false;      // its own price is never waived
        ServerPlayer player = w.player();
        w.state().putLong(READY, w.level().getGameTime() + cooldownTicks);
        player.setHealth(1);
        player.invulnerableTime = 20;
        if (source.getEntity() instanceof LivingEntity attacker && attacker != player)
            PrinceOfAbolitionMarks.put(player, attacker, PrinceOfAbolitionMarks.Kind.COMPROMISED, compromiseTicks);
        PrinceOfAbolitionFx.untouchable(w.level(), player);
        player.sendSystemMessage(Component.literal("A loophole: that blow should have killed you. It did not.").withStyle(ChatFormatting.GOLD));
        return true;
    }
}
