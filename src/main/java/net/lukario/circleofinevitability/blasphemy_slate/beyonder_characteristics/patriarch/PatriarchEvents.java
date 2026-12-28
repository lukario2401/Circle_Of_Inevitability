package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Everything of the Patriarch Pathway that listens to the world. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class PatriarchEvents {

    private static final Map<UUID, Integer> BEFORE_EATING = new HashMap<>();

    private PatriarchEvents() {}

    @SubscribeEvent
    public static void onPatriarchServerTick(TickEvent.ServerTickEvent.Post event) {
        Bait.tick();
        Craving.tick();
        if (event.server().getTickCount() % 20 == 0) Scent.second();
    }

    @SubscribeEvent
    public static void onPatriarchPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        if (player.tickCount % 20 == 0) OwnDesire.check(player);
        if (PatriarchScrooge.holdsTight(player)) net.lukario.circleofinevitability.status.Disarm.lift(player);
        if (!Patriarch.isPatriarch(player, Patriarch.SCROOGE)) return;
        OwnDesire.tick(player, sl);
        if (player.tickCount % 20 == 0) OwnDesire.second(player, sl);
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onPatriarchAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        // Lost or busy giving in: it does nothing but go after what it wants
        if (event.getSource().getEntity() instanceof LivingEntity attacker && event.getSource().getDirectEntity() == attacker
                && Craving.isHelpless(attacker) && !Spells.isSpellHit(victim)) return true;
        // Wide awake: one blow in ten misses
        return victim instanceof ServerPlayer player && event.getSource().getEntity() instanceof LivingEntity
                && Patriarch.isPatriarch(player, Patriarch.HEDONIST) && player.getRandom().nextFloat() < 0.1f;
    }

    @SubscribeEvent
    public static void onPatriarchHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            Craving.Want smitten = Craving.want(attacker, Desire.INFATUATION);
            if (smitten != null && smitten.amount >= Craving.PULL && victim.getUUID().equals(smitten.by)) event.setAmount(event.getAmount() * 0.5f);
            Craving.Want wanting = Craving.strongest(attacker);
            if (wanting != null && wanting.amount >= Craving.WANTING && victim.getUUID().equals(wanting.by)) event.setAmount(event.getAmount() * 0.9f);
        }
        if (PatriarchScrooge.holdsTight(victim)) event.setAmount(event.getAmount() * 0.6f);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPatriarchDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!victim.level().isClientSide() && event.getAmount() >= victim.getMaxHealth() / 5) Craving.halve(victim);
    }

    @SubscribeEvent
    public static boolean onPatriarchTarget(LivingChangeTargetEvent event) {
        LivingEntity one = event.getEntity();
        LivingEntity wanted = event.getNewTarget();
        if (wanted == null || one.level().isClientSide()) return false;
        if (Craving.isHelpless(one)) return true;
        // Perfume: monsters notice you only from close by
        Long perfumed = Scent.PERFUMED.get(wanted.getUUID());
        return perfumed != null && perfumed > one.level().getGameTime() && one.getLastHurtByMob() != wanted && one.distanceToSqr(wanted) > 36;
    }

    @SubscribeEvent
    public static boolean onPatriarchKnockback(LivingKnockBackEvent event) {
        return !event.getEntity().level().isClientSide() && PatriarchScrooge.holdsTight(event.getEntity());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPatriarchDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel sl) || event.getSource() == null) return;
        Craving.clear(dead);
        if (!(dead instanceof Player)) Debts.dies(dead, sl);
    }

    /** What a player drops on dying is lost to them. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPatriarchDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl) || !Patriarch.isPatriarch(player, Patriarch.SCROOGE)) return;
        event.getDrops().forEach(item -> Debts.lost(player.getUUID(), item.getUUID(), item.getItem(), sl));
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPatriarchToss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl) || !Patriarch.isPatriarch(player, Patriarch.SCROOGE)) return;
        Debts.lost(player.getUUID(), event.getEntity().getUUID(), event.getEntity().getItem(), sl);
        // Restless with Greed: you cannot let go of anything
        if (sequence(player) == Patriarch.SCROOGE && player.getRandom().nextFloat() < OwnDesire.restless(player)
                && player.getInventory().add(event.getEntity().getItem().copy())) {
            event.getEntity().getItem().setCount(0);
            event.getEntity().discard();
        }
    }

    private static int sequence(Player player) {
        return net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.getSequence(player);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPatriarchPickup(EntityItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Debts.pickedUp(event.getItem().getUUID(), player.getUUID());
        OwnDesire.feed(player, Patriarch.SCROOGE, 1);
    }

    @SubscribeEvent
    public static void onPatriarchEatStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().has(DataComponents.FOOD))
            BEFORE_EATING.put(player.getUUID(), player.getFoodData().getFoodLevel());
    }

    @SubscribeEvent
    public static void onPatriarchEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        FoodProperties food = event.getItem().get(DataComponents.FOOD);
        Integer before = BEFORE_EATING.remove(player.getUUID());
        if (food == null) return;
        if (food.nutrition() >= 6) OwnDesire.feed(player, Patriarch.HEDONIST, 15);
        if (before != null && before + food.nutrition() > 20 && Patriarch.isPatriarch(player, Patriarch.SCROOGE))
            OwnDesire.overflow(player, before + food.nutrition() - 20);
    }

    @SubscribeEvent
    public static void onPatriarchWake(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isSleepingLongEnough()) return;
        OwnDesire.slept(player);
        OwnDesire.feed(player, Patriarch.HEDONIST, 30);
    }

    @SubscribeEvent
    public static void onPatriarchTrade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) OwnDesire.feed(player, Patriarch.SCROOGE, 15);
    }

    /** Sweet Talk makes a villager ask a tenth less, Restless Greed makes every trader ask more. Special prices go when the screen shuts. */
    @SubscribeEvent
    public static void onPatriarchTrading(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getContainer() instanceof MerchantMenu menu)) return;
        float restless = sequence(player) == Patriarch.SCROOGE ? OwnDesire.restless(player) : 0;
        for (Villager villager : player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(8), one -> one.getTradingPlayer() == player)) {
            boolean sweet = villager.getPersistentData().getLongOr(PatriarchHedonist.SWEET, 0L) > ((ServerLevel) villager.level()).getOverworldClockTime();
            double share = (sweet ? -0.1 : 0) + (Patriarch.isPatriarch(player, Patriarch.CUPID) ? -0.33 : 0) + (PatriarchActor.playing(player, "merchant") ? -0.2 : 0) + 0.2 * restless;
            if (share == 0) continue;
            for (MerchantOffer offer : villager.getOffers())
                offer.addToSpecialPriceDiff((int) (Math.signum(share) * Math.max(1, Math.round(offer.getBaseCostA().getCount() * Math.abs(share)))));
            player.sendMerchantOffers(menu.containerId, villager.getOffers(), villager.getVillagerData().level(), villager.getVillagerXp(), villager.showProgressBar(), villager.canRestock());
        }
    }

    @SubscribeEvent
    public static void onPatriarchLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Craving.clear(event.getEntity());
        PatriarchScrooge.FIST.remove(event.getEntity().getUUID());
        Scent.PERFUMED.remove(event.getEntity().getUUID());
        BEFORE_EATING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPatriarchServerStops(ServerStoppingEvent event) {
        Bait.stops();
        Craving.stops();
        Debts.stops();
        PatriarchScrooge.FIST.clear();
        Scent.PERFUMED.clear();
        Scent.TRUTHFUL.clear();
        BEFORE_EATING.clear();
    }
}
