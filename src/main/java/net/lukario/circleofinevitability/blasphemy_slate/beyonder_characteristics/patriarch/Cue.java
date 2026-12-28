package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.*;

/**
 * Cue: "when this happens, you will want that". Both columns are lists: a new trigger is one line in WHEN (and telling Cue.happened
 * from wherever it happens), a new result one line in THEN. Any left side goes with any right side.
 */
public final class Cue {

    record When(String id, String text) {}

    record Then(String id, String text, Act act) {}

    interface Act {
        void on(LivingEntity caster, LivingEntity one, ServerLevel sl);
    }

    static final List<When> WHEN = List.of(
            new When("strikes", "you strike somebody"), new When("ability", "you use an ability"), new When("moves", "you run or jump"),
            new When("hurt", "you are hurt"), new When("consumes", "you eat, drink or heal"), new When("sees", "you see me"),
            new When("half", "you fall under half your health"));

    static final List<Then> THEN = List.of(
            new Then("desire", "any desire I know", (caster, one, sl) -> {
                Craving.Want most = Craving.strongest(one);
                Craving.add(caster, one, most != null ? most.desire : Desire.natureOf(one), 60, Patriarch.FALLEN_TREE);
            }),
            new Then("stop", "to stop", (caster, one, sl) -> Statue.hold(one, "patriarch_cue", 40, 0f)),
            new Then("let_go", "to let go of what you hold", (caster, one, sl) -> Disarm.apply(one, 60)),
            new Then("sleep", "to sleep", (caster, one, sl) -> Slumber.put(one, one instanceof Player ? 20 : 60, Slumber.Kind.SLEEP)),
            new Then("look_back", "to turn round and look behind you", (caster, one, sl) -> {
                Spells.face(one, one.getEyePosition().subtract(Spells.flatLook(one).scale(4)));
                Statue.hold(one, "patriarch_cue", 20, 0f);
            }),
            new Then("strike_next", "to strike the one next to you", (caster, one, sl) -> {
                LivingEntity next = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, one.getBoundingBox().inflate(8),
                        other -> other != one && other != caster && other.isAlive()), one);
                if (next != null) Taunt.apply(one, next, 100);
            }),
            new Then("live", "to live", (caster, one, sl) -> {
                if (Spells.isFriend(caster, one)) Healing.apply(caster, one, 10f);
                PatriarchSpirit.willToLive(caster, one);
            }));

    private static final class Planted {
        final UUID by;
        final When when;
        final Then then;
        final LivingEntity on;
        int uses = 3;
        long expires, readyAt;

        Planted(UUID by, LivingEntity on, When when, Then then) {
            this.by = by;
            this.on = on;
            this.when = when;
            this.then = then;
        }
    }

    private static final List<Planted> PLANTED = new ArrayList<>();
    private static final String PICK_WHEN = "patriarch_cue_when", PICK_THEN = "patriarch_cue_then";

    static {
        Deeds.addListener(() -> !PLANTED.isEmpty(), (who, deed, other, sl) -> {
            if (deed.equals(Deeds.STRIKES)) happened(who, "strikes", sl);
            else if (deed.equals(Deeds.ABILITY)) happened(who, "ability", sl);
            else if (deed.equals(Deeds.JUMPS) || deed.equals(Deeds.RUNS)) happened(who, "moves", sl);
            else if (deed.equals(Deeds.CONSUMES) || deed.equals(Deeds.HEALS)) happened(who, "consumes", sl);
        });
    }

    private Cue() {}

    static void init() {}

    static When when(Player player) {
        String id = player.getPersistentData().getStringOr(PICK_WHEN, "strikes");
        return WHEN.stream().filter(one -> one.id.equals(id)).findFirst().orElse(WHEN.get(0));
    }

    static Then then(Player player) {
        String id = player.getPersistentData().getStringOr(PICK_THEN, "desire");
        return THEN.stream().filter(one -> one.id.equals(id)).findFirst().orElse(THEN.get(0));
    }

    static void pickWhen(Player player, When when) { player.getPersistentData().putString(PICK_WHEN, when.id); }

    static void pickThen(Player player, Then then) { player.getPersistentData().putString(PICK_THEN, then.id); }

    static int count(LivingEntity caster) {
        return (int) PLANTED.stream().filter(one -> one.by.equals(caster.getUUID())).count();
    }

    /** Plants the picked sentence. False: they have as many out as they can. */
    static boolean plant(ServerPlayer caster, LivingEntity on) {
        if (count(caster) >= (Patriarch.sequenceOf(caster) <= 3 ? 10 : 5)) return false;
        Planted planted = new Planted(caster.getUUID(), on, when(caster), then(caster));
        planted.expires = on.level().getGameTime() + 6000;
        planted.readyAt = on.level().getGameTime() + 20;
        PLANTED.add(planted);
        Spells.tell(caster, Component.literal("Planted: when " + planted.when.text + ", you will want " + planted.then.text + "."));
        return true;
    }

    /** Let It Spread: a Cue leaps to somebody who has none from that caster. */
    static void spread(LivingEntity from, LivingEntity to) {
        for (Planted one : List.copyOf(PLANTED)) {
            if (one.on != from || PLANTED.stream().anyMatch(other -> other.on == to && other.by.equals(one.by))) continue;
            Planted copy = new Planted(one.by, to, one.when, one.then);
            copy.expires = one.expires;
            copy.readyAt = to.level().getGameTime() + 20;
            copy.uses = Math.max(1, one.uses - 1);
            PLANTED.add(copy);
        }
    }

    static void happened(LivingEntity who, String when, ServerLevel sl) {
        for (Planted one : List.copyOf(PLANTED)) {
            if (one.on != who || !one.when.id.equals(when) || one.readyAt > sl.getGameTime()) continue;
            if (!(sl.getEntity(one.by) instanceof LivingEntity caster)) continue;
            one.readyAt = sl.getGameTime() + 100;
            if (--one.uses <= 0) PLANTED.remove(one);
            PatriarchFx.on(sl, "cue_wakes", who, 1.1, 20);
            one.then.act.on(caster, who, sl);
        }
    }

    /** Once a second. */
    static void second() {
        for (Planted one : List.copyOf(PLANTED)) {
            if (one.on.isRemoved() || !one.on.isAlive() || !(one.on.level() instanceof ServerLevel sl) || sl.getGameTime() > one.expires) {
                PLANTED.remove(one);
                continue;
            }
            Deeds.watch(one.on, 25);
            if (one.when.id.equals("half") && one.on.getHealth() < one.on.getMaxHealth() / 2) happened(one.on, "half", sl);
            if (one.when.id.equals("sees") && sl.getEntity(one.by) instanceof LivingEntity caster && one.on.distanceToSqr(caster) < 24 * 24
                    && one.on.hasLineOfSight(caster) && caster.position().subtract(one.on.position()).normalize().dot(one.on.getLookAngle()) > 0.6)
                happened(one.on, "sees", sl);
        }
    }

    static void stops() { PLANTED.clear(); }
}
