package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Mythical Form of the Fool: Worms of Spirit. Each form keeps what the one before it could do. What a form does in a second is in second(): a new one is one more
 * line there. What a hem of the cloak can do by itself is a list: HEMS. The looks: FormsFx.form. For creatures too.
 */
final class FoolForms {

    static final int[] LASTS = {0, 2400, 1800, 1200, 800};                      // by Sequence; 0: as long as you like
    static final float TAKEN = .6f, BITE = .25f, FEEDS = 1 / 3f, HEAP = 1 / 3f;
    static final int RENEW = 10, BITES = 2, MAD = 5, WEAK = 400, HEMS_EVERY = 3, EYES = 2;
    static final double WRONG = 12, NEAR = 12, DRAGS = 10, BEHIND = 12, HEM_FAR = 32, LOOKS = 24, HEAPS_APART = 5;
    static final double LOOKED_AT = .97;

    private static final class Worn {
        final LivingEntity who;
        final int sequence;
        int seconds, hem;
        /** The other heaps of worms that are you as well. */
        final List<LivingEntity> heaps = new ArrayList<>();

        Worn(LivingEntity who, int sequence) {
            this.who = who;
            this.sequence = sequence;
        }
    }

    /** What one of the hems does by itself, one after the other. */
    interface Hem { void does(LivingEntity you, ServerLevel sl, LivingEntity target); }
    static final List<Hem> HEMS = new ArrayList<>(List.of(
            (you, sl, target) -> {
                CardsFx.Card card = Deck.first(you);
                Deck.next(you);
                CardsFx.arrives(Eyes.all(sl), card, you, target);
                Deck.hits(you, target, sl, card, 1, you.getEyePosition());
            },
            (you, sl, target) -> AirBullet.beside(you, sl, target, AirBullet.STRENGTHS.getFirst(), FoolPathway.sequenceOf(you)),
            PullAThread::pulls));

    private static final Map<UUID, Worn> WORN = new HashMap<>();
    private static final Set<UUID> SNEAKS = new HashSet<>();

    static {
        // from Sequence 1 on nobody can aim at what is behind the curtain, and nobody learns anything about it
        Spells.addUnchoosableCheck((chooser, target) -> chooser != null && isBehind(target, chooser));
        Information.addMisreading((reader, target) -> reader instanceof LivingEntity who && target instanceof LivingEntity one && isBehind(one, who));
    }

    private FoolForms() {}

    static void init() {}

    static boolean is(@Nullable LivingEntity who) { return who != null && !WORN.isEmpty() && WORN.containsKey(who.getUUID()); }

    /** They wear the form of this Sequence or a stronger one. */
    static boolean is(LivingEntity who, int sequence) { return !WORN.isEmpty() && WORN.get(who.getUUID()) instanceof Worn worn && worn.sequence <= sequence; }

    static boolean isBehind(LivingEntity who, LivingEntity from) { return is(who, 1) && from != who && Spells.isEnemy(who, from) && from.distanceTo(who) > BEHIND; }

    static List<LivingEntity> heaps(LivingEntity who) { return WORN.get(who.getUUID()) instanceof Worn worn ? List.copyOf(worn.heaps) : List.of(); }

