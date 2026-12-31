package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.LentForm;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The five Mythical Forms: worms of spirit, from fifty that hold together with black threads to a cloak of fog with nobody in it. Each form keeps what the one
 * before it could do. What a form does in a second is in second(): a new one is one more line there. Its looks: FormsFx.form. For creatures too.
 */
final class FoolForms {

    /** By Sequence, 0 to 4; 0: as long as you like. */
    static final int[] LASTS = {0, 2400, 1800, 1200, 800};
    static final float TAKEN = .6f, BITE = .25f, MORE = 1.2f;
    static final int RENEW = 10, MAD = 5, BITES = 2, WEAK = 400, EYE = 4, VEIL_EYE = 6, HEM = 3, LOOKS = 2, TRAMPLED = 2;
    static final double WRONG = 12, WATCH = 24, DRAGS = 10, FAR = 32, HEAP = 4, TOUCH = 1.4, BEHIND = 8, HEM_FAR = 32;
    private static final double LOOKED_AT = .9;

    private static final class Heap {
        Vec3 at;
        int trodden;
        Heap(Vec3 at) { this.at = at; }
    }

    private static final class Worn {
        final LivingEntity who;
        final int sequence;
        /** From Sequence 3 on: the other two you are. */
        final List<Heap> heaps = new ArrayList<>();
        int seconds, hem;

