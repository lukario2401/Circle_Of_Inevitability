package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.DamageFx;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

/**
 * Both Outcomes (round 2 part B, the Uncertainty aspect). Under the mist it is uncertain whether a blow landed, so
 * sometimes it did both: each hit of the holder's has ECHO_CHANCE (12%) x the Sequence gap's scale x power to happen
 * twice. ECHO_DELAY_TICKS (0.3 s) later "the hit that also happened" lands for ECHO_SHARE (50%) of the first, as magic
 * credited to the holder (a guilty target's Accusation bonus counts again). Once per target every
 * ECHO_TARGET_COOLDOWN_TICKS (1 s). An echo never echoes, and a hit that was sent back (thorns, a shifted blow) never
 * echoes. It is the other side of downside 3 (Uncertainty cuts both ways: some of your crits fizzle). Pays GRAY_PER_ECHO.
 *
 *   BothOutcomes.echoing()        // true while an echo is being dealt (so other powers can leave it alone)
 *   BothOutcomes.echo(player, target, amount)   // deals one now (no roll, no delay)
 */
public final class BothOutcomes implements UniquenessBoon {

    public static final BothOutcomes BOON = new BothOutcomes();

    /** On the target: game time before which no new echo. */
    static final String REST = "circle_of_inevitability_chaos_mist_echo_rest";

    private static boolean echoing;

    private BothOutcomes() {}

    @Override
    public Component describe() {
        return Component.literal("Both Outcomes: " + WhiteMistBoon.percent(ChaosMistTuning.ECHO_CHANCE)
                + " of your hits also happened a second time, a moment later, for " + WhiteMistBoon.percent(ChaosMistTuning.ECHO_SHARE)
                + " of the damage. Less against higher Sequences.");
    }

    /** True while an echo is being dealt. */
    public static boolean echoing() {
        return echoing;
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        if (echoing || amount <= 0 || Graft.isSentBack(source)) return amount;
        ServerPlayer player = w.player();
        if (victim == player || !victim.isAlive() || !(victim.level() instanceof ServerLevel sl)) return amount;
        if (victim.getPersistentData().getLongOr(REST, 0L) > sl.getGameTime()) return amount;
        if (!MistOdds.holds(player) || !MistOdds.roll(MistOdds.chance(ChaosMistTuning.ECHO_CHANCE, player, victim))) return amount;
        victim.getPersistentData().putLong(REST, sl.getGameTime() + Math.max(0, ChaosMistTuning.ECHO_TARGET_COOLDOWN_TICKS));
        float second = (float) (amount * ChaosMistTuning.ECHO_SHARE);
        UUID id = victim.getUUID();
        Later.run(sl, Math.max(1, ChaosMistTuning.ECHO_DELAY_TICKS), () -> {
            if (sl.getEntity(id) instanceof LivingEntity target && target.isAlive() && player.isAlive()) echo(player, target, second);
        });
        return amount;
    }

    /** The hit that also happened, now: 'amount' as magic credited to 'player'. True when it landed. */
    public static boolean echo(ServerPlayer player, LivingEntity target, float amount) {
        if (amount <= 0 || !(target.level() instanceof ServerLevel sl) || echoing) return false;
        echoing = true;
        try {
            DamageFx.credit(player, target);
            target.invulnerableTime = 0;
            boolean hit = target.hurtServer(sl, sl.damageSources().indirectMagic(player, player), amount);
            if (hit) {
                ChaosAspectFx.echo(target);
                MistOdds.gray(player, ChaosMistTuning.GRAY_PER_ECHO);
            }
            return hit;
        } finally {
            echoing = false;
        }
    }
}
