package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * StandsOn: whoever should be dead stays on their feet for a few more seconds, at half a heart, and lives if somebody heals them in that
 * time. For a surgeon who took out what can be done without, a last stand, a rage that does not notice. For players and mobs, from any class:
 *
 *   StandsOn.lend(friend, "my_class_last_stand", 1200, 100)    // within a minute: 5 more seconds once they should die
 *           .shows("You should be dead", 0xD9EE7A)             // a clock by the hotbar while they stand
 *           .onStand(one -> MyFx.stands(one))                  // the blow that should have killed them
 *           .onLive(one -> MyFx.breathes(one))                 // somebody healed them
 *           .onFall(one -> MyFx.falls(one));                   // nobody did: right before they die
 *   StandsOn.isReady(entity)   StandsOn.isStanding(entity)   StandsOn.ticksLeft(entity)   StandsOn.end(entity)   // end: taken away, or they fall now
 *
 * While they stand nothing brings them down and nothing keeps them from fighting. What heals them is a spell (combat/Healing) or a heart or
 * more at once (a potion, a golden heart): the slow healing of a full stomach or of Regeneration does nothing for them. If nobody comes they
 * die of what killed them, and it is their killer's kill. That death can be answered by a ward like any other.
 *
 * It is no wall: /kill, the void, Spells.strikeThrough and a Decree against RESURRECTION kill at once, also while they stand. A DeathWard is
 * asked first, and this one is kept then. Lending again replaces the old one (not while they stand), once used it is gone. Whoever leaves the game while they stand
 * stands on, for the whole time, when they come back; the rest is not saved. Its neighbours: status/DeathWard (saves at once), status/Lingering
 * (a spirit that comes back), status/Owed (no blow is felt now, and paid later).
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StandsOn {

    /** Health they stand at: half a heart. */
    public static final float HEALTH = 1;
    /** This much health at once saves them even when it is no spell. */
    public static final float WORTH = 2;

    /** On a player who left while standing: for how many ticks they stand when they are back. */
    private static final String SAVED = "circle_of_inevitability_stands_on";
    private static final String CLOCK = "stands_on";

    private static final Map<UUID, StandsOn> ALL = new HashMap<>();

    private LivingEntity one;
    private final String name;
    private final int stands;
    private long until;                 // of the gift while it waits, of the last seconds once they stand
    private boolean standing;
    private @Nullable DamageSource killer;
    private String label = "";
    private int rgb;
    private Consumer<LivingEntity> onStand = who -> {}, onLive = who -> {}, onFall = who -> {};

    private StandsOn(LivingEntity one, String name, int waits, int stands) {
        this.one = one;
        this.name = name;
        this.stands = Math.max(1, stands);
        this.until = one.level().getGameTime() + Math.max(1, waits);
    }

    // =========================
    // API
    // =========================

    /** For 'waits' ticks this one can stand on for 'stands' ticks after the blow that should kill them. */
    public static StandsOn lend(LivingEntity one, String name, int waits, int stands) {
        StandsOn gift = new StandsOn(one, name, waits, stands);
        StandsOn old = ALL.get(one.getUUID());
        if (old != null && old.standing && one.isAlive() && one.getHealth() > HEALTH) {      // healed this very tick
            old.lives();
            old = null;
        }
        if (one.level() instanceof ServerLevel && (old == null || !old.standing)) ALL.put(one.getUUID(), gift);
        return gift;
    }

    public StandsOn shows(String words, int colour) { label = words; rgb = colour; return this; }
    public StandsOn onStand(Consumer<LivingEntity> action) { onStand = action; return this; }
    public StandsOn onLive(Consumer<LivingEntity> action) { onLive = action; return this; }
    public StandsOn onFall(Consumer<LivingEntity> action) { onFall = action; return this; }

    /** It is lent to them and waits for the blow. */
    public static boolean isReady(@Nullable Entity entity) {
        StandsOn gift = of(entity);
        return gift != null && !gift.standing;
    }

    /** They should be dead. */
    public static boolean isStanding(@Nullable Entity entity) {
        StandsOn gift = of(entity);
        return gift != null && gift.standing;
    }

    /** Until the gift fades, or until they fall. */
    public static int ticksLeft(@Nullable Entity entity) {
        StandsOn gift = of(entity);
        return gift == null ? 0 : (int) Math.max(0, gift.until - gift.one.level().getGameTime());
    }

    /** What lent it ("": nothing did). */
    public static String nameOf(@Nullable Entity entity) {
        StandsOn gift = of(entity);
        return gift == null ? "" : gift.name;
    }

    /** Taken away. Whoever stands already falls now. */
    public static void end(LivingEntity entity) {
        StandsOn gift = of(entity);
        if (gift == null) return;
        if (gift.standing) gift.falls();
        else ALL.remove(entity.getUUID());
    }

    private static @Nullable StandsOn of(@Nullable Entity entity) {
        StandsOn gift = entity == null ? null : ALL.get(entity.getUUID());
        return gift == null || !gift.standing && gift.until <= entity.level().getGameTime() ? null : gift;
    }

    // =========================
    // How it goes
    // =========================

    private void stand(@Nullable DamageSource source) {
        standing = true;
        killer = source;
        until = one.level().getGameTime() + stands;
        one.setHealth(HEALTH);
        one.clearFire();
        if (one instanceof Player player && !label.isEmpty()) HudTimer.show(player, CLOCK, label, stands, rgb);
        onStand.accept(one);
    }

    private void lives() {
        forget();
        DeathSaves.grace(one, DeathSaves.GRACE);
        onLive.accept(one);
    }

    private void falls() {
        forget();
        onFall.accept(one);
        one.setHealth(0);
        one.die(killer == null ? one.damageSources().generic() : killer);
    }

    private void forget() {
        ALL.remove(one.getUUID(), this);
        if (one instanceof Player player) HudTimer.hide(player, CLOCK);
    }

    private void tick() {
        if (one.isRemoved() || !one.isAlive()) {
            ALL.remove(one.getUUID(), this);
            return;
        }
        boolean over = one.level().getGameTime() >= until;
        if (!standing) {
            if (over) ALL.remove(one.getUUID(), this);
        } else if (one.getHealth() > HEALTH) {
            lives();
        } else if (over) {
            falls();
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onStandsOnServerTick(TickEvent.ServerTickEvent.Post event) {
        if (!ALL.isEmpty()) for (StandsOn gift : new ArrayList<>(ALL.values())) gift.tick();
    }

    /** NORMAL: after a DeathWard (HIGHEST), before anything drops. */
    @SubscribeEvent
    public static boolean onStandsOnDeath(LivingDeathEvent event) {
        StandsOn gift = of(event.getEntity());
        if (gift == null || event.getEntity().getHealth() > 0) return false;
        if (gift.standing) {                                                  // something got through after all
            gift.forget();
            return false;
        }
        if (!DeathSaves.check(event.getEntity(), event.getSource()).rules(Decree.Rule.RESURRECTION).claim()) return false;
        gift.one = event.getEntity();
        gift.stand(event.getSource());
        return true;
    }

    /** HIGH: so that a blow they do not feel uses up nothing of theirs. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onStandsOnAttacked(LivingAttackEvent event) {
        return isStanding(event.getEntity()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !Spells.isPiercing(event.getEntity());
    }

    /** A little at a time does not close such a wound. */
    @SubscribeEvent
    public static boolean onStandsOnHeal(LivingHealEvent event) {
        return isStanding(event.getEntity()) && !Healing.isSpellHealing() && event.getAmount() < WORTH;
    }

    @SubscribeEvent
    public static void onStandsOnLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        StandsOn gift = ALL.remove(event.getEntity().getUUID());
        if (gift != null && gift.standing && event.getEntity().isAlive()) event.getEntity().getPersistentData().putInt(SAVED, gift.stands);
    }

    @SubscribeEvent
    public static void onStandsOnLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        int stands = player.getPersistentData().getIntOr(SAVED, 0);
        if (stands <= 0) return;
        player.getPersistentData().remove(SAVED);
        if (!player.isAlive()) return;
        StandsOn gift = new StandsOn(player, "", 1, stands).shows("You should be dead", 0xD9EE7A);
        ALL.put(player.getUUID(), gift);
        gift.stand(null);
    }

    @SubscribeEvent
    public static void onStandsOnServerStopped(ServerStoppedEvent event) {
        ALL.clear();
    }
}