        Worn(LivingEntity who, int sequence) {
            this.who = who;
            this.sequence = sequence;
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();
    private static final Set<UUID> SNEAKS = new HashSet<>();

    static {
        // behind the curtain that goes along: whoever stands farther than 8 blocks away has nobody to aim at
        Spells.addUnchoosableCheck((caster, target) -> behind(caster, target));
        Information.addMisreading((reader, target) -> target instanceof LivingEntity one && reader instanceof LivingEntity who && behind(who, one));
    }

    private FoolForms() {}

    static void init() {}

    static boolean is(@Nullable LivingEntity who) { return who != null && WORN.containsKey(who.getUUID()); }

    /** In a form of this Sequence or stronger. */
    static boolean has(@Nullable LivingEntity who, int sequence) { return who != null && WORN.get(who.getUUID()) instanceof Worn worn && worn.sequence <= sequence; }

    static int heaps(LivingEntity who) { return WORN.get(who.getUUID()) instanceof Worn worn ? worn.heaps.size() : 0; }

    static String tag(LivingEntity who) { return FoolPathway.tag("form", who); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player)) {
            GiantForm.end(player);
            return AbilityWheel.Result.FREE;
        }
        if (Bookmark.is(player) || BodyAndSpirit.is(player) || SpiritWalk.walks(player)) return FoolPathway.refuse(player, "You have to be in your own body");
        LivingEntity holder = FoolPermissions.SHAPESHIFTING.over(player);
        if (holder != null && Beyonders.sequenceOf(holder) < FoolPathway.sequenceOf(player)) {
            FoolPermissions.refused(player);
            return FoolPathway.refuse(player, "Somebody near you does not let you change");
        }
        grows(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void grows(LivingEntity who, ServerLevel sl) {
        int sequence = Math.min(4, FoolPathway.sequenceOf(who)), ticks = LASTS[sequence];
        double scale = Math.max(1, FormsFx.height(sequence) / 1.8);
        Worn worn = new Worn(who, sequence);
        if (who instanceof ServerPlayer player) {
            TakeAFace.off(player, true);
            NoFace.ends(player);
        }
        FormsFx.form(Eyes.all(sl), who, sequence, (RENEW + 1) * 20, tag(who));
        List<LivingEntity> watching = Spells.livingAround(who, sl, who.position(), WATCH);
        Later.run(sl, FormsFx.changes(sequence), () -> {
            if (!who.isAlive() || who.level() != sl || is(who)) return;
            GiantForm form = GiantForm.of(scale).reach(Math.min(3, scale - 1)).stepHeight(1).hidesBody().everySecond((one, madness) -> second(worn)).onEnd((one, why) -> ends(worn));
            if (ticks > 0) form.lasts(ticks);
            form.grow(who);
            WORN.put(who.getUUID(), worn);
            if (sequence <= 3) for (int side = -1; side <= 1; side += 2) {
                Vec3 beside = Teleport.standNear(who, sl, who.position().add(Spells.flatLook(who).yRot((float) Math.toRadians(100 * side)).scale(HEAP)), 3);
                worn.heaps.add(new Heap(beside == null ? who.position() : beside));
                if (beside != null) FormsFx.toTheNext(Eyes.all(sl), who.position(), beside);
            }
            heapsShow(worn, sl);
            // one is not supposed to look at a god
            for (LivingEntity one : watching)
                if (one != who && one.isAlive() && !Spells.isFriend(who, one) && SequenceGap.sequenceOf(one) > 4 && one.hasLineOfSight(who)) FiveEyes.shut(who, one, 2);
        });
    }

    private static void ends(Worn worn) {
        LivingEntity who = worn.who;
        if (!WORN.remove(who.getUUID(), worn) || !(who.level() instanceof ServerLevel sl)) return;
        for (Heap heap : worn.heaps) gone(worn, sl, heap);
        worn.heaps.clear();
        FormsFx.formEnds(Eyes.all(sl), who, worn.sequence, tag(who));
        SomethingIsWrong.stopsWalking(who);
        if (worn.sequence >= 4 && who.isAlive()) {
            who.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAK, 0));
            who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, WEAK, 0));
        }
        FallGuard.protect(who, 100);
    }

    // ---------- each second ----------

    private static void second(Worn worn) {
        LivingEntity you = worn.who;
        if (!(you.level() instanceof ServerLevel sl)) return;
        worn.seconds++;
        if (worn.seconds % RENEW == 0) {
            Eyes.all(sl).clear(you, tag(you));
            FormsFx.formLook(Eyes.all(sl), you, worn.sequence, (RENEW + 1) * 20, tag(you));
            if (worn.sequence <= 2 && you instanceof ServerPlayer player) FormsFx.arms(Eyes.only(player), you, RENEW * 20, tag(you));
        }
        SomethingIsWrong.walksWith(you, sl, WRONG, 40);
        if (worn.seconds % BITES == 0) bites(you, sl);
        if (worn.sequence > 2 && worn.seconds % MAD == 0) {
            Madness.add(you, you, 1);
            if (you instanceof ServerPlayer) you.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 60, 0, false, false));
        }
        if (worn.sequence <= 3) heaps(worn, sl);
        if (worn.sequence <= 2) tentacles(you, sl);
        if (worn.sequence <= 1) veil(worn, sl);
        if (worn.sequence == 0) {
            if (worn.seconds % HEM == 0) hem(worn, sl);
            if (worn.seconds % LOOKS == 0) for (LivingEntity one : FoolPathway.foes(you, sl, you.position(), 2 * WATCH)) if (looksAt(one, you)) FiveEyes.shut(you, one, 1);
        }
    }

    static boolean looksAt(LivingEntity one, LivingEntity you) {
        Vec3 there = you.getBoundingBox().getCenter().subtract(one.getEyePosition());
        return Vec3.directionFromRotation(one.getXRot(), one.getYHeadRot()).dot(there.normalize()) >= LOOKED_AT && one.hasLineOfSight(you);
    }

    /** The worms bite whoever is nearest: a quarter of Let Them Out. */
    private static void bites(LivingEntity you, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(you);
        LivingEntity one = Spells.nearest(FoolPathway.foes(you, sl, you.position(), LetThemOut.reach(sequence)).stream().filter(you::hasLineOfSight).toList(), you.position());
        if (one == null) return;
        MysteriesFx.bites(Eyes.all(sl), one, 16, FoolPathway.tag("form_bites", one));
        FoolPathway.strike(you, one, FoolGrowth.WORMS_BITE.floatAt(Math.min(4, sequence)) * BITE, FoolPathway.How.STILL);
    }

    /** Those nobody sees: they drag everybody closer, and take threads by themselves. */
    private static void tentacles(LivingEntity you, ServerLevel sl) {
        for (LivingEntity one : FoolPathway.foes(you, sl, you.position(), DRAGS)) {
            if (one.distanceTo(you) > 3) Spells.pull(one, you.position(), .9, .1);
            if (you instanceof ServerPlayer player) MysteriesFx.tentacleGrabs(Eyes.only(player), one, 22, FoolPathway.tag("form_arms", one));
            if (you instanceof ServerPlayer player && Puppets.count(player) >= Puppets.most(player) && !FoolPathway.great(one)) continue;
            if (TakeThreads.by(you).size() < TakeThreads.most(you) && TakeThreads.of(you, one) == null && !TakeThreads.taken(one) && TakeThreads.why(you, one) == null) TakeThreads.begins(you, you, one);
        }
    }

    /** The Curtain goes along, and nobody outside it finds you. */
    private static void veil(Worn worn, ServerLevel sl) {
        LivingEntity you = worn.who;
        for (Mob mob : LoseTrack.chasing(you, 48)) if (behind(mob, you)) LoseTrack.forget(mob, you);
        if (worn.seconds % VEIL_EYE == 0) for (LivingEntity one : FoolPathway.foes(you, sl, you.position(), WRONG)) FiveEyes.shut(you, one, 1);
    }

    /** They stand outside of the velvet and cannot aim at what is behind it. */
    static boolean behind(LivingEntity one, LivingEntity you) { return one != null && !WORN.isEmpty() && one != you && has(you, 1) && one.distanceTo(you) > BEHIND && !Spells.isFriend(you, one) && SequenceGap.sequenceOf(one) >= FoolPathway.sequenceOf(you); }

    /** Inside of it your blows do a fifth more. */
    static float strikes(LivingEntity you, LivingEntity victim) { return has(you, 1) && victim.distanceTo(you) <= WRONG ? MORE : 1; }

    /** One of the hems does a trick by itself: a card, an Air Bullet, a thread pulled. */
    private static void hem(Worn worn, ServerLevel sl) {
        LivingEntity you = worn.who, one = Spells.nearest(FoolPathway.foes(you, sl, you.position(), HEM_FAR).stream().filter(you::hasLineOfSight).toList(), you.position());
        if (one == null) return;
        int trick = worn.hem++ % 3;
        FormsFx.hem(Eyes.all(sl), you, one.getBoundingBox().getCenter());
        Later.run(sl, FormsFx.HEM, () -> {
            if (!you.isAlive() || !one.isAlive() || one.level() != sl) return;
            switch (trick) {
                case 0 -> Deck.hits(you, one, sl, Deck.first(you), 1, you.getEyePosition());
                case 1 -> AirBullet.at(you, sl, one);
                default -> PullAThread.pulls(you, sl, one);
            }
        });
    }

    // ---------- the three heaps ----------

    private static String tag(Worn worn, Heap heap) { return tag(worn.who) + "_heap" + System.identityHashCode(heap); }

    private static void gone(Worn worn, ServerLevel sl, Heap heap) { Eyes.all(sl).clear(heap.at, tag(worn, heap)); }

    private static void shows(Worn worn, ServerLevel sl, Heap heap) {
        gone(worn, sl, heap);
        FormsFx.heap(Eyes.all(sl), heap.at, worn.who.getYRot(), (RENEW + 1) * 20, tag(worn, heap));
    }

    private static void heapsShow(Worn worn, ServerLevel sl) { for (Heap heap : worn.heaps) shows(worn, sl, heap); }

    private static void heaps(Worn worn, ServerLevel sl) {
        if (worn.seconds % RENEW == 0) heapsShow(worn, sl);
        for (Heap heap : List.copyOf(worn.heaps)) {
            // whoever stands on one for two seconds treads it into the ground
            boolean trodden = !Spells.enemiesAround(worn.who, sl, heap.at, TOUCH).stream().filter(one -> !FoolPathway.onlyLivesHere(worn.who, one)).toList().isEmpty();
            heap.trodden = trodden ? heap.trodden + 1 : 0;
            if (heap.trodden >= TRAMPLED) dies(worn, sl, heap);
            else if (heap.at.distanceTo(worn.who.position()) > FAR && Teleport.standNear(worn.who, sl, worn.who.position().add(Spells.flatLook(worn.who).scale(-HEAP)), 3) instanceof Vec3 near) moves(worn, sl, heap, near);
        }
    }

    private static void moves(Worn worn, ServerLevel sl, Heap heap, Vec3 to) {
        gone(worn, sl, heap);
        if (heap.at.distanceTo(to) < 64) FormsFx.toTheNext(Eyes.all(sl), heap.at, to);
        heap.at = to;
        heap.trodden = 0;
        shows(worn, sl, heap);
    }

    private static void dies(Worn worn, ServerLevel sl, Heap heap) {
        if (!worn.heaps.remove(heap)) return;
        gone(worn, sl, heap);
        ThreadsFx.wormDies(Eyes.all(sl), heap.at);
    }

    /** A blast finds them. */
    static void blast(ServerLevel sl, Vec3 at, double radius) {
        if (!WORN.isEmpty()) for (Worn worn : List.copyOf(WORN.values())) if (worn.who.level() == sl) for (Heap heap : List.copyOf(worn.heaps)) if (heap.at.distanceTo(at) <= radius) dies(worn, sl, heap);
    }

    /** From one of the heaps to the next: the one you look at, or the nearest. At Sequence 0 every Lie of yours is you as well. */
    static boolean goes(ServerPlayer you) {
        Worn worn = WORN.get(you.getUUID());
        if (worn == null || !(you.level() instanceof ServerLevel sl)) return false;
        Vec3 eye = you.getEyePosition(), look = you.getLookAngle();
        if (worn.sequence == 0) {
            Lies.Lie best = null;
            for (Lies.Lie lie : Lies.of(you)) if (lie.sl == sl && lie.at().distanceTo(you.position()) > 1.5 && (best == null || toward(eye, look, lie.at()) > toward(eye, look, best.at()))) best = lie;
            if (best != null && toward(eye, look, best.at()) > .8 && Teleport.standNear(you, sl, best.at(), 3) instanceof Vec3 there) {
                FormsFx.toTheNext(Eyes.all(sl), you.position(), there);
                return Teleport.of(you).fallGuard(40).go(sl, there);
            }
        }
        Heap best = null;
        for (Heap heap : worn.heaps) if (heap.at.distanceTo(you.position()) > 1 && (best == null || toward(eye, look, heap.at) > toward(eye, look, best.at))) best = heap;
        if (best == null) return false;
        Vec3 was = you.position(), to = best.at;
        FormsFx.toTheNext(Eyes.all(sl), was, to);
        if (!Teleport.of(you).fallGuard(40).go(sl, to)) return false;
        gone(worn, sl, best);
        best.at = was;
        best.trodden = 0;
        shows(worn, sl, best);
        return true;
    }

    private static double toward(Vec3 eye, Vec3 look, Vec3 at) { return at.add(0, 1, 0).subtract(eye).normalize().dot(look); }

    static void tick(ServerPlayer you) {
        if (WORN.isEmpty() && SNEAKS.isEmpty()) return;
        boolean sneaks = you.isShiftKeyDown() && is(you);
        if (!sneaks) SNEAKS.remove(you.getUUID());
        else if (SNEAKS.add(you.getUUID())) goes(you);
        if (is(you) && !FoolPathway.isFool(you, 4) && !LentForm.is(you)) GiantForm.end(you);
    }

    // ---------- blows ----------

    /** They go through you. */
    static float softens(LivingEntity victim, DamageSource source, float amount) { return is(victim) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount * TAKEN : amount; }

    /** A shot from outside of the velvet has nobody to hit. */
    static boolean misses(LivingEntity attacker, LivingEntity victim, DamageSource source) { return source.getDirectEntity() != attacker && behind(attacker, victim); }

    /** If one of the three survives, you do. */
    static boolean saves(LivingEntity victim, DamageSource source) {
        Worn worn = WORN.get(victim.getUUID());
        if (worn == null || worn.heaps.isEmpty() || !(victim.level() instanceof ServerLevel sl) || !DeathSaves.allowed(victim, source, false) || !DeathSaves.spend(victim)) return false;
        Heap next = worn.heaps.removeFirst();
        Vec3 to = next.at;
        gone(worn, sl, next);
        ThreadsFx.wormDies(Eyes.all(sl), victim.position());
        FormsFx.toTheNext(Eyes.all(sl), victim.position(), to);
        victim.setHealth(victim.getMaxHealth() / 3);
        victim.clearFire();
        DeathSaves.grace(victim, 20);
        Teleport.of(victim).ignoringTeleportRoots().fallGuard(40).go(sl, to);
        return true;
    }

    static void forget(LivingEntity who) { SNEAKS.remove(who.getUUID()); }

    static void stops() {
        WORN.clear();
        SNEAKS.clear();
    }
}
