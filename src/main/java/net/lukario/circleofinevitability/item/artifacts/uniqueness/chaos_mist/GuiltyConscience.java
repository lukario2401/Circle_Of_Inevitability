package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Guilty Conscience (round 2 part B, the Accusation aspect). Guilt weighs on the guilty:
 *
 *  - They heal less: every stack of guilt toward a holder cuts their healing by CONSCIENCE_HEAL_CUT_PER_STACK (25%) x the
 *    Sequence gap's scale x power, CONSCIENCE_HEAL_CUT_MAX (75%) at most. Of all the holders it is guilty toward, the
 *    heaviest cut counts.
 *  - At full guilt it drags its feet: within CONSCIENCE_RANGE (16 blocks) of the holder it is slowed (Slowness I,
 *    Slowness II when the gap's scale is CONSCIENCE_SLOW_II_SCALE or more), kept up a second at a time. A target that
 *    resists the gap feels nothing.
 *
 *   GuiltyConscience.healCut(target)        // the share of its healing taken now (0..CONSCIENCE_HEAL_CUT_MAX)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class GuiltyConscience implements UniquenessBoon {

    public static final GuiltyConscience BOON = new GuiltyConscience();

    private GuiltyConscience() {}

    @Override
    public Component describe() {
        return Component.literal("Guilty Conscience: the guilty heal " + WhiteMistBoon.percent(ChaosMistTuning.CONSCIENCE_HEAL_CUT_PER_STACK)
                + " less per stack, and at full guilt they drag their feet near you. Higher Sequences feel it less.");
    }

    /** The share of its healing that guilt takes now. */
    public static double healCut(LivingEntity target) {
        if (target == null || !Guilt.isGuilty(target) || !(target.level() instanceof ServerLevel sl)) return 0;
        double best = 0;
        for (UUID id : Guilt.accusers(target)) {
            ServerPlayer player = sl.getServer().getPlayerList().getPlayer(id);
            if (player == null || player.level() != sl || !MistOdds.holds(player)) continue;
            double cut = ChaosMistTuning.CONSCIENCE_HEAL_CUT_PER_STACK * Guilt.stacks(target, id)
                    * MistOdds.scale(player, target) * MistOdds.power(player);
            best = Math.max(best, cut);
        }
        return Math.clamp(best, 0, Math.clamp(ChaosMistTuning.CONSCIENCE_HEAL_CUT_MAX, 0, 1));
    }

    @SubscribeEvent
    public static void onChaosMistConscienceHeal(LivingHealEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || event.getAmount() <= 0 || !Guilt.isGuilty(e)) return;
        double cut = healCut(e);
        if (cut > 0) event.setAmount((float) (event.getAmount() * (1 - cut)));
    }

    /** Once a second: the fully guilty near the holder drag their feet. */
    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        if (!(player.level() instanceof ServerLevel sl) || !MistOdds.holds(player)) return;
        for (LivingEntity e : Guilt.guiltyAround(player, sl, player.position(), ChaosMistTuning.CONSCIENCE_RANGE)) {
            if (Guilt.stacks(e, player) < Math.max(1, ChaosMistTuning.CONSCIENCE_SLOW_AT)) break;   // most guilty first
            double scale = MistOdds.scale(player, e) * MistOdds.power(player);
            if (scale <= 0) continue;
            int amp = scale >= ChaosMistTuning.CONSCIENCE_SLOW_II_SCALE ? 1 : 0;
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, amp, false, true));
        }
    }
}
