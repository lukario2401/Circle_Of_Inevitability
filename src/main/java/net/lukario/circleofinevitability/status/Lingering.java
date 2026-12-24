package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Lingering: someone is killed and does not go. For a while they stay as a spirit, then they stand up again beside whoever, or wherever,
 * your rule says; and every time this happens again soon it takes longer. A ghost, a soul kept in a lamp, a name that is still spoken.
 * For players and mobs, from any class:
 *
 *   private static final Lingering GHOST = Lingering.of("my_pathway_ghost")     // once, in a static field: its name is saved with whoever is one
 *           .lasts(240)                                       // 12 seconds as a spirit
 *           .longer(2, 12000, 1920)                           // twice as long each time within ten minutes, 96 seconds at most
 *           .returnsWith(0.5f)                                // half their health (the default)
 *           .only(dead -> someoneRemembers(dead))             // asked at the moment of death: false, and they really die
 *           .beside(spirit -> whoRemembersBest(spirit))       // where they come back: beside this one (null: the next rule)
 *           .at(spirit -> theirGrave(spirit))                 // ...or here, in the world they are in (null: where they fell)
 *           .keys(2, 3)                                       // the ability keys a player keeps as a spirit (default: none)
 *           .throughWalls()                                   // a player flies through blocks as well as air
 *           .shows("You remain", 0xCDBBFF)                    // a clock by the hotbar
 *           .onBegin((spirit, ticks) -> MyFx.rises(spirit))
 *           .everySecond(spirit -> MyFx.drifts(spirit))
 *           .onReturn((back, beside) -> MyFx.stands(back))    // 'beside' may be null
 *           .register();
 *
 *   // in a LivingDeathEvent listener. True: cancel the death
 *   return isMine(event.getEntity()) && GHOST.begin(event.getEntity(), event.getSource());
 *
 *   Lingering.isLingering(entity)    GHOST.holds(entity)    Lingering.ticksLeft(entity)    Lingering.comeBack(entity)    // now, not later
 *   GHOST.nextLasts(entity)          // how long it would take if they died now
 *
 * A spirit is unseen and untouched: no blow, fall, fire or poison reaches it, mobs forget it and spells pass over it
 * (status/Concealment). A player flies (status/Flight), cannot strike, use items or blocks, pick anything up or leave the
 * world they are in, and casts only with the keys you leave them. What they cast works and does not give them away. A mob can do nothing but
 * walk about. Whoever stands up again has no harmful effect left and two seconds in which nothing hurts them.
 *
 * What it does not do: it does not save from /kill, the void, a strike that nothing stops (Spells.strikeThrough) or where a Decree forbids resurrection
 * (combat/DeathSaves), and the first two end a spirit as well. It draws nothing but Concealment's fog: the looks are yours. For somebody taken
 * out of the world who can do nothing meanwhile use status/Exile, for a save that happens at once status/DeathWard.
 *
 * Saved with the entity: whoever logs out as a spirit, or whose chunk is unloaded, goes on being one and comes back when the time is over.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Lingering {

    /** Once back, nothing hurts them for this long. */
    public static final int GRACE = StandBack.GRACE;
    /** How far from the one they come back beside, and how far round that spot a safe place is looked for. */
    private static final double BESIDE = 1.5, SEARCH = 6;
    private static final int SOFT_LANDING = 100;
    /** What has to be put right now and then (a change of game mode, a relog), and how much longer than needed it is given. */
    private static final int REFRESH = 10, SPARE = 5;
    private static final int KEYS = 7;

    @FunctionalInterface public interface Began { void began(LivingEntity spirit, int ticks); }
    @FunctionalInterface public interface Returned { void returned(LivingEntity who, @Nullable LivingEntity beside); }

    /** On the entity while it is a spirit: which kind, until when (game time), where it fell, and whether its flight was only lent. */
    private static final String TAG = "circle_of_inevitability_lingering";
    private static final String NAME = "name", UNTIL = "until", WORLD = "world", X = "x", Y = "y", Z = "z", FLEW = "flew";
    /** How often it happened lately, and until when that counts (kept through death). */
    private static final String TIMES = TAG + "_times_", COUNTS = TAG + "_counts_";

    private static final Map<String, Lingering> KINDS = new HashMap<>();

    static {
        Exposed.addException(Lingering::isLingering);
        Root.addHold((entity, restriction) -> isLingering(entity) && holds(entity, restriction));
    }

    private final String name;
    private int lasts = 200, within, most = Integer.MAX_VALUE;
    private double factor = 1;
    private float health = 0.5f;
    private Predicate<LivingEntity> only = who -> true;
    private Function<LivingEntity, @Nullable LivingEntity> beside = who -> null;
    private Function<LivingEntity, @Nullable Vec3> at = who -> null;
    private int[] keys = {};
    private boolean throughWalls;
    private String label = "";
    private int rgb = 0xFFFFFF;
    private @Nullable Began onBegin;
    private java.util.function.@Nullable Consumer<LivingEntity> everySecond;
    private @Nullable Returned onReturn;

    private Lingering(String name) {
        this.name = name;
    }

    // =========================
    // Making one (once, in a static field)
    // =========================

    public static Lingering of(String name) { return new Lingering(name); }

    public Lingering lasts(int ticks) { lasts = Math.max(1, ticks); return this; }

    /** Each time within 'withinTicks' of the last return it takes 'times' as long as before, 'mostTicks' at most. */
    public Lingering longer(double times, int withinTicks, int mostTicks) {
        factor = Math.max(1, times);
        within = Math.max(0, withinTicks);
        most = Math.max(1, mostTicks);
        return this;
    }

    /** The share of their maximum health they come back with (half unless set). */
    public Lingering returnsWith(float share) { health = Math.clamp(share, 0f, 1f); return this; }
    /** Asked at the moment of death. False: they really die. */
    public Lingering only(Predicate<LivingEntity> rule) { only = rule; return this; }
    /** Beside whom they come back, asked when it is time. May be in another world. Null: where 'at' says. */
    public Lingering beside(Function<LivingEntity, @Nullable LivingEntity> rule) { beside = rule; return this; }
    /** Where in the world they are in they come back. Null: where they fell. */
    public Lingering at(Function<LivingEntity, @Nullable Vec3> rule) { at = rule; return this; }
    /** The ability keys (1 to 7) a player keeps as a spirit. The others are sealed for as long (status/KeySeal). */
    public Lingering keys(int... kept) { keys = kept.clone(); return this; }
    /** A player goes through blocks while they fly (status/WallWalk). */
    public Lingering throughWalls() { throughWalls = true; return this; }
    /** A clock by the hotbar of a player. */
    public Lingering shows(String words, int colour) { label = words; rgb = colour; return this; }
    public Lingering onBegin(Began look) { onBegin = look; return this; }
    public Lingering everySecond(java.util.function.Consumer<LivingEntity> action) { everySecond = action; return this; }
    public Lingering onReturn(Returned look) { onReturn = look; return this; }

    /** Makes its name known, so that whoever was one when the world closed still is when it opens. */
    public Lingering register() {
        KINDS.put(name, this);
        return this;
    }

    // =========================
    // Dying
    // =========================

    /**
     * Call it from a LivingDeathEvent listener. True: they stay as a spirit, so cancel the death. False: nothing happened and
     * they die (a spirit already, a death nothing saves from, or 'only' says no).
     */
    public boolean begin(LivingEntity dying, @Nullable DamageSource source) {
        if (!(dying.level() instanceof ServerLevel sl) || isLingering(dying)) return false;
        if (!DeathSaves.allowed(dying, source, false) || !only.test(dying) || !DeathSaves.spend(dying)) return false;
        int ticks = nextLasts(dying);
        count(dying, ticks);
        KINDS.putIfAbsent(name, this);
        dying.stopRiding();
        standUp(dying, 0);
        CompoundTag tag = new CompoundTag();
        tag.putString(NAME, name);
        tag.putLong(UNTIL, sl.getGameTime() + ticks);
        tag.putString(WORLD, sl.dimension().toString());
        tag.putDouble(X, dying.getX());
        tag.putDouble(Y, dying.getY());
        tag.putDouble(Z, dying.getZ());
        dying.getPersistentData().put(TAG, tag);
        if (dying instanceof ServerPlayer player) {
            if (keys.length > 0) for (int key = 1; key <= KEYS; key++) if (!keeps(key)) KeySeal.seal(player, key, ticks);
        }
        beASpirit(dying, ticks);
        show(dying, ticks);
        if (onBegin != null) safely(() -> onBegin.began(dying, ticks));
        beASpirit(dying, ticks);                                    // whatever onBegin put an end to may have taken the flight with it
        return true;
    }

    /** How long this one would be a spirit if it died now. */
    public int nextLasts(LivingEntity who) {
        return (int) Math.min(most, Math.round(lasts * Math.pow(factor, times(who))));
    }

    /** How often it has happened to this one lately. */
    public int times(LivingEntity who) {
        return timers(who).active(COUNTS + name) ? kept(who).getIntOr(TIMES + name, 0) : 0;
    }

    private void count(LivingEntity who, int ticks) {
        if (within <= 0) return;
        int times = times(who) + 1;
        CompoundTag kept = kept(who);
        kept.putInt(TIMES + name, times);
        if (who instanceof Player) who.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        timers(who).start(COUNTS + name, ticks + within);
    }

    /** It is forgotten how often this one has died: the next time takes as long as the first. */
    public void forgive(LivingEntity who) {
        timers(who).clear(COUNTS + name);
    }

    /** Where the count is kept: for a player the part of their data that outlives a death. */
    private static CompoundTag kept(LivingEntity who) {
        return who instanceof Player ? who.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG) : who.getPersistentData();
    }

    private static Timers.Holder timers(LivingEntity who) {
        return who instanceof Player player ? Timers.kept(player) : Timers.of(who);
    }

    // =========================
    // Being a spirit
    // =========================

    public static boolean isLingering(@Nullable Entity entity) {
        return entity != null && entity.getPersistentData().contains(TAG);
    }

    /** Is it a spirit of this kind. */
    public boolean holds(@Nullable Entity entity) {
        return isLingering(entity) && tag(entity).getStringOr(NAME, "").equals(name);
    }

    /** 0 when it is none. */
    public static int ticksLeft(@Nullable Entity entity) {
        return isLingering(entity) ? (int) Math.max(0, tag(entity).getLongOr(UNTIL, 0L) - entity.level().getGameTime()) : 0;
    }

    private static CompoundTag tag(Entity entity) {
        return entity.getPersistentData().getCompoundOrEmpty(TAG);
    }

    private static @Nullable Lingering kind(Entity entity) {
        return KINDS.get(tag(entity).getStringOr(NAME, ""));
    }

    private boolean keeps(int key) {
        return Arrays.stream(keys).anyMatch(kept -> kept == key);
    }

    /** A spirit has no hands; and no powers either, unless it was left some keys. */
    private static boolean holds(Entity entity, RootRestriction restriction) {
        Lingering kind = kind(entity);
        return switch (restriction) {
            case USE_ITEMS, BLOCKS -> true;
            case ATTACK -> !(entity instanceof Player);
            case ABILITIES -> !(entity instanceof Player) || kind == null || kind.keys.length == 0;
            default -> false;
        };
    }

    /** Unseen, unhurt and in the air: asked again now and then, because much can take it away. */
    private void beASpirit(LivingEntity spirit, int left) {
        if (!Decree.forbids(spirit, Decree.Rule.CONCEALMENT)) Concealment.hide(spirit, left + SPARE);      // there it is seen, but still not touched
        if (!(spirit instanceof ServerPlayer player)) return;
        if (Flight.ticksLeft(player) < left) {
            tag(player).putBoolean(FLEW, true);                     // lent: it goes when they come back
            Flight.grant(player, left + SPARE);
        }
        if (throughWalls && !WallWalk.isOn(player)) WallWalk.start(player, TAG);
    }

    private void show(LivingEntity spirit, int left) {
        if (!label.isEmpty() && spirit instanceof ServerPlayer player) HudTimer.show(player, TAG, label, left, rgb);
    }

    /** One tick as a spirit. The status runs it itself; tests whose players never tick call it by hand. */
    public static void tick(LivingEntity spirit) {
        if (!isLingering(spirit) || !(spirit.level() instanceof ServerLevel)) return;
        Lingering kind = kind(spirit);
        int left = ticksLeft(spirit);
        if (left <= 0 || kind == null) {
            comeBack(spirit);
            return;
        }
        spirit.resetFallDistance();
        spirit.clearFire();
        spirit.setAirSupply(spirit.getMaxAirSupply());
        if (left % REFRESH == 0) kind.beASpirit(spirit, left);
        if (left % 20 == 0 && kind.everySecond != null) safely(() -> kind.everySecond.accept(spirit));
    }

    // =========================
    // Coming back
    // =========================

    /** It stands up again now, wherever its rule says. Nothing happens when it is no spirit. */
    public static void comeBack(LivingEntity spirit) {
        if (!isLingering(spirit) || !spirit.isAlive() || !(spirit.level() instanceof ServerLevel here)) return;
        Lingering kind = kind(spirit);
        CompoundTag tag = tag(spirit);
        LivingEntity beside = kind == null ? null : ask(kind.beside, spirit);
        Vec3 there = kind == null || beside != null ? null : ask(kind.at, spirit);
        forget(spirit, tag);                                        // no spirit from here on: nothing keeps it from going
        ServerLevel to = beside != null && beside.level() instanceof ServerLevel other ? other : here;
        Vec3 spot = beside != null ? besideOf(spirit, beside, to) : there != null ? safeNear(spirit, here, there) : null;
        if (spot == null) {
            Vec3 fell = new Vec3(tag.getDoubleOr(X, spirit.getX()), tag.getDoubleOr(Y, spirit.getY()), tag.getDoubleOr(Z, spirit.getZ()));
            ServerLevel world = Teleport.levelNamed(here.getServer(), tag.getStringOr(WORLD, ""));
            to = world == null ? here : world;
            spot = safeNear(spirit, to, world == null ? spirit.position() : fell);
        }
        Teleport.of(spirit).ignoringTeleportRoots().fallGuard(SOFT_LANDING).goTo(to, spot);
        if (spirit instanceof Player player) WallWalk.stop(player, TAG);      // only now: it puts whoever is inside a wall out of it
        spirit.setDeltaMovement(Vec3.ZERO);
        spirit.hurtMarked = true;
        spirit.setHealth(Math.max(1f, spirit.getMaxHealth() * (kind == null ? 0.5f : kind.health)));
        if (kind != null) kind.standUp(spirit, GRACE);
        DeathSaves.grace(spirit, GRACE);
        if (kind != null && kind.onReturn != null) safely(() -> kind.onReturn.returned(spirit, beside));
    }

    /** Healthy enough, clean, and forgotten by whatever hunted it. */
    private void standUp(LivingEntity who, int grace) {
        if (who instanceof ServerPlayer player) {
            StandBack.up(player, health, grace);
            return;
        }
        who.setHealth(Math.max(1f, who.getMaxHealth() * health));
        Spells.cleanse(who);
        who.resetFallDistance();
    }

    /** Takes everything off that made it a spirit. */
    private static void forget(LivingEntity who, CompoundTag tag) {
        int left = ticksLeft(who);
        who.getPersistentData().remove(TAG);
        Concealment.reveal(who);
        if (!(who instanceof ServerPlayer player)) return;
        HudTimer.hide(player, TAG);
        if (tag.getBooleanOr(FLEW, false)) Flight.end(player);
        for (int key = 1; key <= KEYS; key++) if (KeySeal.isSealed(player, key) && KeySeal.ticksLeft(player, key) <= left) KeySeal.unseal(player, key);
    }

    private static @Nullable Vec3 besideOf(LivingEntity who, LivingEntity other, ServerLevel sl) {
        Vec3 side = other.position().add(Vec3.directionFromRotation(0, other.getYRot() + 90).scale(BESIDE + (other.getBbWidth() + who.getBbWidth()) / 2));
        Vec3 spot = SafeSpots.landing(who, sl, side, SEARCH, true);
        return spot != null ? spot : Teleport.standNear(who, sl, other.position(), SEARCH / 2);
    }

    /** That spot, or the nearest safe one, or that spot after all. */
    private static Vec3 safeNear(LivingEntity who, ServerLevel sl, Vec3 wanted) {
        SafeSpots.load(sl, wanted);
        Vec3 spot = SafeSpots.landing(who, sl, wanted, SEARCH, true);
        return spot != null ? spot : wanted;
    }

    private static <T> @Nullable T ask(Function<LivingEntity, @Nullable T> rule, LivingEntity spirit) {
        try {
            return rule.apply(spirit);
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("Where a spirit comes back could not be told", e);
            return null;
        }
    }

    private static void safely(Runnable run) {
        try {
            run.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("A lingering spirit's hook failed", e);
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onLingeringLivingTick(LivingEvent.LivingTickEvent event) {
        if (!event.getEntity().level().isClientSide() && isLingering(event.getEntity())) tick(event.getEntity());
    }

    /** Nothing reaches it, and it reaches nothing with its hands. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onLingeringAttacked(LivingAttackEvent event) {
        return !event.getEntity().level().isClientSide() && isLingering(event.getEntity()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onLingeringStrikes(AttackEntityEvent event) {
        return isLingering(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onLingeringTargeted(LivingChangeTargetEvent event) {
        return event.getNewTarget() != null && isLingering(event.getNewTarget()) || event.getEntity() instanceof Mob spirit && event.getNewTarget() != null && isLingering(spirit);
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onLingeringTouches(PlayerInteractEvent.EntityInteractSpecific event) {
        return isLingering(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onLingeringPicksUp(EntityItemPickupEvent event) {
        return isLingering(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onLingeringLearns(PlayerXpEvent.PickupXp event) {
        return isLingering(event.getEntity());
    }

    /** It is held by the place it died in. */
    @SubscribeEvent
    public static boolean onLingeringTravels(EntityTravelToDimensionEvent event) {
        return isLingering(event.getEntity());
    }

    /** The void or /kill: this time it is over. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onLingeringDies(LivingDeathEvent event) {
        LivingEntity spirit = event.getEntity();
        if (spirit.level().isClientSide() || !isLingering(spirit)) return;
        forget(spirit, tag(spirit));
        if (spirit instanceof Player player) WallWalk.stop(player, TAG);
    }

    /** Back in the game and still a spirit: the clock is drawn anew. */
    @SubscribeEvent
    public static void onLingeringLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isLingering(player)) return;
        Lingering kind = kind(player);
        if (kind != null) kind.show(player, ticksLeft(player));
    }
}
