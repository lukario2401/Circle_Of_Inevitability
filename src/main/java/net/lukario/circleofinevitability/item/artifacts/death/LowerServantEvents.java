package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.LowerServantLent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The rules the Death servant's Sequence 9 to 5 abilities leave behind them (ServantAbilitiesLower).
 * Zombie Disguise: while the guise holds on the servant or its owner, the undead and spirits do not take them as a
 * target, unless that one struck them first (the Death Pathway's own rule for the guise).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LowerServantEvents {

    private LowerServantEvents() {}

    @SubscribeEvent
    public static boolean onLowerServantTarget(LivingChangeTargetEvent event) {
        LivingEntity hunted = event.getNewTarget();
        LivingEntity mob = event.getEntity();
        if (hunted == null || mob.level().isClientSide()) return false;
        if (!LowerServantLent.isGuised(hunted) || !LowerServantLent.isDead(mob)) return false;
        return mob.getLastHurtByMob() != hunted;                                // cancelled: the dead leave their own alone
    }
}
