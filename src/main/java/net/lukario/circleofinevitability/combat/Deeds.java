package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

/**
 * Deeds: what a creature does, heard in one place, for players and mobs alike. For a law, a jinx, a contract, a witness, a
 * power that answers what others do:
 *
 *   Deeds.addListener((who, deed, other, sl) -> {                    // once, in a static block
 *       if (deed.equals(Deeds.JUMPS) && isCursed(who)) MyFx.trips(who);
 *   });
 *   Deeds.addListener(() -> !MY_LAWS.isEmpty(), MyLaws::did);        // better: not even looked for while this says false
 *
 *   HEALS      its health goes up by a heal, whatever heals it (Healing.isNatural says so when it is its own body's doing)
 *   ABILITY    an ability of any Pathway or Uniqueness; for an ordinary mob its trick: a fireball, a spell, a fuse, a leap through space
 *   JUMPS      a jump, a mob's leap
 *   STRIKES    a blow, shot or power that lands on somebody ('other'). Once for each use (WhatHit): a beam of ten hits is one
 *   DRAWS      begins to draw a bow, load a crossbow or raise a trident ('other': whom a mob means)
 *   STILL      3 seconds on one spot, and each 3 seconds after
 *   RUNS       begins to run: a player who sprints and gets somewhere, a mob at RUN_SPEED or more
 *   CONSUMES   has eaten or drunk something (a witch: begins to)
 *   BLOCKS     raises a shield, and each blow it stops ('other' struck it)
 *
 * 'other' is who else had a part in it, or null. The same deed of the same one in one tick is told once.
 *
 * WHAT IS NO DEED. Being knocked back, thrown, pulled, carried or teleported is no jump, no run and no standing still, and who is held fast
 * does not "stand". Everything else that something of yours does to a creature is kept out like this:
 *   Deeds.quietly(() -> ...)       // nothing that happens in here is anybody's deed: not what you do to them, not what answers it
 *                                  // (thorns), and not what is left behind for later (its Later tasks, a blow that FiledDamage holds
 *                                  // back). It is a PassedOn.run too. Whoever PUNISHES a deed punishes in here, and never goes round in circles
 *   Deeds.excuse(who, 10)          // from the next tick on, for so long, nothing this one does is its own doing (it is still reeling)
 *   Deeds.thrown(who, 15)          // something of yours moves it: no RUNS, JUMPS or STILL for so long. Spells.push and pull say so themselves
 *
 * MOST OF IT IS TOLD BY EVENTS. What has no event (STILL, RUNS, the leaps, fuses and spells of ordinary mobs, a witch's potion) is only
 * looked for on whom somebody watches, for as long as they keep saying so:
 *   Deeds.watch(one, 20);                                // for the next second; say it again and again (needsWatching(deed): whether you must)
 *   Deeds.isDoing(one, Deeds.RUNS)                       // is it in the middle of it now (RUNS and mobs' powers: only while watched)
 *   Deeds.began(one, Deeds.DRAWS)                        // when what it is doing now began (game time); now, if it takes no time
 * With nobody listening nothing is told and no event is looked at; on whom nobody watches nothing is measured.
 *
 * A deed of your own is any name nobody else uses, told as it happens:
 *   Deeds.tell(player, "my_pathway_prays", null);
 *
 * To keep somebody from doing one of these: combat/DeedBans. A condition laid on one creature: combat/FateWeave. Server only, nothing is
 * saved. The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Deeds {

    public static final String HEALS = "heals", ABILITY = "ability", JUMPS = "jumps", STRIKES = "strikes", DRAWS = "draws",
            STILL = "still", RUNS = "runs", CONSUMES = "consumes", BLOCKS = "blocks";

    /** Standing on one spot (within STILL_ROOM blocks) for so long counts as STILL. */
    public static final int STILL_TICKS = 60;
    public static final double STILL_ROOM = 0.3;
    /** Blocks a second that make a mob run (a zombie walks at 2.3), that a sprinting player must really get on, and past which nobody runs. */
    public static final double RUN_SPEED = 2.5, SPRINT_SPEED = 2, CARRIED = 25;
    /** How long a knock, a blast or a push keeps what a body does from being its own. */
    public static final int THROWN = 15;

    /** How often running and standing are measured, and so many times in a row before a run has begun, or is over. */
    private static final int MEASURE = 5, SURE = 2;
    /** Off the ground for so long, it flies by itself. */
    private static final int FLIES_AFTER = 40;
    /** A leap goes up at least this fast (blocks a tick), and one jump is not told twice within so many ticks. */
    private static final double LEAP = 0.2;
    private static final int ONE_JUMP = 5;
    /** So many uses of each striker are remembered. */
    private static final int USES = 8;
    private static final int FORGET = 1200;

    @FunctionalInterface
    public interface Listener {
        void did(LivingEntity who, String deed, @Nullable LivingEntity other, ServerLevel sl);
    }

    private record Ear(BooleanSupplier awake, Listener listener) {}

    /** Not before 'from', until 'until' (game time). */
    private record Span(long from, long until) {
        boolean holds(long now) { return now >= from && now <= until; }
    }

    /** What is measured on one that somebody watches. */
    private static final class Watch {
        final LivingEntity who;
        long until;
        Vec3 stood, sample;
        long stoodSince, measured, runsSince, powerSince, airSince = -1;
        int sure;
        boolean running, power, drinks, grounded;

        Watch(LivingEntity who, long now) {
            this.who = who;
            stood = sample = who.position();
            stoodSince = measured = now;
            grounded = who.onGround();
            power = hasPowerUnderWay(who);                      // what it had begun before anyone looked is not told as new
            powerSince = now;
            drinks = who instanceof Witch witch && witch.isDrinkingPotion();
        }
    }

    private static final List<Ear> EARS = new CopyOnWriteArrayList<>();
    private static final Map<UUID, Watch> WATCHED = new HashMap<>();
    private static final Map<UUID, Map<String, Long>> LAST = new HashMap<>();
    private static final Map<UUID, Span> EXCUSED = new HashMap<>(), MOVED = new HashMap<>();
    /** The uses each has struck with lately, the newest last (WhatHit.Use.number). */
    private static final Map<UUID, List<Long>> STRUCK = new HashMap<>();
    private static int quiet;

    static {
        Casts.addAnyCasterListener((caster, sl, cast) -> tell(caster, ABILITY, null));
        Casts.addLentListener((caster, sl, cast) -> tell(caster, ABILITY, null));
    }

    private Deeds() {}

    // =========================
    // Listening
    // =========================

    /** Once, in a static block: every deed there is. */
    public static void addListener(Listener listener) { addListener(() -> true, listener); }

    /** Once, in a static block: every deed while 'awake' says true. It is asked very often: a field, an empty map. */
    public static void addListener(BooleanSupplier awake, Listener listener) { EARS.add(new Ear(awake, listener)); }

    /** Somebody wants to hear of deeds now. */
    public static boolean isHeard() {
        for (Ear ear : EARS) if (ear.awake.getAsBoolean()) return true;
        return false;
    }

    /**
     * It did that now. The game's own deeds are told by themselves; call it for one of your own. False: nobody was told (nobody listens, it is
     * dead, it was told already in this tick, or it was not its own doing).
     */
    public static boolean tell(@Nullable LivingEntity who, String deed, @Nullable LivingEntity other) {
        if (who == null || !(who.level() instanceof ServerLevel sl) || !isHeard() || !who.isAlive() || who.isSpectator() || isQuiet() || isExcused(who)) return false;
        long now = sl.getGameTime();
        Long before = LAST.computeIfAbsent(who.getUUID(), id -> new HashMap<>()).put(deed, now);
        if (before != null && before == now) return false;
        for (Ear ear : EARS) {
            if (!ear.awake.getAsBoolean()) continue;
            try {
                ear.listener.did(who, deed, other, sl);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A listener failed on the deed {}", deed, e);
            }
        }
        return true;
    }

    // =========================
    // What is nobody's deed
    // =========================

    /** Nothing that happens in 'action', and nothing it leaves behind for later, is anybody's deed. */
    public static void quietly(Runnable action) {
        quiet++;
        try {
            PassedOn.run(action);
        } finally {
            quiet--;
        }
    }

    /** What happens now is nobody's own doing (quietly, or harm that is PassedOn). */
    public static boolean isQuiet() { return quiet > 0 || PassedOn.now(); }

    /** combat/Later wraps every task in this: what was scheduled quietly runs quietly. */
    static Runnable carry(Runnable task) { return quiet == 0 ? task : () -> quietly(task); }

    /** From the next tick on, for so many ticks, nothing this one does counts: it still reels from what was done to it. */
    public static void excuse(LivingEntity who, int ticks) {
        if (ticks > 0 && !who.level().isClientSide()) put(EXCUSED, who, who.level().getGameTime() + 1, ticks);
    }

    public static boolean isExcused(LivingEntity who) { return holds(EXCUSED, who); }

    /** Something moves it for so many ticks from now: its steps and jumps are not its own. */
    public static void thrown(LivingEntity who, int ticks) {
        if (ticks > 0 && !who.level().isClientSide() && (isHeard() || !WATCHED.isEmpty())) put(MOVED, who, who.level().getGameTime(), ticks);
    }

    public static boolean isThrown(LivingEntity who) { return holds(MOVED, who); }

    private static void put(Map<UUID, Span> spans, LivingEntity who, long from, int ticks) {
        Span old = spans.get(who.getUUID());
        long until = from + ticks;
        // one that still holds goes on from where it began
        if (old != null && old.until >= from - 1) spans.put(who.getUUID(), new Span(Math.min(old.from, from), Math.max(old.until, until)));
        else spans.put(who.getUUID(), new Span(from, until));
    }

    private static boolean holds(Map<UUID, Span> spans, LivingEntity who) {
        Span span = spans.isEmpty() ? null : spans.get(who.getUUID());
        return span != null && span.holds(who.level().getGameTime());
    }

    /** All that is remembered of this one's deeds (tests, which do in one tick what takes a creature minutes). */
    public static void forget(LivingEntity who) {
        for (Map<UUID, ?> kept : List.of(LAST, EXCUSED, MOVED, STRUCK, WATCHED)) kept.remove(who.getUUID());
    }

    // =========================
    // Watching
    // =========================

    /** For the next so many ticks its STILL and RUNS, and what an ordinary mob does without an event, are looked for. */
    public static void watch(LivingEntity who, int ticks) {
        if (!(who.level() instanceof ServerLevel sl) || ticks <= 0 || !who.isAlive()) return;
        long now = sl.getGameTime();
        Watch watch = WATCHED.get(who.getUUID());
        if (watch == null || watch.who != who) WATCHED.put(who.getUUID(), watch = new Watch(who, now));
        watch.until = Math.max(watch.until, now + ticks);
    }

    /** It is in the middle of it now: running, drawing, eating, behind a shield, winding up a power. What takes no time is never under way. */
    public static boolean isDoing(LivingEntity who, String deed) {
        if (deed.equals(useOf(who))) return true;
        Watch watch = WATCHED.get(who.getUUID());
        if (watch == null || watch.who != who) return false;
        return deed.equals(RUNS) ? watch.running : deed.equals(ABILITY) ? watch.power : deed.equals(CONSUMES) && watch.drinks;
    }

    /** The game time at which what it is doing now began. Now, for a deed that takes no time or is not under way. */
    public static long began(LivingEntity who, String deed) {
        long now = who.level().getGameTime();
        if (deed.equals(useOf(who))) return now - who.getTicksUsingItem();
        Watch watch = WATCHED.get(who.getUUID());
        if (watch == null || watch.who != who) return now;
        return deed.equals(RUNS) && watch.running ? watch.runsSince : deed.equals(ABILITY) && watch.power ? watch.powerSince : now;
    }

    /** This one is only ever told of whom somebody watches, for some creatures at least: it needs watch. */
    public static boolean needsWatching(String deed) {
        return switch (deed) {
            case STILL, RUNS, JUMPS, ABILITY, CONSUMES -> true;
            default -> false;
        };
    }

    /** Which deed it is to use this thing: DRAWS, CONSUMES, BLOCKS, or null. */
    public static @Nullable String useOf(ItemStack held) {
        if (held.isEmpty()) return null;
        return switch (held.getUseAnimation()) {
            case BOW, CROSSBOW, TRIDENT -> DRAWS;
            case EAT, DRINK -> CONSUMES;
            case BLOCK -> BLOCKS;
            default -> null;
        };
    }

    /** ...and which one it is at with what is in its hand. */
    private static @Nullable String useOf(LivingEntity who) {
        return who.isUsingItem() ? useOf(who.getUseItem()) : null;
    }

    /** What an ordinary mob winds up: a burning fuse, a spell, a beam. A Beyonder's casts are told by Casts. */
    private static boolean hasPowerUnderWay(LivingEntity who) {
        return who instanceof Creeper creeper && creeper.getSwellDir() > 0
                || who instanceof SpellcasterIllager caster && caster.isCastingSpell()
                || who instanceof Guardian guardian && guardian.hasActiveAttackTarget();
    }

    /** Held by something: it has no choice but to stand. */
    private static boolean isHeld(LivingEntity who) {
        return who.isPassenger() || who.isSleeping() || Root.has(who, RootRestriction.MOVE) || Freeze.isFrozen(who) || who instanceof Mob mob && mob.isNoAi();
    }

    /** A mob that gets on by itself: it has a way to go, its legs move, or it has been flying for a while. Water and pistons do none of that. */
    private static boolean isOnItsWay(Mob mob, Watch watch, long now) {
        return mob.getNavigation().isInProgress() || mob.zza != 0 || watch.airSince >= 0 && now - watch.airSince >= FLIES_AFTER && !mob.isInWater();
    }

    private static void look(Watch watch, long now) {
        LivingEntity who = watch.who;
        if (who.isRemoved() || !who.isAlive() || now >= watch.until) {
            WATCHED.remove(who.getUUID(), watch);
            return;
        }
        // pushed by something that said nothing (a blow's own mark is on it in the tick it is hurt)
        if (who.hurtMarked && who.hurtTime < 8) thrown(who, THROWN);
        boolean grounded = who.onGround();
        if (watch.grounded && !grounded && who instanceof Mob && who.getDeltaMovement().y > LEAP && !who.onClimbable() && !who.isInWater()) jumps(who);
        watch.grounded = grounded;
        if (grounded || who.isPassenger()) watch.airSince = -1;
        else if (watch.airSince < 0) watch.airSince = now;
        boolean power = hasPowerUnderWay(who), drinks = who instanceof Witch witch && witch.isDrinkingPotion();
        if (power && !watch.power) {
            watch.powerSince = now;
            watch.power = true;
            tell(who, ABILITY, who instanceof Mob mob ? mob.getTarget() : null);
        }
        if (drinks && !watch.drinks) tell(who, CONSUMES, null);
        watch.power = power;
        watch.drinks = drinks;
        if (now - watch.measured >= MEASURE) measure(watch, now);
    }

    private static void measure(Watch watch, long now) {
        LivingEntity who = watch.who;
        Vec3 at = who.position();
        double speed = at.subtract(watch.sample).horizontalDistance() * 20 / (now - watch.measured);
        watch.sample = at;
        watch.measured = now;
        boolean moved = isThrown(who);
        if (moved || isHeld(who) || at.distanceToSqr(watch.stood) > STILL_ROOM * STILL_ROOM) {
            watch.stood = at;
            watch.stoodSince = now;
        } else if (now - watch.stoodSince >= STILL_TICKS) {
            watch.stoodSince = now;
            tell(who, STILL, null);
        }
        if (moved) return;                                              // no steps of its own: a run neither begins nor ends
        boolean runs = speed <= CARRIED && !who.isPassenger() && !who.isFallFlying()
                && (who instanceof Mob mob ? speed >= RUN_SPEED && isOnItsWay(mob, watch, now) : speed >= SPRINT_SPEED && who.isSprinting());
        watch.sure = runs == watch.running ? 0 : watch.sure + 1;
        if (watch.sure < SURE) return;
        watch.sure = 0;
        watch.running = runs;
        if (!runs) return;
        watch.runsSince = now - (long) MEASURE * SURE;
        tell(who, RUNS, null);
    }

    private static void jumps(LivingEntity who) {
        if (!isHeard() || who.isPassenger() || isThrown(who) || Root.has(who, RootRestriction.JUMP)) return;
        Map<String, Long> last = LAST.get(who.getUUID());
        Long before = last == null ? null : last.get(JUMPS);
        if (before == null || who.level().getGameTime() - before >= ONE_JUMP) tell(who, JUMPS, null);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onDeedsTick(TickEvent.ServerTickEvent.Post event) {
        long now = event.server().overworld().getGameTime();
        if (!WATCHED.isEmpty()) for (Watch watch : new ArrayList<>(WATCHED.values())) look(watch, now);
        if (now % FORGET != 0) return;
        LAST.values().removeIf(deeds -> deeds.values().stream().allMatch(at -> now - at > FORGET));
        EXCUSED.values().removeIf(span -> span.until < now);
        MOVED.values().removeIf(span -> span.until < now);
        STRUCK.keySet().removeIf(id -> !LAST.containsKey(id));
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeedsHeal(LivingHealEvent event) {
        LivingEntity one = event.getEntity();
        if (isHeard() && !one.level().isClientSide() && event.getAmount() > 0 && one.getHealth() < one.getMaxHealth()) tell(one, HEALS, null);
    }

    @SubscribeEvent
    public static void onDeedsJump(LivingEvent.LivingJumpEvent event) {
        if (!event.getEntity().level().isClientSide()) jumps(event.getEntity());
    }

    /**
     * After everybody had their say. A blow that something stopped has not been struck, but one that FiledDamage holds back has: it is told as it
     * is struck, and not again when it lands.
     */
    @SubscribeEvent(priority = Priority.MONITOR)
    public static void onDeedsBlow(LivingAttackEvent event, boolean wasCancelled) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (victim.level().isClientSide() || !isHeard() || FiledDamage.isLanding() || !(source.getEntity() instanceof LivingEntity by) || by == victim
                || event.getAmount() <= 0 || source.is(DamageTypes.THORNS) || !victim.isAlive()) return;
        if (wasCancelled ? !isFiled(victim, source) : victim instanceof Player player && player.getAbilities().invulnerable
                || victim.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) return;
        if (isQuiet() || !isNew(by, WhatHit.by(source, victim))) return;
        tell(by, STRIKES, victim);
        if (source.is(DamageTypes.SONIC_BOOM)) tell(by, ABILITY, victim);
    }

    private static boolean isFiled(LivingEntity victim, DamageSource source) {
        for (FiledDamage.Blow blow : FiledDamage.waiting(victim)) if (blow.source() == source) return true;
        return false;
    }

    /** The first time this use of theirs strikes anybody. */
    private static boolean isNew(LivingEntity by, WhatHit.@Nullable Use use) {
        if (use == null) return true;
        List<Long> uses = STRUCK.computeIfAbsent(by.getUUID(), id -> new ArrayList<>());
        if (uses.contains(use.number())) return false;
        if (uses.size() >= USES) uses.removeFirst();
        uses.add(use.number());
        return true;
    }

    /** Bows, crossbows, tridents and shields count as they are raised, for mobs too. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeedsUse(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity().level().isClientSide() || !isHeard()) return;
        String deed = useOf(event.getItem());
        if (deed != null && !deed.equals(CONSUMES)) tell(event.getEntity(), deed, event.getEntity() instanceof Mob mob ? mob.getTarget() : null);
    }

    /** Food and drink count when they are gone. */
    @SubscribeEvent
    public static void onDeedsUsed(LivingEntityUseItemEvent.Finish event) {
        if (!event.getEntity().level().isClientSide() && isHeard() && CONSUMES.equals(useOf(event.getItem()))) tell(event.getEntity(), CONSUMES, null);
    }

    /** ...and what is eaten without being an item: a cake. First of all: some eat without a sound (Mute), and still they eat. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onDeedsEat(VanillaGameEvent event) {
        if ((event.getVanillaEvent() == GameEvent.EAT.value() || event.getVanillaEvent() == GameEvent.DRINK.value())
                && !event.getLevel().isClientSide() && event.getCause() instanceof LivingEntity one) tell(one, CONSUMES, null);
    }

    @SubscribeEvent
    public static void onDeedsBlock(ShieldBlockEvent event) {
        if (event.getEntity().level().isClientSide() || !isHeard() || event.getBlockedDamage() <= 0) return;
        Entity by = event.getDamageSource().getEntity();
        tell(event.getEntity(), BLOCKS, by instanceof LivingEntity one ? one : null);
    }

    /** What an ordinary mob throws, arrows and tridents aside, is its trick. What a player throws is a thing they had. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeedsShot(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof Projectile shot) || !isHeard()) return;
        if (shot.getOwner() instanceof Mob mob && !(shot instanceof AbstractArrow) && !(shot instanceof FireworkRocketEntity)) tell(mob, ABILITY, mob.getTarget());
    }

    /** An enderman, a shulker: gone from here and there again. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeedsTeleport(EntityTeleportEvent.EnderEntity event) {
        if (!event.getEntityLiving().level().isClientSide()) tell(event.getEntityLiving(), ABILITY, null);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeedsKnocked(LivingKnockBackEvent event) {
        thrown(event.getEntity(), THROWN);
    }

    /** A blast moves whomever it reaches, hurt or not (a wind charge). */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeedsBlast(ExplosionEvent.Detonate event) {
        if (!event.getLevel().isClientSide()) for (Entity one : event.getAffectedEntities()) if (one instanceof LivingEntity living) thrown(living, THROWN);
    }

    @SubscribeEvent
    public static void onDeedsServerStopped(ServerStoppedEvent event) {
        for (Map<UUID, ?> kept : List.of(LAST, EXCUSED, MOVED, STRUCK, WATCHED)) kept.clear();
        quiet = 0;
    }
}
