package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** A Single Line: whatever somebody has begun breaks off. */
final class SingleLine {

    static final double REACH = 16, FAR = 24, NEXT = 8, EVERYBODY = 48;
    static final int STANDS = 20, SPENT = 120, HORROR = 40, BY_ITSELF = 400;
    static final float WRONG = 10;
    private static final Map<UUID, Long> SAID = new HashMap<>();

    private SingleLine() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (!Poems.hasVoice(player)) return DarknessPathway.refuse(player, "You have no voice.");
        int sequence = DarknessPathway.sequenceOf(player);
        double reach = sequence <= 7 ? FAR : REACH;
        LivingEntity target = Spells.aimEnemy(player, sl, reach);
        if (target == null && sequence <= 6 && Spells.aimAlly(player, sl, reach) instanceof LivingEntity friend && friend != player) {
            PoemsFx.singleLine(Eyes.all(sl), player, friend, true);
            Later.run(sl, PoemsFx.LINE_SHUTS, () -> wakes(friend));
            return AbilityWheel.Result.DONE;
        }
        List<LivingEntity> targets = new ArrayList<>();
        if (target != null) targets.add(target);
        if (sequence == 0) targets = new ArrayList<>(Spells.enemiesAround(player, sl, player.position(), EVERYBODY));
        else if (target != null && sequence <= 4) for (LivingEntity one : Spells.enemiesAround(player, sl, target.position(), NEXT)) if (targets.size() < 3 && one != target) targets.add(one);
        if (targets.isEmpty()) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) reach + " blocks" + (sequence <= 6 ? ", or at a friend." : "."));
        for (LivingEntity one : targets) says(player, sl, one);
        return AbilityWheel.Result.DONE;
    }

    /** A friend wakes from charm, sleep and fear. */
    static void wakes(LivingEntity friend) {
        Slumber.wake(friend);
        Fear.end(friend);
        Moods.ends(friend);
        Unbound.breakControl(friend);
    }

    static void says(LivingEntity you, ServerLevel sl, LivingEntity one) {
        int sequence = DarknessPathway.sequenceOf(you);
        boolean begun = Intentions.begunBy(one, sl) != null || one.isUsingItem();
        PoemsFx.singleLine(Eyes.all(sl), you, one, begun);
        Later.run(sl, PoemsFx.LINE_SHUTS, () -> {
            if (!one.isAlive() || one.level() != sl) return;
            boolean now = begun || Intentions.begunBy(one, sl) != null;
            int spent = now && sequence <= 2 ? SPENT : STANDS;
            Intentions.breakOff(one, sl, DarknessPathway.great(one) ? spent / 2 : spent);
            int ticks = DarknessPathway.hold(you, one, "line", 8, STANDS);
            if (ticks > 0) Root.applyOwned(one, "darkness_line", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK));
            if (sequence <= 3) Moods.horror(you, one, HORROR);
            if (now && sequence <= 1) DarknessPathway.strike(you, one, DarknessPathway.grown(you, 8, WRONG), DarknessPathway.How.THROUGH);
            Tide.touched(you, one);
        });
    }

    /** From Sequence 5 on it is said for you when somebody aims at you, once every 20 seconds. */
    static void second(ServerPlayer you, ServerLevel sl) {
        if (DarknessPathway.sequenceOf(you) > 5 || SAID.getOrDefault(you.getUUID(), 0L) > sl.getGameTime()) return;
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), FAR)) {
            Intentions.Intent begun = Intentions.begunBy(one, sl);
            if (begun == null || !begun.kind().isHarm() || !begun.means(you) || !one.hasLineOfSight(you)) continue;
            SAID.put(you.getUUID(), sl.getGameTime() + BY_ITSELF);
            Vec3 beside = you.position().add(Spells.rightOf(you));
            SpiritsFx.spiritAt(Eyes.all(sl), beside, you.getYRot(), Spirits.helper(you, 0), 24, DarknessPathway.tag("says", you));
            SpiritsFx.spiritSounds(Eyes.all(sl), beside, Spirits.helper(you, 0), .4f);
            says(you, sl, one);
            return;
        }
    }

    static void forget(UUID who) { SAID.remove(who); }

    static void stops() { SAID.clear(); }
}
