package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Key 5, Fallen Tree Spirit (Sequence 5): vines, roots that drink, the branch arrow, mirages, dreams, Cues, Will to Live. */
final class PatriarchSpirit {

    static final String VINES = "patriarch_vines", PIN = "patriarch_pin", MIRAGE = "patriarch_mirage";
    static final int MIRAGE_TICKS = 400, WILL_TICKS = 2400, SAVE_LOCKOUT = 1200, DREAM_COST = 4000;
    private static final String SAVED = "patriarch_saved_until";

    private static final class Branches {
        int count;
        long until;
    }

    private static final Map<UUID, Branches> BRANCHES = new HashMap<>();
    /** A mirage: what it stands for, where, and until when. */
    record Mirage(UUID by, Desire desire, Vec3 at, long until, Set<UUID> seen) {}

    private static final List<Mirage> MIRAGES = new ArrayList<>();
    /** On whom Will to Live lies, and until when. */
    static final Map<UUID, Long> WILL = new HashMap<>();
    private static final Map<UUID, LivingEntity> DREAMERS = new HashMap<>();
    /** Sleep that the first blows do not end: blows left. */
    static final Map<UUID, Integer> KEPT_ASLEEP = new HashMap<>();

    static {
        Slumber.addWakeListener((one, kind) -> {
            Integer left = KEPT_ASLEEP.get(one.getUUID());
            if (left == null) return;
            if (left <= 0 || !(one.level() instanceof ServerLevel sl)) {
                KEPT_ASLEEP.remove(one.getUUID());
                return;
            }
            KEPT_ASLEEP.put(one.getUUID(), left - 1);
            Later.run(sl, 1, () -> Slumber.put(one, one instanceof Player ? 40 : 120, Slumber.Kind.SLEEP));
        });
    }

    private PatriarchSpirit() {}

    static void init() {}

    static AbilityWheel.Result vines(ServerPlayer player, ServerLevel sl) {
        Vec3 spot = Spells.aimGround(player, sl, 24);
        List<LivingEntity> caught = Spells.enemiesAround(player, sl, spot, 3.5).stream().limit(4).toList();
        PatriarchFx.at(sl, "vines", spot, player.getYRot(), 40);
        Spells.sound(sl, spot, SoundEvents.VINE_PLACE, 1.5f, 0.6f);
        if (caught.isEmpty()) {                                              // a vine swings you across
            Vec3 way = spot.subtract(player.position());
            player.setDeltaMovement(way.x * 0.11, 0.45 + Math.max(0, way.y) * 0.08, way.z * 0.11);
            player.hurtMarked = true;
            player.fallDistance = 0;
            return AbilityWheel.Result.DONE;
        }
        for (LivingEntity one : caught) {
            Statue.hold(one, VINES, 60, 0f);
            PatriarchFx.on(sl, "vine_grip", one, 0.0, 60);
        }
        Later.run(sl, 60, () -> {
            if (!player.isAlive() || player.level() != sl) return;
            Vec3 to = player.position().add(Spells.flatLook(player).scale(1.5));
            for (LivingEntity one : caught) {
                if (!one.isAlive() || Spells.cannotBeMoved(one) || Spells.isBoss(one)) continue;
                Statue.release(one, VINES);
                one.teleportTo(to.x, to.y, to.z);
            }
        });
        return AbilityWheel.Result.DONE;
    }

    /** Held by roots or vines, asleep or Lost. */
    static boolean helpless(LivingEntity one) {
        return Statue.isHeld(one, VINES) || Statue.isHeld(one, PIN) || Slumber.isAsleep(one) || Craving.isHelpless(one);
    }

