package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.Crits;
import net.lukario.circleofinevitability.combat.Dodge;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Bent fate: for a while everything goes wrong for someone, or everything goes right. A curse of a thousand small
 * failures, and the blessing that is its mirror. Built for the Eternal Edict Pathway's Bend Fate; works from any class, ability
 * or artifact, on players and mobs:
 *
 *   BentFate.wrong(target, caster, 400);       // 20 seconds in which nothing works out for it
 *   BentFate.right(friend, caster, 400);       // 20 seconds in which everything does ('caster' may be null in both)
 *   BentFate.isWrong(e)   BentFate.isRight(e)   BentFate.isBent(e)   BentFate.ticksLeft(e)
 *   BentFate.end(e);                           // straight again now
 *
 * WRONG
 *   - 30% of its blows miss, whatever they are (status/Falter under the name NAME)
 *   - what it shoots curves away from whatever it was flying at
 *   - its critical hits count as plain ones (combat/Crits)
 *   - it stumbles every few seconds: a short trip, half as often for players and bosses
 *   - +3 Misfortune when it begins, which goes on striking by itself
 * RIGHT
 *   - 25% of the blows and shots at it miss
 *   - one in four of its own blows lands 25% harder
 *   - what it shoots curves toward the enemy it was flying at
 *   - its falls do not hurt
 *   - +2 Fortune when it begins
 *
 * Applying one ends the other. Applying the same again keeps the later end. Both return false when nothing happened:
 * an immunity, or help that cannot reach it (combat/Support). It does not shorten anything on bosses or players by
 * itself: pass Spells.holdLength(target, ticks) for that. A cleanse (Spells.cleanse, milk) takes WRONG off. It ends on
 * death and logout, and is not saved: a restart straightens everything.
 *
 * It has no look of its own. Whoever uses it draws what happens:
 *
 *   BentFate.addListener((who, moment, wrong, at) -> { if (moment == BentFate.Moment.SHOT) MyFx.flick(who.level(), at); });
 *   BentFate.addImmunity(who -> hasNoFate(who));                 // neither bends
 *
 * "Shots" are vanilla Projectiles (arrows, tridents, fireballs, potions, modded ones). A combat/Shot or combat/Seeker is
 * only a picture steered by its spell: its damage still misses, but it does not curve.
 *
 * The guide with examples: docs/SPELL_KIT.md (BentFate).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BentFate {

    /** Its name in status/Falter. */
    public static final String NAME = "bent_fate";

    public static final float WRONG_MISS = 0.3f;
    public static final int WRONG_MISFORTUNE = 3, WRONG_MISFORTUNE_MOST = 10;
    /** From one stumble to the next: at least the first, and up to the second more. */
    public static final int STUMBLE_EVERY = 60, STUMBLE_SPREAD = 60;
    public static final int STUMBLE_HOLD = 8;
    static final double STUMBLE_PUSH = 0.3;
    /** Degrees a tick a shot turns away, and for how long. */
    static final double AWAY_TURN = 6;
    static final int AWAY_TICKS = 10;

    public static final float RIGHT_MISS = 0.25f;
    public static final float HARD_CHANCE = 0.25f, HARD_EXTRA = 0.25f;
    public static final int RIGHT_FORTUNE = 2;
    /** Degrees a tick a shot turns in, for how long, and what it looks for: this near, this far off its line. */
    static final double IN_TURN = 9;
    static final int IN_TICKS = 60;
    static final double SHOT_LOOKS = 32, SHOT_CONE = 30;

    private static final int BEAT = 10;
    private static final double SLOWEST_SHOT = 0.1;
    private static final double FALL_WORTH_SAYING = 3;

    /** What just happened to a bent one. BEAT comes every 10 ticks while it lasts. */
    public enum Moment { BEGAN, BEAT, MISSED, SHOT, CRIT_LOST, STUMBLED, HARD_BLOW, SOFT_FALL, ENDED }

    @FunctionalInterface
    public interface Listener {
        void happened(LivingEntity who, Moment moment, boolean wrong, Vec3 at);
    }

    private static final class Bent {
        LivingEntity who;
        final boolean wrong;
        long until;
        long stumbles;

        Bent(LivingEntity who, boolean wrong) {
            this.who = who;
            this.wrong = wrong;
        }
    }

    /** A shot in the air that is being turned. */
    private static final class Turning {
        final Projectile shot;
        final LivingEntity shooter;
        final boolean wrong;
        LivingEntity at;
        double side;
        int age;

        Turning(Projectile shot, LivingEntity shooter, boolean wrong) {
            this.shot = shot;
            this.shooter = shooter;
            this.wrong = wrong;
        }
    }

    private record Swing(UUID target, long tick) {}

    private static final Map<UUID, Bent> BENT = new HashMap<>();
    private static final List<Turning> SHOTS = new ArrayList<>();
    private static final Map<UUID, Swing> CRITS = new HashMap<>();
    private static final List<Predicate<LivingEntity>> IMMUNE = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();

    static {
        Cleansing.addListener(one -> {
            if (isWrong(one)) end(one);
        });
        Falter.addListener((attacker, victim, name) -> {
            if (NAME.equals(name)) tell(attacker, Moment.MISSED, true, middle(victim));
        });
    }

    private BentFate() {}

    // =========================
    // API
    // =========================

    /** Everything goes wrong for it. 'source' is whoever did it, or null. False: its fate does not bend. */
    public static boolean wrong(LivingEntity target, @Nullable LivingEntity source, int ticks) {
        if (!bend(target, true, ticks)) return false;
        Falter.apply(target, NAME, WRONG_MISS, ticksLeft(target));
        Misfortune.add(target, source, WRONG_MISFORTUNE, WRONG_MISFORTUNE_MOST, ticks);
        tell(target, Moment.BEGAN, true, middle(target));
        return true;
    }

    /** Everything goes right for it. False: its fate does not bend, or no help reaches it. */
    public static boolean right(LivingEntity target, @Nullable LivingEntity source, int ticks) {
        if (Support.blocked(source, target) || !bend(target, false, ticks)) return false;
        FortuneBars.add(target, FortuneBars.Bar.FORTUNE, RIGHT_FORTUNE);
        tell(target, Moment.BEGAN, false, middle(target));
        return true;
    }

    public static boolean isWrong(Entity entity) {
        Bent bent = of(entity);
        return bent != null && bent.wrong;
    }

    public static boolean isRight(Entity entity) {
        Bent bent = of(entity);
        return bent != null && !bent.wrong;
    }

    public static boolean isBent(Entity entity) {
        return of(entity) != null;
    }

    public static int ticksLeft(Entity entity) {
        Bent bent = of(entity);
        return bent == null ? 0 : (int) (bent.until - entity.level().getGameTime());
    }

    /** Its fate runs straight again. Misfortune and Fortune that came with it stay. */
    public static void end(LivingEntity target) {
        Bent bent = BENT.remove(target.getUUID());
        if (bent == null) return;
        Falter.remove(target, NAME);
        CRITS.remove(target.getUUID());
        tell(target, Moment.ENDED, bent.wrong, middle(target));
    }

    public static void addImmunity(Predicate<LivingEntity> immune) {
        IMMUNE.add(immune);
    }

    /** Once, in a static block: the look of it. */
    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    // =========================
    // Inside
    // =========================

    private static boolean bend(LivingEntity target, boolean wrong, int ticks) {
        if (ticks <= 0 || !target.isAlive() || !(target.level() instanceof ServerLevel sl)) return false;
        for (var rule : IMMUNE) if (rule.test(target)) return false;
        Bent bent = of(target);
        if (bent != null && bent.wrong != wrong) {
            end(target);
            bent = null;
        }
        if (bent == null) {
            bent = new Bent(target, wrong);
            bent.stumbles = nextStumble(target, sl.getGameTime());
            BENT.put(target.getUUID(), bent);
        }
        bent.who = target;
        bent.until = Math.max(bent.until, sl.getGameTime() + ticks);
        return true;
    }

    private static @Nullable Bent of(@Nullable Entity entity) {
        Bent bent = entity == null ? null : BENT.get(entity.getUUID());
        return bent == null || bent.until <= entity.level().getGameTime() ? null : bent;
    }

    private static long nextStumble(LivingEntity who, long now) {
        int wait = STUMBLE_EVERY + who.getRandom().nextInt(STUMBLE_SPREAD);
        return now + (Spells.isGreat(who) ? wait * 2 : wait);
    }

    /** A short trip: a foot caught, a step to the side. */
    static void stumble(LivingEntity who) {
        if (Spells.cannotBeMoved(who)) return;
        double way = who.getRandom().nextDouble() * Math.PI * 2;
        who.setDeltaMovement(who.getDeltaMovement().add(Math.cos(way) * STUMBLE_PUSH, 0.05, Math.sin(way) * STUMBLE_PUSH));
        who.hurtMarked = true;
        Root.apply(who, Spells.holdLength(who, STUMBLE_HOLD), RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK);
        tell(who, Moment.STUMBLED, true, who.position());
    }

    private static Vec3 middle(Entity one) {
        return one.getBoundingBox().getCenter();
    }

    private static void tell(LivingEntity who, Moment moment, boolean wrong, Vec3 at) {
        for (Listener listener : LISTENERS) {
            try {
                listener.happened(who, moment, wrong, at);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A bent fate listener failed", e);
            }
        }
    }

    // =========================
    // Shots
    // =========================

    /** One tick of a shot that turns. False: it is let go. */
    private static boolean turn(Turning turning) {
        Projectile shot = turning.shot;
        Vec3 way = shot.getDeltaMovement();
        double speed = way.length();
        if (shot.isRemoved() || !(shot.level() instanceof ServerLevel sl) || speed < SLOWEST_SHOT
                || turning.age++ >= (turning.wrong ? AWAY_TICKS : IN_TICKS)) return false;
        if (turning.at == null || !turning.at.isAlive() || turning.at.level() != sl) {
            LivingEntity at = flyingAt(turning, sl);
            if (at == null) return true;                                    // nothing ahead of it yet
            turning.at = at;
            if (turning.wrong) turning.side = awaySide(way, middle(at).subtract(shot.position()), shot.getRandom().nextBoolean());
            tell(turning.shooter, Moment.SHOT, turning.wrong, shot.position());
        }
        Vec3 now = turning.wrong ? Spells.turned(way, turning.side * AWAY_TURN)
                : Spells.turnToward(way, middle(turning.at).subtract(shot.position()), IN_TURN).scale(speed);
        shot.setDeltaMovement(now);
        shot.hurtMarked = true;
        return true;
    }

    /** The enemy nearest to the line the shot flies along. */
    private static @Nullable LivingEntity flyingAt(Turning turning, ServerLevel sl) {
        Vec3 from = turning.shot.position(), way = turning.shot.getDeltaMovement().normalize();
        LivingEntity best = null;
        double straightest = Math.cos(Math.toRadians(SHOT_CONE));
        for (LivingEntity one : Spells.enemiesAround(turning.shooter, sl, from, SHOT_LOOKS)) {
            double straight = middle(one).subtract(from).normalize().dot(way);
            if (straight <= straightest || !turning.shooter.hasLineOfSight(one)) continue;
            best = one;
            straightest = straight;
        }
        return best;
    }

    /** The side (1 or -1) that leads away from what lies ahead; dead ahead, either. */
    static double awaySide(Vec3 way, Vec3 to, boolean either) {
        double across = way.x * to.z - way.z * to.x;
        if (Math.abs(across) < 0.02 * way.horizontalDistance() * to.horizontalDistance()) return either ? 1 : -1;
        return across > 0 ? -1 : 1;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onBentFateShot(EntityJoinLevelEvent event) {
        if (BENT.isEmpty() || event.getLevel().isClientSide() || event.loadedFromDisk() || event.getEntity() instanceof FishingHook) return;
        if (!(event.getEntity() instanceof Projectile shot) || !(shot.getOwner() instanceof LivingEntity shooter)) return;
        Bent bent = of(shooter);
        if (bent != null) SHOTS.add(new Turning(shot, shooter, bent.wrong));
    }

    @SubscribeEvent
    public static void onBentFateServerTick(TickEvent.ServerTickEvent.Post event) {
        if (!SHOTS.isEmpty()) SHOTS.removeIf(turning -> !turn(turning));
        long now = event.server().overworld().getGameTime();
        if (BENT.isEmpty() || now % BEAT != 0) return;
        CRITS.values().removeIf(swing -> swing.tick < now - 1);
        for (Bent bent : List.copyOf(BENT.values())) {
            if (bent.who.isRemoved() && Connection.find(event.server(), bent.who.getUUID()) instanceof LivingEntity back) bent.who = back;
            if (bent.until <= now) {
                end(bent.who);
                continue;
            }
            if (bent.who.isRemoved() || !bent.who.isAlive()) continue;                 // unloaded: its time runs on
            tell(bent.who, Moment.BEAT, bent.wrong, middle(bent.who));
            if (!bent.wrong || bent.stumbles > now) continue;
            bent.stumbles = nextStumble(bent.who, now);
            stumble(bent.who);
        }
    }

    /** RIGHT: a blow or a shot goes past it. */
    @SubscribeEvent
    public static boolean onBentFateAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (BENT.isEmpty() || victim.level().isClientSide() || !isRight(victim)) return false;
        DamageSource source = event.getSource();
        if (!Dodge.catchable(source) || source.getEntity() == victim || Spells.isPiercing(victim) || source.is(CertainDamage.TYPE)) return false;
        Projectile shot = source.getDirectEntity() instanceof Projectile one ? one : null;
        if (shot != null && Dodge.dodged(victim, shot)) return true;
        if (!Leaning.comes(victim.getRandom(), RIGHT_MISS, victim, source.getEntity())) return false;
        if (shot != null) Dodge.remember(victim, shot);
        tell(victim, Moment.MISSED, false, middle(victim));
        return true;
    }

    /** LOW: a swing that something else stopped is no crit. */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onBentFateSwing(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (BENT.isEmpty() || player.level().isClientSide()) return;
        if (isWrong(player) && Crits.wouldCrit(player)) CRITS.put(player.getUUID(), new Swing(event.getTarget().getUUID(), player.level().getGameTime()));
        else CRITS.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onBentFateHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (BENT.isEmpty() || victim.level().isClientSide() || event.getSource().is(CertainDamage.TYPE)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        Bent bent = of(attacker);
        if (bent == null) return;
        if (!bent.wrong) {
            if (!Leaning.comes(attacker.getRandom(), HARD_CHANCE, attacker, victim)) return;
            event.setAmount(event.getAmount() * (1 + HARD_EXTRA));
            tell(attacker, Moment.HARD_BLOW, false, middle(victim));
            return;
        }
        if (event.getSource().getDirectEntity() != attacker) return;
        Swing swing = CRITS.remove(attacker.getUUID());
        if (swing == null || swing.tick != attacker.level().getGameTime() || !swing.target.equals(victim.getUUID())) return;
        event.setAmount((float) (event.getAmount() / Crits.MULTIPLIER));
        tell(attacker, Moment.CRIT_LOST, true, middle(victim));
    }

    @SubscribeEvent
    public static boolean onBentFateFall(LivingFallEvent event) {
        LivingEntity who = event.getEntity();
        if (BENT.isEmpty() || who.level().isClientSide() || !isRight(who)) return false;
        if (event.getDistance() > FALL_WORTH_SAYING) tell(who, Moment.SOFT_FALL, false, who.position());
        return true;
    }

    // LOWEST: a death that a ward cancels leaves it bent
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBentFateDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) end(event.getEntity());
    }

    @SubscribeEvent
    public static void onBentFateLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity());
    }

    @SubscribeEvent
    public static void onBentFateServerStops(ServerStoppingEvent event) {
        BENT.clear();
        SHOTS.clear();
        CRITS.clear();
    }
}
