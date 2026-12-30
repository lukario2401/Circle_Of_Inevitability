package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Walk in Dreams: your soul leaves the body (combat/Elsewhere with roams), flies through walls and is seen by nobody but other Nightmares. Everything you
 * cast begins at your soul. The key brings you back, and so does the first blow on your body.
 */
final class DreamWalk {

    static final int LONGEST = 72000, EACH_SECOND = 45, FALSE = 100, HORROR = 40;
    static final double SEES = 64, PASSES = 4, FIGHTS = 4, GUARDS = 6;
    static final float GUARD = 5;
    private static final Map<UUID, Long> SAVED = new HashMap<>();
    private static final int REST = 6000;

    private DreamWalk() {}

    static void init() {}

    static boolean walks(ServerPlayer player) { return Elsewhere.isAway(player); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        if (walks(player)) {
            if (sequence > 4) Elsewhere.back(player);
            else AbilityList.create("darkness_walk").title("Where do you wake up?").row(DarknessPathway.icon("walk_in_dreams"), "Where your body is", "").row(DarknessPathway.icon("walk_in_dreams"), "Here", "")
                    .onPick((you, picks) -> {
                        if (picks.isEmpty() || !walks(you)) return;
                        if (picks.getFirst() != 1) Elsewhere.back(you);
                        else if (!Elsewhere.wakeHere(you)) you.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Your body has no room here."));
                    }).open(player);
            return AbilityWheel.Result.FREE;
        }
        String tag = DarknessPathway.tag("soul", player);
        Vec3 stood = player.position(), at = stood, over = at.subtract(Vec3.directionFromRotation(0, player.getYRot()).scale(1.8)).add(0, 1.3, 0);
        if (sl.noCollision(player, player.getBoundingBox().move(over.subtract(at)))) at = over;                         // it rises out of the body and sees it lie there
        Elsewhere walk = Elsewhere.look(player, sl, at).roams(DarknessGrowth.SOUL.at(sequence)).lasts(LONGEST).endsOn(one -> one.tickCount % 20 == 0 && !Spells.paySpirituality(one, EACH_SECOND))
                .onBack(() -> {
                    DreamsFx.soulReturns(Eyes.all(sl), player, tag);
                    if (sequence > 5) for (int i = 0; i < 3; i++) Later.run(sl, 10 + i * (FALSE / 3), () -> { if (!player.isRemoved()) DreamsFx.notThere(player); });
                })
                .survives(one -> {                                                                                      // your body died: out of the dark beside it, once
                    if (sequence > 1 || SAVED.getOrDefault(one.getUUID(), 0L) > sl.getGameTime()) return false;
                    SAVED.put(one.getUUID(), sl.getGameTime() + REST);
                    return true;
                });
        if (sequence > 0) walk.lies().wakesWhenStruck().body(kit -> kit.onBeat(body -> guards(player, body, stood)));
        else walk.body(kit -> kit.onBeat(body -> fights(player, body)));                                                 // your body goes on fighting while you walk
        if (!walk.go()) return DarknessPathway.refuse(player, "You cannot leave your body here.");
        if (Elsewhere.body(player) instanceof LivingEntity body) {
            DreamsFx.soulLeaves(sequence <= 2 ? Eyes.only(player) : Eyes.all(sl), body, 1200, tag);
            if (sequence <= 2 && sequence > 0) {                                                                         // nobody finds or sees it
                Concealment.hide(body, LONGEST);
                body.setInvisible(true);
            }
        }
        return AbilityWheel.Result.DONE;
    }

    /** From Sequence 5 on two of your spirits stand beside your body and strike whoever comes near it. */
    private static void guards(ServerPlayer player, LivingEntity body, Vec3 at) {
        if (DarknessPathway.sequenceOf(player) > 5 || !(body.level() instanceof ServerLevel sl)) return;
        List<LivingEntity> near = Spells.enemiesAround(player, sl, at, GUARDS).stream().filter(one -> one != body).sorted(Comparator.comparingDouble(body::distanceToSqr)).limit(2).toList();
        for (int i = 0; i < 2; i++) {
            Vec3 stands = at.add(Vec3.directionFromRotation(0, body.getYRot() + (i == 0 ? 90 : -90)).scale(1.4));
            LivingEntity enemy = i < near.size() ? near.get(i) : null;
            SpiritsFx.spiritAt(DarknessPathway.sequenceOf(player) <= 2 ? Eyes.only(player) : Eyes.all(sl), stands, enemy == null ? body.getYRot() : Spells.yawOf(enemy.position().subtract(stands)), Spirits.helper(player, i), 28, DarknessPathway.tag("guard" + i, player));
            if (enemy == null) continue;
            SpiritsFx.riderStrikes(Eyes.all(sl), enemy, Spells.yawOf(enemy.position().subtract(stands)));
            Spirits.strikes(player, enemy, GUARD);
        }
    }

    private static void fights(ServerPlayer player, LivingEntity body) {
        if (!(body.level() instanceof ServerLevel sl)) return;
        LivingEntity enemy = Spells.enemiesAround(player, sl, body.position(), FIGHTS).stream().filter(one -> one != body).min(Comparator.comparingDouble(body::distanceToSqr)).orElse(null);
        if (enemy == null) return;
        Spells.faceNow(body, enemy.getEyePosition());
        body.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        DarknessPathway.strike(player, enemy, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), DarknessPathway.How.PLAIN);
    }

    /** What you see and what you do out there. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        if (!walks(player) || !DarknessPathway.isDarkness(player, 7)) return;
        if (player.tickCount % 5 == 0) {
            List<ServerPlayer> nightmares = new ArrayList<>();
            for (ServerPlayer one : sl.players()) if (one != player && DarknessPathway.isDarkness(one, 7) && one.distanceTo(player) < SEES) nightmares.add(one);
            Vec3 at = player.position().add(0, .9, 0);
            if (!nightmares.isEmpty()) DreamsFx.soul(Eyes.only(sl, nightmares), at, player.getLookAngle(), 6, DarknessPathway.tag("walker", player));
            if (Elsewhere.home(player) instanceof Vec3 home && Elsewhere.homeLevel(player) == sl) DreamsFx.soulCord(Eyes.only(player), at.subtract(player.getLookAngle()), home.add(0, .4, 0));
        }
        if (player.tickCount % 20 != 0) return;
        for (Sleepers.Sleep sleep : Sleepers.all()) if (sleep.who.level() == sl && sleep.who.distanceTo(player) < SEES)
            DreamsFx.dreamLight(Eyes.only(player), sleep.who, sleep.dreams.isEmpty() ? null : sleep.dreams.getLast(), player, 26, DarknessPathway.tag("light", sleep.who));
        if (DarknessPathway.sequenceOf(player) <= 3) for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), PASSES)) if (Sleepers.isAsleep(one)) {
            if (Sleepers.of(one) instanceof Sleepers.Sleep sleep) sleep.onWake.add(() -> Moods.horror(player, one, HORROR));
            else Moods.horror(player, one, HORROR);
        }
    }

    static void stops() { SAVED.clear(); }
}
