package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Resurrection (the Fool, Sequence 2): death does not hold you. When a blow would kill you, you fall apart into gray fog
 * and stand up again where you died, at half health, unseen for a moment, with every mob that hunted you losing track
 * of you. It works RESURRECTIONS_PER_DAY times; the count starts again one full in-game day (DAY_TICKS) after the first
 * resurrection of the run. Where you died is no place to stand (the void, lava), you come back at the nearest safe
 * spot instead (StandBack.spotNear). Each resurrection fills the Bizarreness meter by RESURRECTION_BIZARRENESS.
 *
 * A death save: it asks FoolDeaths.allowed first, and part 1 orders it last, after the Paper Figurine, Marionette
 * Interchange and Miracle, so a Miracle that is ready is used before a resurrection.
 */
public final class FoolResurrection implements UniquenessBoon {
    /** Miracle Invoker. */
    public static final int SEQUENCE = 2;
    /** Resurrections in one in-game day. */
    public static final int RESURRECTIONS_PER_DAY = 4;
    /** One full in-game day, in ticks: the count starts again this long after the first resurrection. */
    public static final long DAY_TICKS = 24000L;
    /** Health share (0..1) you come back with. */
    public static final float RETURN_HEALTH = .5f;
    /** Ticks of grace (Resistance V) after coming back. */
    public static final int RETURN_GRACE = 80;
    /** Ticks you stay unseen after coming back. */
    public static final int UNSEEN_TICKS = 60;
    /** Ticks the world stays dark for you while you come back together. */
    public static final int DARK_TICKS = 20;
    /** What one resurrection adds to the Bizarreness meter (corruption, 0..100). */
    public static final double RESURRECTION_BIZARRENESS = 8;

    /** Wielder.state keys: resurrections used since the day started, and the game time the day started. */
    public static final String USED = "fool_resurrections", SINCE = "fool_resurrection_since";

    public static final FoolResurrection BOON = new FoolResurrection();

    private FoolResurrection() {}

    @Override
    public int minLevel() {
        return StandardMeter.gate(SEQUENCE);
    }

    @Override
    public boolean worksFor(Wielder w) {
        return w.empowered() && w.corruptionLevel() >= w.uniqueness().requiredLevel(SEQUENCE) && w.uniqueness().inForm(this, w);
    }

    @Override
    public Component describe() {
        return Component.literal("Resurrection (Sequence " + SEQUENCE + "): when you would die, you come back where you fell, "
                + RESURRECTIONS_PER_DAY + " times a day. Fills the Bizarreness meter.");
    }

    // ---------- the daily count

    /** Resurrections used in the current day (0 once the day has passed). */
    public static int used(Wielder w) {
        return dayOver(w) ? 0 : Math.max(0, w.state().getIntOr(USED, 0));
    }

    /** Resurrections still left today. */
    public static int left(Wielder w) {
        return Math.max(0, RESURRECTIONS_PER_DAY - used(w));
    }

    /** True when no day is running, or a full day has passed since its first resurrection. */
    static boolean dayOver(Wielder w) {
        if (!w.state().contains(SINCE)) return true;
        return w.level().getGameTime() - w.state().getLongOr(SINCE, 0L) >= DAY_TICKS;
    }

    /** Spends one resurrection; starts a new day first when the last one is over. */
    static void spend(Wielder w) {
        if (dayOver(w)) {
            w.state().putLong(SINCE, w.level().getGameTime());
            w.state().putInt(USED, 0);
        }
        w.state().putInt(USED, w.state().getIntOr(USED, 0) + 1);
    }

    // ---------- coming back

    @Override
    public boolean savesFromDeath(Wielder w, DamageSource source) {
        if (left(w) <= 0 || !FoolDeaths.allowed(w, source)) return false;
        ServerPlayer player = w.player();
        ServerLevel level = w.level();
        spend(w);

        Vec3 fell = player.position();
        fog(level, fell);
        if (!StandBack.safeHere(player)) {                                    // the void, lava: back at the nearest safe spot
            Vec3 spot = StandBack.spotNear(player, fell);
            if (spot != null) StandBack.place(player, spot);
        }
        StandBack.up(player, RETURN_HEALTH, RETURN_GRACE);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, UNSEEN_TICKS, 0, true, false));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, DARK_TICKS, 0, true, false));
        fog(level, player.position());
        w.uniqueness().addCorruption(player, RESURRECTION_BIZARRENESS);

        int left = left(w);
        player.sendSystemMessage(Component.literal("You come back together out of the fog. "
                + (left == 0 ? "No resurrections left today." : "Resurrections left today: " + left + "."))
                .withStyle(ChatFormatting.GRAY));
        w.reveal(this);
        return true;
    }

    /** Gray fog and a soul's sound where the body falls apart and comes back. */
    static void fog(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1, at.z, 40, .6, .9, .6, .01);
        level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 1, at.z, 12, .4, .7, .4, .03);
        Spells.sound(level, at, SoundEvents.SOUL_ESCAPE.value(), 1f, .8f);
    }
}
