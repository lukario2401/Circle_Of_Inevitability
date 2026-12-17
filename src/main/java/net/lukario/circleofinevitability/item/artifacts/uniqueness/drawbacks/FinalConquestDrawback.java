package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.DoomClock;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.ShadowSoldier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Final conquest: at full corruption a clock starts. After 'seconds' the uniqueness conquers its wielder: they die,
 * and a shadow Usurper with their name rises where they fell, carrying the uniqueness (kill it to take it back).
 * Each kill made at full corruption pushes the end back by 'killBuys' seconds (never past the start).
 */
public final class FinalConquestDrawback implements UniquenessDrawback {
    public static final String CLOCK = "final_clock", CONQUERED = "final_conquered";

    private final int seconds, killBuys, usurperLifetime;
    private final DoomClock clock;

    public FinalConquestDrawback(int seconds, int killBuys, int usurperLifetimeTicks) {
        this.seconds = seconds;
        this.killBuys = killBuys;
        this.usurperLifetime = usurperLifetimeTicks;
        this.clock = DoomClock.of(CLOCK, "final_conquest", "Final conquest", 0xFF3020, seconds)
                .starts(w -> w.player().sendSystemMessage(Component.literal(w.uniqueness().name()
                        + " is complete in you. Conquer, or be conquered: " + seconds / 60 + " minutes.")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)))
                .warns(left -> Component.literal(left + " seconds left. Kill, or be conquered.").withStyle(ChatFormatting.RED))
                .ends(this::conquer);
    }

    public int seconds() { return seconds; }

    @Override
    public Component describe() {
        return Component.literal("Final conquest: at 100 corruption you have " + seconds / 60 + " minutes (each kill buys "
                + killBuys + " s). Then you die, and a shadow Usurper rises in your place, carrying it.");
    }

    @Override
    public void second(Wielder w) {
        clock.second(this, w);
    }

    /** It takes them now. */
    public void conquer(Wielder w) {
        w.state().putBoolean(CONQUERED, true);
        w.killOutright();
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        clock.buy(w, killBuys);
    }

    /** Conquered: the uniqueness leaves their inventory with the Usurper, who rises where they fell. */
    @Override
    public void died(Wielder w) {
        ServerPlayer player = w.player();
        clock.stop(w);
        if (!w.state().getBooleanOr(CONQUERED, false)) return;
        w.state().putBoolean(CONQUERED, false);
        ItemStack taken = DoomClock.takeAway(w);
        ShadowSoldier usurper = ShadowSoldier.rise(w.level(), player.position(), 3, ShadowSoldier.USURPER, player,
                false, false, usurperLifetime);
        usurper.setCustomName(Component.literal(player.getName().getString() + ", Usurper").withStyle(ChatFormatting.DARK_RED));
        usurper.setCustomNameVisible(true);
        usurper.carry(taken);
        Spells.sound(w.level(), player.position(), SoundEvents.WITHER_SPAWN, 1f, .5f);
        DoomClock.tellNearby(w, Component.literal(player.getName().getString() + " was conquered by " + w.uniqueness().name()
                + ". Something wearing their name rises.").withStyle(ChatFormatting.DARK_RED));
    }
}