    static String tag(LivingEntity who) { return FoolPathway.tag("form", who); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player)) {
            GiantForm.end(player);
            return AbilityWheel.Result.FREE;
        }
        if (GiantForm.isGiant(player)) return FoolPathway.refuse(player, "You wear another form already");
        if (Bookmark.is(player) || BodyAndSpirit.is(player)) return FoolPathway.refuse(player, "Not as you are now");
        grows(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void grows(LivingEntity who, ServerLevel sl) {
        int sequence = Math.min(4, FoolPathway.sequenceOf(who)), ticks = LASTS[sequence];
        double scale = Math.max(1, FormsFx.height(sequence) / 1.8);
        Worn worn = new Worn(who, sequence);
        TakeAFace.off(who, true);
        FormsFx.form(Eyes.all(sl), who, sequence, (RENEW + 1) * 20, tag(who));
        Later.run(sl, FormsFx.changes(sequence), () -> {
            if (!who.isAlive() || who.level() != sl || is(who)) return;
            GiantForm form = GiantForm.of(scale).reach(Math.min(4, scale)).stepHeight(1).hidesBody().everySecond((one, madness) -> second(worn)).onEnd((one, why) -> ends(worn));
            if (ticks > 0) form.lasts(ticks);
            form.grow(who);
            WORN.put(who.getUUID(), worn);
            SomethingIsWrong.goesAlong(who, sl, WRONG, 60);
            if (sequence <= 3) splits(worn, sl, ticks > 0 ? ticks : 24000);
            // one is not supposed to look at a god
            for (LivingEntity one : Spells.livingAround(who, sl, who.position(), LOOKS))
                if (one != who && Spells.isEnemy(who, one) && !FoolPathway.onlyLivesHere(who, one) && SequenceGap.sequenceOf(one) > 4 && one.hasLineOfSight(who)) FiveEyes.shut(who, one, EYES);
        });
    }

    private static void ends(Worn worn) {
        LivingEntity who = worn.who;
        if (!WORN.remove(who.getUUID(), worn)) return;
        SNEAKS.remove(who.getUUID());
        SomethingIsWrong.stopsGoingAlong(who);
        for (LivingEntity heap : worn.heaps) gone(heap);
        if (who.level() instanceof ServerLevel sl) {
            FormsFx.formEnds(Eyes.all(sl), who, worn.sequence, tag(who));
            Eyes.all(sl).clear(who, arms(who));
        }
        if (worn.sequence > 2 && who.isAlive()) {
            who.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAK, 0));
            who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, WEAK, 0));
        }
        FallGuard.protect(who, 100);
    }

    private static String arms(LivingEntity who) { return FoolPathway.tag("arms", who); }

    // ---------- three heaps ----------

    /** One body becomes three: two more heaps of worms beside you. */
    private static void splits(Worn worn, ServerLevel sl, int ticks) {
        LivingEntity you = worn.who;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = Teleport.standNear(you, sl, you.position().add(Spells.rightOf(you).scale(side * HEAPS_APART)), 4);
            if (at == null) continue;
            Lies.Lie body = Images.stands(you, sl, at, you.getYRot(), "heap", 2, ticks, Math.max(1, you.getMaxHealth() * HEAP), false, null);
            if (body == null || body.body == null) continue;
            HiddenBody.hide(body.body, ticks);
            worn.heaps.add(body.body);
            FormsFx.toTheNext(Eyes.all(sl), you.position(), at);
            FormsFx.formLook(Eyes.all(sl), body.body, 3, (RENEW + 1) * 20, tag(body.body));
        }
    }

    private static void gone(LivingEntity heap) {
        if (heap.level() instanceof ServerLevel sl) Eyes.all(sl).clear(heap, tag(heap));
        Images.gone(heap);
    }

    /** You go to another heap, or as a god to any of your Lies: whichever is nearest to where you look. What was there stands where you were. */
    static boolean goes(LivingEntity you) {
        if (!(WORN.get(you.getUUID()) instanceof Worn worn) || worn.sequence > 3 || !(you.level() instanceof ServerLevel sl)) return false;
        LivingEntity best = null;
        Lies.Lie lie = null;
        double closest = -2;
        for (LivingEntity heap : worn.heaps) if (heap.isAlive() && heap.level() == sl && toward(you, heap.position()) > closest) {
            closest = toward(you, heap.position());
            best = heap;
        }
        if (worn.sequence == 0) for (Lies.Lie one : Lies.of(you)) if (one.sl == sl && toward(you, one.at()) > closest) {
            closest = toward(you, one.at());
            lie = one;
        }
        if (best == null && lie == null) return false;
        Vec3 from = you.position(), to = lie != null ? Teleport.standNear(you, sl, lie.at(), 3) : best.position();
        LivingEntity body = lie != null ? lie.body : best;
        if (to == null || !Teleport.of(you).fallGuard(20).go(sl, to)) return false;
        if (body != null) body.teleportTo(from.x, from.y, from.z);
        FormsFx.toTheNext(Eyes.all(sl), from, to);
        return true;
    }

    private static double toward(LivingEntity you, Vec3 at) { return at.add(0, 1, 0).subtract(you.getEyePosition()).normalize().dot(you.getLookAngle()); }

    /** As long as one heap survives, you do. As a god any of your Lies will do. */
    static boolean saves(LivingEntity victim, DamageSource source) {
        if (WORN.isEmpty() || !(WORN.get(victim.getUUID()) instanceof Worn worn) || worn.sequence > 3 || !(victim.level() instanceof ServerLevel sl) || victim instanceof ServerPlayer && !DeathSaves.allowed(victim, source, false)) return false;
        worn.heaps.removeIf(one -> !one.isAlive() || one.level() != sl);
        LivingEntity heap = worn.heaps.isEmpty() ? null : worn.heaps.removeFirst();
        Vec3 to = heap != null ? heap.position() : null;
        float share = heap != null ? heap.getHealth() / heap.getMaxHealth() : 1;
        if (heap != null) gone(heap);
        else if (worn.sequence == 0) for (Lies.Lie lie : Lies.of(victim)) if (lie.sl == sl && Teleport.standNear(victim, sl, lie.at(), 3) instanceof Vec3 there) {
            to = there;
            lie.end();
            Images.gone(lie.body);
            break;
        }
        if (to == null) return false;
        FormsFx.dies(Eyes.all(sl), victim);
        Teleport.of(victim).ignoringTeleportRoots().fallGuard(20).go(sl, to);
        victim.setHealth(Math.max(1, victim.getMaxHealth() * .5f * share));
        victim.clearFire();
        DeathSaves.grace(victim, DeathSaves.GRACE);
        return true;
    }

    // ---------- each second ----------

    private static void second(Worn worn) {
        LivingEntity you = worn.who;
        if (!(you.level() instanceof ServerLevel sl)) return;
        worn.seconds++;
        if (worn.seconds % RENEW == 0) {
            Eyes.all(sl).clear(you, tag(you));
            FormsFx.formLook(Eyes.all(sl), you, worn.sequence, (RENEW + 1) * 20, tag(you));
            worn.heaps.removeIf(one -> !one.isAlive());
            for (LivingEntity heap : worn.heaps) {
                Eyes.all(sl).clear(heap, tag(heap));
                FormsFx.formLook(Eyes.all(sl), heap, 3, (RENEW + 1) * 20, tag(heap));
            }
        }
        SomethingIsWrong.goesAlong(you, sl, WRONG, 60);
        if (worn.seconds % BITES == 0) bites(you, sl);
        if (worn.sequence > 2 && worn.seconds % MAD == 0) {
            Madness.add(you, you, 1);
            if (you instanceof ServerPlayer) you.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 60, 0, false, false));
        }
        if (worn.sequence <= 2) tentacles(worn, sl);
        if (worn.sequence <= 1 && worn.seconds % (TheCurtain.EYE / 20) == 0) for (LivingEntity one : FoolPathway.foes(you, sl, you.position(), BEHIND)) FiveEyes.shut(you, one, 1);
        if (worn.sequence > 0) return;
        if (worn.seconds % HEMS_EVERY == 0) hem(worn, sl);
        if (worn.seconds % 2 == 0) for (LivingEntity one : FoolPathway.foes(you, sl, you.position(), 2 * LOOKS)) if (looksAt(one, you)) FiveEyes.shut(you, one, 1);
    }

    /** The worms go for whoever is nearest. */
    private static void bites(LivingEntity you, ServerLevel sl) {
        LivingEntity one = nearest(you, sl, NEAR);
        if (one == null) return;
        MysteriesFx.bites(Eyes.all(sl), one, 12, FoolPathway.tag("worms", one));
        float took = FoolPathway.strikeFlat(you, one, FoolGrowth.WORMS_BITE.floatAt(Math.min(4, FoolPathway.sequenceOf(you))) * BITE, FoolPathway.How.STILL);
        if (took > 0) Healing.apply(you, took * FEEDS);
    }

    private static @Nullable LivingEntity nearest(LivingEntity you, ServerLevel sl, double far) { return Spells.nearest(FoolPathway.foes(you, sl, you.position(), far), you.position()); }

    /** They drag everybody closer, and take threads while you do something else. */
    private static void tentacles(Worn worn, ServerLevel sl) {
        LivingEntity you = worn.who;
        List<LivingEntity> near = FoolPathway.foes(you, sl, you.position(), DRAGS);
        if (worn.seconds % 5 == 1 && you instanceof ServerPlayer player) FormsFx.arms(Eyes.only(player), you, 110, arms(you));
        for (LivingEntity one : near) if (one.distanceTo(you) > 2.5) Spells.pull(one, you.position(), .7, .08);
        if (worn.seconds % 2 != 0) return;
        for (LivingEntity one : near) {
            if (TakeThreads.by(you).size() >= TakeThreads.most(you)) return;
            if (TakeThreads.of(you, one) != null || TakeThreads.why(you, one) != null || !FoolPathway.great(one) && Puppets.count(you) >= Puppets.most(you)) continue;
            TakeThreads.begins(you, you, one).free = true;
            return;
        }
    }

    /** One of the hems does a trick by itself, without a price. */
    private static void hem(Worn worn, ServerLevel sl) {
        LivingEntity you = worn.who, target = nearest(you, sl, HEM_FAR);
        if (target == null) return;
        Hem trick = HEMS.get(worn.hem++ % HEMS.size());
        FormsFx.hem(Eyes.all(sl), you, target.position());
        Later.run(sl, FormsFx.HEM, () -> { if (you.isAlive() && target.isAlive() && target.level() == sl && is(you)) Spells.aimingAt(you, target, () -> trick.does(you, sl, target)); });
    }

    /** A creature with its head, a player with the crosshair. */
    static boolean looksAt(LivingEntity one, LivingEntity you) {
        return Vec3.directionFromRotation(one.getXRot(), one.getYHeadRot()).dot(you.getBoundingBox().getCenter().subtract(one.getEyePosition()).normalize()) >= LOOKED_AT && one.hasLineOfSight(you);
    }

    /** A sneak takes you to the next heap. */
    static void tick(ServerPlayer you) {
        if (!is(you)) return;
        if (!you.isShiftKeyDown()) SNEAKS.remove(you.getUUID());
        else if (SNEAKS.add(you.getUUID())) goes(you);
    }

    // ---------- blows ----------

    /** They go through you. */
    static float softens(LivingEntity victim) { return is(victim) ? TAKEN : 1; }

    /** Behind the curtain you do a fifth more, as in the one you let fall. */
    static float strikes(LivingEntity you, LivingEntity victim) { return is(you, 1) && you.distanceTo(victim) <= BEHIND ? TheCurtain.MORE : 1; }

    /** What was shot from outside never comes through the curtain. */
    static boolean stops(LivingEntity victim, LivingEntity attacker, DamageSource source) {
        if (!(source.getDirectEntity() instanceof Projectile shot) || !isBehind(victim, attacker)) return false;
        if (victim.level() instanceof ServerLevel sl) KingdomFx.stops(Eyes.all(sl), shot.position(), victim.getEyePosition().subtract(shot.position()).normalize());
        return true;
    }


    static void forget(LivingEntity who) { if (WORN.containsKey(who.getUUID()) && GiantForm.isGiant(who)) GiantForm.end(who); }

    static void stops() {
        WORN.clear();
        SNEAKS.clear();
    }
}
