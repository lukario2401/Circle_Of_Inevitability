package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Fear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Distort: a misfire that happens now, because you say so. For a few seconds whatever somebody does is distorted, and the Disorder they
 * have when it begins decides how: the way with the highest 'from' they reach.
 *
 * One more way, once, in a static block (the model over their head is "distort_<id>", and none is needed):
 *
 *   Distortions.add("sleepwalk", 12).now(d -> ...).every(d -> ...).on(Misfires.On.BLOW, (d, m) -> true);
 */
public final class Distortions {

    static final double REACH = 24;
    static final int LASTS = 80, PLAYER = 40, BOSS = 30, EVERY = 5;

    @FunctionalInterface
    public interface Step { void run(Distorted d); }

    /** What becomes of something they do. False: it was not distorted. What they meant does not happen, unless it calls m.goOn(). */
    @FunctionalInterface
    public interface Bend { boolean run(Distorted d, Misfires.Moment m); }

    public static final class Way {
        final String id;
        final int from;
        private Step now = d -> {}, every = d -> {};
        private final Map<Misfires.On, Bend> bends = new EnumMap<>(Misfires.On.class);

        private Way(String id, int from) {
            this.id = id;
            this.from = from;
        }

        /** At once, when it begins. */
        public Way now(Step what) { now = what; return this; }
        /** Every quarter of a second while it lasts. */
        public Way every(Step what) { every = what; return this; }
        public Way on(Misfires.On what, Bend bend) { bends.put(what, bend); return this; }
    }

    /** Somebody who is distorted, by whom, and how. */
    public static final class Distorted {
        public final LivingEntity who, by;
        public final ServerLevel sl;
        final Way way;
        long until;
        long lastPain = -100;

        private Distorted(LivingEntity who, LivingEntity by, ServerLevel sl, Way way, long until) {
            this.who = who;
            this.by = by;
            this.sl = sl;
            this.way = way;
            this.until = until;
        }
    }

    private static final List<Way> WAYS = new ArrayList<>();
    private static final Map<UUID, Distorted> ACTIVE = new HashMap<>();

    public static Way add(String id, int from) {
        Way way = new Way(id, from);
        WAYS.add(way);
        return way;
    }

    static {
        Bend nothing = (d, m) -> true;
        Bend healsYou = (d, m) -> {
            d.by.heal(m.amount);
            return true;
        };
        // a walking creature goes where you look
        add("fail", 0).now(d -> Intentions.breakOff(d.who, d.sl, 0)).every(Distortions::goesWhereYouPoint)
                .on(Misfires.On.BLOW, nothing).on(Misfires.On.SHOT, nothing).on(Misfires.On.CAST, nothing);
        add("redirect", 5).now(d -> {
                    if (!implodes(d)) pain(d, orItself(d, neighbour(d, 4)), blowOf(d.who));
                }).every(Distortions::implodes)
                .on(Misfires.On.BLOW, (d, m) -> pain(d, orItself(d, neighbour(d, 4)), m.amount))
                .on(Misfires.On.SHOT, Distortions::comesDownOnIt)
                .on(Misfires.On.CAST, (d, m) -> pain(d, d.who, power(d.who)));
        add("replace", 10).now(d -> {
                    if (!castsAt(d, neighbour(d, 8))) pain(d, orItself(d, neighbour(d, 8)), blowOf(d.who) * 1.5f);
                }).every(Distortions::implodes)
                .on(Misfires.On.BLOW, (d, m) -> pain(d, orItself(d, neighbour(d, 8)), m.amount * 1.5f))
                .on(Misfires.On.SHOT, (d, m) -> pain(d, orItself(d, neighbour(d, 16)), blowOf(d.who) * 1.5f))
                .on(Misfires.On.CAST, (d, m) -> pain(d, orItself(d, neighbour(d, 8)), power(d.who)))
                .on(Misfires.On.HEAL, healsYou);
        add("itself", 15).now(d -> pain(d, d.who, power(d.who) * 1.5f)).every(d -> {
                    implodes(d);
                    boolean flees = Fear.isAfraid(d.who) || d.who instanceof Player player && player.isSprinting()
                            && player.getKnownMovement().dot(player.position().subtract(d.by.position())) > 0;
                    if (flees) pain(d, d.who, blowOf(d.who));
                })
                .on(Misfires.On.BLOW, (d, m) -> pain(d, d.who, m.amount * 1.5f))
                .on(Misfires.On.SHOT, (d, m) -> pain(d, d.who, blowOf(d.who) * 1.5f))
                .on(Misfires.On.CAST, (d, m) -> pain(d, d.who, power(d.who) * 1.5f))
                .on(Misfires.On.HEAL, healsYou)
                .on(Misfires.On.TELEPORT, (d, m) -> pain(d, d.who, blowOf(d.who)));
    }