    static AbilityWheel.Result drinkDeep(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> held = Spells.enemiesAround(player, sl, player.position(), 24).stream().filter(PatriarchSpirit::helpless).toList();
        if (held.isEmpty()) return Patriarch.refuse(player, "Nobody is held, asleep or Lost.");
        float share = Patriarch.growth(player, Patriarch.FALLEN_TREE);
        for (LivingEntity one : held) Enfeebled.apply(one, "patriarch_drunk", 0.2f, 280);
        Later.times(sl, 0, 20, 4, step -> {
            if (!player.isAlive() || player.level() != sl) return;
            float drunk = 0;
            for (LivingEntity one : held) {
                if (!one.isAlive()) continue;
                float before = one.getHealth();
                if (Slumber.isAsleep(one)) KEPT_ASLEEP.put(one.getUUID(), 1);        // drinking does not wake them
                one.invulnerableTime = 0;
                Spells.strike(player, one, 5f * share);
                drunk += Math.max(0, before - one.getHealth());
                PatriarchFx.on(sl, "drink", one, 0.6, 16);
            }
            if (drunk > 0) Healing.apply(player, player, drunk / 2);
        });
        Spells.sound(sl, player.position(), SoundEvents.GENERIC_DRINK.value(), 1f, 0.5f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result branchArrow(ServerPlayer player, ServerLevel sl) {
        Vec3 from = player.getEyePosition(), to = Spells.aimPoint(player, sl, 48);
        LivingEntity hit = Spells.firstEnemyOnLine(player, sl, from, to, 0.4);
        Vec3 end = hit == null ? to : hit.position().add(0, hit.getBbHeight() * 0.6, 0);
        ParticleShapes.modelAlong(sl, PatriarchModels.of("branch_arrow").lifetime(6).scale(1.5f), from.add(end.subtract(from).scale(0.5)), end.subtract(from).normalize());
        ParticleShapes.modelAlong(sl, PatriarchModels.of("branch_arrow").lifetime(10).scale(1.5f), end, end.subtract(from).normalize());
        Spells.sound(sl, from, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("bowstring"), 1f, 0.7f);
        if (hit == null) return AbilityWheel.Result.DONE;
        float share = Patriarch.growth(player, Patriarch.FALLEN_TREE);
        Spells.strike(player, hit, 14f * share);
        Branches in = BRANCHES.computeIfAbsent(hit.getUUID(), id -> new Branches());
        if (in.until < sl.getGameTime()) in.count = 0;
        in.until = sl.getGameTime() + 600;
        if (++in.count >= 3) {
            BRANCHES.remove(hit.getUUID());
            hit.invulnerableTime = 0;
            Spells.strike(player, hit, 20f * share);
            Statue.hold(hit, PIN, 40, 0f);
            PatriarchFx.on(sl, "branch_knot", hit, 0.5, 40);
            Spells.sound(sl, hit.position(), SoundEvents.CREAKING_ATTACK, 1f, 0.7f);
        }
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result mirage(ServerPlayer player, ServerLevel sl) {
        Vec3 spot = Spells.aimGround(player, sl, 24);
        LivingEntity target = Spells.aimEnemy(player, sl, 24);
        if (target == null) target = Spells.nearest(Spells.enemiesAround(player, sl, spot, 16), spot);
        if (target == null) return Patriarch.refuse(player, "There is nobody to show it to.");
        Craving.Want most = Craving.strongest(target);
        Desire desire = most != null ? most.desire : Desire.natureOf(target);
        Mirage mirage = new Mirage(player.getUUID(), desire, spot, sl.getGameTime() + MIRAGE_TICKS, new HashSet<>());
        MIRAGES.add(mirage);
        if (Craving.add(player, target, desire, 40, Patriarch.FALLEN_TREE) > 0) mirage.seen.add(target.getUUID());
        for (LivingEntity one : Spells.enemiesAround(player, sl, spot, 16)) {
            if (one != target && one.hasLineOfSight(target) && (Craving.of(one, desire) > 0 || Desire.natureOf(one) == desire)
                    && Craving.add(player, one, desire, 40, Patriarch.FALLEN_TREE) > 0) mirage.seen.add(one.getUUID());
        }
        PatriarchModels.Entry picture = PatriarchModels.entry("desire_" + desire.id);
        if (picture != null) ParticleShapes.model(sl, picture.fx().glow().scale(2f).lifetime(MIRAGE_TICKS).tag(MIRAGE)
                .key(0, ModelFx.pose().frame(picture.frames() - 1)), spot.add(0, 1.2, 0), player.getYRot(), 0f, 0f);
        Spells.sound(sl, spot, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 1.2f);
        return AbilityWheel.Result.DONE;
    }

    /** Where this creature sees what it wants as a mirage, or null. */
    static Vec3 mirageFor(LivingEntity one, Desire desire, ServerLevel sl) {
        if (MIRAGES.isEmpty()) return null;
        MIRAGES.removeIf(mirage -> mirage.until < sl.getGameTime());
        for (Mirage mirage : MIRAGES) if (mirage.desire == desire && mirage.seen.contains(one.getUUID())) return mirage.at;
        return null;
    }

    /** It got there: the flower closes over it. */
    static boolean closes(LivingEntity one, Desire desire, ServerLevel sl, Vec3 at) {
        for (Mirage mirage : MIRAGES) {
            if (mirage.desire != desire || mirage.at != at || !mirage.seen.remove(one.getUUID())) continue;
            PatriarchFx.at(sl, "mirage_flower", at, 0f, 60);
            Statue.hold(one, "patriarch_flower", 60, 0f);
            if (sl.getEntity(mirage.by) instanceof LivingEntity caster) Spells.strike(caster, one, 12f);
            Spells.sound(sl, at, SoundEvents.BIG_DRIPLEAF_TILT_DOWN, 1.5f, 0.5f);
            return true;
        }
        return false;
    }

    static AbilityWheel.Result dreamVisit(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        if (target == null || !helpless(target)) return Patriarch.refuse(player, "Look at somebody who sleeps, is held or is Lost.");
        DREAMERS.put(player.getUUID(), target);
        Patriarch.DREAM_KEY.open(player);
        return AbilityWheel.Result.FREE;
    }

    static AbilityWheel.Result dream(ServerPlayer player, ServerLevel sl, String dream) {
        LivingEntity target = DREAMERS.get(player.getUUID());
        if (target == null || !target.isAlive() || target.level() != sl || player.distanceToSqr(target) > 40 * 40)
            return Patriarch.refuse(player, "The dream has slipped away.");
        DREAMERS.remove(player.getUUID());
        switch (dream) {
            case "true" -> {
                int ticks = Spells.isBoss(target) ? 40 : target instanceof Player ? 60 : Math.max(200, Slumber.ticksLeft(target) + 200);
                Statue.releaseAll(target);
                KEPT_ASLEEP.remove(target.getUUID());
                if (!Slumber.put(target, ticks, Slumber.Kind.SLEEP)) return Patriarch.refuse(player, "It cannot sleep.");
                if (!(target instanceof Player) && !Spells.isBoss(target)) KEPT_ASLEEP.put(target.getUUID(), 3);
            }
            case "denied" -> {
                KEPT_ASLEEP.remove(target.getUUID());
                Slumber.wake(target);
                Craving.Want most = Craving.strongest(target);
                Desire desire = most != null ? most.desire : Desire.natureOf(target);
                Spells.strike(player, target, 20f * Patriarch.growth(player, Patriarch.FALLEN_TREE));
                Craving.add(player, target, desire, 100, Patriarch.FALLEN_TREE);
            }
            default -> {
                if (!Cue.plant(player, target)) return Patriarch.refuse(player, "You have as many Cues out as you can hold.");
                KEPT_ASLEEP.remove(target.getUUID());
                Slumber.wake(target);
                Craving.clear(target);
            }
        }
        PatriarchFx.on(sl, "dream_" + dream, target, 1.2, 40);
        Spells.sound(sl, target.position(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1f, 0.5f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result cue(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 24);
        if (target == null) target = Spells.aimAlly(player, sl, 24);
        if (target == null) return Patriarch.refuse(player, "Nobody is there to hear it.");
        if (!Cue.plant(player, target)) return Patriarch.refuse(player, "You have as many Cues out as you can hold.");
        PatriarchFx.on(sl, "cue_seed", target, 1.1, 20);
        return AbilityWheel.Result.DONE;
    }

    static void willToLive(LivingEntity caster, LivingEntity friend) {
        WILL.put(friend.getUUID(), friend.level().getGameTime() + WILL_TICKS);
        if (friend.level() instanceof ServerLevel sl) PatriarchFx.on(sl, "will_to_live", friend, 0.0, 30);
    }

    static AbilityWheel.Result willToLive(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 24);
        if (target != null) {
            if (Craving.add(player, target, Desire.SURVIVAL, 70, Patriarch.FALLEN_TREE) <= 0) return Patriarch.refuse(player, "It does not care to live.");
            PatriarchFx.on(sl, "will_to_live", target, 0.0, 30);
        } else {
            LivingEntity friend = Spells.aimAlly(player, sl, 24);
            willToLive(player, friend == null ? player : friend);
        }
        Spells.sound(sl, player.position(), SoundEvents.TOTEM_USE, 0.4f, 1.6f);
        return AbilityWheel.Result.DONE;
    }

    /** Will to Live, then Host Tree; after one has saved you, none does again for 60 seconds. */
    static boolean saves(LivingEntity one, DamageSource source) {
        long now = one.level().getGameTime();
        if (one.getPersistentData().getLongOr(SAVED, 0L) > now) return false;
        boolean saved = false;
        Long will = WILL.get(one.getUUID());
        if (will != null && will > now && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            WILL.remove(one.getUUID());
            one.setHealth(1f);
            one.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
            DeathSaves.grace(one, 60);
            if (one.level() instanceof ServerLevel sl) PatriarchFx.on(sl, "will_to_live", one, 0.0, 40);
            saved = true;
        } else if (one instanceof ServerPlayer player) {
            saved = HostTree.saves(player, source);
            if (!saved && Patriarch.isPatriarch(player, Patriarch.FATHER)) {           // Another Patriarch comes last
                DeathSaves.Check save = DeathSaves.check(player, source);
                saved = save.ok() && save.claim() && PatriarchFather.reborn(player);
                if (saved) DeathSaves.grace(player, 60);
            }
        }
        if (saved) one.getPersistentData().putLong(SAVED, now + SAVE_LOCKOUT);
        return saved;
    }

    static void forget(LivingEntity one) {
        BRANCHES.remove(one.getUUID());
        DREAMERS.remove(one.getUUID());
        KEPT_ASLEEP.remove(one.getUUID());
    }

    static void stops() {
        BRANCHES.clear();
        MIRAGES.clear();
        WILL.clear();
        DREAMERS.clear();
        KEPT_ASLEEP.clear();
    }
}
