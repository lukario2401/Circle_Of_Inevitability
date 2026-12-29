package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor.Lent;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.DoomClock;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The Emperor's Mausoleum: at full corruption a clock starts. After 'seconds' a black mausoleum rises over the wielder
 * and seals them in: they die, and their corpse climbs out wearing the crown as the Fallen Emperor (FallenCourtier
 * rank EMPEROR), who carries the uniqueness (kill it to take it back). Each kill at full corruption pushes the end back
 * 'killBuys' seconds (never past the start).
 */
public final class EmperorsMausoleumDrawback implements UniquenessDrawback {
    public static final String CLOCK = "mausoleum_clock", ENTOMBED = "mausoleum_entombed";

    /** How long it takes to close, in ticks. */
    private static final int RISEN = 26;

    private final int seconds, killBuys, emperorLifetime;
    private final DoomClock clock;

    public EmperorsMausoleumDrawback(int seconds, int killBuys, int emperorLifetimeTicks) {
        this.seconds = seconds;
        this.killBuys = killBuys;
        this.emperorLifetime = emperorLifetimeTicks;
        this.clock = DoomClock.of(CLOCK, "emperors_mausoleum", "Emperor's Mausoleum", 0xC080FF, seconds)
                .starts(w -> w.player().sendSystemMessage(Component.literal("A mausoleum is being built for you. You have "
                        + seconds / 60 + " minutes.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)))
                .warns(left -> Component.literal(left + " seconds. Kill, or be entombed.").withStyle(ChatFormatting.LIGHT_PURPLE))
                .endsOnce()                                                   // the mausoleum takes a while to close
                .ends(this::entomb);
    }

    public int seconds() { return seconds; }

    @Override
    public Component describe() {
        return Component.literal("The Emperor's Mausoleum: at 100 you have " + seconds / 60 + " minutes (each kill buys " + killBuys
                + " s). Then a mausoleum seals you in, and you climb out as the Fallen Emperor, wearing it.");
    }

    @Override
    public void second(Wielder w) {
        clock.second(this, w);
    }

    /** The mausoleum rises over them now; when it closes, they die. */
    public void entomb(Wielder w) {
        ServerPlayer player = w.player();
        Vec3 ground = player.position();
        Lent.entombs(w.level(), player, RISEN, RISEN + 60, w.key("tomb"));
        Root.apply(player, RISEN + 5, RootRestriction.EVERYTHING);
        Spells.sound(w.level(), ground, SoundEvents.WITHER_SPAWN, .8f, .4f);
        Later.run(w.level(), RISEN, () -> {
            if (!player.isAlive()) return;
            w.state().putBoolean(ENTOMBED, true);
            Lent.doesNotRise(player);                                 // it is his mausoleum that kills them
            w.killOutright();
        });
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        clock.buy(w, killBuys);
    }

    /** Entombed: the uniqueness leaves with the Fallen Emperor, who climbs out where they fell. */
    @Override
    public void died(Wielder w) {
        ServerPlayer player = w.player();
        clock.stop(w);
        if (!w.state().getBooleanOr(ENTOMBED, false)) return;
        w.state().putBoolean(ENTOMBED, false);
        ItemStack taken = DoomClock.takeAway(w);
        FallenCourtier emperor = FallenCourtier.rise(w.level(), player.position(), FallenCourtier.EMPEROR, player, 0, 0, emperorLifetime);
        emperor.setCustomName(Component.literal(player.getName().getString() + ", the Fallen Emperor").withStyle(ChatFormatting.DARK_PURPLE));
        emperor.setCustomNameVisible(true);
        emperor.carry(taken);
        DoomClock.tellNearby(w, Component.literal(player.getName().getString() + " was entombed by " + w.uniqueness().name()
                + ". Something wearing their crown climbs out.").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
