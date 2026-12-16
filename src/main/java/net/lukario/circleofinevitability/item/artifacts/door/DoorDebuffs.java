package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jspecify.annotations.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The unsealed Door's random debuffs. A Door can open anywhere, even a little way into someone else: a hinge in their
 * legs, a keyhole over their eyes, a draught from somewhere that is not here.
 *
 *   KEY form    (held)        the bearer's own blows with the key in hand (DoorUnsealed.Form.KEY) sometimes give
 *                             the TARGET a debuff.
 *   PANTS form  (worn)        being hit (DoorUnsealed.Form.PANTS) sometimes gives the ATTACKER one; a shot counts
 *                             against whoever fired it, at a lower chance than a blow up close.
 *
 * The pool (Debuff): Slowness, Weakness, Blindness, Wither, Mining Fatigue, Levitation, Glowing and Lost Footing, the
 * Door's own: a small Door opens under the victim and drops them out of another a few blocks off in a random direction.
 * Lost Footing never lands them in a block, in or beside lava or fire, over the void or behind a wall (the way there
 * must be clear), and a Teleport root holds them where they are; when there is nowhere it may go, another debuff is
 * drawn instead.
 *
 * Fairness: after a debuff lands, the bearer waits a moment before the next can (KEY_COOLDOWN, PANTS_COOLDOWN), and the
 * same victim cannot get another from any Door for VICTIM_GRACE. The draw prefers a debuff the victim does not have
 * yet. Bosses (Spells.isBoss) roll at half the chance, keep debuffs half as long and are never lifted or thrown (no
 * Levitation or Lost Footing); players keep them 70% as long (Spells.holdLength). Nothing happens while the forms swap
 * (DoorUnsealed.swapping), to the bearer's friends (Spells.isFriend), to creative or spectator players, armour stands
 * or a mob sealed away (DoorSeal.isSealed). It is a gift of the unsealed Door, not a price: the Unshadowed helmet and
 * creative do not turn it off for the bearer.
 *
 * For the other Door tasks:
 *   DoorDebuffs.maybeApply(bearer, victim)   // roll the bearer's form's chance (a blow) and maybe give one
 *   DoorDebuffs.lostFooting(victim)          // throw them through a small Door now (no roll, no cooldown)
 *
 * Looks and sounds are DoorDebuffsFx's. Every number is right below.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DoorDebuffs {

    private DoorDebuffs() {}

    // =========================
    // Settings (ticks: 20 = 1 second, distances in blocks)
    // =========================

    public static final double KEY_CHANCE = 0.22;           // a blow in key form gives the target a debuff this often
    public static final int KEY_COOLDOWN = 30;              // then the key waits this long before the next
    public static final double PANTS_MELEE_CHANCE = 0.30;   // hit up close in pants form: the attacker gets one this often
    public static final double PANTS_SHOT_CHANCE = 0.18;    // hit by a shot (arrow, fireball...): the shooter, this often
    public static final int PANTS_COOLDOWN = 60;            // then the leggings wait this long before the next
    public static final int VICTIM_GRACE = 40;              // one victim gets no new Door debuff from anyone this long
    public static final double BOSS_CHANCE = 0.5;           // a boss is rolled at this share of the chance

    public static final double THROW_MIN = 3.0;             // Lost Footing throws them at least this far...
    public static final double THROW_MAX = 6.0;             // ...and at most this far
    public static final double THROW_LEAST = 2.5;           // a landing nearer than this is no throw
    public static final int THROW_TRIES = 32;               // random directions tried before giving up
    public static final int THROW_UP = 2, THROW_DOWN = 3;   // a landing may be this much higher / lower
    public static final int THROW_FALL_GUARD = 40;          // no fall damage this long after landing
    public static final int STAGGER = 20;                   // they stagger (Slowness III) this long after landing
    public static final int DIZZY = 60;                     // a thrown player's view swims (Nausea) this long

    static final String BEARER_READY = "circle_of_inevitability_door_debuff_ready";
    static final String VICTIM_GRACE_UNTIL = "circle_of_inevitability_door_debuff_grace";

    /**
     * One debuff of the pool: its effect (null for Lost Footing), how long and how strong, how often it is drawn
     * against a mob and against a player, and whether a boss can get it at all.
     */
    public enum Debuff {
        SLOWNESS(MobEffects.SLOWNESS, 100, 1, 16, 16, true, 0xFF5A6C9E, "Slowness"),
        WEAKNESS(MobEffects.WEAKNESS, 120, 0, 14, 14, true, 0xFF484D48, "Weakness"),
        BLINDNESS(MobEffects.BLINDNESS, 60, 0, 10, 8, true, 0xFF1F1F23, "Blindness"),
        WITHER(MobEffects.WITHER, 80, 1, 12, 10, true, 0xFF736156, "Wither"),
        MINING_FATIGUE(MobEffects.MINING_FATIGUE, 120, 1, 5, 12, true, 0xFF4A4217, "Mining Fatigue"),
        LEVITATION(MobEffects.LEVITATION, 30, 1, 9, 9, false, 0xFFCEFFFF, "Levitation"),
        GLOWING(MobEffects.GLOWING, 200, 0, 10, 10, true, 0xFFFFE6B0, "Glowing"),
        LOST_FOOTING(null, 0, 0, 12, 12, false, 0xFF9DB4FF, "Lost Footing");

        @Nullable public final Holder<MobEffect> effect;
        public final int ticks;
        public final int amplifier;
        public final int mobWeight;
        public final int playerWeight;
        public final boolean onBosses;
        public final int color;                             // ARGB, for its look (DoorDebuffsFx)
        public final String label;

        Debuff(@Nullable Holder<MobEffect> effect, int ticks, int amplifier, int mobWeight, int playerWeight,
               boolean onBosses, int color, String label) {
            this.effect = effect;
            this.ticks = ticks;
            this.amplifier = amplifier;
            this.mobWeight = mobWeight;
            this.playerWeight = playerWeight;
            this.onBosses = onBosses;
            this.color = color;
            this.label = label;
        }

        int weight(LivingEntity victim) {
            if (victim != null && !onBosses && Spells.isBoss(victim)) return 0;
            return victim instanceof Player ? playerWeight : mobWeight;
        }
    }

    // =========================
    // The contract
    // =========================

    /**
     * Rolls the bearer's form's chance against this victim (KEY_CHANCE in key form, PANTS_MELEE_CHANCE in pants form),
     * and if it comes up gives them a random debuff from the pool. Nothing when sealed, swapping, cooling down, or the
     * victim is not fair game (see the class comment).
     */
    public static void maybeApply(ServerPlayer bearer, LivingEntity victim) {
        if (bearer == null) return;
        DoorUnsealed.Form form = form(bearer);
        if (form == DoorUnsealed.Form.KEY) roll(bearer, victim, KEY_CHANCE, KEY_COOLDOWN, bearer.getRandom());
        else if (form == DoorUnsealed.Form.PANTS) roll(bearer, victim, PANTS_MELEE_CHANCE, PANTS_COOLDOWN, bearer.getRandom());
    }

    /** Lost Footing on its own: a small Door throws them a few blocks in a random direction now (if it safely can). */
    public static void lostFooting(LivingEntity e) {
        if (e == null || !(e.level() instanceof ServerLevel sl)) return;
        throwThroughDoor(e, null, sl, e.getRandom(), false);
    }

    // =========================
    // When it happens
    // =========================

    /**
     * After every hit that really lands (LivingDamageEvent comes after armour and after anything that cancels the
     * hit, so a hit that slipped through a Door, was blocked or missed gives nothing).
     */
    @SubscribeEvent
    public static void onDoorDebuffDamage(LivingDamageEvent event) {
        hit(event.getEntity(), event.getSource(), event.getAmount());
    }

    /** One hit that landed for real: who, if anyone, may get a debuff from it (the listener's body; tests call it too). */
    static void hit(LivingEntity hurt, DamageSource source, float amount) {
        if (hurt == null || !(hurt.level() instanceof ServerLevel) || !(amount > 0f) || source == null) return;
        Entity cause = source.getEntity();
        try {
            // key form: the bearer's own blow on someone, with the key in hand
            if (cause instanceof ServerPlayer bearer && bearer != hurt && source.getDirectEntity() == bearer
                    && form(bearer) == DoorUnsealed.Form.KEY && DoorUniqueness.isKey(bearer.getMainHandItem())) {
                roll(bearer, hurt, KEY_CHANCE, KEY_COOLDOWN, bearer.getRandom());
            }
            // pants form: someone hit the bearer
            if (hurt instanceof ServerPlayer bearer && cause instanceof LivingEntity attacker && attacker != bearer
                    && form(bearer) == DoorUnsealed.Form.PANTS) {
                boolean shot = source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() != attacker;
                roll(bearer, attacker, shot ? PANTS_SHOT_CHANCE : PANTS_MELEE_CHANCE, PANTS_COOLDOWN, bearer.getRandom());
            }
        } catch (RuntimeException | LinkageError e) {
            CircleOfInevitability.LOGGER.error("The unsealed Door's debuffs failed; the hit goes on without one", e);
        }
    }

    // =========================
    // The roll and the draw
    // =========================

    /**
     * Rolls 'chance' (halved on a boss) and, if it comes up, gives the victim a debuff and starts the bearer's
     * 'cooldown' and the victim's VICTIM_GRACE. The debuff given, or null when nothing happened.
     */
    @Nullable
    static Debuff roll(ServerPlayer bearer, LivingEntity victim, double chance, int cooldown, RandomSource random) {
        if (!fairGame(bearer, victim)) return null;
        if (!(bearer.level() instanceof ServerLevel sl) || victim.level() != sl) return null;
        long now = sl.getGameTime();
        if (bearer.getPersistentData().getLongOr(BEARER_READY, 0L) > now) return null;
        if (victim.getPersistentData().getLongOr(VICTIM_GRACE_UNTIL, 0L) > now) return null;
        if (Spells.isBoss(victim)) chance *= BOSS_CHANCE;
        if (random.nextDouble() >= chance) return null;
        Debuff given = give(bearer, victim, sl, random);
        if (given == null) return null;
        bearer.getPersistentData().putLong(BEARER_READY, now + cooldown);
        victim.getPersistentData().putLong(VICTIM_GRACE_UNTIL, now + VICTIM_GRACE);
        return given;
    }

    /**
     * Draws debuffs until one takes (a Wither on a wither skeleton, Lost Footing with nowhere to go and the like are
     * drawn again without), and gives it. No roll and no cooldowns. The debuff given, or null if none could be.
     */
    @Nullable
    static Debuff give(@Nullable ServerPlayer bearer, LivingEntity victim, ServerLevel sl, RandomSource random) {
        Set<Debuff> tried = EnumSet.noneOf(Debuff.class);
        for (int i = 0; i < Debuff.values().length; i++) {
            Debuff pick = pick(victim, random, tried);
            if (pick == null) return null;
            tried.add(pick);
            if (apply(pick, bearer, victim, sl, random)) return pick;
        }
        return null;
    }

    /**
     * A random debuff for this victim by weight (Debuff.mobWeight / playerWeight), never one in 'skip' nor one a boss
     * cannot get. Effects the victim already has count a quarter, so the Door tends to give something new.
     */
    @Nullable
    static Debuff pick(LivingEntity victim, RandomSource random, Set<Debuff> skip) {
        List<Debuff> pool = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int total = 0;
        for (Debuff d : Debuff.values()) {
            if (skip.contains(d)) continue;
            int w = d.weight(victim);
            if (w <= 0) continue;
            if (d.effect != null && victim != null && victim.hasEffect(d.effect)) w = Math.max(1, w / 4);
            pool.add(d);
            weights.add(w);
            total += w;
        }
        if (total <= 0) return null;
        int at = random.nextInt(total);
        for (int i = 0; i < pool.size(); i++) {
            at -= weights.get(i);
            if (at < 0) return pool.get(i);
        }
        return pool.get(pool.size() - 1);
    }

    /** Gives one debuff now. False when it does not take (immune, or Lost Footing has nowhere safe to go). */
    static boolean apply(Debuff debuff, @Nullable ServerPlayer bearer, LivingEntity victim, ServerLevel sl, RandomSource random) {
        if (debuff == Debuff.LOST_FOOTING) return throwThroughDoor(victim, bearer, sl, random, true);
        if (debuff.effect == null) return false;
        MobEffectInstance instance = new MobEffectInstance(debuff.effect, ticksFor(debuff, victim), debuff.amplifier,
                false, true, true);
        if (!victim.canBeAffected(instance)) return false;
        if (!victim.addEffect(instance, bearer)) return false;
        DoorDebuffsFx.debuffed(sl, victim, debuff, seen(bearer), bearer);
        return true;
    }

    /** How long this debuff lasts on this one: all of it on a mob, 70% on a player, half on a boss. */
    static int ticksFor(Debuff debuff, LivingEntity victim) {
        return Spells.holdLength(victim, debuff.ticks);
    }

    // =========================
    // Lost Footing
    // =========================

    /**
     * A small Door opens under the victim and they drop out of another THROW_MIN..THROW_MAX blocks off in a random flat
     * direction, a little higher or lower if the ground is: a clear way there, room for their body, solid ground under
     * it and nothing harmful in or beside it (DoorLostCoordinates.safe). They land facing somewhere new and stagger.
     * False, and nothing happens, when a Teleport root holds them, they are a boss or sealed away, or there is nowhere.
     * With 'nextTick' (from inside a hit) the landing is found now and the throw happens a tick later, once the hit is
     * done; the landing is checked again then.
     */
    static boolean throwThroughDoor(LivingEntity victim, @Nullable ServerPlayer bearer, ServerLevel sl, RandomSource random,
                                    boolean nextTick) {
        if (!throwable(victim, sl)) return false;
        Vec3 landing = landing(victim, sl, random);
        if (landing == null) return false;
        if (!nextTick) return throwTo(victim, bearer, sl, landing, random);
        // from inside a hit: the hit finishes first (its knockback, its sounds), then the Door opens under them
        Vec3 from = victim.position();
        Later.run(sl, 1, () -> {
            if (!throwable(victim, sl)) return;
            Vec3 pushed = victim.position().subtract(from);                // they may have been knocked back a little
            Vec3 to = landing.add(pushed.x, 0, pushed.z);
            BlockPos feet = BlockPos.containing(to);
            if (!DoorLostCoordinates.safe(victim, sl, feet, to, true)
                    || !clearWay(victim, sl, victim.position().add(0, victim.getBbHeight() * 0.5, 0), to.add(0, victim.getBbHeight() * 0.5, 0))) {
                to = landing(victim, sl, random);
            }
            if (to != null) throwTo(victim, bearer, sl, to, random);
        });
        return true;
    }

    /** May Lost Footing move this one at all now? */
    private static boolean throwable(LivingEntity victim, ServerLevel sl) {
        if (victim == null || !victim.isAlive() || victim.level() != sl) return false;
        if (victim.isPassenger() || victim.isVehicle()) return false;        // a rider and its mount stay together
        if (Spells.isBoss(victim) || sealed(victim) || !Teleport.canGo(victim)) return false;
        return !(victim instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    /** The throw itself, to a landing already found: the small Doors, the move, the tumble and the stagger. */
    private static boolean throwTo(LivingEntity victim, @Nullable ServerPlayer bearer, ServerLevel sl, Vec3 landing,
                                   RandomSource random) {
        Vec3 from = victim.position();
        Vec3 way = landing.subtract(from);
        boolean seen = seen(bearer);

        DoorDebuffsFx.footingLost(sl, victim, from, way, seen, bearer);
        if (!Teleport.of(victim).fallGuard(THROW_FALL_GUARD).go(sl, landing)) return false;

        float yaw = random.nextFloat() * 360f - 180f;                       // they come out facing anywhere
        victim.setYRot(yaw);
        victim.setYHeadRot(yaw);
        victim.setYBodyRot(yaw);
        Vec3 flat = new Vec3(way.x, 0, way.z);
        if (flat.lengthSqr() > 1.0E-4) flat = flat.normalize();
        victim.setDeltaMovement(flat.x * 0.25, 0.22, flat.z * 0.25);          // still tumbling the way they went
        victim.hurtMarked = true;
        if (victim instanceof Mob mob) mob.getNavigation().stop();
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Spells.holdLength(victim, STAGGER), 2, false, false, true), bearer);
        if (victim instanceof Player) {
            victim.addEffect(new MobEffectInstance(MobEffects.NAUSEA, Spells.holdLength(victim, DIZZY), 0, false, false, true), bearer);
        }
        DoorDebuffsFx.footingFound(sl, victim, landing, way, seen, bearer);
        return true;
    }

    /**
     * Where Lost Footing drops this victim: THROW_TRIES random directions and distances, each tried level, a step up
     * and down; the first that is far enough, has a clear way from here and is safe to stand on. Null when none is.
     */
    @Nullable
    static Vec3 landing(LivingEntity victim, ServerLevel sl, RandomSource random) {
        Vec3 from = victim.position();
        Vec3 middle = from.add(0, victim.getBbHeight() * 0.5, 0);
        int baseY = Mth.floor(from.y + 1.0E-3);
        int[] heights = heights();
        for (int i = 0; i < THROW_TRIES; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = THROW_MIN + random.nextDouble() * (THROW_MAX - THROW_MIN);
            double x = from.x + Math.cos(angle) * distance;
            double z = from.z + Math.sin(angle) * distance;
            for (int dy : heights) {
                Vec3 at = new Vec3(x, baseY + dy, z);
                BlockPos feet = BlockPos.containing(at);
                if (!sl.hasChunkAt(feet)) continue;
                if (horizontal(at, from) < THROW_LEAST) continue;
                if (!DoorLostCoordinates.safe(victim, sl, feet, at, true)) continue;
                if (!clearWay(victim, sl, middle, at.add(0, victim.getBbHeight() * 0.5, 0))) continue;
                return at;
            }
        }
        return null;
    }

    /** The levels a landing is looked for at, from the victim's own: level, then up and down a step at a time. */
    static int[] heights() {
        int[] out = new int[1 + THROW_UP + THROW_DOWN];
        int n = 0;
        out[n++] = 0;
        for (int step = 1; step <= Math.max(THROW_UP, THROW_DOWN); step++) {
            if (step <= THROW_UP) out[n++] = step;
            if (step <= THROW_DOWN) out[n++] = -step;
        }
        return out;
    }

    /** Nothing solid on the straight line between two points (the Door goes round no walls). */
    private static boolean clearWay(LivingEntity victim, ServerLevel sl, Vec3 a, Vec3 b) {
        return sl.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, victim)).getType()
                == HitResult.Type.MISS;
    }

    private static double horizontal(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    // =========================
    // Who it touches
    // =========================

    /** May the bearer's Door debuff this one now (see the class comment)? */
    static boolean fairGame(ServerPlayer bearer, LivingEntity victim) {
        if (bearer == null || victim == null || victim == bearer) return false;
        if (!bearer.isAlive() || !victim.isAlive() || victim instanceof ArmorStand) return false;
        if (victim instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        if (form(bearer) == DoorUnsealed.Form.SEALED || swapping(bearer)) return false;
        if (sealed(victim)) return false;
        return !Spells.isFriend(bearer, victim);
    }

    /** Lets the bearer and a victim be debuffed again at once (tests, an admin). */
    public static void reset(LivingEntity... entities) {
        for (LivingEntity e : entities) {
            if (e == null) continue;
            e.getPersistentData().remove(BEARER_READY);
            e.getPersistentData().remove(VICTIM_GRACE_UNTIL);
        }
    }

    // The other Door tasks' classes, read defensively: a missing or failing one turns the debuffs off, never the game.

    static DoorUnsealed.Form form(Player p) {
        try {
            DoorUnsealed.Form form = DoorUnsealed.form(p);
            return form == null ? DoorUnsealed.Form.SEALED : form;
        } catch (RuntimeException | LinkageError e) {
            return DoorUnsealed.Form.SEALED;
        }
    }

    private static boolean swapping(Player p) {
        try {
            return DoorUnsealed.swapping(p);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static boolean sealed(Entity e) {
        try {
            return DoorSeal.isSealed(e);
        } catch (RuntimeException | LinkageError ex) {
            return false;
        }
    }

    /** Others see the Door's work unless the bearer walks the Spirit World (then only the bearer does). */
    private static boolean seen(@Nullable ServerPlayer bearer) {
        if (bearer == null) return true;
        try {
            return !DoorHidden.isHidden(bearer);
        } catch (RuntimeException | LinkageError e) {
            return true;
        }
    }
}
