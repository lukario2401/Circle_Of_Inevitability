package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.JusticiarCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.DoomClock;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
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

    private final int seconds, killBuys;
    private final DoomClock clock;

    public FinalVerdictDrawback(int seconds, int killBuys) {
        this.seconds = seconds;
        this.killBuys = killBuys;
        this.clock = DoomClock.of(CLOCK, "final_verdict", "Final verdict", 0xB03030, seconds)
                .pausedWhile(w -> w.state().getBooleanOr(FALLING, false))     // the fist is already falling
                .starts(w -> {
                    w.player().sendSystemMessage(Component.literal("The Justiciar has judged every case but yours. "
                            + seconds / 60 + " minutes.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    w.reveal(this);
                })
                .warns(left -> Component.literal(left + " seconds until your sentence. Judge the guilty.").withStyle(ChatFormatting.RED))
                .ends(this::execute);
    }

    public int seconds() { return seconds; }

    @Override
    public Component describe() {
        return Component.literal("The final verdict: at a full meter you have " + seconds / 60 + " minutes (each guilty kill buys "
                + killBuys + " s). Then the law executes you.");
    }

    @Override
    public void second(Wielder w) {
        clock.second(this, w);
    }

    /** The sentence is carried out on the wielder now (the fist falls a moment later). */
    public void execute(Wielder w) {
        ServerPlayer player = w.player();
        w.state().putBoolean(FALLING, true);
        JusticiarPathwayFx.execution(w.level(), player, player, "justiciar_final_verdict");
        Later.run(w.level(), JusticiarPathwayFx.EXECUTION_LANDS, () -> {
            w.state().putBoolean(FALLING, false);
            w.state().putInt(CLOCK, 0);
            if (!player.isAlive()) return;
            JusticiarPathwayFx.executionStrike(w.level(), player, player, true);
            w.killOutright();
        });
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        if (clock.running(w) && JusticiarCourt.guilty(w.player(), victim)) clock.buy(w, killBuys);
    }

    @Override
    public void died(Wielder w) {
        clock.stop(w);
        w.state().putBoolean(FALLING, false);
    }
}
