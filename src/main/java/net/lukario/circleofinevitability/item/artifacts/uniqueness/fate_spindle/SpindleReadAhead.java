package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPrying;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictSensation;
import net.lukario.circleofinevitability.combat.Dodge;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Read Ahead (part 2, unsealed): a blow or a shot from someone the bearer holds a thread of uses that thread up and misses. By itself,
 * at most once in READ_AHEAD_EVERY ticks; from the inventory it waits twice as long.
 *
 * WHICH BLOWS: what the Pathway's own Read Ahead can turn (EternalEdictSensation.avoidable): somebody's blow, shot or power that is not
 * certain to land. Never the void, /kill, Certain Death, a strikeThrough, an echo (combat/PassedOn), what would not have hurt anyway
 * (Substitute.isRealHit) or what a raised shield stops.
 *
 * ONE BLOW, ONE THREAD.
 *  - It listens after everything that costs nothing (NORMAL and above) and before what is used up in the bearer's place (LOW: a
 *    Substitute). A blow that was stopped already never gets here, so it spends nothing.
 *  - The Pathway's own Read Ahead, while it runs, answers alone.
 *  - A shot that was read flies on: it is remembered (Dodge) and costs nothing when it touches them again.
 *  - A blow that FiledDamage would hold back is judged as it is struck, just before it is filed; when a filed one lands, this has had
 *    its say.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpindleReadAhead implements UniquenessBoon {
    static final SpindleReadAhead BOON = new SpindleReadAhead();

    /** Seen no further off the bearer's look than this, a blow meets the raised shield. */
    private static final double SHIELD_ANGLE = 90;
    private static final String WAITS = "fate_spindle_read_ahead";

    private SpindleReadAhead() {}

    @Override
    public int minLevel() {
        return FateSpindle.UNSEALED;
    }

    @Override
    public Component describe() {
        return Component.literal("Read Ahead: a blow or shot from someone you hold a thread of uses " + SpindleTuning.READ_AHEAD_THREADS
                + " thread up and misses, at most every " + SpindleTuning.READ_AHEAD_EVERY / 20 + " s (" + SpindleTuning.READ_AHEAD_EVERY / 10 + " s from the inventory).");
    }

    // =========================
    // The blow
    // =========================

    /** True: it misses. */
    static boolean reads(ServerPlayer player, DamageSource source, float amount) {
        Projectile shot = source.getDirectEntity() instanceof Projectile one ? one : null;
        if (shot != null && Dodge.dodged(player, shot)) return true;                                    // read once: it flies on
        if (!(source.getEntity() instanceof LivingEntity striker) || SpindleThreads.count(player, striker) < SpindleTuning.READ_AHEAD_THREADS) return false;
        if (Timers.active(player, WAITS) || !player.isAlive() || !FateSpindle.unsealed(player)) return false;
        if (!EternalEdictSensation.avoidable(player, source) || !Substitute.isRealHit(player, source, amount) || PassedOn.now()) return false;
        if (EternalEdictPrying.isReadingAhead(player) || player.isBlocking() && Threats.angleOff(player, (shot != null ? shot : striker).position()) <= SHIELD_ANGLE) return false;
        if (!SpindleThreads.spendAll(player, striker, SpindleTuning.READ_AHEAD_THREADS)) return false;
        Timers.start(player, WAITS, FateSpindle.awake(player) ? SpindleTuning.READ_AHEAD_EVERY : SpindleTuning.READ_AHEAD_EVERY * 2);
        if (shot != null) Dodge.remember(player, shot);
        if (SpindleFoes.isFoe(player, striker)) SpindleFoes.fought(player);                             // it was struck at them, though it missed
        FateSpindleFx.readAhead(player, striker);
        SpindlePowers.say(player, "You had read that blow.");
        return true;
    }

    // Between NORMAL (wards, guards and shields that lose nothing by it) and LOW (Substitute and the like, which are used up)
    @SubscribeEvent(priority = Priority.LOW + 32)
    public static boolean onSpindleReadsAhead(LivingAttackEvent event) {
        return event.getEntity() instanceof ServerPlayer player && !FiledDamage.isLanding() && reads(player, event.getSource(), event.getAmount());
    }

    // Before FiledDamage (HIGH), and only for what it would hold back: such a blow never gets as far as the listener above.
    // What listens beside FiledDamage has not had its say yet, so it is asked here: Feel the Change steps out of it for nothing, now or when
    // it lands, and nothing at all reaches whoever is hidden or invulnerable.
    @SubscribeEvent(priority = Priority.HIGH + 32)
    public static boolean onSpindleReadsFiledBlow(LivingAttackEvent event) {
        return event.getEntity() instanceof ServerPlayer player && FiledDamage.wouldFile(player, event.getSource(), event.getAmount())
                && !EternalEdictSensation.isFeelingTheChange(player) && !Concealment.isHidden(player) && !Invulnerable.isGranted(player)
                && reads(player, event.getSource(), event.getAmount());
    }

    /** How long until it can read another blow (ticks). */
    static int waits(ServerPlayer player) {
        return Timers.left(player, WAITS);
    }

    // (nothing to end: the wait runs on, so that closing the eye and opening it again is no way round it)
}
