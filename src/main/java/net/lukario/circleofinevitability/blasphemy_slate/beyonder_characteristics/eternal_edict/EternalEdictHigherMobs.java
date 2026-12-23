package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobForm;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Keys 5 to 7 of the Eternal Edict Pathway as a Beyonder mob casts them (MobKit). EternalEdictMobs calls register() once,
 * after its own keys 1 to 4. Each says or shows what it is about to do, and each has an answer:
 *
 *   5  Declared Dead (5: 8 seconds, no healing), False Death (5, sneak: it drops dead; hit the body and it is caught out)
 *   6  Bend Fate (4), Fated Meeting (4: far from it, and it is before you), Tie Fates (4, sneak: a third of what you do
 *      to it is done to you), Mythical Form (4, sneak: the women in white; keep your distance)
 *   7  The Loom (3, sneak: strike it and the sky falls on you; step aside), You Always Feared Me (2), Sever (1: with the
 *      threads it holds), Final Judgement (0)
 */
final class EternalEdictHigherMobs {

    private static final String P = EternalEdict.PATHWAY;

    private static final int DECLARED_TICKS = 160;

    static final int LIES = 60;                                 // how long it lies there
    private static final int LIES_BEAT = 5;
    private static final double RISE_RADIUS = 5, RISE_FAR = 32;
    private static final float RISE_HEAL = 0.15f;
    private static final String FEIGNS = "blade_of_fate_feigns_death";

    private static final float TIE_SHARE = 0.33f;
    private static final int TIE_TICKS = 160;

    static final String FORM = "blade_of_fate_mob_form";
    private static final int FORM_TICKS = 400, FORM_BEAT = 10, FORM_WEAVES = 40, FORM_WEAVES_MOST = 5;

    private static final int LOOM_TICKS = 200, LOOM_TIMES = 3;

    static final int SEVER_THREADS = 3;
    private static final double JUDGEMENT_RADIUS = 48;
    private static final int JUDGEMENT_BEGINS = 40, JUDGEMENT_GAP = 15, JUDGEMENT_LANDS = 12, JUDGEMENT_MOST = 8;

    private EternalEdictHigherMobs() {}

