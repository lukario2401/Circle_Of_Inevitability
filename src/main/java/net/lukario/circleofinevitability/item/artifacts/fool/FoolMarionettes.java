package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.combat.Binding;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.MarionetteGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Spirit Body Threads (Fool, Sequence 5), a passive of the sealed Fool mask: every hit you land on a mob tightens the
 * threads of its spirit body and slows it more. If nobody else hurts it for QUIET_SECONDS it becomes your marionette
 * and fights for you, MAX at most. Players and great beings (bosses) have no threads you can take.
 *
 * The hold itself is a shared combat/Binding (THREAD_HOLD), the marionettes a shared status/MarionetteGroup (GROUP)
 * over status/Marionette, so they fight, follow and count as your allies the way every marionette does. Hits from
 * your own side (your marionettes, pets, friends) do not count as "someone else". The look is in FoolThreadsFx.
 *
 * The threads spread (luka 2026-12-17): each hit one of your marionettes lands tightens the mob's threads like your
 * own hit (the same stacks), and once they reach SPREAD_AT the mob is your marionette at once, no quiet wait needed
 * (spreads()), as long as you hold fewer than MAX; with no room left its hits only tighten the threads.
 * Take the mask off (or the power stops working) for RELEASE_GRACE_SECONDS and every marionette is let go.
 *
 * For other parts:
 *   FoolMarionettes.of(player)                 // alive, loaded, in the player's world, nearest first
 *   FoolMarionettes.nearest(player, 16)        // or null
 *   FoolMarionettes.isMarionetteOf(entity, player)
 *   FoolMarionettes.THREADS                    // the boon to register on the Fool Uniqueness
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FoolMarionettes {

    /** The Sequence of Spirit Body Threads (Marionettist): gated through the Uniqueness's own gate. */
    public static final int SEQUENCE = 5;
    /** Marionettes held at once. */
    public static final int MAX = 3;
    /** The most stacks the threads reach (Slowness I..V). */
    public static final int MAX_TENSION = 5;
    /** Seconds nobody else may hurt the mob before it is yours. */
    public static final int QUIET_SECONDS = 10;
    /** Further from you than this and the threads slip. */
    public static final double LEASH = 32;
    /** From this many stacks the threads are taut: paler, one to your hand, and the mob is also weakened. */
    public static final int TAUT_FROM = 3;
    /** How long each slow lasts (refreshed every second while held). */
    public static final int SLOW_TICKS = 40;
    /** How long a marionette serves before its time is topped up again (while you keep the power). */
    public static final int MARIONETTE_TICKS = 20 * 60 * 20;
    /** Topped up once fewer than this many ticks are left. */
    public static final int TOP_UP_BELOW = 20 * 60 * 5;
    /** Seconds between top-up checks and between the faint links drawn to your marionettes. */
    public static final int TOP_UP_EVERY_SECONDS = 30, LINK_EVERY_SECONDS = 5;
    /** Links are drawn to marionettes this close. */
    public static final double LINK_RANGE = 24;
    /** Thread stacks (from your hits and your marionettes' together) at which a marionette's hit takes the mob. */
    public static final int SPREAD_AT = 4;
    /** Seconds the power may stop working before every marionette is let go. */
    public static final int RELEASE_GRACE_SECONDS = 5;

    /** The marionettes this power holds (saved on each one under this group name). */
    public static final MarionetteGroup GROUP = MarionetteGroup.of("fool_spirit_threads", FoolUnsealed.MAX_UNSEALED);

    /** The boon: register it on the Fool Uniqueness (part 1). */
    public static final Threads THREADS = new Threads();

    /** The threads on mobs not yet taken. */
    public static final Binding THREAD_HOLD = Binding.of("fool_spirit_threads")
            .maxStacks(MAX_TENSION)
            .quietTicks(QUIET_SECONDS * 20)
            .leash(LEASH)
            .canBind(FoolMarionettes::canTake)
            .keepWhile(holder -> holder instanceof ServerPlayer player && working(player))
            .completeWhen((holder, target) -> holder instanceof ServerPlayer player && !full(player))
            .onTighten((sl, holder, target, stacks) -> {
                slow(target, stacks);
                FoolThreadsFx.tightened(sl, holder, target, stacks);
            })
            .onHeld((sl, holder, target, stacks) -> {
                slow(target, stacks);
                FoolThreadsFx.held(sl, holder, target, stacks);
                if (holder instanceof ServerPlayer player && full(player) && FoolMarionettes.THREAD_HOLD.quietLeft(target) == 0)
                    player.sendOverlayMessage(Component.literal("Your threads already hold " + max(player) + " marionettes."));
            })
            .onLoosen((sl, holder, target, stacks) -> FoolThreadsFx.loosened(sl, target))
            .onSlip((sl, holder, target, why) -> {
                if (target == null || !target.isAlive()) return;                  // it died or is gone: nothing to see
                FoolThreadsFx.slipped(sl, target.position().add(0, target.getBbHeight() + .4, 0));
                if (why == Binding.Slip.LEASH && holder instanceof ServerPlayer player)
                    player.sendOverlayMessage(Component.literal("The threads slip from your fingers."));
            })
            .onComplete((sl, holder, target) -> {
                if (holder instanceof ServerPlayer player && target instanceof Mob mob) claim(sl, player, mob);
            });

    /** Marionettes whose owner's power stopped working: mob id -> game time it was first seen stopped. */
    private static final Map<UUID, Long> STOPPED_SINCE = new HashMap<>();

    private FoolMarionettes() {}

    // =========================
    // For other parts
    // =========================

    /** The owner's marionettes that are alive, loaded and in the owner's world, nearest first. */
    public static List<Mob> of(ServerPlayer owner) {
        return GROUP.of(owner);
    }

    /** The owner's nearest marionette within 'range', or null. */
    public static @Nullable Mob nearest(ServerPlayer owner, double range) {
        return GROUP.nearest(owner, range);
    }

    /** The owner's marionette nearest to 'at' within 'range' of it, or null. */
    public static @Nullable Mob nearestTo(ServerPlayer owner, Vec3 at, double range) {
        Mob best = null;
        double bestDistance = range * range;
        for (Mob mob : GROUP.of(owner)) {
            double d = mob.position().distanceToSqr(at);
            if (d <= bestDistance) {
                best = mob;
                bestDistance = d;
            }
        }
        return best;
    }

    /** How many marionettes the player may hold now: MAX sealed, FoolUnsealed.MAX_UNSEALED unsealed. */
    public static int max(ServerPlayer player) {
        return FoolUnsealed.unsealed(player) ? FoolUnsealed.MAX_UNSEALED : MAX;
    }

    /** They hold as many as they may. */
    public static boolean full(ServerPlayer player) {
        return GROUP.count(player) >= max(player);
    }

    /** Thread stacks at which a marionette's hit takes the mob: SPREAD_AT sealed, FoolUnsealed.SPREAD_AT_UNSEALED unsealed. */
    public static int spreadAt(ServerPlayer player) {
        return FoolUnsealed.unsealed(player) ? FoolUnsealed.SPREAD_AT_UNSEALED : SPREAD_AT;
    }

    /** Sealed again: keep the 'keep' with the most time left, let the rest go. */
    static void trimTo(ServerLevel sl, ServerPlayer player, int keep) {
        List<Mob> held = GROUP.of(player);
        held.sort(java.util.Comparator.<Mob>comparingInt(Marionette::ticksLeft).reversed());
        for (int i = keep; i < held.size(); i++) {
            FoolThreadsFx.released(sl, held.get(i));
            Marionette.release(held.get(i));
        }
    }

    /** 'entity' is one of 'owner''s Spirit Body Threads marionettes. */
    public static boolean isMarionetteOf(@Nullable Entity entity, @Nullable Player owner) {
        return GROUP.isOf(entity, owner);
    }

    // =========================
    // The rules
    // =========================

    /** Spirit Body Threads works for this player now (the boon is active on a Uniqueness they carry). */
    public static boolean working(ServerPlayer player) {
        for (var boon : Uniquenesses.boons(player)) if (boon.getValue() == THREADS) return true;
        return false;
    }

    /** The wielder Spirit Body Threads works through for this player, or null. */
    static @Nullable Wielder wielder(ServerPlayer player) {
        for (var boon : Uniquenesses.boons(player)) if (boon.getValue() == THREADS) return boon.getKey();
        return null;
    }

    /** Whose threads 'holder' may take: a mob, not great, not on their side, nobody's marionette or friend. */
    static boolean canTake(LivingEntity holder, LivingEntity target) {
        return holder instanceof ServerPlayer && target instanceof Mob && target.isAlive() && !Spells.isGreat(target)
                && !Spells.isFriend(holder, target) && !Marionette.isMarionette(target) && !MobFriends.isFriendMob(target);
    }

    /** Slower with each stack; weakened too once the threads are taut. */
    static void slow(LivingEntity target, int stacks) {
        if (stacks <= 0) return;
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS, Math.min(stacks, MAX_TENSION) - 1));
        if (stacks >= TAUT_FROM) target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, SLOW_TICKS, stacks - TAUT_FROM));
    }

    /** The quiet window passed: the mob is the player's marionette. False if it could not be taken. */
    static boolean claim(ServerLevel sl, ServerPlayer player, Mob mob) {
        if (full(player) || !canTake(player, mob) || !GROUP.take(mob, player, MARIONETTE_TICKS)) return false;
        if (FoolUnsealed.unsealed(player)) FoolUnsealed.strengthen(mob);
        mob.removeEffect(MobEffects.SLOWNESS);                  // it moves freely again, for you
        mob.removeEffect(MobEffects.WEAKNESS);
        mob.setPersistenceRequired();                           // a marionette does not wander off into nothing
        FoolThreadsFx.claimed(sl, player, mob);
        Wielder wielder = wielder(player);
        if (wielder != null) wielder.reveal(THREADS);
        player.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + " is your marionette ("
                + GROUP.count(player) + "/" + max(player) + ")."));
        return true;
    }

    // =========================
    // The boon
    // =========================

    /** The passive itself: hits tighten threads; once a second it keeps your marionettes and fills the meter. */
    public static final class Threads implements UniquenessBoon {
        private static final String TOP_UP = "fool_threads_top_up";
        private static final String LINK = "fool_threads_link";

        private Threads() {}

        @Override
        public Component describe() {
            return Component.literal("Spirit Body Threads (Sequence " + SEQUENCE + "): every hit tightens a mob's threads and "
                    + "slows it more. If no one else hurts it for " + QUIET_SECONDS + " s it becomes your marionette ("
                    + MAX + " at most, " + FoolUnsealed.MAX_UNSEALED + " unsealed). Your marionettes' hits tighten threads too: at " + SPREAD_AT
                    + " (" + FoolUnsealed.SPREAD_AT_UNSEALED + " unsealed) the mob is yours at once.");
        }

        /** Sequence 5, through whatever gate the Uniqueness declares (the standard meter: from the start). */
        @Override
        public boolean worksFor(Wielder wielder) {
            return wielder.empowered() && wielder.corruptionLevel() >= wielder.uniqueness().requiredLevel(SEQUENCE)
                    && wielder.uniqueness().inForm(this, wielder);
        }

        @Override
        public void struck(Wielder wielder, LivingEntity victim) {
            if (victim instanceof Mob) THREAD_HOLD.tighten(wielder.player(), victim);
        }

        @Override
        public void second(Wielder wielder) {
            ServerPlayer player = wielder.player();
            List<Mob> held = GROUP.of(player);
            if (held.isEmpty()) return;
            if (wielder.every(TOP_UP, TOP_UP_EVERY_SECONDS))
                for (Mob mob : held) if (Marionette.ticksLeft(mob) < TOP_UP_BELOW) GROUP.take(mob, player, MARIONETTE_TICKS);
            if (wielder.every(LINK, LINK_EVERY_SECONDS))
                for (Mob mob : held) if (player.distanceToSqr(mob) <= LINK_RANGE * LINK_RANGE) FoolThreadsFx.link(wielder.level(), player, mob);
        }

        @Override
        public void idle(Wielder wielder) {
            THREAD_HOLD.letGoAll(wielder.player());              // threads not yet taken slip at once
        }
    }

    // =========================
    // Events
    // =========================

    /** Once a second per marionette: let it go once its owner's power has stopped for RELEASE_GRACE_SECONDS. */
    @SubscribeEvent
    public static void onFoolMarionetteTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        if ((mob.tickCount + mob.getId()) % 20 != 0 || !GROUP.isMember(mob)) return;
        UUID owner = Marionette.masterId(mob);
        ServerPlayer player = owner == null ? null : sl.getServer().getPlayerList().getPlayer(owner);
        if (player == null) return;                             // offline or gone: Marionette lets it go itself
        if (working(player)) {
            STOPPED_SINCE.remove(mob.getUUID());
            return;
        }
        long now = sl.getGameTime();
        long since = STOPPED_SINCE.computeIfAbsent(mob.getUUID(), id -> now);
        if (now - since < RELEASE_GRACE_SECONDS * 20L) return;
        STOPPED_SINCE.remove(mob.getUUID());
        FoolThreadsFx.released(sl, mob);
        Marionette.release(mob);
    }

    /**
     * The threads spread: when one of a player's marionettes hits a mob, its threads tighten as if the player had hit
     * it (the tick after, if it lived through the hit); at SPREAD_AT stacks it is taken.
     */
    @SubscribeEvent
    public static void onFoolMarionetteHit(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || !(event.getSource().getEntity() instanceof Mob attacker)) return;
        ServerPlayer player = ownerOf(sl, attacker);
        if (player == null || !(victim instanceof Mob mob) || !canTake(player, mob)) return;
        Later.run(sl, 1, () -> spreads(sl, player, attacker, mob));
    }

    /** The online owner whose power works, of 'marionette' if it is one of this group's; else null. */
    static @Nullable ServerPlayer ownerOf(ServerLevel sl, Entity marionette) {
        if (!GROUP.isMember(marionette)) return null;
        UUID owner = Marionette.masterId(marionette);
        ServerPlayer player = owner == null ? null : sl.getServer().getPlayerList().getPlayer(owner);
        return player != null && working(player) ? player : null;
    }

    /** 'from' (one of the player's marionettes) hit 'mob': its threads tighten; at SPREAD_AT it is taken. True if taken. */
    public static boolean spreads(ServerLevel sl, ServerPlayer player, Mob from, Mob mob) {
        if (!mob.isAlive() || !canTake(player, mob)) return false;
        int stacks = THREAD_HOLD.tighten(player, mob);
        if (stacks < spreadAt(player) || full(player)) return false;
        THREAD_HOLD.letGo(mob);
        if (!claim(sl, player, mob)) return false;
        FoolThreadsFx.spread(sl, from, mob);
        if (from.getTarget() == mob) from.setTarget(null);
        return true;
    }

    @SubscribeEvent
    public static void onFoolMarionetteDeath(LivingDeathEvent event) {
        STOPPED_SINCE.remove(event.getEntity().getUUID());
        // unsealed: a dying marionette bursts into paper daggers
        if (event.getEntity() instanceof Mob dead && dead.level() instanceof ServerLevel deadIn) {
            ServerPlayer owner = ownerOf(deadIn, dead);
            if (owner != null && FoolUnsealed.unsealed(owner)) FoolUnsealed.deathBurst(deadIn, owner, dead);
        }
        // a kill by one of your marionettes steadies you like your own (FoolDownsides.LosingControl)
        if (event.getEntity().level() instanceof ServerLevel sl && event.getSource().getEntity() instanceof Mob killer) {
            ServerPlayer player = ownerOf(sl, killer);
            if (player != null) {
                FoolDownsides.LosingControl.marionetteKilled(player);
                FoolUnsealed.marionetteKilled(player);
            }
        }
    }
}
