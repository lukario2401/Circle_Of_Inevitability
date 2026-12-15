package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hand_of_order.HandOfOrderFx;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.JusticiarCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * The final verdict: at a full meter the law turns its last case on the wielder. A clock of 'seconds' starts; each
 * guilty thing they kill (a monster, a Charged one, something hunting them) buys 'killBuys' seconds (never past the
 * start). At zero they are executed by their own sword.
 */
public final class FinalVerdictDrawback implements UniquenessDrawback {
    public static final String CLOCK = "verdict_clock", FALLING = "verdict_falling";
    private static final int[] WARN_AT = {60, 30, 10};

    private final int seconds, killBuys;

    public FinalVerdictDrawback(int seconds, int killBuys) {
        this.seconds = seconds;
        this.killBuys = killBuys;
    }

    public int seconds() { return seconds; }

    @Override
    public Component describe() {
        return Component.literal("The final verdict: at a full meter you have " + seconds / 60 + " minutes (each guilty kill buys "
                + killBuys + " s). Then the law executes you.");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        String timer = w.key("final_verdict");
        if (!UniquenessItem.active(this, w) || w.corruption() < Uniqueness.MAX) {
            if (w.state().getIntOr(CLOCK, 0) > 0) HudTimer.hide(player, timer);
            w.state().putInt(CLOCK, 0);
            return;
        }
        if (w.state().getBooleanOr(FALLING, false)) return;
        int clock = w.state().getIntOr(CLOCK, 0) + 1;
        w.state().putInt(CLOCK, clock);
        int left = seconds - clock;
        if (clock == 1) {
            player.sendSystemMessage(Component.literal("The Justiciar has judged every case but yours. "
                    + seconds / 60 + " minutes.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            w.reveal(this);
        }
        HudTimer.show(player, timer, "Final verdict", Math.max(0, left) * 20, 0xB03030);
        for (int warn : WARN_AT)
            if (left == warn) player.sendSystemMessage(Component.literal(warn + " seconds until your sentence. Judge the guilty.")
                    .withStyle(ChatFormatting.RED));
        if (left <= 0) execute(w);
    }

    /** The sentence is carried out on the wielder now (the fist falls a moment later). */
    public void execute(Wielder w) {
        ServerPlayer player = w.player();
        w.state().putBoolean(FALLING, true);
        HandOfOrderFx.execution(w.level(), player, player, "justiciar_final_verdict");
        Later.run(w.level(), HandOfOrderFx.EXECUTION_LANDS, () -> {
            w.state().putBoolean(FALLING, false);
            w.state().putInt(CLOCK, 0);
            if (!player.isAlive()) return;
            HandOfOrderFx.executionStrike(w.level(), player, player, true);
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), Float.MAX_VALUE);
            if (player.isAlive()) player.kill(w.level());
        });
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        int clock = w.state().getIntOr(CLOCK, 0);
        if (clock > 0 && JusticiarCourt.guilty(w.player(), victim)) w.state().putInt(CLOCK, Math.max(1, clock - killBuys));
    }

    @Override
    public void died(Wielder w) {
        HudTimer.hide(w.player(), w.key("final_verdict"));
        w.state().putInt(CLOCK, 0);
        w.state().putBoolean(FALLING, false);
    }
}
