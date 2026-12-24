package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Abolish;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Keys 5 to 7 of the Tail Devourer Pathway as a Beyonder mob casts them (MobKit). MobAbilities calls register() once, after keys 1 to 4
 * (TailDevourerMobs). Each shows what it is about to do, and each has an answer:
 *
 *   5  Swallow (5): its mouth stands open for 3 seconds. The first shot or spell goes in and comes back: use a sword, or wait
 *      Deprive (5, sneak): your worst ability is gone for a while, and it comes to bite: stay away from it
 *   6  Breach (4): a fin circles you, then the ground shows teeth. Step out of the ring
 *      Heads (3): one after another they strike. Every killing blow costs it a head (TailDevourerHydra)
 *      Nine Strikes (3, sneak): all heads look at you for a second and a half. Get out of their sight
 *      Mythical Form (4, sneak, 20 seconds), once it is badly hurt
 *   7  Eat the Light, Eat Healing (2): gone within 48 blocks for 20 seconds. Finish the fight or leave
 *      The Vortex (2, sneak), while one of those is eaten: 6 seconds. It turns slowly: step out of the cone, and never stand at its mouth
 *      The Third Layer (0, sneak), once in its life, below half health: six courses, 5 seconds apart. Get out of the 64 blocks before the sixth
 *
 * The Vortex and the Third Layer are the players' own (TailDevourerDevouring, TailDevourerThirdLayer). Eat the Light and Eat Healing are
 * short versions of their own (eatLight, eatHealing).
 */
public final class TailDevourerHigherMobs {

    private static final String P = TailDevourer.PATHWAY;

    // =========================
    // Numbers
    // =========================

    // 5: Swallow and Deprive
    static final int MOUTH_TICKS = 60, SPITS_AFTER = 30;
    private static final int SWALLOW_COOLDOWN = 260, DEPRIVE_COOLDOWN = 900, CHASES = 160;
    private static final double CHASE_SPEED = 1.35;

    // 6: Breach, Heads, form
    static final int CIRCLES = 50, BUBBLES = 32;
    static final double CIRCLE = 6, TURN = 0.16, DEPTH = 1.4;
    private static final int BREACH_COOLDOWN = 360, HEADS_COOLDOWN = 160, NINE_COOLDOWN = 800, FORM_COOLDOWN = 2400;
    static final int HEADS_AT_ONCE = 4, HEAD_GAP = 12, NINE_WARNING = 30;
    static final float HEAD_STRENGTH = 0.5f;
    private static final float FORM_UNDER = 0.5f;
    private static final String CIRCLING = "tail_devourer_circles";

    // 7: rules, the Vortex, the Third Layer
    static final double RULE_RADIUS = 48;
    static final int RULE_TICKS = 400;
    private static final int RULE_COOLDOWN = 1200, VORTEX_COOLDOWN = 700, DARK = 80;
    /** The degrees a tick that it turns after its target. */
    private static final double VORTEX_TURNS = 2;
    static final int VORTEX_WARNING = 30;
    private static final float LAYER_UNDER = 0.5f;
    private static final String SERVED = "TailDevourerServedTheLayer";

    private static final int LIGHT_RGB = 0xF5E6A8, HEALING_RGB = 0xF08CA0;

