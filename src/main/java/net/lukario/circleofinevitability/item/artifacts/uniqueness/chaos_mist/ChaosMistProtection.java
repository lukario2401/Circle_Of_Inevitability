package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Charges;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Overseer's Protection (Chaos Mist system 5, part 3): the Mist Sphere's passive guard, always on while it is on you.
 *
 *  - Ordinary foes (anything that is no Beyonder: plain mobs, players without a Pathway): half of each blow or shot
 *    bounces back onto the one who made it as a thorns hit from you, and you take only the other half. Each guilty
 *    mark the attacker carries (Guilt, part 4) bounces 10% more, 80% at most. Dormant (carried, not held): a quarter.
 *  - Beyonders (Beyonder mobs and players with a Pathway): a barrier of the Overseer stops their blows and shots
 *    whole, 2 a minute. All its charges come back together 60 s after the last one was spent (120 s dormant). Each stop
 *    punishes the attacker: Weakness II for 10 s, a guilty mark, a push away, and a little Gray. A Beyonder shot is
 *    stopped before it lands (no fire, no potion); the shooter is punished the same way.
 *  - The HUD shows the barrier's charges (left of the hotbar) and, while any are spent, when they come back.
 *
 * Friends (Spells.isFriend), hits that were themselves sent back, explosions, falls and hits from no one are left
 * alone. Every number is in ChaosMistTuning (PROTECTION_*). Part 9 adds sounds and looks through the listeners below;
 * a plain sound and a few particles play already.
 */
public final class ChaosMistProtection implements UniquenessBoon {

    /** The barrier's charges in the Sphere's per-player state (Charges keys: _used, _next). */
    public static final String BARRIER = "chaos_mist_barrier";
    /** The charges the HUD shows now (so it is sent only when it changes). */
    private static final String SHOWN = "chaos_mist_barrier_shown";
    /** HUD names. */
    public static final String HUD_COUNTER = "chaos_mist_barrier", HUD_TIMER = "chaos_mist_barrier_back";
    /** Barrier colour on the HUD: the pale white of the mist. */
    public static final int COLOUR = 0xDCE3EA;

    /** The one boon, as part 1 adds it to the Sphere: .boon(ChaosMistProtection.BOON). */
    public static final ChaosMistProtection BOON = new ChaosMistProtection();

    // =========================
    // Listeners (part 9: sounds and looks; other parts: anything that wants to know)
    // =========================

    /** A blow bounced: 'attacker' took 'bounced', the wielder kept 'kept'. */
    @FunctionalInterface
    public interface BounceListener {
        void bounced(ServerPlayer wielder, LivingEntity attacker, float bounced, float kept);
    }

    /** The barrier stopped a Beyonder's blow or shot worth 'amount'; 'left' charges remain (0: it is down now). */
    @FunctionalInterface
    public interface BarrierListener {
        void stopped(ServerPlayer wielder, LivingEntity attacker, float amount, int left, boolean shot);
    }

    /** The barrier came back: 'charges' of them at once. */
    @FunctionalInterface
    public interface BarrierBackListener {
        void back(ServerPlayer wielder, int charges);
    }

    private static final List<BounceListener> BOUNCED = new ArrayList<>();
    private static final List<BarrierListener> STOPPED = new ArrayList<>();
    private static final List<BarrierBackListener> BACK = new ArrayList<>();

    public static void onBounce(BounceListener listener) { BOUNCED.add(listener); }
    public static void onBarrier(BarrierListener listener) { STOPPED.add(listener); }
    public static void onBarrierBack(BarrierBackListener listener) { BACK.add(listener); }

    /** Plays its own plain sounds and particles (on by default; part 9 may turn them off when it brings its own). */
    public static boolean plainFx = true;

    private ChaosMistProtection() {}

    @Override
    public Component describe() {
        return Component.literal("Overseer's Protection: ordinary foes' blows bounce half their damage back at them (more "
                + "on the guilty). A barrier stops " + ChaosMistTuning.PROTECTION_BARRIER_HITS + " Beyonder blows or shots a minute "
                + "and leaves the attacker weak and guilty. Half strength while not held.");
    }

