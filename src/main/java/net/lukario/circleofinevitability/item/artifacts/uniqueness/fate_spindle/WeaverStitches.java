package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Weaver's gift (part 4): while she leads, the bearer's blows and shots sew. Each has a 35% chance to lay a random weave on
 * whom it hits (SpindleWeaves.random), 3 on one foe at most: one more takes the place of the oldest, so a weave
 * that waits for a night that never falls does not keep the needle still.
 *
 * One use sews one foe once (WhatHit): nine arrows of a volley are one stitch, a sweep is one for each it hits. Abilities do not
 * sew, and neither does harm that is only passed on (a web, a tangle). The stitch goes in a tick after the blow, so it never
 * answers the blow that laid it, and the dead are left alone.
 * The chance grows with Turning.gift and is smaller on someone of a stronger Sequence.
 *
 * Her work is counted here for every weave of the bearer's that comes true on a foe, whoever laid it: a stitch, a power
 * of the spindle, or the pathway's own Loom. A blessing on oneself is no work.
 * When the women leave, their stitches come out.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WeaverStitches {

    private static final PlayerMap<List<FateWeave.Weave>> SEWN = PlayerMap.untilLogout();
    /** The last uses of each bearer that tried a stitch, oldest first, and whom each has tried: two volleys may land together. */
    private static final PlayerMap<Map<Long, Set<UUID>>> TRIED = PlayerMap.untilLogout();
    private static final int USES_KEPT = 8;

    private WeaverStitches() {}

    /** Once, from SpindleWiring. */
    static void connect() {
        FateWeave.addListener((weave, moment, target) -> {
            if (moment == FateWeave.Moment.CAME_TRUE && weave.weaver() instanceof ServerPlayer player
                    && target != null && Turning.isWork(player, target))
                Turning.worked(player, Turning.Lady.WEAVER, 1);
        });
        Turning.onGone(WeaverStitches::comeOut);
    }

    /** The stitches of this bearer that still wait in this foe, oldest first. */
    static List<FateWeave.Weave> in(ServerPlayer player, LivingEntity foe) {
        List<FateWeave.Weave> all = SEWN.get(player);
        return all == null ? List.of() : all.stream().filter(weave -> !weave.isOver() && weave.targetId().equals(foe.getUUID())).toList();
    }

    private static void comeOut(ServerPlayer player) {
        TRIED.remove(player);
        List<FateWeave.Weave> all = SEWN.remove(player);
        if (all != null) List.copyOf(all).forEach(FateWeave::unpick);
    }

    /** How likely a blow of theirs sews this one. */
    static double chance(ServerPlayer player, LivingEntity foe) {
        return Math.min(SpindleTuning.SEW_CHANCE_MOST,
                SpindleTuning.SEW_CHANCE * Turning.gift(player) * Math.min(1, SequenceGap.scale(SequenceGap.of(player, foe))));
    }

    /**
     * One stitch, whatever the odds. A foe that carries all it can loses the oldest of these stitches for it. False: nothing
     * can be woven into it.
     */
    static boolean sew(ServerPlayer player, LivingEntity foe) {
        if (!FateWeave.canLay(player, foe)) return false;
        if (SpindleWeaves.sewn(player, foe) >= SpindleTuning.SEWN_MOST) {
            List<FateWeave.Weave> waiting = in(player, foe);
            if (waiting.isEmpty()) return false;
            FateWeave.unpick(waiting.getFirst());
        }
        FateWeave.Weave weave = SpindleWeaves.random(player, foe);
        if (weave == null) return false;
        List<FateWeave.Weave> all = SEWN.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
        all.removeIf(FateWeave.Weave::isOver);
        all.add(weave);
        FateSpindleFx.blowSews(player, foe);
        return true;
    }

    /** One use tries one foe once. */
    private static boolean firstOfItsUse(ServerPlayer player, LivingEntity foe, WhatHit.Use use) {
        Map<Long, Set<UUID>> uses = TRIED.computeIfAbsent(player.getUUID(), id -> new LinkedHashMap<>());
        if (!uses.containsKey(use.number()) && uses.size() >= USES_KEPT) uses.remove(uses.keySet().iterator().next());
        return uses.computeIfAbsent(use.number(), number -> new HashSet<>()).add(foe.getUUID());
    }

    /** Last: a blow that something stopped or brought down to nothing sews nothing. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onStitchHurt(LivingHurtEvent event) {
        LivingEntity foe = event.getEntity();
        if (event.getAmount() <= 0 || PassedOn.now() || !(foe.level() instanceof ServerLevel sl) || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || !Turning.leads(player, Turning.Lady.WEAVER) || !SpindleFoes.isFoe(player, foe)) return;
        WhatHit.Use use = WhatHit.by(event.getSource(), foe);
        if (use == null || use.isAbility() || !firstOfItsUse(player, foe, use) || player.getRandom().nextDouble() >= chance(player, foe)) return;
        Later.run(sl, 1, () -> {
            if (Spells.casterStillHere(player, sl) && foe.isAlive() && foe.level() == sl && Turning.leads(player) != null
                    && SpindleFoes.isFoe(player, foe)) sew(player, foe);
        });
    }
}
