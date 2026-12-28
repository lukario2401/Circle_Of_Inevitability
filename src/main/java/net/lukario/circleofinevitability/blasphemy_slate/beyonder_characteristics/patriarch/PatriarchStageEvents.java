package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What keys 3 and 4, and the desires they bring, listen to. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class PatriarchStageEvents {

    /** How many blows or casts somebody who craves applause has made. */
    private static final Map<UUID, Integer> BLOWS = new HashMap<>();

    private PatriarchStageEvents() {}

    @SubscribeEvent
    public static void onStageTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        PatriarchRecipient.tick(player, sl);
        if (Patriarch.isPatriarch(player, Patriarch.ACTOR)) PatriarchActor.tick(player, sl);
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onStageAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        if (PatriarchActor.playing(victim, "cat") && event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return true;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return false;
        Long evade = PatriarchActor.EVADE.get(victim.getUUID());
        if (evade != null && evade > victim.level().getGameTime()) {
            PatriarchActor.EVADE.remove(victim.getUUID());
            return true;
        }
        if (event.getSource().getDirectEntity() != attacker) return false;
        // every third blow goes into the air, for the audience
        Craving.Want applause = Craving.want(attacker, Desire.APPLAUSE);
        return applause != null && applause.amount >= Craving.PULL && BLOWS.merge(attacker.getUUID(), 1, Integer::sum) % 3 == 0;
    }

    @SubscribeEvent
    public static void onStageHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return;
        float amount = event.getAmount();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim) {
            long now = victim.level().getGameTime();
            if (PatriarchRecipient.rushing(attacker)) amount *= 1.35f;
            if (PatriarchRecipient.acclaimed(attacker)) amount *= 1 + 0.04f * PatriarchRecipient.CROWD.getOrDefault(attacker.getUUID(), 0);
            if (PatriarchActor.playing(attacker, "soldier") && (event.getSource().getDirectEntity() instanceof Projectile
                    || event.getSource().getDirectEntity() == attacker && !attacker.getMainHandItem().isEmpty())) amount *= 1.2f;
            Long sure = PatriarchActor.SURE.get(attacker.getUUID());
            if (sure != null && sure > now) {
                PatriarchActor.SURE.remove(attacker.getUUID());
                amount *= 2;
            }
            if (attacker instanceof Player player) amount *= OwnDesire.audience(player);
            Craving.Want unsatisfied = Craving.want(attacker, Desire.FULFILMENT);
            if (unsatisfied != null) {
                if (unsatisfied.amount >= Craving.PULL) amount *= 0.75f;
                Desire.Fulfilment.struck(attacker, victim);
            }
            if (Desire.Fulfilment.content(attacker) && victim.getRandom().nextBoolean()) amount = 0;
            if (event.getSource().getDirectEntity() == attacker) Provoked.by(victim, attacker);
        }
        if (PatriarchRecipient.rushing(victim)) amount *= 0.8f;
        if (PatriarchRecipient.acclaimed(victim)) amount *= 1 - 0.02f * PatriarchRecipient.CROWD.getOrDefault(victim.getUUID(), 0);
        event.setAmount(amount);
    }

    @SubscribeEvent
    public static boolean onStageTarget(LivingChangeTargetEvent event) {
        LivingEntity one = event.getEntity(), wanted = event.getNewTarget();
        if (wanted == null || one.level().isClientSide()) return false;
        // it has to finish what it has begun
        LivingEntity begun = Desire.Fulfilment.begun(one);
        if (begun != null && begun != wanted) return true;
        if (!(wanted instanceof Player player)) return false;
        Long fooled = PatriarchActor.FOOLED.get(player.getUUID());
        if (one instanceof TamableAnimal && fooled != null && fooled > one.level().getGameTime()) return true;
        boolean struck = Provoked.within(one, player, 600);
        return switch (PatriarchActor.role(player)) {
            case "nobody" -> !struck && one.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER && !Spells.isBoss(one);
            case "dead" -> !struck && one.is(EntityTypeTags.UNDEAD) && !Spells.isBoss(one);
            case "cat" -> !struck && (one.getType().toShortString().equals("creeper") || one.getType().toShortString().equals("phantom"));
            default -> false;
        };
    }

    @SubscribeEvent
    public static boolean onStageKnockback(LivingKnockBackEvent event) {
        return !event.getEntity().level().isClientSide() && PatriarchActor.playing(event.getEntity(), "goat");
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onStageHeal(LivingHealEvent event) {
        if (!event.getEntity().level().isClientSide()) PatriarchRecipient.healed(event.getEntity(), event.getAmount());
    }

    @SubscribeEvent
    public static void onStageEffect(MobEffectEvent.Added event) {
        if (!event.getEntity().level().isClientSide()) PatriarchRecipient.gifted(event.getEntity(), event.getEffectInstance());
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onStageDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        BLOWS.remove(dead.getUUID());
        PatriarchActor.SPOTS.remove(dead.getUUID());
        Desire.Fulfilment.forget(dead);
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == dead) return;
        if (dead.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER && !player.getMainHandItem().isEmpty())
            PatriarchActor.learn(player, "soldier", 5);
        // beating someone stronger
        if (dead.getMaxHealth() > player.getMaxHealth()) OwnDesire.feed(player, Patriarch.RECIPIENT, 25);
    }

    @SubscribeEvent
    public static void onStageAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAdvancement().value().display().isPresent())
            OwnDesire.feed(player, Patriarch.RECIPIENT, 20);
    }

    /** Healing others with a thrown potion of healing or regeneration teaches the doctor. */
    @SubscribeEvent
    public static void onStagePotion(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractThrownPotion potion) || potion.level().isClientSide()
                || !(potion.getOwner() instanceof ServerPlayer player)) return;
        PotionContents contents = potion.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        boolean heals = false;
        for (var effect : contents.getAllEffects())
            heals |= effect.getEffect() == MobEffects.INSTANT_HEALTH || effect.getEffect() == MobEffects.REGENERATION;
        if (!heals) return;
        float most = 0;
        for (var effect : contents.getAllEffects()) most += 4 << Math.min(4, effect.getAmplifier());
        for (LivingEntity one : potion.level().getEntitiesOfClass(LivingEntity.class, potion.getBoundingBox().inflate(4, 2, 4),
                one -> one != player && one.getHealth() < one.getMaxHealth() && !(one instanceof net.minecraft.world.entity.monster.Enemy)))
            PatriarchActor.healedSomebody(player, Math.min(most, one.getMaxHealth() - one.getHealth()));
    }

    /** The soldier's bow does not shake; a merchant's piglins pay twice. */
    @SubscribeEvent
    public static void onStageJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        if (event.getEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow
                && arrow.getOwner() instanceof ServerPlayer player && PatriarchActor.playing(player, "soldier")) {
            arrow.setDeltaMovement(player.getLookAngle().scale(arrow.getDeltaMovement().length()));
        } else if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity item
                && item.getOwner() instanceof net.minecraft.world.entity.monster.piglin.Piglin piglin
                && !piglin.level().getEntitiesOfClass(ServerPlayer.class, piglin.getBoundingBox().inflate(8),
                player -> PatriarchActor.playing(player, "merchant")).isEmpty()) {
            net.minecraft.world.item.ItemStack paid = item.getItem().copy();
            paid.setCount(Math.min(paid.getMaxStackSize(), paid.getCount() * 2));
            item.setItem(paid);
        }
    }

    @SubscribeEvent
    public static void onStageTrade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) PatriarchActor.learn(player, "merchant", 5);
    }

    @SubscribeEvent
    public static void onStageLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PatriarchActor.clear(event.getEntity());
        PatriarchRecipient.clear(event.getEntity());
        Desire.Fulfilment.forget(event.getEntity());
        BLOWS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStageServerStops(ServerStoppingEvent event) {
        PatriarchActor.stops();
        PatriarchRecipient.stops();
        Desire.Fulfilment.stops();
        BLOWS.clear();
    }
}
