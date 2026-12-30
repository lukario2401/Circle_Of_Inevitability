package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Pull into a Dream: somebody dragged in by a Nightmare is not asleep, they are in a dream, and they do not notice. */
final class Dreaming {

    static final int DREAMS = 120, SLOWLY = 300, SLOW = 100, EVERY = 2;
    static final double TOGETHER = 4, ALL = 8;
    static final float BENEATH = 40;
    /** Who pulls at the moment. */
    private static final Set<UUID> PULLING = new HashSet<>();

    private Dreaming() {}

    static String tag(LivingEntity who) { return DarknessPathway.tag("dream", who); }

    static double reach(LivingEntity you) { return DarknessGrowth.PULL.at(DarknessPathway.sequenceOf(you)); }

    /** How far somebody can be looked at: at Sequence 0 the reach has no end, but eyes have. */
    private static double sees(double reach) { return Math.min(reach, 256); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (PULLING.contains(player.getUUID())) return AbilityWheel.Result.REFUSED;
        int sequence = DarknessPathway.sequenceOf(player);
        double fast = sees(reach(player)), slowly = sees(DarknessGrowth.PULL_SLOWLY.at(sequence));
        LivingEntity target = Spells.aimEnemy(player, sl, fast);
        boolean slow = false;
        if (target == null) {
            target = Spells.aimEnemy(player, sl, slowly);
            if (target != null && BlackCrescent.hasNoticed(target, player)) return DarknessPathway.refuse(player, "It has noticed you. From so far away only somebody who does not know of you can be sung to sleep.");
            slow = target != null;
        }
        if (target == null && sequence == 0) return calls(player);
        if (target == null) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) fast + " blocks.");
        if (Sleepers.isAsleep(target)) return DarknessPathway.refuse(player, "It dreams already.");
        pulls(player, sl, target, slow);
        return AbilityWheel.Result.DONE;
    }

    /** At Sequence 0 nobody you have ever met is far away. */
    private static AbilityWheel.Result calls(ServerPlayer player) {
        List<ServerPlayer> met = new ArrayList<>();
        CompoundTag known = Kept.of(player).getCompoundOrEmpty("darkness_met");
        for (ServerPlayer one : player.level().getServer().getPlayerList().getPlayers()) if (one != player && known.contains(one.getStringUUID())) met.add(one);
        if (met.isEmpty()) return DarknessPathway.refuse(player, "Look at somebody, or meet somebody first.");
        AbilityList list = AbilityList.create("darkness_met").title("Who shall dream?").hint("Everybody you have ever met");
        for (ServerPlayer one : met) list.row(DarknessPathway.icon("pull_into_a_dream"), one.getName().getString(), "");
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || !met.get(picks.getFirst()).isAlive() || !Spells.isEnemy(you, met.get(picks.getFirst()))) return;
            LivingEntity one = met.get(picks.getFirst());
            if (!Spells.paySpirituality(you, DarknessPathway.price(you, "pull_into_a_dream", 220))) return;
            falls(you, List.of(one), DREAMS);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    /** Whom you have met, for that day. */
    static void meets(ServerPlayer you, ServerLevel sl) {
        for (ServerPlayer one : sl.players()) {
            if (one == you || one.distanceTo(you) > 32) continue;
            CompoundTag known = Kept.of(you).getCompoundOrEmpty("darkness_met");
            known.putBoolean(one.getStringUUID(), true);
            Kept.of(you).put("darkness_met", known);
        }
    }

    static void pulls(LivingEntity you, ServerLevel sl, LivingEntity target, boolean slow) {
        int takes = slow ? SLOW : DreamsFx.PULLS;
        PULLING.add(you.getUUID());
        boolean still = DarknessPathway.sequenceOf(you) > 5;
        double reach = sees(slow ? DarknessGrowth.PULL_SLOWLY.at(DarknessPathway.sequenceOf(you)) : reach(you)) + 4;
        int[] away = {0};
        Later.repeat(sl, EVERY, takes + 1, tick -> {
            if (!you.isAlive() || !target.isAlive() || target.level() != you.level() || you.level() != sl) return false;
            if (you instanceof ServerPlayer player) away[0] = Spells.aimEnemy(player, sl, reach) == target ? 0 : away[0] + 1;
            if (away[0] > 3 || slow && BlackCrescent.hasNoticed(target, you)) {
                Spells.tell(you, net.minecraft.network.chat.Component.literal(away[0] > 3 ? "You looked away." : "It has noticed you."));
                return false;
            }
            if (still) Root.applyOwned(you, "darkness_pulls", EVERY + 2, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
            if (tick % 4 == 0) DreamsFx.pulls(Eyes.all(sl), you, target);
            if (tick < takes) return true;
            falls(you, together(you, sl, target), slow ? SLOWLY : DREAMS);
            return false;
        }, () -> PULLING.remove(you.getUUID()));
    }

    /** From Sequence 6 on three who stand together, from 4 on eight, all in the same dream. */
    private static List<LivingEntity> together(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = DarknessPathway.sequenceOf(you), most = sequence <= 4 ? 8 : sequence <= 6 ? 3 : 1;
        List<LivingEntity> all = new ArrayList<>(List.of(target));
        if (most > 1) for (LivingEntity one : Spells.enemiesAround(you, sl, target.position(), sequence <= 4 ? ALL : TOGETHER)) if (all.size() < most && one != target && !Sleepers.isAsleep(one)) all.add(one);
        return all;
    }

    /** They dream now. How many of them. */
    static int falls(LivingEntity you, List<LivingEntity> all, int ticks) {
        int sequence = DarknessPathway.sequenceOf(you);
        List<LivingEntity> fell = new ArrayList<>();
        for (LivingEntity one : all) {
            if (!Tide.canGoUnder(one)) continue;
            int time = DarknessPathway.hold(you, one, "dream", 7, ticks);
            if (sequence > 0 && SequenceGap.of(one, you) >= 2) time /= 2;                                        // beings above you: until you are one yourself
            if (time == 0) continue;
            Sleepers.Sleep sleep = Sleepers.put(you, one, time, false);
            if (sleep == null) continue;
            fell.add(one);
            Eyes eyes = sequence <= 4 && you instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all((ServerLevel) one.level());      // not even a Soul Assurer notices it
            DreamsFx.fallsAsleep(eyes, one, time, tag(one));
            if (one instanceof ServerPlayer player) DarknessHud.dreams(player, time);
            sleep.locked = sequence <= 2;
            if (sequence <= 3) {
                sleep.onWake.add(() -> Moods.horror(you, one, 60));
                if (SequenceGap.of(you, one) >= 2) BlackHair.quietly(() -> DarknessPathway.strike(you, one, BENEATH, DarknessPathway.How.TRUE));
            }
            if (sequence <= 1 && one.isAlive()) Misfortune.add(one, you, 3, Misfortune.MAX_LEVEL, 600);
        }
        for (LivingEntity one : fell) if (Sleepers.of(one) instanceof Sleepers.Sleep sleep) sleep.with = List.copyOf(fell);
        if (fell.isEmpty()) Spells.tell(you, net.minecraft.network.chat.Component.literal("The dream slips off. It has only just woken from one, or it never sleeps."));
        return fell.size();
    }

    static void stops() { PULLING.clear(); }
}
