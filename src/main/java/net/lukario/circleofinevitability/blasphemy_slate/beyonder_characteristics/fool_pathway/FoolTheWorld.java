package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.History;
import net.lukario.circleofinevitability.combat.LateImage;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.OwnTime;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Blind Stupidity, Fool Time, Fool History and Fool Fate: Sequence 0. Time, history and fate do not fall for the same trick twice in a row. */
final class FoolTheWorld {

    static final int REST = 600, TIME = 120, BEHIND = 40, HISTORY = 10, FATE = 600, BLIND_REACH = 96;
    static final double FATE_REACH = 48;

    private static final Map<String, Until> RESTS = Map.of("time", new Until(), "history", new Until(), "fate", new Until());
    private static final Until IN_TIME = new Until();

    static { OwnTime.add(FoolTheWorld::ownTime); }

    private FoolTheWorld() {}

    static void init() {}

    static @Nullable String waits(ServerPlayer player, String what) {
        Until rest = RESTS.get(what);
        return rest.is(player) ? Character.toUpperCase(what.charAt(0)) + what.substring(1) + " does not fall for it twice in a row: " + (rest.left(player) / 20 + 1) + " s" : null;
    }

    private static void rests(ServerPlayer player, String what, int ticks) { RESTS.get(what).set(player, ticks + REST); }

    /** What they fooled for the last ritual lasts half as long again. */
    private static int lasts(LivingEntity you, String what, int ticks) { return FoolDeeds.chose(you, what) ? ticks * 3 / 2 : ticks; }

    static AbilityWheel.Result blind(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> seen = Spells.enemiesInSight(player, sl, BLIND_REACH, 180);
        seen.removeIf(one -> FoolPathway.onlyLivesHere(player, one));
        FoolingFx.blindStupidity(Eyes.all(sl), player, seen);
        Later.run(sl, FoolingFx.BLIND, () -> { for (LivingEntity one : seen) if (one.isAlive() && player.isAlive()) FiveEyes.shutAll(player, one); });
        return AbilityWheel.Result.DONE;
    }

    // ---------- time ----------

    /** Where time stands still you walk on. */
    static boolean ownTime(LivingEntity who) { return IN_TIME.is(who); }

    /** What your enemies do lands where you stood two seconds ago (combat/LateImage), and what you begin is finished at once (FoolEvents). */
    static AbilityWheel.Result time(ServerPlayer player, ServerLevel sl) {
        int ticks = lasts(player, "time", TIME);
        FoolingFx.foolTime(Eyes.all(sl), player, ticks, FoolPathway.tag("time", player));
        IN_TIME.set(player, ticks);
        LateImage.show(player, BEHIND, ticks);
        rests(player, "time", ticks);
        return AbilityWheel.Result.DONE;
    }

    // ---------- history ----------

    /** You and the you of ten seconds ago change places. */
    static AbilityWheel.Result history(ServerPlayer player, ServerLevel sl) {
        Rewind.Moment then = Rewind.moment(player, HISTORY);
        History.Moment place = History.asFarAs(player, History.KEEP_TICKS);
        if (then == null && place == null) return FoolPathway.refuse(player, "There is no you of ten seconds ago yet");
        if (OneWay.stops(player, null)) return AbilityWheel.Result.REFUSED;
        FoolingFx.foolHistory(Eyes.all(sl), player);
        rests(player, "history", 0);
        Later.run(sl, FoolingFx.HISTORY_CHANGES, () -> {
            if (!player.isAlive()) return;
            Vec3 was = player.position();
            float yaw = player.getYRot();
            Lies.Lie image = Images.stands(player, sl, was, yaw, "history", 1, lasts(player, "history", 200), Math.max(1, player.getHealth()), false, null);
            Root.remove(player);
            Cleansing.cleanseStatuses(player);
            Spells.cleanse(player);
            Misfortune.clear(player);
            Enclosure.closeNear(sl, was, 64, who -> Spells.isEnemy(player, who));
            float health = player.getHealth();
            if (then != null) Rewind.put(player, then);
            player.setHealth(Math.max(health, player.getHealth()));                                      // the better of the two is yours
            if (place != null && place.dimension() == sl.dimension()) Teleport.of(player).ignoringTeleportRoots().fallGuard(100).go(sl, place.position());
            if (image != null) {
                image.sound().onEnd(one -> Images.gone(one.body)).put();
                image.trueForAll();                                                                       // it happened to the other one
            }
        });
        return AbilityWheel.Result.DONE;
    }

    // ---------- fate ----------

    /** Whatever would happen to you happens to them. */
    static AbilityWheel.Result fate(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, FATE_REACH);
        if (target == null) return FoolPathway.refuse(player, "Look at an enemy");
        fated(player, sl, target);
        rests(player, "fate", lasts(player, "fate", FATE));
        return AbilityWheel.Result.DONE;
    }

    static void fated(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int ticks = lasts(you, "fate", FATE);
        FoolingFx.foolFate(Eyes.all(sl), you, target, ticks, FoolPathway.tag("fate", target));
        DamageLink.redirectWhen(you, target, 1, ticks, () -> {
            FoolingFx.fateStrikes(Eyes.all(sl), you, target);
            return true;
        });
        Later.repeat(sl, 10, ticks, tick -> {                                                             // what clings to you, too
            if (!you.isAlive() || !target.isAlive() || target.level() != you.level()) return false;
            for (MobEffectInstance bad : List.copyOf(Spells.harmfulEffects(you))) {
                target.addEffect(new MobEffectInstance(bad), you);
                you.removeEffect(bad.getEffect());
            }
            if (you.isOnFire()) {
                target.igniteForTicks(you.getRemainingFireTicks());
                you.clearFire();
            }
            return true;
        });
    }

    static void forget(UUID who) { IN_TIME.end(who); }

    static void stops() {
        IN_TIME.clear();
        RESTS.values().forEach(Until::clear);
    }
}
