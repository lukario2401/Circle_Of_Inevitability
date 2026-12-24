package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

/**
 * Owed: for a while no blow is felt, only noted down; afterwards a part of it comes due bit by bit, and that never kills. For a calm that has its
 * price, a borrowed minute, a drunkard's courage, a mask that cracks later. For players and mobs, from any class:
 *
 *   Owed.keep(target, "my_class_calm", 240)              // 12 seconds in which nothing hurts
 *           .share(0.5f)                                 // this much of it comes due (default a half)
 *           .over(120)                                   // in how many ticks, a part each second (default 6 seconds; 0: all at once)
 *           .unshaken()                                  // blows do not throw it back either
 *           .onNoted(amount -> MyFx.tally(sl, target))   // a blow was noted: what it would have done, after armour
 *           .onDue(sum -> MyFx.bill(sl, target))         // the time is up: this is to be paid now (0 is told too)
 *           .onPaid(() -> ...)                           // all of it is paid, or forgiven
 *           .start();                                    // false: it has something to pay already, or is kept by somebody else
 *
 *   Owed.isKept(entity)    Owed.isKept(entity, "my_class_calm")    Owed.isPaying(entity)    Owed.of(entity)      // what is noted, or still to pay
 *   Owed.callIn(entity)     // the calm ends now, and the payment begins
 *   Owed.forgive(entity)    // nothing is owed any more
 *
 * Noted is what a blow comes to after armour, wards and all else, so those keep their worth. Kills of the void and /kill go through. While it pays it is
 * hurt as usual, the payment itself stops at the last half heart, and a new calm cannot begin: it is a loan, not a wall. Leaving the game pays all
 * at once. Whatever takes wards off (Dispel) calls it in. Not saved; a death ends it.
 * Its neighbours: combat/FiledDamage (the blows of one attacker land later), status/StoredDamage (a sum of what was really taken).
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Owed {
    private static final int BEAT = 20;
    /** What a payment leaves at least. */
    private static final float LAST = 1;

    private static final Map<UUID, Owed> KEPT = new HashMap<>();

    private final LivingEntity who;
    private final String name;
    private final int lasts;
    private float share = 0.5f;
    private int over = 120;
    private boolean unshaken;
    private @Nullable DoubleConsumer onNoted;
    private @Nullable Consumer<Float> onDue;
    private @Nullable Runnable onPaid;

    private long until;
    /** Noted while it is kept; what is left to pay after that. */
    private float sum;
    private boolean paying;
    private float part;

    static {
        Dispel.addRule(one -> isKept(one) && callIn(one));
    }

    private Owed(LivingEntity who, String name, int lasts) {
        this.who = who;
        this.name = name;
        this.lasts = Math.max(1, lasts);
    }

    // =========================
    // Beginning
    // =========================

    public static Owed keep(LivingEntity target, String name, int ticks) { return new Owed(target, name, ticks); }

    /** How much of what was noted comes due, 0 to 1. */
    public Owed share(float share) { this.share = Math.clamp(share, 0f, 1f); return this; }
    /** In how many ticks it is paid. */
    public Owed over(int ticks) { this.over = Math.max(0, ticks); return this; }
    public Owed unshaken() { this.unshaken = true; return this; }
    public Owed onNoted(DoubleConsumer action) { this.onNoted = action; return this; }
    public Owed onDue(Consumer<Float> action) { this.onDue = action; return this; }
    public Owed onPaid(Runnable action) { this.onPaid = action; return this; }

    public boolean start() {
        if (who.level().isClientSide() || !who.isAlive() || KEPT.containsKey(who.getUUID())) return false;
        until = who.level().getGameTime() + lasts;
        KEPT.put(who.getUUID(), this);
        return true;
    }

    // =========================
    // Asking
    // =========================

    /** Nothing hurts it now. */
    public static boolean isKept(Entity entity) {
        Owed owed = KEPT.get(entity.getUUID());
        return owed != null && !owed.paying;
    }

    public static boolean isKept(Entity entity, String name) { return isKept(entity) && KEPT.get(entity.getUUID()).name.equals(name); }

    /** The calm is over and it is paying. */
    public static boolean isPaying(Entity entity) {
        Owed owed = KEPT.get(entity.getUUID());
        return owed != null && owed.paying;
    }

    /** What is noted so far, or what is still to pay. */
    public static float of(Entity entity) {
        Owed owed = KEPT.get(entity.getUUID());
        return owed == null ? 0 : owed.sum;
    }

    /** The calm ends now. True if there was one. */
    public static boolean callIn(LivingEntity entity) {
        if (!isKept(entity)) return false;
        KEPT.get(entity.getUUID()).comesDue();
        return true;
    }

    /** All is forgotten, the calm as well. */
    public static void forgive(LivingEntity entity) {
        Owed owed = KEPT.remove(entity.getUUID());
        if (owed != null && owed.onPaid != null) owed.onPaid.run();
    }

    // =========================
    // Paying
    // =========================

    private void comesDue() {
        paying = true;
        sum *= share;
        int parts = Math.max(1, over / BEAT);
        part = sum / parts;
        until = who.level().getGameTime() + (over == 0 ? 0 : BEAT);
        if (onDue != null) onDue.accept(sum);
        if (sum <= 0.01f) forgive(who);
    }

    private void pay(float amount) {
        sum -= amount;
        if (who.getHealth() <= LAST) return;
        who.setHealth(Math.max(LAST, who.getHealth() - amount));
        who.level().broadcastDamageEvent(who, who.damageSources().generic());
    }

    private void tick(long now) {
        if (now < until) return;
        if (!paying) {
            comesDue();
            return;
        }
        pay(Math.min(part, sum));
        until = now + BEAT;
        if (sum <= 0.01f) forgive(who);
    }

    // =========================
    // Events
    // =========================

    // last of all, so what is noted is what the blow would really have done
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onOwedDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (KEPT.isEmpty() || victim.level().isClientSide() || event.getAmount() <= 0 || !isKept(victim) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Owed owed = KEPT.get(victim.getUUID());
        float amount = event.getAmount();
        owed.sum += amount;
        event.setAmount(0);
        if (owed.onNoted != null) owed.onNoted.accept(amount);
    }

    @SubscribeEvent
    public static boolean onOwedKnockBack(LivingKnockBackEvent event) {
        return !KEPT.isEmpty() && !event.getEntity().level().isClientSide() && isKept(event.getEntity()) && KEPT.get(event.getEntity().getUUID()).unshaken;
    }

    @SubscribeEvent
    public static void onOwedServerTick(TickEvent.ServerTickEvent.Post event) {
        for (Owed owed : List.copyOf(KEPT.values())) {
            try {
                if (owed.who.isRemoved() || !owed.who.isAlive()) KEPT.remove(owed.who.getUUID(), owed);
                else owed.tick(owed.who.level().getGameTime());
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("What was owed could not be paid", e);
                KEPT.remove(owed.who.getUUID(), owed);
            }
        }
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onOwedDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) forgive(event.getEntity());
    }

    /** Nobody leaves without paying. */
    @SubscribeEvent
    public static void onOwedLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        callIn(event.getEntity());
        Owed owed = KEPT.remove(event.getEntity().getUUID());
        if (owed != null) owed.pay(owed.sum);
    }

    @SubscribeEvent
    public static void onOwedServerStops(ServerStoppingEvent event) {
        KEPT.clear();
    }
}
