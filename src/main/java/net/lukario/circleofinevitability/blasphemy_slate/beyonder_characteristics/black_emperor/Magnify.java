package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Reel;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.ShotTurn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.combat.WhatHit;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 6, Magnify: the next thing you do within 8 seconds counts for much more. Only your own deeds, never the same one twice in a row,
 * and one every 5 seconds.
 *
 * One more deed: where it happens, ask
 *
 *   if (Magnify.take(player, "dance", "Your dance is magnified.")) ...the great version of it...
 */
public final class Magnify {

    static final int ARMED = 160, RESTS = 100, HOLDS = 40, COVERS = 100, ARTIFACT = 100;
    static final float BLOW = 3, QUAKE = 40, LANDING = 40, CANNONBALL = 40, LINE = .25f, LINE_PLAYER = .15f, LINE_BOSS = .05f;
    static final double GRABS = 48, HURRICANE = 24, LEAP = 32, HEARD = 48, COVERED = 6, QUAKES = 5;
    static final int MEAL = 5, THROUGH = 3;

    private static final class Glass {
        long until, rests;
        String last = "";
    }

    private static final Map<UUID, Glass> GLASSES = new HashMap<>();
    /** Whose raised shield covers everyone behind them, until when; whose sealed artifact counts twice. */
    private static final Map<UUID, Long> SHIELDS = new HashMap<>(), ARTIFACTS = new HashMap<>();
    /** The one word being said now is heard by everybody. */
    private static @Nullable LivingEntity heardBy;
    private static int loud = 1;

    private Magnify() {}

    // ---------- the ability ----------

    static AbilityWheel.Result magnify(ServerPlayer player, ServerLevel sl) {
        Glass glass = GLASSES.computeIfAbsent(player.getUUID(), id -> new Glass());
        long now = sl.getGameTime();
        if (glass.until > now) return BlackEmperorPathway.refuse(player, "Your next deed is magnified already.");
        if (glass.rests > now) return BlackEmperorPathway.refuse(player, "Not so soon: " + Math.ceilDiv(glass.rests - now, 20) + " s.");
        glass.until = now + ARMED;
        BlackEmperorFx.at(sl, BlackEmperorFx.still("magnifier", 0, 24), player.getEyePosition().add(player.getLookAngle().scale(2.2)).add(0, -1.1, 0), player.getYRot() + 180);
        Spells.sound(sl, player.position(), SoundEvents.SPYGLASS_USE, 1f, .7f);
        HudTimer.show(player, "black_emperor_magnify", "Magnified", ARMED, BlackEmperorPathway.GOLD & 0xFFFFFF);
        if (!glass.last.isEmpty()) player.sendOverlayMessage(Component.literal("Your next deed is magnified. Not " + glass.last + " again."));
        return AbilityWheel.Result.DONE;
    }

    static boolean isReady(LivingEntity who) {
        Glass glass = GLASSES.isEmpty() ? null : GLASSES.get(who.getUUID());
        return glass != null && glass.until > who.level().getGameTime();
    }

    static boolean isReady(LivingEntity who, String deed) { return isReady(who) && !GLASSES.get(who.getUUID()).last.equals(deed); }

    /** This deed is the magnified one, and that was that. 'deed' as in "not a blow again". */
    public static boolean take(LivingEntity who, String deed) {
        if (!isReady(who, deed)) return false;
        Glass glass = GLASSES.get(who.getUUID());
        glass.until = 0;
        glass.rests = who.level().getGameTime() + RESTS;
        glass.last = deed;
        if (who instanceof ServerPlayer player) HudTimer.hide(player, "black_emperor_magnify");
        return true;
    }

    // ---------- a blow ----------

    /** How many times a blow of yours counts. 'through': it came through a loophole, and is an execution for whoever is weak. */
    static float blow(LivingEntity you, LivingEntity them, @Nullable WhatHit.Use use, boolean spell, boolean through, ServerLevel sl) {
        if (!isReady(you, "a blow") || spell && (use == null || !use.id().contains("black_emperor_barbarian")) || !take(you, "a blow")) return 1;
        Spells.sound(sl, them.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2f, .7f);
        if (!through) BlackEmperorFx.at(sl, BlackEmperorFx.run("impact", 16), them.position(), you.getYRot());
        else Later.run(sl, 1, () -> {
            BlackEmperorFx.at(sl, BlackEmperorFx.run("execution", 18), them.position(), BlackEmperorFx.facing(them, you));
            if (them.isAlive()) Executions.finish(you, them, them instanceof Player ? LINE_PLAYER : LINE, LINE_BOSS);
        });
        return BLOW;
    }

