package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.miracle_invoker.MiracleInvoker;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest.RedPriestPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.ferry_man.Ferry_Man;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.frenzied_mage.FrenziedMage;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.duke_of_entropy.DukeOfEntropy;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hermit.Hermit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.paragon.Paragon;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wheel_of_fortune.WheelOfFortunePathwayPowers;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.wanderer.Wanderer;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.error.ErrorPathway;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/**
 * All melee combos, one per pathway. To give another pathway a combo, define a MeleeCombo in its
 * class and add one register(...) line below.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MeleeCombos {

    private static final Map<String, MeleeCombo> COMBOS = new HashMap<>();

    static {
        register(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.abyss.Abyss.COMBO);
        register(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.mother.Mother.COMBO);
        register(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sun.Sun.COMBO);
        register(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tyrant.Tyrant.COMBO);
        register(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.left_hand_of_decay.LeftHandOfDecay.COMBO);
        register(WheelOfFortunePathwayPowers.MELEE_COMBO);
        register(JusticiarPathway.MELEE_COMBO);
        register(MiracleInvoker.MELEE_COMBO);
        register(Wanderer.MELEE_COMBO);
        register(FrenziedMage.MELEE_COMBO);
        register(Ferry_Man.MELEE_COMBO);
        register(ErrorPathway.MELEE_COMBO);
        register(RedPriestPathway.MELEE_COMBO);
        register(DukeOfEntropy.MELEE_COMBO);
        register(Hermit.MELEE_COMBO);
        register(Paragon.MELEE_COMBO);
    }

    private MeleeCombos() {}

    public static void register(MeleeCombo combo) {
        COMBOS.put(combo.pathway(), combo);
    }

    // LOW priority: runs after anything that cancels the attack (roots, protection...) had its say
    @SubscribeEvent(priority = Priority.LOW)
    public static void onMeleeComboAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getTarget() instanceof LivingEntity target) || !target.isAlive()) return;

        MeleeCombo combo = COMBOS.get(SoulCore.getPathway(player));
        if (combo != null) combo.onHit(player, target);
    }
}
