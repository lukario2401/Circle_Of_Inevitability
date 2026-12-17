package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.History;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.combat.Projection;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/**
 * The Fool's Historical Borrowing (Sequence 3): when the wearer drops under a quarter of their health, the fog hands back
 * the health they had 10 seconds ago. Once every few minutes. It restores a past state (setHealth), so it is not healing
 * and nothing that stops healing stops it. Only spent when it gives back at least MIN_GAIN.
 *
 * Built on combat/History (where and how hurt a player was, the last 10 s). Wired on the mask in Fool (part 8's lines).
 */
public final class FoolHistoricalBorrowing implements UniquenessBoon {

    /** The Sequence this power belongs to (Fool.gate: Odd and up). */
    public static final int SEQUENCE = 3;
    /** Under this share of max health it borrows. */
    public static final float BELOW = .25f;
    /** How far back it borrows from (ticks): 10 s, all History keeps. */
    public static final int BACK_TICKS = History.KEEP_TICKS;
    /** The wait before it can borrow again (ticks): 3 minutes. */
    public static final int COOLDOWN_TICKS = 20 * 180;
    /** It only borrows when the past holds at least this much more health. */
    public static final float MIN_GAIN = 2f;

    static final String READY = "fool_borrowing_ready";

    public static final FoolHistoricalBorrowing BOON = new FoolHistoricalBorrowing();

    private FoolHistoricalBorrowing() {}

    @Override
    public Component describe() {
        return Component.literal("Historical Borrowing: under a quarter of your health, you get back the health you had "
                + BACK_TICKS / 20 + " s ago. Once every " + COOLDOWN_TICKS / 1200 + " minutes.");
    }

    @Override
    public int minLevel() {
        return Fool.gate(SEQUENCE);
    }

    // The blow has not landed yet here: look again a tick later, once it has.
    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (amount > 0 && w.isReady(READY)) {
            ServerPlayer player = w.player();
            CompoundTag state = w.state();
            Later.run(w.level(), 1, () -> borrow(player, state));
        }
        return amount;
    }

    // Wounds that never pass through a blow (poison, hunger) get it too.
    @Override
    public void second(Wielder w) {
        borrow(w.player(), w.state());
    }

    /**
     * Borrows if it may: alive, under BELOW, ready in 'state', and the past holds at least MIN_GAIN more. True if it did.
     * Public for tests.
     */
    public static boolean borrow(ServerPlayer player, CompoundTag state) {
        if (!player.isAlive() || !(player.level() instanceof ServerLevel sl)) return false;
        float health = player.getHealth(), max = player.getMaxHealth();
        if (health >= max * BELOW) return false;
        if (sl.getGameTime() < state.getLongOr(READY, 0L)) return false;
        History.Moment then = History.asFarAs(player, BACK_TICKS);
        if (then == null) return false;
        float back = Math.min(max, then.health());
        if (back - health < MIN_GAIN) return false;
        state.putLong(READY, sl.getGameTime() + COOLDOWN_TICKS);

        player.setHealth(back);
        Vec3 chest = player.position().add(0, player.getBbHeight() * .6, 0);
        Vec3 past = then.position().add(0, player.getBbHeight() * .6, 0);
        if (past.distanceToSqr(chest) > .25) ParticleShapes.line(sl, Projection.MIST, past, chest, 3);
        ParticleShapes.burst(sl, Projection.MIST, chest, 24, .03, .12);
        Spells.sound(sl, player.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, .9f, .6f);
        Spells.sound(sl, player.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, .6f, .5f);
        return true;
    }
}
