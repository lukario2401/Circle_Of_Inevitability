package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Veil: sneak and hold still for 'stillSeconds' in the dark (Tentacles.inDark) and the wielder vanishes (status/
 * Concealment): unseen, untouchable and untargetable. Per mode it lasts 'seconds' seconds; 0 means for as long as they
 * like: it is renewed every second until they let go of sneak and then sneak still for 'stillSeconds' again, which
 * brings them back. Attacking also brings them back (Concealment.BREAKS_ON_ATTACK), and that first blow (or any blow in
 * the 3 seconds after the veil ends) does 'ambush' times the damage. After the veil the darkness needs 'cooldownSeconds'
 * before it hides them again. FoundAlwaysDrawback can bar it for a while (BARRED_UNTIL).
 */
public final class VeilBoon implements UniquenessBoon {
    static final String STILL = "veil_still", X = "veil_x", Y = "veil_y", Z = "veil_z", ON = "veil_on",
            RELEASED = "veil_released", READY = "veil_ready", STRIKE = "veil_strike_until";
    /** Game time before which the veil will not hide them (set by FoundAlwaysDrawback). */
    public static final String BARRED_UNTIL = "veil_barred_until";
    private static final int STRIKE_TICKS = 60;
    /** How long each renewal hides them in the endless mode; renewed every second, so it never runs out. */
    private static final int RENEW = 60;

    private final int stillSeconds, cooldownSeconds;
    private final int[] seconds;
    private final float ambush;

    public VeilBoon(int stillSeconds, int[] seconds, int cooldownSeconds, float ambush) {
        this.stillSeconds = stillSeconds;
        this.seconds = seconds;
        this.cooldownSeconds = cooldownSeconds;
        this.ambush = ambush;
    }

    @Override
    public Component describe() {
        StringBuilder last = new StringBuilder();
        for (int i = 0; i < seconds.length; i++) {
            if (i > 0) last.append(" / ");
            last.append(seconds[i] == 0 ? "as long as you like" : seconds[i] + " s");
        }
        return Component.literal("Veil: sneak still for " + stillSeconds + " s in the dark to vanish, unseen and untouchable ("
                + last + "; sneak still again to come back). Your first blow out of it does x" + fmt(ambush) + " damage. "
                + cooldownSeconds + " s before it hides you again.");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        CompoundTag state = w.state();
        long now = w.level().getGameTime();
        boolean on = state.getBooleanOr(ON, false);

        // held still while sneaking?
        boolean still = player.isShiftKeyDown()
                && player.distanceToSqr(state.getDoubleOr(X, 0), state.getDoubleOr(Y, 0), state.getDoubleOr(Z, 0)) < .04;
        state.putDouble(X, player.getX());
        state.putDouble(Y, player.getY());
        state.putDouble(Z, player.getZ());
        int stillFor = still ? state.getIntOr(STILL, 0) + 1 : 0;
        state.putInt(STILL, stillFor);

        if (on) {
            if (!Concealment.isHidden(player)) {                  // ran out, or something broke it
                end(w, now, false);
                return;
            }
            if (!player.isShiftKeyDown()) state.putBoolean(RELEASED, true);
            if (state.getBooleanOr(RELEASED, false) && stillFor >= stillSeconds) {
                end(w, now, true);                                // they chose to come back
                return;
            }
            if (w.at(seconds) == 0) Concealment.hide(player, RENEW);
            return;
        }

        if (stillFor < stillSeconds || !Tentacles.inDark(player) || Concealment.isHidden(player)) return;
        if (now < state.getLongOr(READY, 0L) || now < state.getLongOr(BARRED_UNTIL, 0L)) return;
        int ticks = w.at(seconds) == 0 ? RENEW : w.at(seconds) * 20;
        Concealment.hide(player, ticks);
        if (!Concealment.isHidden(player)) return;                // a Decree forbade it
        state.putBoolean(ON, true);
        state.putBoolean(RELEASED, false);
        state.putInt(STILL, 0);
        w.hear(SoundEvents.WARDEN_HEARTBEAT, .8f, .6f);
        w.reveal(this);
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        if (Tentacles.lashing()) return amount;                   // a tentacle's lash is not their first blow
        CompoundTag state = w.state();
        long now = w.level().getGameTime();
        boolean veiled = state.getBooleanOr(ON, false);
        if (!veiled && now > state.getLongOr(STRIKE, 0L)) return amount;
        if (veiled) end(w, now, false);                           // the blow tore the veil (Concealment.BREAKS_ON_ATTACK)
        state.remove(STRIKE);
        w.hear(SoundEvents.SCULK_CLICKING, 1f, .5f);
        return amount * ambush;
    }

    @Override
    public void idle(Wielder w) {
        if (w.state().getBooleanOr(ON, false)) end(w, w.level().getGameTime(), true);
    }

    /** The veil is over: bring them back if still hidden, open the ambush window and start the cooldown. */
    private void end(Wielder w, long now, boolean reveal) {
        CompoundTag state = w.state();
        if (reveal) Concealment.reveal(w.player());
        state.putBoolean(ON, false);
        state.putBoolean(RELEASED, false);
        state.putInt(STILL, 0);
        state.putLong(STRIKE, now + STRIKE_TICKS);
        state.putLong(READY, now + cooldownSeconds * 20L);
        HudTimer.show(w.player(), "veil", "Veil", cooldownSeconds * 20, 0x6A4AA0);
    }

    private static String fmt(float f) {
        return f == (int) f ? String.valueOf((int) f) : String.valueOf(f);
    }
}