    // =========================
    // Hooks
    // =========================

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (amount <= 0) return amount;
        ServerPlayer player = w.player();
        LivingEntity attacker = Graft.attackerOf(source);
        if (!shields(player, attacker)) return amount;

        if (Beyonders.isBeyonder(attacker)) {
            if (amount < ChaosMistTuning.PROTECTION_BARRIER_MIN_HIT) return amount;   // a graze: not worth a charge
            if (!stop(w, attacker, amount, source.getDirectEntity() instanceof Projectile)) return amount;
            return 0;
        }
        return bounce(w, attacker, amount);
    }

    @Override
    public boolean deflects(Wielder w, Projectile shot) {
        if (Graft.grafted(shot) || !(shot.getOwner() instanceof LivingEntity shooter)) return false;
        if (!shields(w.player(), shooter) || !Beyonders.isBeyonder(shooter)) return false;
        if (!stop(w, shooter, ChaosMistTuning.PROTECTION_BARRIER_MIN_HIT, true)) return false;
        shot.discard();                       // stopped whole: it neither lands nor flies on
        return true;
    }

    @Override
    public void second(Wielder w) {
        Charges barrier = barrier(w);
        int back = barrier.catchUp();
        if (back > 0) {
            ServerPlayer player = w.player();
            if (plainFx) {
                Spells.sound(w.level(), player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1.3f);
                player.sendOverlayMessage(Component.literal("The Overseer's barrier is back."));
            }
            for (BarrierBackListener l : BACK) l.back(player, back);
        }
        show(w, barrier);
    }

    @Override
    public void idle(Wielder w) {
        if (w.state().contains(SHOWN)) {
            w.state().remove(SHOWN);
            HudCounter.hide(w.player(), HUD_COUNTER);
            HudTimer.hide(w.player(), HUD_TIMER);
        }
    }

    // =========================
    // The two halves
    // =========================

    /** Someone the protection answers: a living attacker other than the wielder, and not their friend. */
    static boolean shields(ServerPlayer player, LivingEntity attacker) {
        return attacker != null && attacker != player && attacker.isAlive() && !Spells.isFriend(player, attacker);
    }

    /** The share of a blow that bounces off an ordinary attacker: half (a quarter dormant), more for the guilty. */
    public static float bounceShare(ServerPlayer player, LivingEntity attacker) {
        float share = ChaosMistTuning.PROTECTION_BOUNCE_SHARE * ChaosMist.power(player);
        int guilt = Math.max(0, Guilt.stacks(attacker, player));
        share += ChaosMistTuning.PROTECTION_BOUNCE_PER_GUILT * guilt;
        return Math.clamp(share, 0f, ChaosMistTuning.PROTECTION_BOUNCE_MAX);
    }

    private static float bounce(Wielder w, LivingEntity attacker, float amount) {
        ServerPlayer player = w.player();
        float share = bounceShare(player, attacker);
        if (share <= 0) return amount;
        float bounced = amount * share;
        if (!Graft.blowBack(player, attacker, bounced)) return amount;   // it did not land (gone, other level, a loop)
        float kept = amount - bounced;
        if (plainFx) {
            Vec3 at = attacker.position().add(0, attacker.getBbHeight() * .6, 0);
            w.level().sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 10, .25, .3, .25, .02);
            Spells.sound(w.level(), at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, .5f, 1.6f);
        }
        for (BounceListener l : BOUNCED) l.bounced(player, attacker, bounced, kept);
        return kept;
    }

    /** Spends a barrier charge on 'attacker' and punishes them. False when the barrier is down. */
    private static boolean stop(Wielder w, LivingEntity attacker, float amount, boolean shot) {
        Charges barrier = barrier(w);
        if (!barrier.take()) return false;
        ServerPlayer player = w.player();
        int left = barrier.left();
        punish(w.level(), player, attacker);
        if (plainFx) {
            Vec3 at = player.position().add(0, player.getBbHeight() * .55, 0);
            w.level().sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 14, .45, .55, .45, .03);
            w.level().sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 24, .6, .7, .6, .05);
            Spells.sound(w.level(), at, left > 0 ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.GLASS_BREAK, 1f, left > 0 ? 1.2f : .8f);
            if (left == 0) player.sendOverlayMessage(Component.literal("The Overseer's barrier is spent."));
        }
        for (BarrierListener l : STOPPED) l.stopped(player, attacker, amount, left, shot);
        show(w, barrier);
        return true;
    }

    /** What a Beyonder gets for striking at the Overseer's charge: Weakness, a guilty mark, a push away, Gray for you. */
    static void punish(ServerLevel level, ServerPlayer player, LivingEntity attacker) {
        attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ChaosMistTuning.PROTECTION_WEAKNESS_TICKS,
                ChaosMistTuning.PROTECTION_WEAKNESS_LEVEL), player);
        Guilt.mark(attacker, player);
        if (attacker.distanceToSqr(player) <= ChaosMistTuning.PROTECTION_PUSH_WITHIN * ChaosMistTuning.PROTECTION_PUSH_WITHIN)
            Spells.push(attacker, player.position(), ChaosMistTuning.PROTECTION_PUSH, .25);
        GrayBar.add(player, ChaosMistTuning.PROTECTION_GRAY_PER_STOP);    // GrayBar scales it by the rate
    }

    // =========================
    // The barrier
    // =========================

    /** The barrier's charges for this wielder: all back together after the wait (60 s held, 120 s carried). */
    public static Charges barrier(Wielder w) {
        return Charges.of(w, BARRIER, ChaosMistTuning.PROTECTION_BARRIER_HITS, rechargeTicks(w.player())).allAtOnce();
    }

    /** The wait for the barrier to come back for this player now. */
    public static int rechargeTicks(ServerPlayer player) {
        return Math.round(ChaosMistTuning.PROTECTION_BARRIER_RECHARGE / Math.max(.25f, ChaosMist.power(player)));
    }

    /** The wielder's barrier, or null when they do not carry the Sphere (for the Ledger, tests, other parts). */
    public static Charges barrier(ServerPlayer player) {
        Wielder w = wielder(player);
        return w == null ? null : barrier(w);
    }

    /** Charges left now (0 without the Sphere). */
    public static int barrierLeft(ServerPlayer player) {
        Charges c = barrier(player);
        return c == null ? 0 : c.left();
    }

    /** Every charge back at once (a fair end of a fight, a test). */
    public static void refillBarrier(ServerPlayer player) {
        Wielder w = wielder(player);
        if (w == null) return;
        barrier(w).refill();
        show(w, barrier(w));
    }

    static Wielder wielder(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return null;
        ItemStack stack = SealedArtifacts.carried(player, ChaosMist.ID);
        if (stack.isEmpty() && !ChaosMist.UNIQUENESS.bound(player)) return null;
        return ChaosMist.UNIQUENESS.wielder(level, player, stack);
    }

    /** Sends the HUD counter (and the wait while it is not full) when the count changed. */
    private static void show(Wielder w, Charges barrier) {
        int left = barrier.left();
        if (w.state().getIntOr(SHOWN, -1) == left) return;
        w.state().putInt(SHOWN, left);
        ServerPlayer player = w.player();
        HudCounter.show(player, HUD_COUNTER, "", "Barrier", left, barrier.max(), left > 0 ? COLOUR : 0x8A8F96);
        if (barrier.full()) HudTimer.hide(player, HUD_TIMER);
        else HudTimer.show(player, HUD_TIMER, "Barrier", barrier.ticksToNext(), COLOUR);
    }

    /** The Entity a hit came from, for tests and other parts: the attacker the protection would answer, or null. */
    public static LivingEntity answers(ServerPlayer player, DamageSource source) {
        LivingEntity attacker = Graft.attackerOf(source);
        return shields(player, attacker) ? attacker : null;
    }

    /** True when 'e' would meet the barrier rather than the bounce. */
    public static boolean meetsBarrier(Entity e) {
        return e instanceof LivingEntity living && Beyonders.isBeyonder(living);
    }
}
