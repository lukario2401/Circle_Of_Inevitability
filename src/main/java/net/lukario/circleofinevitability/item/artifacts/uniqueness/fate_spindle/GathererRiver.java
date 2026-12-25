package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement;
import net.lukario.circleofinevitability.combat.Deeds;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.status.FateThreads;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/**
 * The Gatherer's gift (part 4): while she leads, a small River of Fate runs round the bearer and goes where they go. Foes in
 * it give up a thread every 2 seconds and drift toward where the bearer looks; the bearer and their friends heal.
 *
 * It is the pathway's River of Fate (EternalEdictJudgement) made small: the same current, without its saves from death.
 * While the great river of a Goddess runs, hers lies still, so nobody is carried or healed twice. Something that ends the
 * fields of others (a Quell) ends it too; it rises again within a second or two, as long as she leads.
 *
 * Its strength is Turning.gift: threads come sooner, the drift is stronger and more is healed with each round. A whole herd
 * gives up its threads in the same beat: all of them are taken, only the first few are shown and heard.
 * Her work, threads gathered, is counted here for every thread of a foe, whatever gathered it (a FateThreads listener). From
 * a foe the bearer already holds in full the river can take no more; what runs over counts as work too, or one lone
 * foe would keep her leading forever.
 */
final class GathererRiver {

    static final String RIVER = "fate_spindle_river";
    private static final int BEAT = 5, LASTS = 12000;
    /** So many threads are seen running to the bearer in one beat, however many are taken. */
    private static final int SHOWN = 8;

    private GathererRiver() {}

    /** Once, from SpindleWiring. */
    static void connect() {
        FateThreads.addListener((holder, foe, before, now) -> {
            if (now > before && holder instanceof ServerPlayer player && Turning.isWork(player, foe))
                Turning.worked(player, Turning.Lady.GATHERER, now - before);
        });
        Turning.onTurn((player, before, now, round) -> {
            if (now == Turning.Lady.GATHERER) rises(player);
            else Zone.close(player, RIVER);
        });
        Turning.onGone(player -> Zone.close(player, RIVER));
    }

    /** Whether it runs round them now. */
    static boolean runs(ServerPlayer player) {
        return Zone.isOpen(player, RIVER);
    }

    /** It rises again when something ended it, and lies still while the great river runs or the bearer is out of the world (Eternal Life). */
    static void second(ServerPlayer player) {
        if (!Turning.leads(player, Turning.Lady.GATHERER) || EternalEdictJudgement.greatRiverRuns(player) || EternalLife.isAway(player)) Zone.close(player, RIVER);
        else if (!runs(player)) rises(player);
    }

    private static void rises(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl) || EternalEdictJudgement.greatRiverRuns(player) || EternalLife.isAway(player)) return;
        double radius = SpindleTuning.RIVER_RADIUS;
        int[] shown = {0};                                                  // in this beat
        FateSpindleFx.river(player, radius);
        Zone.around(player, radius).height(SpindleTuning.RIVER_HIGH).depth(SpindleTuning.RIVER_DEEP).lasts(LASTS).every(BEAT)
                .affects(one -> one.isAlive() && !one.isSpectator() && !(one instanceof ArmorStand))
                .onInside((one, ticks) -> carries(player, one, ticks, shown))
                .onPulse(left -> {
                    shown[0] = 0;
                    FateSpindleFx.riverFlow(player, Spells.flatLook(player));
                    if (left % 20 == 0) heals(player, player);
                })
                .onEnd(() -> FateSpindleFx.riverEnds(player))
                .open(player, sl, RIVER);
    }

    /** One beat for one in it. */
    private static void carries(ServerPlayer player, LivingEntity one, int ticks, int[] shown) {
        if (!Turning.leads(player, Turning.Lady.GATHERER) || EternalLife.isAway(player)) return;    // the spindle left them, or death did, and no second has gone by since
        if (SpindleFoes.isFoe(player, one)) {
            drifts(player, one);
            if (ticks > 0 && ticks % gathersEvery(player) == 0) takes(player, one, shown[0]++ < SHOWN);
        } else if (ticks % 20 == 0 && Spells.isFriend(player, one)) heals(player, one);
    }

    /** Every 2 seconds, sooner with each round, never more often than once a second. A whole number of beats. */
    static int gathersEvery(ServerPlayer player) {
        int beats = Math.round(SpindleTuning.RIVER_GATHER_TICKS / Math.max(.1f, Turning.gift(player)) / BEAT);
        return Math.max(SpindleTuning.RIVER_GATHER_LEAST / BEAT, beats) * BEAT;
    }

    private static void takes(ServerPlayer player, LivingEntity foe, boolean seen) {
        boolean full = FateThreads.count(player, foe) >= FateThreads.cap(player);
        int now = seen ? SpindleThreads.gather(player, foe, 1) : FateThreads.gather(player, foe, 1);
        if (now == 0) return;                                               // no fate to take hold of
        if (seen) FateSpindleFx.riverTakes(player, foe);
        if (full) Turning.worked(player, Turning.Lady.GATHERER, 1);         // nothing more fits into the hold: it runs over
    }

    /** Toward where the bearer looks; the strong stand firmer. */
    private static void drifts(ServerPlayer player, LivingEntity foe) {
        double strength = Spells.isBoss(foe) ? SpindleTuning.RIVER_DRIFT_BOSS : SpindleTuning.RIVER_DRIFT;
        double gift = Math.min(SpindleTuning.RIVER_DRIFT_MOST, Turning.gift(player));
        Vec3 flow = Spells.flatLook(player);
        EternalEdictJudgement.current(foe, flow, strength * gift * Math.min(1, SequenceGap.scale(SequenceGap.of(player, foe))));
    }

    private static void heals(ServerPlayer player, LivingEntity one) {
        if (!one.isAlive() || one.getHealth() >= one.getMaxHealth() || one != player && Support.blocked(player, one)) return;
        Deeds.quietly(() -> {                                               // the river does it, not they: no law of theirs hears it
            if (Healing.apply(player, one, SpindleTuning.RIVER_HEALS * Turning.gift(player)) > 0) FateSpindleFx.riverHeals(player, one);
        });
    }
}
