package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFx;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.FallenCourtier;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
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
    private static final int[] WARN_AT = {60, 30, 10};

    private final int seconds, killBuys, emperorLifetime;

    public EmperorsMausoleumDrawback(int seconds, int killBuys, int emperorLifetimeTicks) {
        this.seconds = seconds;
        this.killBuys = killBuys;
        this.emperorLifetime = emperorLifetimeTicks;
    }

    public int seconds() { return seconds; }

    @Override
    public Component describe() {
        return Component.literal("The Emperor's Mausoleum: at 100 you have " + seconds / 60 + " minutes (each kill buys " + killBuys
                + " s). Then a mausoleum seals you in, and you climb out as the Fallen Emperor, wearing it.");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        String timer = w.key("emperors_mausoleum");
        if (!UniquenessItem.active(this, w) || w.corruption() < Uniqueness.MAX) {
            if (w.state().getIntOr(CLOCK, 0) > 0) HudTimer.hide(player, timer);
            w.state().putInt(CLOCK, 0);
            return;
        }
        int clock = w.state().getIntOr(CLOCK, 0) + 1;
        w.state().putInt(CLOCK, clock);
        int left = seconds - clock;
        if (clock == 1)
            player.sendSystemMessage(Component.literal("A mausoleum is being built for you. You have " + seconds / 60
                    + " minutes.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        HudTimer.show(player, timer, "Emperor's Mausoleum", Math.max(0, left) * 20, 0xC080FF);
        for (int warn : WARN_AT)
            if (left == warn) player.sendSystemMessage(Component.literal(warn + " seconds. Kill, or be entombed.").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (left == 0) entomb(w);
    }

    /** The mausoleum rises over them now; when it closes, they die. */
    public void entomb(Wielder w) {
        ServerPlayer player = w.player();
        Vec3 ground = player.position();
        PrinceOfAbolitionFx.raiseMausoleum(w.level(), ground, player.getYRot(), PrinceOfAbolitionFx.MAUSOLEUM_RISEN + 60, w.key("tomb"));
        Root.apply(player, PrinceOfAbolitionFx.MAUSOLEUM_RISEN + 5, RootRestriction.EVERYTHING);
        Spells.sound(w.level(), ground, SoundEvents.WITHER_SPAWN, .8f, .4f);
        Later.run(w.level(), PrinceOfAbolitionFx.MAUSOLEUM_RISEN, () -> {
            if (!player.isAlive()) return;
            w.state().putBoolean(ENTOMBED, true);
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), Float.MAX_VALUE);
            if (player.isAlive()) player.kill(w.level());
        });
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        int clock = w.state().getIntOr(CLOCK, 0);
        if (clock > 0) w.state().putInt(CLOCK, Math.max(1, clock - killBuys));
    }

    /** Entombed: the uniqueness leaves with the Fallen Emperor, who climbs out where they fell. */
    @Override
    public void died(Wielder w) {
        ServerPlayer player = w.player();
        HudTimer.hide(player, w.key("emperors_mausoleum"));
        w.state().putInt(CLOCK, 0);
        if (!w.state().getBooleanOr(ENTOMBED, false)) return;
        w.state().putBoolean(ENTOMBED, false);
        ItemStack stack = SealedArtifacts.carried(player, w.uniqueness().id());
        ItemStack taken = stack.copy();
        if (!stack.isEmpty()) stack.setCount(0);
        FallenCourtier emperor = FallenCourtier.rise(w.level(), player.position(), FallenCourtier.EMPEROR, player, 0, 0, emperorLifetime);
        emperor.setCustomName(Component.literal(player.getName().getString() + ", the Fallen Emperor").withStyle(ChatFormatting.DARK_PURPLE));
        emperor.setCustomNameVisible(true);
        emperor.carry(taken);
        Component news = Component.literal(player.getName().getString() + " was entombed by " + w.uniqueness().name()
                + ". Something wearing their crown climbs out.").withStyle(ChatFormatting.DARK_PURPLE);
        for (ServerPlayer near : w.level().players()) if (near.distanceToSqr(player) < 128 * 128) near.sendSystemMessage(news);
    }
}