    private Distortions() {}

    static void init() {
        Teleport.addStop(who -> {
            Distorted d = of(who);
            return d != null && d.way.bends.containsKey(Misfires.On.TELEPORT);
        });
    }

    // ---------- the ability ----------

    static AbilityWheel.Result distort(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) return BlackEmperorPathway.refuse(player, "There is nobody to distort.");
        if (OnGuard.against(target, "distort")) return OnGuard.refuse(player, target);
        begin(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Distorts this one now, the way their meter allows. */
    static Way begin(LivingEntity by, LivingEntity target, ServerLevel sl) {
        int ticks = target instanceof Player ? PLAYER : Spells.isBoss(target) ? BOSS : LASTS;
        Way way = wayFor(DisorderMeter.of(target));
        Distorted d = new Distorted(target, by, sl, way, sl.getGameTime() + ticks);
        ACTIVE.put(target.getUUID(), d);
        OnGuard.fooled(target, "distort", ticks);
        BlackEmperorFx.around(sl, BlackEmperorFx.run("distort_lens", 14), target, target.getBbHeight() * .5 - 1);
        if (BlackEmperorModels.entry("distort_" + way.id) != null) BlackEmperorFx.on(sl, BlackEmperorFx.run("distort_" + way.id, 30), target, .6, by);
        BlackEmperorSounds.play(sl, target.position(), BlackEmperorSounds.PAGE, 1f, .5f);
        Loopholes.open(target, by);
        Misfires.quietly(() -> way.now.run(d));
        if (target.isAlive()) DisorderMeter.add(by, target, 1);
        return way;
    }

    static Way wayFor(int points) {
        Way best = WAYS.getFirst();
        for (Way way : WAYS) if (way.from <= points && way.from >= best.from) best = way;
        return best;
    }

    static @Nullable Distorted of(LivingEntity who) {
        Distorted d = ACTIVE.isEmpty() ? null : ACTIVE.get(who.getUUID());
        return d != null && d.until > who.level().getGameTime() && d.sl == who.level() && d.by.isAlive() ? d : null;
    }

    /** Null: they are not distorted, or not in this. Otherwise whether what they meant to do is lost. */
    static @Nullable Boolean happens(Misfires.Moment moment, Misfires.On on) {
        Distorted d = of(moment.who);
        Bend bend = d == null ? null : d.way.bends.get(on);
        if (bend == null) return null;
        boolean[] done = {false};
        Misfires.quietly(() -> done[0] = bend.run(d, moment));
        if (!done[0]) return null;
        BlackEmperorFx.on(d.sl, BlackEmperorFx.run("misfire", 16), d.who, .8, d.by);
        Loopholes.open(d.who, d.by);
        return !moment.goesOn();
    }

    static void tick() {
        if (ACTIVE.isEmpty()) return;
        for (Distorted d : List.copyOf(ACTIVE.values())) {
            if (!d.who.isAlive() || of(d.who) != d) ACTIVE.remove(d.who.getUUID(), d);
            else if ((d.until - d.sl.getGameTime()) % EVERY == 0) Misfires.quietly(() -> d.way.every.run(d));
        }
    }

    /** Not distorted any more. */
    static void end(LivingEntity who) { ACTIVE.remove(who.getUUID()); }

    /** The time it has left becomes 'longer' of it, and what happened as it began happens once more. */
    static void again(LivingEntity who, java.util.function.IntUnaryOperator longer) {
        Distorted d = of(who);
        if (d == null) return;
        d.until = d.sl.getGameTime() + longer.applyAsInt((int) (d.until - d.sl.getGameTime()));
        d.lastPain = -100;
        Misfires.quietly(() -> d.way.now.run(d));
    }

    static void stops() { ACTIVE.clear(); }

    // ---------- what the ways are made of ----------

    /** What a plain blow of theirs does. */
    static float blowOf(LivingEntity who) {
        return who.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? Math.max(3, (float) who.getAttributeValue(Attributes.ATTACK_DAMAGE)) : 3;
    }

    /** About what one of their strongest attacks does: a Beyonder's by their Sequence, anybody else's by their blow. */
    static float power(LivingEntity who) {
        int sequence = SequenceGap.sequenceOf(who);
        return Math.max(blowOf(who) * 1.5f, sequence > 9 ? 0 : MobKit.damage(sequence));
    }

    private static boolean pain(Distorted d, LivingEntity who, float amount) {
        if (who == d.who && d.sl.getGameTime() - d.lastPain < 10) return true;                // not twice for one and the same thing
        if (who == d.who) d.lastPain = d.sl.getGameTime();
        Misfires.hit(d.who, who, amount);
        return true;
    }

    private static @Nullable LivingEntity neighbour(Distorted d, double radius) {
        return Spells.nearest(EntropyMeter.sideOf(d.who, d.by, d.sl, radius), d.who.position());
    }

    private static LivingEntity orItself(Distorted d, @Nullable LivingEntity other) { return other == null ? d.who : other; }

    private static void goesWhereYouPoint(Distorted d) {
        if (!(d.who instanceof Mob mob) || mob.isNoAi() || !(d.by instanceof LivingEntity you)) return;
        LivingEntity was = mob.getTarget();
        if (was != null) {
            LoseTrack.forget(mob, was);
            LoseTrack.ignore(mob, was, (int) Math.max(1, d.until - d.sl.getGameTime()), 0);
        }
        Vec3 there = Spells.aimGround(you, d.sl, 32);
        mob.getNavigation().moveTo(there.x, there.y, there.z, 1.3);
    }

    /** A creeper that is about to burst bursts inwards. */
    private static boolean implodes(Distorted d) {
        if (!(d.who instanceof Creeper creeper) || creeper.getSwellDir() <= 0 && (creeper.getTarget() == null || creeper.distanceToSqr(creeper.getTarget()) > 16)) return false;
        implodes(creeper, d.sl);
        return true;
    }

    static void implodes(Creeper creeper, ServerLevel sl) {
        creeper.setSwellDir(-1);
        Spells.sound(sl, creeper.position(), SoundEvents.GENERIC_EXPLODE.value(), .6f, 1.8f);
        Misfires.hit(creeper, creeper, 40);
    }

    /** Straight up, and down again on whoever let it fly. */
    private static boolean comesDownOnIt(Distorted d, Misfires.Moment m) {
        Projectile shot = m.shot;
        if (shot == null) return false;
        shot.setDeltaMovement(0, 1.4, 0);
        shot.hurtMarked = true;
        Later.run(d.sl, 14, () -> {
            if (shot.isRemoved() || !d.who.isAlive()) return;
            shot.setPos(d.who.getX(), d.who.getEyeY() + 3, d.who.getZ());
            shot.setDeltaMovement(0, -1.6, 0);
            shot.hurtMarked = true;
        });
        m.goOn();
        return true;
    }

    /** A Beyonder creature uses another of its abilities, on one of its own. */
    private static boolean castsAt(Distorted d, @Nullable LivingEntity other) {
        return other != null && d.who instanceof Mob mob && castsAnything(mob, other, d.sl);
    }

    /** One of its abilities, any, at this one. False: it has none. */
    static boolean castsAnything(Mob mob, LivingEntity at, ServerLevel sl) {
        if (!BeyonderMobs.isBeyonder(mob)) return false;
        List<MobAbility> all = MobAbilities.of(BeyonderMobs.pathway(mob)).stream()
                .filter(one -> !one.isSupport() && one.sequence() >= BeyonderMobs.sequence(mob) && MobCasting.inReach(mob, one, at)).toList();
        return !all.isEmpty() && MobCasting.forceCast(mob, all.get(sl.getRandom().nextInt(all.size())), at, sl) == MobCasting.Refusal.NONE;
    }
}