    /** The mob kit of keys 5, 6 and 7. */
    static void register() {
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Declared Dead", 5, 600, EternalEdictDeath.DECLARED_RANGE).entry("declared_dead").sight()
                .when((mob, target, sl) -> !DeclaredDead.isDeclared(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (!DeclaredDead.apply(mob, target, DECLARED_TICKS)) return false;
                    EternalEdictFxHigher.declaredDead(sl, mob, target, DeclaredDead.ticksLeft(target));
                    Spells.tell(target, Component.literal("You are declared dead. Nothing heals you, and nobody can help you."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "False Death", 5, 1200, RISE_FAR).entry("false_death")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.4f) && mob.onGround())
                .cast(EternalEdictHigherMobs::falseDeath));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Bend Fate", 4, 700, EternalEdictBending.BEND_RANGE).entry("bend_fate").sight()
                .when((mob, target, sl) -> !BentFate.isBent(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return EternalEdictBending.bend(mob, target, true, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Fated Meeting", 4, 240, 32).entry("fated_meeting")
                .when((mob, target, sl) -> mob.distanceTo(target) > 8 && !Root.has(mob, RootRestriction.TELEPORT))
                .cast((mob, target, sl) -> {
                    Vec3 from = mob.position(), spot = MobSpells.spotBefore(mob, sl, target);
                    if (spot == null || !MobSpells.stepTo(mob, sl, spot)) return false;
                    EternalEdictFxHigher.meeting(sl, mob, from, spot);
                    MobSpells.face(mob, target);
                    EternalEdict.gather(mob, target, 1);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Tie Fates", 4, 700, 24).entry("tie_fates").sight()
                .when((mob, target, sl) -> DamageLink.redirectTarget(mob) == null)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    tie(mob, target);
                    EternalEdictFxHigher.tieFates(sl, mob, List.of(mob, target), TIE_TICKS);
                    Spells.tell(target, Component.literal("Your fates are tied: a third of what is done to it is done to you."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Mythical Form", 4, 1600, 24).entry("mythical_form")
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.7f) && MobForm.current(mob) == null)
                .cast((mob, target, sl) -> {
                    takeForm(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "When You Strike Me", 3, 700, 24).entry("the_loom").weight(14).sight()
                .cast(EternalEdictHigherMobs::whenYouStrikeMe));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "You Always Feared Me", 2, 800, 24).entry("woven_past").sight()
                .when((mob, target, sl) -> !Fear.isAfraid(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    EternalEdictFxHighest.pastWoven(sl, mob, target, false);
                    Fear.apply(target, mob, Spells.holdLength(target, 120));
                    MobKit.effect(target, MobEffects.WEAKNESS, 200, 1);
                    Spells.tell(target, Component.literal("You have always feared it. You do not remember why."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Sever", 1, 600, 24).entry("sever").weight(14).sight()
                .when((mob, target, sl) -> FateThreads.count(mob, target) >= SEVER_THREADS)
                .cast(EternalEdictHigherMobs::sever));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Final Judgement", 0, 1200, JUDGEMENT_RADIUS).entry("final_judgement").weight(12)
                .when((mob, target, sl) -> FateThreads.count(mob, target) > 0)
                .cast(EternalEdictHigherMobs::judgement));
    }

    // =========================
    // 5: False Death
    // =========================

    /**
     * It drops dead where it stands and lies there for 3 seconds; everything that hunted it turns away. Hit the body and it
     * is caught out. Leave it, and it stands up behind its enemy.
     */
    static boolean falseDeath(Mob mob, LivingEntity target, ServerLevel sl) {
        if (mob.getPose() == Pose.SLEEPING) return false;
        Vec3 at = mob.position();
        EternalEdictFxHigher.falseDeath(sl, mob, at);
        Spells.cleanse(mob);
        mob.stopRiding();
        mob.getNavigation().stop();
        mob.setPose(Pose.SLEEPING);
        Unnoticed.hide(mob, LIES);
        for (Mob hunter : LoseTrack.chasing(mob, RISE_FAR)) LoseTrack.forget(hunter, mob);
        float health = mob.getHealth();
        boolean[] caught = {false};
        Later.repeat(sl, LIES_BEAT, LIES, tick -> {
            if (!MobSpells.casterStillHere(mob, sl)) return false;
            caught[0] = mob.getHealth() < health - 0.01f;
            if (caught[0]) return false;
            Root.applyOwned(mob, FEIGNS, LIES_BEAT * 3, RootRestriction.EVERYTHING);      // again and again: a demigod's holds are halved
            if (tick % 20 == 0) EternalEdictFxHigher.bodyBeat(sl, mob);
            return true;
        }, () -> {
            if (mob.getPose() == Pose.SLEEPING) mob.setPose(Pose.STANDING);
            Root.removeOwned(mob, FEIGNS);
            Unnoticed.end(mob);
            if (!MobSpells.casterStillHere(mob, sl)) return;
            if (caught[0]) EternalEdictFxHigher.bodyGone(sl, mob.position());
            else rise(mob, target, sl);
        });
        return true;
    }

    private static void rise(Mob mob, LivingEntity target, ServerLevel sl) {
        Vec3 from = mob.position();
        if (target.isAlive() && target.level() == sl && mob.distanceTo(target) <= RISE_FAR) {
            Vec3 look = target.getLookAngle(), back = new Vec3(-look.x, 0, -look.z);
            Vec3 spot = Spells.freeSpotNear(mob, sl, target.position(), back.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : back.normalize(), target.getBbWidth() * 0.5 + 1.5);
            if (spot != null) MobSpells.stepTo(mob, sl, spot);
            MobSpells.face(mob, target);
        }
        Healing.apply(mob, mob.getMaxHealth() * RISE_HEAL);
        EternalEdictFxHigher.riseAgain(sl, mob, from, mob.position(), RISE_RADIUS);
        for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, mob.position(), RISE_RADIUS)) {
            MobSpells.strike(mob, enemy, MobKit.damage(5) * 0.8f);
            if (enemy.isAlive()) Fear.apply(enemy, mob, Spells.holdLength(enemy, 60));
        }
    }

    // =========================
    // 6: Tie Fates
    // =========================

    /** A blow that nothing stops cuts the tie: a third of an execution (more than a thousand damage) would kill whoever strikes it. */
    static void tie(Mob mob, LivingEntity target) {
        DamageLink.redirectWhen(mob, target, TIE_SHARE, TIE_TICKS, () -> !Spells.isPiercing(mob));
    }

    // =========================
    // 6: Mythical Form
    // =========================

    /** It is one, two or all three of the women in white, as its Sequence allows, for 20 seconds. */
    private static void takeForm(Mob mob, ServerLevel sl) {
        int sequence = Math.clamp(BeyonderMobs.sequence(mob), 0, 4);
        int[] age = {0};
        MobForm.of(FORM).lasts(FORM_TICKS).cutsDamage(0.25f).effect(MobEffects.SLOW_FALLING, 0)
                .every(FORM_BEAT, one -> {
                    HiddenBody.hide(one, FORM_BEAT * 2);
                    EternalEdictFxHigher.formBeat(sl, one, sequence);
                    age[0] += FORM_BEAT;
                    if (age[0] % FORM_WEAVES == 0) weave(one, sl);
                })
                .onEnd(one -> {
                    HiddenBody.show(one);
                    EternalEdictFxHigher.formEnds(sl, one);
                })
                .take(mob);
        HiddenBody.hide(mob, FORM_BEAT * 2);
        EternalEdictFxHigher.formBegins(sl, mob, sequence);
    }

    /** She draws a thread out of the enemies near her. */
    private static void weave(Mob mob, ServerLevel sl) {
        int woven = 0;
        for (LivingEntity one : MobSpells.enemiesAround(mob, sl, mob.position(), EternalEdictForm.WEAVE_RADIUS)) {
            if (woven++ >= FORM_WEAVES_MOST) return;
            EternalEdict.gather(mob, one, 1);
            EternalEdictFxHigher.woven(sl, mob, one);
        }
    }

    // =========================
    // 7: Weave, Judge, Gather
    // =========================

    /** "When you strike me, the sky falls on you": for 10 seconds, three times at most, always where they stand when they strike (combat/FateWeave). */
    static boolean whenYouStrikeMe(Mob mob, LivingEntity target, ServerLevel sl) {
        FateWeave.Weave weave = FateWeave.on(target).by(mob).when("strikes_me").then("sky").lasts(LOOM_TICKS).times(LOOM_TIMES)
                .strength(MobKit.damage(3) * EternalEdict.growth(mob, EternalEdict.FATES_ATTENDANT) / FateWeave.SKY_DAMAGE).lay();
        if (weave == null) return false;
        MobSpells.face(mob, target);
        EternalEdictFxHighest.woven(sl, mob, target, false);
        EternalEdictFx.thread(sl, mob, target, EternalEdictFx.CUT, 40);
        Spells.tell(target, Component.literal("\"When you strike me, the sky falls on you.\""));
        return true;
    }

    /** With every thread it holds it cuts one thing out of them: their fortune, their power, or their life itself. */
    static boolean sever(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        int threads = FateThreads.takeAll(mob, target);
        String what = List.of("fortune", "power", "life").get(mob.getRandom().nextInt(3));
        EternalEdictFxHighest.sever(sl, mob, target, what, threads);
        switch (what) {
            case "fortune" -> {
                for (MobEffectInstance effect : new ArrayList<>(target.getActiveEffects()))
                    if (effect.getEffect().value().isBeneficial()) target.removeEffect(effect.getEffect());
                Spells.tell(target, Component.literal("Your fortune is cut from you."));
            }
            case "power" -> {
                Silence.apply(target, Spells.holdLength(target, 40 + 15 * threads));
                Spells.tell(target, Component.literal("Your power is cut from you."));
            }
            default -> { }
        }
        MobSpells.strike(mob, target, MobKit.damage(1) * (what.equals("life") ? 0.6f + 0.08f * threads : 0.4f));
        return true;
    }

    /** The world darkens for 2 seconds; then the blade falls on everyone it holds threads of, one after another. */
    static boolean judgement(Mob mob, LivingEntity target, ServerLevel sl) {
        List<LivingEntity> judged = new ArrayList<>(List.of(target));
        for (LivingEntity one : FateThreads.targets(mob, sl)) {
            if (judged.size() >= JUDGEMENT_MOST) break;
            if (one != target && MobSpells.isEnemy(mob, one) && one.distanceTo(mob) <= JUDGEMENT_RADIUS) judged.add(one);
        }
        EternalEdictFxHighest.judgementBegins(sl, mob, JUDGEMENT_RADIUS, JUDGEMENT_BEGINS + judged.size() * JUDGEMENT_GAP);
        Later.each(sl, judged, JUDGEMENT_BEGINS, JUDGEMENT_GAP, one -> {
            if (!MobSpells.casterStillHere(mob, sl) || !one.isAlive() || one.level() != sl) return;
            int threads = FateThreads.takeAll(mob, one);
            EternalEdictFxHighest.judgementFalls(sl, mob, one, threads, JUDGEMENT_LANDS, false);
            Later.run(sl, JUDGEMENT_LANDS, () -> {
                if (MobSpells.casterStillHere(mob, sl) && one.isAlive() && one.level() == sl)
                    MobSpells.strike(mob, one, MobKit.damage(0) * (0.5f + 0.06f * threads));
            });
        });
        return true;
    }
}
