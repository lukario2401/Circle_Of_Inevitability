package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * What keeps the Chaos Mist's deals (Contracts) in force between offers:
 *  - once a second, the player's deals whose term is over are kept (and pay Gray), and a hired mob that slipped its
 *    strings (its master logged out or changed worlds and came back) is taken up again for what is left of its term
 *  - a mob under a truce or a bribe cannot pick its party as a target, and its blows and shots on them do not land
 *  - a hit from the party on a mob they have a deal with breaks the deal (a Breach)
 *  - a bound mob that dies: a hired one died in its party's service (kept); any other deal is void, unless the party
 *    killed it (already broken by the hit)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ContractEvents {
    private ContractEvents() {}

    @SubscribeEvent
    public static void onChaosMistContractsTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (!(player instanceof ServerPlayer sp) || !(sp.level() instanceof ServerLevel sl)) return;
        if ((sl.getGameTime() + sp.getId()) % 20 != 0) return;
        if (Contracts.open(sp).isEmpty()) return;
        Contracts.checkTerms(sp);
        long now = sl.getGameTime();
        for (Contract contract : Contracts.open(sp)) {
            if (contract.kind() != Contract.Kind.HIRE) continue;
            if (sl.getEntity(contract.mob()) instanceof Mob mob && mob.isAlive() && !Marionette.isMarionette(mob)
                    && mob.distanceToSqr(sp) < 64 * 64)
                Marionette.controlInGroup(mob, sp, contract.ticksLeft(now) + ChaosMistTuning.HIRE_SLACK_TICKS,
                        Contracts.HIRE_GROUP, ChaosMistTuning.HIRE_CAP);
        }
    }

    /** A mob under truce or bribe will not pick its party. */
    @SubscribeEvent
    public static boolean onChaosMistContractTarget(LivingChangeTargetEvent event) {
        LivingEntity wanted = event.getNewTarget();
        if (wanted == null || event.getEntity().level().isClientSide()) return false;
        return Contracts.spares(event.getEntity(), wanted);
    }

    /** ...and its blows and shots on them do not land. */
    @SubscribeEvent
    public static boolean onChaosMistContractAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        return event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim
                && Contracts.spares(attacker, victim);
    }

    /** The party hit a mob it has a deal with: a Breach. After every other listener (the damage is landing). */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onChaosMistContractBreach(LivingDamageEvent event) {
        if (event.getAmount() <= 0 || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        UUID party = Contracts.partyOf(mob);
        if ((party != null && party.equals(player.getUUID())) || Contracts.with(player, mob) != null)
            Contracts.breach(player, mob);
    }

    @SubscribeEvent
    public static void onChaosMistContractDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        ContractStore.Bound bound = ContractStore.bound(mob);
        if (bound == null) return;
        ServerPlayer party = sl.getServer().getPlayerList().getPlayer(bound.party());
        if (party == null) return;
        Contract contract = ContractStore.find(party, bound.id());
        if (contract == null) return;
        if (contract.kind() == Contract.Kind.HIRE) Contracts.keep(party, contract);   // died in your service
        else Contracts.voidDeal(party, contract);
    }
}