    // ---------- at the air: a grab, or a hurricane ----------

    /** You struck at nothing (combat/AirSwings). */
    static void atTheAir(ServerPlayer you, ServerLevel sl) {
        if (!isReady(you)) return;
        LivingEntity one = you.getMainHandItem().isEmpty() ? Spells.aimEnemy(you, sl, GRABS) : null;
        if (one != null && !Spells.isBoss(one) && !Spells.cannotBeMoved(one) && take(you, "a grab")) grab(you, one, sl);
        else if (take(you, "a swing at nothing")) hurricane(you, sl);
    }

    static void grab(ServerPlayer you, LivingEntity one, ServerLevel sl) {
        int ticks = Spells.holdLength(one, HOLDS);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("far_grab", 14), one, -one.getBbHeight() * .5 - .5, you);
        Vec3 from = you.getEyePosition(), way = one.getBoundingBox().getCenter().subtract(from);
        int pieces = (int) Math.clamp(way.length() / 3, 1, 12);
        for (int k = 1; k <= pieces; k++)
            BlackEmperorFx.at(sl, BlackEmperorFx.still("far_grab_arm", 0, 10).scale(.8f), from.add(way.scale((double) k / (pieces + 1))).add(0, -.4, 0), Spells.yawOf(way));
        Spells.sound(sl, you.position(), SoundEvents.FISHING_BOBBER_RETRIEVE, 1f, .5f);
        Reel.in(one, () -> hand(you)).speed(3).stopAt(1).lasts(24).start(sl);
        Root.applyOwned(one, "black_emperor_grabbed", ticks + 16, EnumSet.of(RootRestriction.ATTACK, RootRestriction.ABILITIES, RootRestriction.TELEPORT, RootRestriction.USE_ITEMS));
        Later.repeat(sl, 1, ticks + 16, tick -> {
            if (!one.isAlive() || one.level() != sl || !Spells.casterStillHere(you, sl)) return false;
            if (tick < 10) return true;
            one.setDeltaMovement(hand(you).subtract(one.position()).scale(.6));
            one.hurtMarked = true;
            one.fallDistance = 0;
            return true;
        }, () -> FallGuard.protect(one, 20));
    }

    private static Vec3 hand(LivingEntity you) { return you.position().add(Spells.flatLook(you).scale(you.getBbWidth() * .5 + 1.4)).add(0, .3, 0); }

    static void hurricane(ServerPlayer you, ServerLevel sl) {
        Vec3 way = Spells.flatLook(you).normalize(), start = you.position();
        Spells.sound(sl, start, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.6f, .5f);
        Set<LivingEntity> thrown = new HashSet<>();
        Later.times(sl, 0, 4, 3, k -> BlackEmperorFx.at(sl, BlackEmperorFx.run("hurricane", 18), start.add(way.scale(1 + 8 * k + 4)), Spells.yawOf(way)));
        Later.repeat(sl, 2, 14, tick -> {
            if (!Spells.casterStillHere(you, sl)) return false;
            double far = Math.min(HURRICANE, 4 + tick * 2);
            Vec3 middle = start.add(0, 1.2, 0), end = middle.add(way.scale(far));
            for (LivingEntity one : Spells.enemiesOnLine(you, sl, middle, end, 2.2)) if (thrown.add(one) && !Spells.cannotBeMoved(one)) {
                one.setDeltaMovement(way.x * 2.1, .75, way.z * 2.1);                 // about 20 blocks
                one.hurtMarked = true;
            }
            for (Projectile shot : Spells.hostileShotsAround(you, sl, end, 4)) sendBack(shot, you);
            for (AreaEffectCloud cloud : sl.getEntitiesOfClass(AreaEffectCloud.class, new net.minecraft.world.phys.AABB(middle, end).inflate(3)))
                if (cloud.getOwner() == null || cloud.getOwner() != you && Spells.isEnemy(you, cloud.getOwner()))
                    cloud.setPos(cloud.getOwner() != null ? cloud.getOwner().position() : cloud.position().add(way.scale(20)));
            return true;
        });
    }

    private static void sendBack(Projectile shot, LivingEntity you) {
        if (ShotTurn.turnedFrom(shot, you)) return;
        LivingEntity by = shot.getOwner() instanceof LivingEntity one ? one : null;
        ShotTurn.send(shot, you, by != null ? ShotTurn.toward(you, by) : shot.getDeltaMovement().scale(-1));
        shot.setOwner(you);
    }

    // ---------- a jump ----------

    static void jumps(ServerPlayer you, ServerLevel sl) {
        if (!take(you, "a jump")) return;
        Vec3 look = you.getLookAngle(), way = Spells.flatLook(you).normalize();
        boolean up = look.y > .75;
        you.setDeltaMovement(up ? new Vec3(0, 2.75, 0) : new Vec3(way.x * 2.55, 1.15, way.z * 2.55));
        you.hurtMarked = true;
        FallGuard.protect(you, 160);
        Spells.sound(sl, you.position(), SoundEvents.WIND_CHARGE_BURST.value(), 1.3f, .6f);
        BlackEmperorFx.at(sl, BlackEmperorFx.run("impact", 14).scale(.7f), you.position(), you.getYRot());
        Later.repeat(sl, 1, 160, tick -> {
            if (!Spells.casterStillHere(you, sl)) return false;
            if (tick < 6 || !you.onGround() && !you.isInWater()) return true;
            BlackEmperorFx.at(sl, BlackEmperorFx.run("quake_rose", 18).scale(.6f), you.position(), you.getYRot());
            Spells.sound(sl, you.position(), SoundEvents.GENERIC_EXPLODE.value(), 1f, .7f);
            for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), QUAKES)) {
                Spells.strike(you, one, LANDING * strength(you));
                Spells.push(one, you.position(), .7, .4);
            }
            return false;
        });
    }

    private static float strength(LivingEntity you) { return BlackEmperorPathway.growth(you, BlackEmperorPathway.EARL); }

    // ---------- a gift ----------

    /** It has landed and was magnified: the ground shakes, and everyone in it is bought. */
    static void quake(ServerPlayer you, ServerLevel sl, LivingEntity target, Bribes.Kind kind, ItemStack gift) {
        Vec3 at = target.position();
        BlackEmperorFx.at(sl, BlackEmperorFx.run("quake_rose", 26), at, you.getYRot());
        Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, .6f);
        for (LivingEntity one : Spells.enemiesAround(you, sl, at, QUAKES)) {
            Spells.strike(you, one, QUAKE * strength(you));
            if (one.isAlive() && one != target) Briber.lands(you, sl, one, kind, gift, 1, false);
        }
    }

    // ---------- a word ----------

    /** Wraps an entry of key 1: magnified it carries twice as far, holds twice as long and is meant for everyone who hears it. 'each': it is said to one at a time. */
    static AbilityWheel.Cast word(AbilityWheel.Cast said, boolean each) {
        return (player, sl) -> {
            if (!isReady(player, "a word")) return said.cast(player, sl);
            AbilityWheel.Result result = AbilityWheel.Result.REFUSED;
            loud = 2;
            try {
                if (each) for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), HEARD)) {
                    heardBy = one;
                    AbilityWheel.Result now = said.cast(player, sl);
                    if (now == AbilityWheel.Result.DONE) result = now;
                }
                else result = said.cast(player, sl);
            } finally {
                loud = 1;
                heardBy = null;
            }
            if (result == AbilityWheel.Result.DONE) take(player, "a word");
            return result;
        };
    }

    /** 2 while a magnified word is said, 1 otherwise: for reach and time. */
    static int loudness() { return loud; }

    /** Whom it is said to: everybody in turn when it is magnified, or whoever you look at. */
    static @Nullable LivingEntity listener(ServerPlayer player, ServerLevel sl, double range) { return heardBy != null ? heardBy : Spells.aimEnemy(player, sl, range); }

    // ---------- something thrown ----------

    /** True: what was to fly is a cannonball now, and does not fly itself. */
    static boolean shoots(ServerPlayer you, Projectile shot, ServerLevel sl) {
        if (shot instanceof FishingHook || shot instanceof ThrownEnderpearl || shot instanceof AbstractThrownPotion || !isReady(you, "a shot")) return false;
        take(you, "a shot");
        Vec3 way = shot.getDeltaMovement().lengthSqr() > .01 ? shot.getDeltaMovement() : you.getLookAngle();
        Set<LivingEntity> hit = new HashSet<>();
        Shot.of(BlackEmperorModels.of("cannonball").glow()).speed(3).range(80).width(.7).pierce().onHit((one, at) -> {
            if (hit.size() >= THROUGH || !hit.add(one)) return;
            Spells.strike(you, one, CANNONBALL * strength(you));
            Spells.push(one, one.position().subtract(way), .9, .3);
        }).onEnd((at, block) -> BlackEmperorFx.at(sl, BlackEmperorFx.run("impact", 14).scale(.6f), at, you.getYRot())).fire(you, sl, you.getEyePosition().add(0, -.2, 0), way);
        Spells.sound(sl, you.position(), SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.5f);
        return !(shot instanceof ThrownTrident);                              // a trident flies along: it is yours, and not to be had again
    }

    // ---------- a raised shield ----------

    static void raises(ServerPlayer you, ServerLevel sl) {
        if (!take(you, "a raised shield")) return;
        SHIELDS.put(you.getUUID(), sl.getGameTime() + COVERS);
        Spells.sound(sl, you.position(), SoundEvents.ANVIL_LAND, .7f, .7f);
        Later.repeat(sl, 10, COVERS, tick -> {
            if (!Spells.casterStillHere(you, sl) || !isCovering(you)) return false;
            BlackEmperorFx.at(sl, BlackEmperorModels.of("great_shield").glow().lifetime(12).fade(tick == 10 ? 4 : 0, 2), you.position().add(Spells.flatLook(you).normalize().scale(1.6)), you.getYRot());
            return true;
        });
    }

    static boolean isCovering(LivingEntity you) { return !SHIELDS.isEmpty() && SHIELDS.getOrDefault(you.getUUID(), 0L) > you.level().getGameTime(); }

    /** Somebody strikes this one from the other side of a great shield. */
    static boolean covers(LivingEntity victim, LivingEntity attacker, ServerLevel sl) {
        if (SHIELDS.isEmpty()) return false;
        for (ServerPlayer you : sl.players()) {
            if (!isCovering(you) || you.distanceToSqr(victim) > COVERED * COVERED || victim != you && !Spells.isFriend(you, victim)) continue;
            if (victim != you && Threats.angleOff(you, victim.position()) < 80 || Threats.angleOff(you, attacker.position()) > 85) continue;
            Spells.sound(sl, you.position(), SoundEvents.SHIELD_BLOCK.value(), 1f, .6f);
            return true;
        }
        return false;
    }

    // ---------- a meal or a potion ----------

    static void eats(ServerPlayer you, ItemStack stack) {
        var food = stack.get(DataComponents.FOOD);
        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (food == null && potion == null || !take(you, "a meal")) return;
        if (food != null) you.getFoodData().eat(food.nutrition() * (MEAL - 1), food.saturation() * (MEAL - 1));
        if (food != null) you.heal(food.nutrition() * .5f * (MEAL - 1));
        if (potion != null) potion.forEachEffect(effect -> {
            var what = effect.getEffect();
            if (!what.value().isBeneficial()) return;
            if (what.value().isInstantaneous()) for (int k = 1; k < MEAL; k++) what.value().applyInstantaneousEffect((ServerLevel) you.level(), you, you, you, effect.getAmplifier(), 1);
            else you.addEffect(new MobEffectInstance(what, effect.getDuration() * MEAL, effect.getAmplifier()));
        }, 1);
        Spells.sound((ServerLevel) you.level(), you.position(), SoundEvents.PLAYER_BURP, 1f, .5f);
    }

    // ---------- a sealed artifact ----------

    /** Asked by every sealed artifact as it is used: twice the power, and twice the wait. */
    static boolean uses(ServerPlayer you) {
        if (!take(you, "a sealed artifact")) return false;
        ARTIFACTS.put(you.getUUID(), you.level().getGameTime() + ARTIFACT);
        return true;
    }

    /** What an ability of yours that belongs to no Pathway counts now. */
    static float artifact(LivingEntity you, @Nullable WhatHit.Use use) {
        return ARTIFACTS.isEmpty() || use != null && use.id().startsWith("wheel/") || ARTIFACTS.getOrDefault(you.getUUID(), 0L) <= you.level().getGameTime() ? 1 : 2;
    }

    // ---------- keeping house ----------

    static void sweep(long now) {
        SHIELDS.values().removeIf(until -> until <= now);
        ARTIFACTS.values().removeIf(until -> until <= now);
    }

    static void forget(LivingEntity who) {
        GLASSES.remove(who.getUUID());
        SHIELDS.remove(who.getUUID());
        ARTIFACTS.remove(who.getUUID());
    }

    static void stops() {
        GLASSES.clear();
        SHIELDS.clear();
        ARTIFACTS.clear();
    }
}