    /** Until when a rule is eaten, by the mob that ate it. */
    private static final Map<UUID, Long> RULES = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);

    private TailDevourerHigherMobs() {}

    /** Once, from MobAbilities. */
    public static void register() {
        depriver();
        seaMonsterAndHydra();
        devouring();
    }

    private static void tell(LivingEntity target, String words) {
        Spells.tell(target, Component.literal(words));
    }

    /** A swallowed or diving one, or one that keeps a mouth open, begins nothing else. */
    private static boolean isBusy(Mob mob) {
        return Maw.isOpen(mob) || TailDevourerSeaMonster.isUnder(mob) || HiddenBody.isHidden(mob) && !TailDevourerForms.isIn(mob);
    }

    // =========================
    // 5: Depriver
    // =========================

    private static void depriver() {
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.NORMAL, "Swallow", TailDevourer.DEPRIVER, SWALLOW_COOLDOWN, 24).entry("swallow").weight(16).sight()
                .when((mob, target, sl) -> !isBusy(mob))
                .cast((mob, target, sl) -> {
                    tell(target, "Its mouth is open. Whatever you throw at it comes back: use a sword, or wait.");
                    return openMouth(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 5, MobAbility.SNEAK, "Deprive", TailDevourer.DEPRIVER, DEPRIVE_COOLDOWN, 16).entry("deprive").weight(12).sight()
                .when((mob, target, sl) -> !isBusy(mob) && TailDevourerDepriver.mostDangerous(target) != null)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    if (TailDevourerDepriver.deprive(mob, target, sl) == 0) return false;                  // it tells them itself
                    chase(mob, target, sl);
                    return true;
                }));
    }

    /** The mouth shuts on the first thing that flies in, and a second and a half later that comes back at them, as itself. */
    static boolean openMouth(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        if (!TailDevourerDepriver.swallow(mob, sl, MOUTH_TICKS)) return false;
        Later.repeat(sl, 1, MOUTH_TICKS + 1, tick -> {
            if (!MobSpells.casterStillHere(mob, sl)) return false;
            Stomach.Morsel morsel = Stomach.newest(mob);
            if (morsel == null) return true;
            Maw.close(mob);
            Later.run(sl, SPITS_AFTER, () -> spitBack(mob, target, morsel, sl));
            return false;
        });
        return true;
    }

    static void spitBack(Mob mob, LivingEntity at, Stomach.Morsel morsel, ServerLevel sl) {
        if (!MobSpells.casterStillHere(mob, sl) || !at.isAlive() || at.level() != sl) return;
        MobSpells.face(mob, at);
        TailDevourerDepriver.spit(mob, morsel, at, at.getBoundingBox().getCenter(), sl);
    }

    /** It runs at them and bites as soon as it is there: that keeps what it tore out (TailDevourerGlutton.bitten). */
    static void chase(Mob mob, LivingEntity target, ServerLevel sl) {
        Later.repeat(sl, 5, CHASES, tick -> {
            if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return false;
            if (MobSpells.inMelee(mob, target)) {
                MobSpells.face(mob, target);
                TailDevourerGlutton.bite(mob, target, sl);
                return false;
            }
            if (!Root.has(mob, RootRestriction.MOVE)) mob.getNavigation().moveTo(target, CHASE_SPEED);
            return true;
        });
    }

    // =========================
    // 6: Sea Monster and Hydra
    // =========================

    private static void seaMonsterAndHydra() {
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Breach", TailDevourer.SEA_MONSTER, BREACH_COOLDOWN, 28).entry("breach").weight(18)
                .when((mob, target, sl) -> !isBusy(mob) && mob.onGround() && target.onGround())
                .cast((mob, target, sl) -> {
                    tell(target, "It is in the ground. When the ground bubbles, step aside.");
                    circle(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.NORMAL, "Heads", TailDevourer.HYDRA, HEADS_COOLDOWN, 20).entry("heads").weight(18).sight()
                .when((mob, target, sl) -> !isBusy(mob))
                .cast((mob, target, sl) -> headsStrike(mob, target, sl)));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Nine Strikes", TailDevourer.HYDRA, NINE_COOLDOWN, 24).entry("nine_strikes").weight(10).sight()
                .when((mob, target, sl) -> !isBusy(mob) && MobSpells.hurt(mob, 0.8f))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    tell(target, "All of its heads look at you. Get out of their sight.");
                    Later.times(sl, 0, 15, NINE_WARNING / 15, look -> TailDevourerFxHigher.heads(mob, sl, TailDevourerHydra.heads(mob).stream().map(head -> head.fallenFor() > 0 ? 0 : head.rgb()).toList()));
                    Later.run(sl, NINE_WARNING, () -> {
                        if (MobSpells.casterStillHere(mob, sl)) TailDevourerHydra.nineStrikes(mob, sl);
                    });
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 6, MobAbility.SNEAK, "Mythical Form", TailDevourer.SEA_MONSTER, FORM_COOLDOWN, 32).entry("mythical_form").weight(20)
                .when((mob, target, sl) -> !isBusy(mob) && MobSpells.hurt(mob, FORM_UNDER) && !TailDevourerForms.isIn(mob))
                .cast((mob, target, sl) -> {
                    if (!TailDevourerForms.take(mob, sl)) return false;
                    tell(target, warningOf(TailDevourerForms.shapeOf(mob)));
                    return true;
                }));
    }

    private static String warningOf(int shape) {
        return switch (shape) {
            case TailDevourer.TAIL_DEVOURER -> "It has become a ring. Every 10 seconds it closes on everyone within 32 blocks: get out of it.";
            case TailDevourer.JUICES -> "Swords, arrows and fists sink into it for 20 seconds. Use abilities.";
            case TailDevourer.ANGEL -> "Everything within 12 blocks falls toward it, and no shot arrives, for 20 seconds. Keep your distance.";
            case TailDevourer.HYDRA -> "All of its heads fight now, for 20 seconds. Stay out of their sight.";
            default -> "It bites whatever it passes for 20 seconds, and blows do half. Keep away.";
        };
    }

    /** A fin turns round them, then lies still under one spot: whoever still stands in the ring of teeth is bitten into the air. */
    static void circle(Mob mob, LivingEntity target, ServerLevel sl) {
        int all = CIRCLES + BUBBLES;
        HiddenBody.hide(mob, all + 5);
        Root.applyOwned(mob, CIRCLING, all + 5, RootRestriction.EVERYTHING);
        TailDevourerFxHigher.breachDives(mob, sl);
        double starts = Math.atan2(mob.getZ() - target.getZ(), mob.getX() - target.getX());
        Vec3[] spot = {null, mob.position()};                 // where it comes up, and where its fin was last
        Later.repeat(sl, 1, all, tick -> {
            if (!mob.isAlive() || mob.isRemoved() || mob.level() != sl) return false;
            boolean lost = !target.isAlive() || target.level() != sl;
            if (spot[0] == null && (tick >= CIRCLES || lost)) spot[0] = bubble(mob, lost ? spot[1] : target.position(), sl);
            double turn = starts + tick * TURN;
            Vec3 at = spot[0] != null ? spot[0] : surface(mob, sl, target.position().add(Math.cos(turn) * CIRCLE, 0, Math.sin(turn) * CIRCLE));
            swims(mob, sl, at, at.subtract(spot[1]));
            spot[1] = at;
            return true;
        }, () -> comesUp(mob, sl, spot[0] == null ? spot[1] : spot[0]));
    }

    private static Vec3 bubble(Mob mob, Vec3 under, ServerLevel sl) {
        Vec3 at = surface(mob, sl, under);
        TailDevourerFx.teethRing(sl, at, TailDevourerSeaMonster.BREACH_RADIUS, 0.8f, BUBBLES, 0);
        return at;
    }

    private static Vec3 surface(Mob mob, ServerLevel sl, Vec3 spot) {
        Vec3 ground = Spells.groundNear(mob, sl, spot, 5);
        return ground == null ? spot : ground;
    }

    private static void swims(Mob mob, ServerLevel sl, Vec3 surface, Vec3 along) {
        mob.noPhysics = true;
        mob.fallDistance = 0;
        mob.setDeltaMovement(Vec3.ZERO);
        mob.setPos(surface.x, surface.y - DEPTH, surface.z);
        TailDevourerFxHigher.breachSwims(mob, sl, surface, along);
    }

    private static void comesUp(Mob mob, ServerLevel sl, Vec3 at) {
        mob.noPhysics = false;
        HiddenBody.show(mob);
        Root.removeOwned(mob, CIRCLING);
        if (mob.isRemoved() || mob.level() != sl) return;
        mob.teleportTo(at.x, at.y, at.z);
        if (mob.isAlive()) TailDevourerSeaMonster.breachUp(mob, sl, at);
    }

    /** Up to four heads, one after another; then its own. */
    static boolean headsStrike(Mob mob, LivingEntity target, ServerLevel sl) {
        List<Integer> there = new ArrayList<>(TailDevourerHydra.heads(mob).stream().filter(head -> head.fallenFor() == 0).map(TailDevourerHydra.Head::slot).toList());
        Collections.shuffle(there, new Random(mob.getRandom().nextLong()));
        List<Integer> strike = there.subList(0, Math.min(HEADS_AT_ONCE, there.size()));
        strike.add(8);
        MobSpells.face(mob, target);
        Later.each(sl, strike, 0, HEAD_GAP, slot -> {
            if (MobSpells.casterStillHere(mob, sl) && target.isAlive() && mob.hasLineOfSight(target)) TailDevourerHydra.strikeWith(mob, target, sl, slot, HEAD_STRENGTH);
        });
        return true;
    }

    // =========================
    // 7: Devouring
    // =========================

    private static void devouring() {
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Eat the Light", TailDevourer.ANGEL, RULE_COOLDOWN, RULE_RADIUS).entry("eat_the_light").weight(14)
                .when((mob, target, sl) -> !isBusy(mob) && !hasEaten(mob, sl))
                .cast((mob, target, sl) -> {
                    tell(target, "It has eaten the light within 48 blocks, for 20 seconds. Finish the fight or leave.");
                    eatLight(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.NORMAL, "Eat Healing", TailDevourer.ANGEL, RULE_COOLDOWN, RULE_RADIUS).entry("eat_healing").weight(14)
                .when((mob, target, sl) -> !isBusy(mob) && !hasEaten(mob, sl) && MobSpells.hurt(mob, 0.8f))
                .cast((mob, target, sl) -> {
                    tell(target, "It has eaten healing: within 48 blocks nothing mends you for 20 seconds. Finish the fight or leave.");
                    eatHealing(mob, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "The Vortex", TailDevourer.ANGEL, VORTEX_COOLDOWN, 32).entry("the_vortex").weight(22).sight()
                .when((mob, target, sl) -> !isBusy(mob) && hasEaten(mob, sl))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    tell(target, "Its mouth becomes a vortex. It turns slowly: step out of its way, and stay away from the mouth.");
                    TailDevourerFxHighest.vortexOpens(mob, sl, VORTEX_WARNING + TailDevourerDevouring.VORTEX_TICKS);
                    Later.run(sl, VORTEX_WARNING, () -> vortex(mob, target, sl));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 7, MobAbility.SNEAK, "The Third Layer", TailDevourer.TAIL_DEVOURER, 6000, 48).entry("the_third_layer").weight(60)
                .when((mob, target, sl) -> !isBusy(mob) && MobSpells.hurt(mob, LAYER_UNDER) && !mob.getPersistentData().getBooleanOr(SERVED, false))
                .cast((mob, target, sl) -> {
                    mob.getPersistentData().putBoolean(SERVED, true);
                    thirdLayer(mob, sl);
                    return true;
                }));
    }

    private static boolean hasEaten(Mob mob, ServerLevel sl) {
        return RULES.getOrDefault(mob.getUUID(), 0L) > sl.getGameTime();
    }

    /** No light within 48 blocks of here: night for all that asks, and darkness in the eyes of its enemies. */
    static void eatLight(Mob mob, ServerLevel sl) {
        Vec3 at = mob.position();
        Nocturnality.forceNight(sl, at, RULE_RADIUS, RULE_TICKS);
        eatRule(mob, sl, at, "light", LIGHT_RGB, () -> {
            for (LivingEntity one : MobSpells.enemiesAround(mob, sl, at, RULE_RADIUS)) MobKit.effect(one, MobEffects.DARKNESS, DARK, 0);
        });
    }

    /** Nothing mends its enemies within 48 blocks of here. */
    static void eatHealing(Mob mob, ServerLevel sl) {
        Vec3 at = mob.position();
        Abolish.at(at, RULE_RADIUS).rule(Abolish.Rule.HEALING).side(Abolish.Side.THEIRS).lasts(RULE_TICKS).open(mob, sl, "tail_devourer_healing");
        eatRule(mob, sl, at, "healing", HEALING_RGB, () -> {});
    }

    private static void eatRule(Mob mob, ServerLevel sl, Vec3 at, String rule, int rgb, Runnable second) {
        RULES.put(mob.getUUID(), sl.getGameTime() + RULE_TICKS);
        TailDevourerFxHighest.ruleEaten(mob, sl, at, RULE_RADIUS, rule, rgb);
        Later.repeat(sl, 20, RULE_TICKS, tick -> {
            if (!mob.isAlive() || mob.level() != sl) return false;
            second.run();
            TailDevourerFxHighest.ruleMissing(sl, at, RULE_RADIUS, rule, rgb);
            return true;
        }, () -> TailDevourerFxHighest.ruleReturns(sl, at, rule, rgb));
    }

    /** Six seconds (TailDevourerDevouring.vortex), and all the while it turns slowly after its target. */
    static void vortex(Mob mob, LivingEntity target, ServerLevel sl) {
        if (!MobSpells.casterStillHere(mob, sl)) {
            TailDevourerFxHighest.vortexShuts(mob, sl);
            return;
        }
        TailDevourerDevouring.vortex(mob, sl);
        Later.repeat(sl, 1, TailDevourerDevouring.VORTEX_TICKS, tick -> {
            if (!MobSpells.casterStillHere(mob, sl)) return false;
            turns(mob, target);
            mob.getNavigation().stop();
            return true;
        });
    }

    private static void turns(Mob mob, LivingEntity target) {
        if (!target.isAlive() || target.level() != mob.level()) return;
        Vec3 look = Spells.turnToward(mob.getLookAngle(), target.getBoundingBox().getCenter().subtract(mob.getEyePosition()), VORTEX_TURNS);
        Spells.faceNow(mob, mob.getEyePosition().add(look));
    }

    /** One second at its mouth. */
    static void digests(Mob mob, LivingEntity one) {
        TailDevourerDevouring.atTheMouth(mob, one);
    }

    // =========================
    // The Third Layer
    // =========================

    /** The players' own (TailDevourerThirdLayer): six courses, served where it stands now. Its death ends it. */
    static void thirdLayer(Mob mob, ServerLevel sl) {
        for (LivingEntity one : MobSpells.enemiesAround(mob, sl, mob.position(), TailDevourerThirdLayer.RADIUS))
            tell(one, "The sky within 64 blocks is a mouth. Six courses, one every 5 seconds: get out before the sixth, or kill it.");
        TailDevourerThirdLayer.open(mob, sl);
    }

    /** One course (1 to 6). */
    static void serve(Mob mob, ServerLevel sl, Vec3 at, int course) {
        TailDevourerThirdLayer.serve(mob, sl, at, course);
    }
}
