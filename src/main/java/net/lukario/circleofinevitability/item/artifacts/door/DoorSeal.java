package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Seal Away: the unsealed Door's lock. In either form, turn the key on the mob you look at and a door opens behind it,
 * takes it and shuts: it is gone from the world and can do nothing until the door opens again. It is the same
 * "out of the world" every Pathway uses (status/Exile: unseen, untouchable, held where it stood), so it stays in its own
 * chunk and is saved with it. That is the whole of the safety: there is no copy of the mob anywhere, so nothing can be
 * lost or doubled by a crash, an unloaded chunk or a restart.
 *
 *   KEY form    the door is a cell: the sealed mob takes damage every second (DAMAGE_*), and if it runs out it dies
 *               there. Its body falls out of a door in front of the bearer, with their kill credit (loot, XP, rare drops).
 *   PANTS form  the door is a shelter: the mob stays out much longer, and while anything is sealed the bearer has
 *               Resistance (I, or II with two or more sealed).
 * The ongoing effect follows the form the key is in NOW (swap and it changes); how long the mob stays out is fixed when it
 * is sealed. During the 1.5 s swap neither happens. Bosses (Spells.isBoss) stay out for much less.
 *
 * It comes back, on its own spot (or the nearest place it fits), when:
 *   its time is up; the bearer dies, logs out (or crashed: checked again at login), drops the key, or seals the Door
 *   again; something else breaks the exile (it stays broken out). A mob in an unloaded chunk comes back as soon as the
 *   chunk loads again: the mob's own tick asks all of this, so it never needs the bearer to find it.
 *
 * Who can't be sealed: players (they log out and fight back; a door for a person is another power), the ender dragon,
 * the stars' Watcher (it is the price, not a foe), armour stands, the bearer's friends (Spells.isFriend), whatever is
 * already out of the world, and anyone in the spirit world. At most MAX_SEALED at once. Its own wait is COOLDOWN
 * (Cooldowns key COOLDOWN_KEY), so the R row needs none of its own. Looks and sounds: DoorSealFx.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorSeal {

    // ---- balance (public and plain, so the docs, tooltip and tests read the same numbers)
    /** How far the key reaches for the mob you look at. */
    public static double RANGE = 24.0;
    /** How many mobs one bearer can keep behind doors at once. */
    public static int MAX_SEALED = 3;
    /** The wait after a seal (scaled by Cooldowns like every other wait). */
    public static int COOLDOWN = DoorRests.of(240);
    public static final String COOLDOWN_KEY = "door_seal";
    /** Ticks from the cast until the door has it (it is held in place meanwhile). */
    public static final int SWALLOW = DoorSealFx.SWALLOW;

    /** How long it stays behind the door: key form, pants form; a boss gets the shorter numbers. */
    public static int KEY_TICKS = 400, KEY_BOSS_TICKS = 160;
    public static int PANTS_TICKS = 900, PANTS_BOSS_TICKS = 300;
    /** Key form, every second: flat + a share of its maximum health, capped. Bosses take the smaller numbers. */
    public static float DAMAGE_FLAT = 2f, DAMAGE_SHARE = 0.05f, DAMAGE_CAP = 24f;
    public static float BOSS_DAMAGE_FLAT = 2f, BOSS_DAMAGE_SHARE = 0.025f, BOSS_DAMAGE_CAP = 14f;
    /** Pants form: Resistance while anything is sealed; this amplifier with one sealed, +1 with two or more. */
    public static int RESISTANCE_AMPLIFIER = 0;

    /** Exile is told to hold it this much longer than the seal, so the seal always opens the door itself. */
    private static final int EXILE_SPARE = 60;
    private static final int SECOND = 20;

    // ---- what is kept on the sealed mob (its persistent data, saved with it)
    static final String TAG = "circle_of_inevitability_door_seal";
    private static final String BEARER = "Bearer", SINCE = "Since", UNTIL = "Until";
    private static final String HURT = "LastHurt", BOSS = "Boss", DIMENSION = "Dimension", MADE_PERSISTENT = "MadePersistent";
    private static final String X = "X", Y = "Y", Z = "Z", YAW = "Yaw";
    // ---- what is kept on the bearer: the last time every seal of theirs was let go (copied over death)
    static final String RELEASED = "circle_of_inevitability_door_seal_released";

    /**
     * Tests only: a player listed here bears the Door in this form (or is mid-change), without a key. Keyed by player, so
     * tests running side by side never see each other's. Everyone else asks DoorUniqueness / DoorUnsealed.
     */
    static final Map<UUID, DoorUnsealed.Form> TEST_FORM = new ConcurrentHashMap<>();
    static final Set<UUID> TEST_SWAPPING = ConcurrentHashMap.newKeySet();

    /** Bearer -> the mobs they hold (mob UUID -> where and until when). Rebuilt by the mobs' own ticks after a restart. */
    private static final Map<UUID, Map<UUID, Held>> HELD = new HashMap<>();

    /** One sealed mob as its bearer remembers it. */
    record Held(String dimension, Vec3 at, long until, boolean boss, Component name) {}

    /** Why it came back (the look and the message differ). */
    enum Why { TIME, BEARER_GONE, LET_GO, BROKEN_OUT }

    private DoorSeal() {}

    // =========================
    // The contract
    // =========================

    /** R entry "Seal Away" (both unsealed forms): seal the mob you look at. True if the door opened for it. */
    public static boolean cast(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel sl)) return false;
        DoorUnsealed.Form form = form(p);
        if (CastCheck.check(p).fx(DoorTeleportFx::refused)
                .form(form != DoorUnsealed.Form.SEALED && bears(p),
                        Component.translatable("circle_of_inevitability.door.unsealed.seal.sealed_key"))
                .unless(swapping(p), Component.translatable("circle_of_inevitability.door.unsealed.seal.swapping"))
                .notHidden(DoorHidden.isHidden(p), Component.translatable("circle_of_inevitability.door.unsealed.seal.hidden"))
                .unless(count(p) >= MAX_SEALED,
                        Component.translatable("circle_of_inevitability.door.unsealed.seal.full", MAX_SEALED))
                .rested(Cooldowns.left(p, COOLDOWN_KEY),
                        left -> Component.translatable("circle_of_inevitability.door.unsealed.seal.wait", Cooldowns.seconds(left)))
                .refused()) return false;
        LivingEntity target = Spells.aimLiving(p, sl, RANGE, false, e -> sealable(p, e));
        if (target == null) {
            LivingEntity refused = Spells.aimLiving(p, sl, RANGE, false, e -> !(e instanceof ArmorStand));
            refuse(p, refused == null ? Component.translatable("circle_of_inevitability.door.unsealed.seal.nothing")
                    : Component.translatable(whyNot(p, refused), refused.getDisplayName()));
            return false;
        }

        Cooldowns.start(p, COOLDOWN_KEY, COOLDOWN);
        Root.apply(target, SWALLOW + 2, RootRestriction.EVERYTHING);          // held still while the door opens behind it
        target.setDeltaMovement(Vec3.ZERO);
        DoorSealFx.cast(sl, p, target, form == DoorUnsealed.Form.KEY);
        Later.run(sl, SWALLOW, () -> {
            // it may have died, gone elsewhere, or been taken by something else meanwhile; the bearer may have let go
            if (!p.isAlive() || p.isRemoved() || !target.isAlive() || target.level() != sl || !sealable(p, target)
                    || form(p) == DoorUnsealed.Form.SEALED || !bears(p) || count(p) >= MAX_SEALED) {
                DoorSealFx.missed(sl, target.position(), DoorSealFx.doorYaw(p.position(), target.position()));
                return;
            }
            seal(p, target);
        });
        return true;
    }

    /** True while this entity is locked behind one of the Door's doors. */
    public static boolean isSealed(Entity e) {
        return e != null && e.getPersistentData().contains(TAG);
    }

    /** Every mob this bearer holds comes back now (death, logout, losing the key...). Mobs in unloaded chunks come back as they load. */
    public static void releaseAll(ServerPlayer p) {
        if (p == null || !(p.level() instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        p.getPersistentData().putLong(RELEASED, now);
        Map<UUID, Held> held = HELD.remove(p.getUUID());
        if (held == null) return;
        MinecraftServer server = sl.getServer();
        for (Map.Entry<UUID, Held> entry : held.entrySet()) {
            ServerLevel level = Teleport.levelNamed(server, entry.getValue().dimension());
            if (level == null) continue;
            if (level.getEntity(entry.getKey()) instanceof LivingEntity mob && isSealed(mob)) release(mob, level, Why.LET_GO);
        }
    }

    // =========================
    // More of the API (tests, the tooltip, other parts)
    // =========================

    /** How many mobs this bearer holds right now. */
    public static int count(Player p) {
        Map<UUID, Held> held = p == null ? null : HELD.get(p.getUUID());
        if (held == null) return 0;
        long now = p.level().getGameTime();
        int n = 0;
        for (Held one : held.values()) if (one.until() > now) n++;
        return n;
    }

    /** Ticks until this sealed mob comes back on its own (0 if it is not sealed). */
    public static int ticksLeft(Entity e) {
        if (!isSealed(e)) return 0;
        return Timers.of(tag(e), e.level().getGameTime()).left(UNTIL);
    }

    /** The UUID of whoever sealed it, or null. */
    public static UUID sealedBy(Entity e) {
        if (!isSealed(e)) return null;
        return parse(tag(e).getStringOr(BEARER, ""));
    }

    /** How long a seal lasts on this target in this form. */
    public static int duration(LivingEntity target, boolean keyForm) {
        boolean boss = Spells.isBoss(target);
        return keyForm ? (boss ? KEY_BOSS_TICKS : KEY_TICKS) : (boss ? PANTS_BOSS_TICKS : PANTS_TICKS);
    }

    /** Key form: the damage it takes each second behind the door. */
    public static float damagePerSecond(LivingEntity target) {
        return damagePerSecond(target.getMaxHealth(), Spells.isBoss(target));
    }

    static float damagePerSecond(float maxHealth, boolean boss) {
        return boss ? Math.min(BOSS_DAMAGE_CAP, BOSS_DAMAGE_FLAT + maxHealth * BOSS_DAMAGE_SHARE)
                : Math.min(DAMAGE_CAP, DAMAGE_FLAT + maxHealth * DAMAGE_SHARE);
    }

    /** True if this bearer could seal this entity (not counting range, the cap or the wait). */
    public static boolean sealable(Player bearer, LivingEntity e) {
        return e != null && whyNotOrNull(bearer, e) == null;
    }

    // =========================
    // Sealing and letting go
    // =========================

    /** The door shuts on it now (cast() calls this when the door has it; tests call it straight away). */
    static boolean seal(ServerPlayer p, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel sl) || !sealable(p, target)) return false;
        boolean key = form(p) == DoorUnsealed.Form.KEY;
        boolean boss = Spells.isBoss(target);
        int ticks = duration(target, key);
        long now = sl.getGameTime();

        // nothing rides it in and nothing it rides goes with it
        if (target.isVehicle()) target.ejectPassengers();
        if (target.isPassenger()) target.stopRiding();
        Vec3 at = target.position();
        float doorYaw = DoorSealFx.doorYaw(p.position(), at);
        if (!Exile.banish(target, ticks + EXILE_SPARE, at, null)) return false;

        CompoundTag tag = new CompoundTag();
        tag.putString(BEARER, p.getUUID().toString());
        tag.putLong(SINCE, now);
        Timers.of(tag, now).start(UNTIL, ticks);
        tag.putLong(HURT, now);
        tag.putBoolean(BOSS, boss);
        tag.putString(DIMENSION, sl.dimension().toString());
        tag.putDouble(X, at.x);
        tag.putDouble(Y, at.y);
        tag.putDouble(Z, at.z);
        tag.putFloat(YAW, doorYaw);
        // a sealed mob can't walk back toward anyone, so it must not despawn while it waits: undone when it comes back
        if (target instanceof Mob mob && !mob.isPersistenceRequired()) {
            mob.setPersistenceRequired();
            tag.putBoolean(MADE_PERSISTENT, true);
        }
        target.getPersistentData().put(TAG, tag);
        remember(p.getUUID(), target, tag);

        DoorSealFx.sealed(sl, target, at, doorYaw, ticks, key, fxTag(target));
        p.sendOverlayMessage(Component.translatable("circle_of_inevitability.door.unsealed.seal.done",
                target.getDisplayName(), Cooldowns.seconds(ticks)));
        return true;
    }

    /** It comes back: out of its door on its own spot, or the nearest spot it fits. */
    static void release(LivingEntity mob, ServerLevel sl, Why why) {
        CompoundTag tag = tag(mob);
        UUID bearer = parse(tag.getStringOr(BEARER, ""));
        Vec3 at = new Vec3(tag.getDoubleOr(X, mob.getX()), tag.getDoubleOr(Y, mob.getY()), tag.getDoubleOr(Z, mob.getZ()));
        boolean wasExiled = Exile.isExiled(mob);
        forget(mob, tag, bearer);
        if (wasExiled) Exile.bringBack(mob);                                   // unseen, held, then back on its spot
        Vec3 out = Teleport.standNear(mob, sl, mob.position(), 4.0);           // someone may have built where it stood
        if (out != null && out.distanceToSqr(mob.position()) > 1.0E-4) mob.teleportTo(out.x, out.y, out.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0;

        if (why == Why.BROKEN_OUT) DoorSealFx.brokenOut(sl, at, fxTag(mob));
        else DoorSealFx.released(sl, mob, at, tag.getFloatOr(YAW, mob.getYRot()), fxTag(mob));
        ServerPlayer owner = bearer == null ? null : sl.getServer().getPlayerList().getPlayer(bearer);
        if (owner != null && why != Why.BEARER_GONE)
            owner.sendOverlayMessage(Component.translatable(why == Why.BROKEN_OUT
                    ? "circle_of_inevitability.door.unsealed.seal.broken" : "circle_of_inevitability.door.unsealed.seal.back",
                    mob.getDisplayName()));
    }

    /**
     * Key form, it ran out behind the door: its door opens in front of the bearer (same world; otherwise on its own spot)
     * and it falls out dead, killed by the bearer (loot, XP and player-only drops as from any kill of theirs). Indirect
     * magic, so on-hit passives of the key (Door Thrust, its debuffs) don't count it as a blow.
     */
    static void finish(LivingEntity mob, ServerLevel sl, ServerPlayer bearer) {
        CompoundTag tag = tag(mob);
        Vec3 sealedAt = new Vec3(tag.getDoubleOr(X, mob.getX()), tag.getDoubleOr(Y, mob.getY()), tag.getDoubleOr(Z, mob.getZ()));
        forget(mob, tag, bearer.getUUID());
        if (Exile.isExiled(mob)) Exile.bringBack(mob);
        DoorSealFx.cellEmptied(sl, sealedAt, fxTag(mob));

        Vec3 drop = null;
        if (bearer.level() == sl && bearer.isAlive()) {
            Vec3 ahead = bearer.position().add(Spells.flatLook(bearer).scale(2.0));
            drop = Teleport.standNear(mob, sl, ahead, 3.0);
        }
        if (drop == null) drop = Teleport.standNear(mob, sl, mob.position(), 4.0);
        if (drop != null) mob.teleportTo(drop.x, drop.y, drop.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0;
        float yaw = bearer.level() == sl ? bearer.getYRot() + 180f : mob.getYRot();
        DoorSealFx.fallsOutDead(sl, mob, mob.position(), yaw);

        mob.invulnerableTime = 0;
        mob.hurtServer(sl, sl.damageSources().indirectMagic(bearer, bearer), Float.MAX_VALUE);
        if (mob.isAlive()) {
            // something kept it alive (a totem, a boss phase): it simply stumbles out, as hurt as it was
            bearer.sendOverlayMessage(Component.translatable("circle_of_inevitability.door.unsealed.seal.survived",
                    mob.getDisplayName()));
        } else {
            bearer.sendOverlayMessage(Component.translatable("circle_of_inevitability.door.unsealed.seal.died",
                    mob.getDisplayName()));
        }
    }

    /** Takes the seal off the mob and out of its bearer's list (the exile is the caller's). */
    private static void forget(LivingEntity mob, CompoundTag tag, UUID bearer) {
        mob.getPersistentData().remove(TAG);
        if (tag.getBooleanOr(MADE_PERSISTENT, false) && mob instanceof Mob m) unpersist(m);
        if (bearer != null) {
            Map<UUID, Held> held = HELD.get(bearer);
            if (held != null) {
                held.remove(mob.getUUID());
                if (held.isEmpty()) HELD.remove(bearer);
            }
        }
    }

    // =========================
    // Each tick of a sealed mob: the mob decides for itself, so it never depends on being found
    // =========================

    @SubscribeEvent
    public static void onDoorSealLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide() || !isSealed(mob) || !(mob.level() instanceof ServerLevel sl)) return;
        try {
            tickSealed(mob, sl);
        } catch (RuntimeException e) {
            // never leave a mob stuck out of the world because of a bug here
            CircleOfInevitability.LOGGER.error("Door seal: a sealed {} failed its tick, letting it out", mob.getName().getString(), e);
            if (isSealed(mob)) release(mob, sl, Why.LET_GO);
        }
    }

    /** One tick of a sealed mob (the tick event calls it; tests may too). */
    static void tickSealed(LivingEntity mob, ServerLevel sl) {
        CompoundTag tag = tag(mob);
        long now = sl.getGameTime();

        if (!Exile.isExiled(mob)) {                                            // something else broke the exile
            release(mob, sl, Why.BROKEN_OUT);
            return;
        }
        UUID bearerId = parse(tag.getStringOr(BEARER, ""));
        ServerPlayer bearer = bearerId == null ? null : sl.getServer().getPlayerList().getPlayer(bearerId);
        if (bearer == null || !bearer.isAlive() || bearer.isRemoved()) {      // logged out, crashed, dead
            release(mob, sl, Why.BEARER_GONE);
            return;
        }
        if (tag.getLongOr(SINCE, 0L) < bearer.getPersistentData().getLongOr(RELEASED, Long.MIN_VALUE)
                || !bears(bearer) || form(bearer) == DoorUnsealed.Form.SEALED) {
            release(mob, sl, Why.LET_GO);
            return;
        }
        long until = tag.getLongOr(UNTIL, now);
        if (now < tag.getLongOr(SINCE, now)) {                                 // the world's clock went back (another save)
            release(mob, sl, Why.TIME);
            return;
        }
        remember(bearerId, mob, tag);

        // key form: the cell bites every second, including any seconds it spent in an unloaded chunk (never past the end)
        if (form(bearer) == DoorUnsealed.Form.KEY && !swapping(bearer)) {
            long last = Math.max(tag.getLongOr(HURT, now), tag.getLongOr(SINCE, now));
            float perSecond = damagePerSecond(mob.getMaxHealth(), tag.getBooleanOr(BOSS, false));
            boolean bit = false;
            while (now - last >= SECOND && last + SECOND <= until) {
                last += SECOND;
                bit = true;
                if (mob.getHealth() - perSecond <= 0f) {
                    tag.putLong(HURT, last);
                    finish(mob, sl, bearer);
                    return;
                }
                mob.setHealth(mob.getHealth() - perSecond);
            }
            tag.putLong(HURT, last);
            if (bit) DoorSealFx.cellBites(sl, mob, sealedAt(mob, tag), tag.getFloatOr(YAW, 0f), perSecond);
        } else {
            tag.putLong(HURT, now);                                             // pants form or swapping: no debt piles up
        }

        if (now >= until) {
            release(mob, sl, Why.TIME);
            return;
        }
        if ((now - tag.getLongOr(SINCE, now)) % SECOND == 0) DoorSealFx.waiting(sl, mob, sealedAt(mob, tag), tag.getFloatOr(YAW, 0f),
                form(bearer) == DoorUnsealed.Form.KEY);
    }

    // =========================
    // The bearer's side: their list, Resistance in pants form, letting go
    // =========================

    @SubscribeEvent
    public static void onDoorSealPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer p && p.level() instanceof ServerLevel sl && sl.getGameTime() % 10 == 0) tickBearer(p);
    }

    /** Every half second for each player (the tick event calls it; tests may too). */
    static void tickBearer(ServerPlayer p) {
        Map<UUID, Held> held = HELD.get(p.getUUID());
        if (held == null || held.isEmpty()) return;
        long now = p.level().getGameTime();
        // the key is gone or sealed again: every door opens (mobs in unloaded chunks follow when they load)
        if (!bears(p) || form(p) == DoorUnsealed.Form.SEALED) {
            releaseAll(p);
            return;
        }
        // forget the ones whose time is well past (they let themselves out, or they wait in an unloaded chunk to)
        for (Iterator<Held> it = held.values().iterator(); it.hasNext(); ) if (it.next().until() + 100 < now) it.remove();
        int sealed = count(p);
        if (sealed > 0 && form(p) == DoorUnsealed.Form.PANTS && !swapping(p)) {
            int amplifier = RESISTANCE_AMPLIFIER + (sealed >= 2 ? 1 : 0);
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, amplifier, true, true, true));
            if (now % 40 == 0 && p.level() instanceof ServerLevel sl) DoorSealFx.shelter(sl, p, sealed);
        }
    }

    @SubscribeEvent
    public static void onDoorSealDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        if (dead instanceof ServerPlayer p) {
            releaseAll(p);                                                      // the bearer died: every door opens
        } else if (isSealed(dead) && dead.level() instanceof ServerLevel sl) {
            // died behind the door some other way (the void, /kill): tidy up, the death itself is vanilla's
            CompoundTag tag = tag(dead);
            DoorSealFx.cellEmptied(sl, sealedAt(dead, tag), fxTag(dead));
            forget(dead, tag, parse(tag.getStringOr(BEARER, "")));
        }
    }

    @SubscribeEvent
    public static void onDoorSealLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) releaseAll(p);
    }

    @SubscribeEvent
    public static void onDoorSealLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // a crash (no logout) can't leave anything waiting for them: any seal older than now opens as its chunk loads
        if (event.getEntity() instanceof ServerPlayer p) {
            p.getPersistentData().putLong(RELEASED, p.level().getGameTime());
            HELD.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDoorSealClone(PlayerEvent.Clone event) {
        long released = event.getOriginal().getPersistentData().getLongOr(RELEASED, Long.MIN_VALUE);
        if (released != Long.MIN_VALUE) event.getEntity().getPersistentData().putLong(RELEASED, released);
    }

    // =========================
    // Small pieces
    // =========================

    /** Null if this bearer could seal it, else the lang key that says why not. */
    private static String whyNotOrNull(Player bearer, LivingEntity e) {
        if (e == bearer || !e.isAlive() || e.isSpectator()) return "circle_of_inevitability.door.unsealed.seal.nothing_named";
        if (e instanceof Player) return "circle_of_inevitability.door.unsealed.seal.no_players";
        if (e instanceof ArmorStand) return "circle_of_inevitability.door.unsealed.seal.nothing_named";
        if (e.getType() == EntityTypes.ENDER_DRAGON) return "circle_of_inevitability.door.unsealed.seal.too_great";
        if (e instanceof DoorWatcherEntity) return "circle_of_inevitability.door.unsealed.seal.watcher";
        if (isSealed(e) || Exile.isExiled(e)) return "circle_of_inevitability.door.unsealed.seal.already_out";
        if (DoorHidden.isHidden(e)) return "circle_of_inevitability.door.unsealed.seal.already_out";
        if (bearer != null && (e == bearer.getVehicle() || e.getVehicle() == bearer)) return "circle_of_inevitability.door.unsealed.seal.riding";
        if (bearer != null && Spells.isFriend(bearer, e)) return "circle_of_inevitability.door.unsealed.seal.friend";
        if (!Spells.canBeChosen(bearer, e)) return "circle_of_inevitability.door.unsealed.seal.nothing_named";
        return null;
    }

    private static String whyNot(Player bearer, LivingEntity e) {
        String why = whyNotOrNull(bearer, e);
        return why == null ? "circle_of_inevitability.door.unsealed.seal.nothing_named" : why;
    }

    private static void remember(UUID bearer, LivingEntity mob, CompoundTag tag) {
        Map<UUID, Held> held = HELD.computeIfAbsent(bearer, id -> new LinkedHashMap<>());
        if (held.containsKey(mob.getUUID())) return;
        held.put(mob.getUUID(), new Held(tag.getStringOr(DIMENSION, mob.level().dimension().toString()), sealedAt(mob, tag),
                tag.getLongOr(UNTIL, 0L), tag.getBooleanOr(BOSS, false), mob.getDisplayName()));
    }

    private static Vec3 sealedAt(Entity mob, CompoundTag tag) {
        return new Vec3(tag.getDoubleOr(X, mob.getX()), tag.getDoubleOr(Y, mob.getY()), tag.getDoubleOr(Z, mob.getZ()));
    }

    private static CompoundTag tag(Entity e) {
        return e.getPersistentData().getCompoundOrEmpty(TAG);
    }

    static String fxTag(Entity mob) {
        return "door_seal_" + mob.getUUID();
    }

    private static UUID parse(String id) {
        try {
            return id == null || id.isEmpty() ? null : UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Mob.persistenceRequired has no public way back; the game runs with its real names, so ask by name, once. */
    private static java.lang.reflect.Field persistenceField;
    private static boolean persistenceLooked;

    private static void unpersist(Mob mob) {
        try {
            if (!persistenceLooked) {
                persistenceLooked = true;
                persistenceField = Mob.class.getDeclaredField("persistenceRequired");
                persistenceField.setAccessible(true);
            }
            if (persistenceField != null) persistenceField.setBoolean(mob, false);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // it stays persistent: it simply won't despawn later, which is the safe side
        }
    }

    private static boolean bears(Player p) {
        return TEST_FORM.containsKey(p.getUUID()) || DoorUniqueness.carried(p);
    }

    private static DoorUnsealed.Form form(Player p) {
        DoorUnsealed.Form test = TEST_FORM.get(p.getUUID());
        return test != null ? test : DoorUnsealed.form(p);
    }

    private static boolean swapping(Player p) {
        return TEST_SWAPPING.contains(p.getUUID()) || DoorUnsealed.swapping(p);
    }

    private static void refuse(ServerPlayer p, String key) {
        refuse(p, Component.translatable(key));
    }

    private static void refuse(ServerPlayer p, Component why) {
        CastCheck.refuse(p, why);
        DoorTeleportFx.refused(p);
    }
}
