package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The events every Uniqueness shares: its protection and its might while carried, healing on kills, and the hooks its
 * downsides listen on (healing, sleep, menus, swallowed inputs, death). A downside never needs its own subscriber.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Uniquenesses {
    /** Rules that say a hit comes from the uniqueness itself (its soldiers...): such hits are never softened. */
    private static final List<Predicate<Entity>> OWN_ATTACKERS = new ArrayList<>();

    private Uniquenesses() {}

    /** Hits from what this accepts get through a uniqueness's protection whole (its own creatures). */
    public static void addOwnAttacker(Predicate<Entity> isOwn) {
        OWN_ATTACKERS.add(isOwn);
    }

    /** The uniquenesses this player carries now, with their stacks. */
    public static List<Wielder> carried(ServerPlayer player) {
        List<Wielder> wielders = new ArrayList<>();
        if (!(player.level() instanceof ServerLevel level)) return wielders;
        for (Uniqueness uniqueness : Uniqueness.all()) {
            ItemStack stack = SealedArtifacts.carried(player, uniqueness.id());
            if (!stack.isEmpty()) wielders.add(uniqueness.wielder(level, player, stack));
        }
        return wielders;
    }

    /** The uniquenesses whose downsides act on this player now (carried or bound, not creative). */
    public static List<Wielder> suffering(ServerPlayer player) {
        List<Wielder> wielders = new ArrayList<>();
        if (!(player.level() instanceof ServerLevel level)) return wielders;
        for (Uniqueness uniqueness : Uniqueness.all()) {
            ItemStack stack = SealedArtifacts.carried(player, uniqueness.id());
            if (stack.isEmpty() && !uniqueness.bound(player)) continue;
            Wielder wielder = uniqueness.wielder(level, player, stack);
            if (wielder.suffering()) wielders.add(wielder);
        }
        return wielders;
    }

    /** True while a uniqueness this player carries (or is bound to) lends this Pathway's abilities. */
    public static boolean lends(Player player, String pathway) {
        if (!(player instanceof ServerPlayer sp)) return false;
        for (Uniqueness uniqueness : Uniqueness.all()) {
            if (!uniqueness.lendsPathway(pathway)) continue;
            if (uniqueness.bound(sp) || !SealedArtifacts.carried(sp, uniqueness.id()).isEmpty()) return true;
        }
        return false;
    }

    /** True while this player carries (or is bound to) this uniqueness. */
    public static boolean bears(Player player, Uniqueness uniqueness) {
        return player instanceof ServerPlayer sp
                && (uniqueness.bound(sp) || !SealedArtifacts.carried(sp, uniqueness.id()).isEmpty());
    }

    /** The boons found for each player this tick (many hooks ask several times a tick: mobs looking for targets). */
    private static final java.util.Map<java.util.UUID, java.util.Map.Entry<Long, List<java.util.Map.Entry<Wielder, UniquenessBoon>>>> BOONS_THIS_TICK =
            new java.util.HashMap<>();

    /** The boons that work for this player now, with the wielder each belongs to. */
    public static List<java.util.Map.Entry<Wielder, UniquenessBoon>> boons(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return List.of();
        long now = level.getGameTime();
        var cached = BOONS_THIS_TICK.get(player.getUUID());
        if (cached != null && cached.getKey() == now) return cached.getValue();
        if (BOONS_THIS_TICK.size() > 256) BOONS_THIS_TICK.clear();
        List<java.util.Map.Entry<Wielder, UniquenessBoon>> found = findBoons(level, player);
        BOONS_THIS_TICK.put(player.getUUID(), java.util.Map.entry(now, found));
        return found;
    }

    private static List<java.util.Map.Entry<Wielder, UniquenessBoon>> findBoons(ServerLevel level, ServerPlayer player) {
        List<java.util.Map.Entry<Wielder, UniquenessBoon>> found = new ArrayList<>();
        for (Uniqueness uniqueness : Uniqueness.all()) {
            if (uniqueness.boons().isEmpty()) continue;
            ItemStack stack = SealedArtifacts.carried(player, uniqueness.id());
            if (stack.isEmpty() && !uniqueness.bound(player)) continue;
            Wielder wielder = uniqueness.wielder(level, player, stack);
            for (UniquenessBoon boon : uniqueness.boons()) if (boon.worksFor(wielder)) found.add(java.util.Map.entry(wielder, boon));
        }
        return found;
    }

    private static boolean swallow(Player entity, Entity target) {
        if (!(entity instanceof ServerPlayer player)) return false;
        for (Wielder wielder : suffering(player))
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.bites(drawback, wielder) && drawback.swallows(wielder, target)) return true;
        return false;
    }

    // ---------- protection and might

    @SubscribeEvent(priority = Priority.HIGH)
    public static void onUniquenessMight(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == event.getEntity()) return;
        for (Wielder wielder : carried(attacker))
            if (wielder.empowered()) event.setAmount(event.getAmount() * Uniqueness.atPotency(
                    wielder.uniqueness().rollDealt(attacker.getRandom()), wielder.uniqueness().potency(attacker)));
        for (var boon : boons(attacker))
            event.setAmount(boon.getValue().dealt(boon.getKey(), event.getEntity(), event.getSource(), event.getAmount()));
        for (var boon : boons(attacker)) boon.getValue().struck(boon.getKey(), event.getEntity());
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onUniquenessProtection(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Entity attacker = event.getSource().getEntity();
        for (Predicate<Entity> own : OWN_ATTACKERS) if (attacker != null && own.test(attacker)) return;
        for (Wielder wielder : carried(player)) {
            if (!wielder.empowered() || event.getSource().is(wielder.uniqueness().damageType())) continue;
            if (pierced(wielder, event.getSource())) continue;
            event.setAmount(event.getAmount() * Uniqueness.atPotency(wielder.uniqueness().rollTaken(player.getRandom()),
                    wielder.uniqueness().potency(player)));
            for (UniquenessBoon boon : wielder.uniqueness().boons())
                if (boon.worksFor(wielder)) event.setAmount(boon.taken(wielder, event.getSource(), event.getAmount()));
        }
        for (Wielder wielder : suffering(player)) {
            if (event.getSource().is(wielder.uniqueness().damageType())) continue;
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.bites(drawback, wielder)) event.setAmount(drawback.taken(wielder, event.getSource(), event.getAmount()));
        }
    }

    /**
     * Something attacks a wielder: the downsides that care hear of it first. HIGHEST, so it runs before
     * status/Concealment (HIGH) cancels a blow aimed at someone hidden.
     */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onUniquenessAttacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (Wielder wielder : suffering(player))
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.bites(drawback, wielder)) drawback.attacked(wielder, event.getSource());
    }

    private static boolean pierced(Wielder wielder, DamageSource source) {
        if (!wielder.suffering()) return false;
        for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
            if (UniquenessItem.bites(drawback, wielder) && drawback.piercesProtection(wielder, source)) return true;
        return false;
    }

    // ---------- kills and deaths

    /** A blow is about to kill a wielder: the downsides that care hear of it first (a ward may still save them). */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onUniquenessLethal(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() < player.getHealth() + player.getAbsorptionAmount()) return;
        for (Wielder wielder : suffering(player))
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.bites(drawback, wielder)) drawback.lethalHit(wielder, event.getSource());
    }

    @SubscribeEvent
    public static boolean onUniquenessTotem(LivingUseTotemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return false;
        for (Wielder wielder : suffering(player))
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.bites(drawback, wielder) && drawback.failsTotem(wielder)) return true;
        return false;
    }

    /** After every ward and totem: a boon may still keep its wielder standing (The Loophole). */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onUniquenessSaved(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isRemoved()) return false;
        for (var boon : boons(player))
            if (boon.getValue().savesFromDeath(boon.getKey(), event.getSource())) {
                if (player.getHealth() <= 0) player.setHealth(1);
                return true;
            }
        return false;
    }

    @SubscribeEvent
    public static void onUniquenessDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        if (victim instanceof ServerPlayer dead) died(level, dead);
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer) || killer == victim
                || victim instanceof ArmorStand || !killer.isAlive()) return;
        for (var boon : boons(killer)) boon.getValue().killed(boon.getKey(), victim);
        for (Wielder wielder : carried(killer)) {
            float heal = wielder.empowered() ? victim.getMaxHealth() * wielder.uniqueness().killHeal() * wielder.uniqueness().potency(killer) : 0;
            if (heal > 0) Healing.apply(killer, heal);
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.active(drawback, wielder)) drawback.killed(wielder, victim);
        }
    }

    private static void died(ServerLevel level, ServerPlayer player) {
        for (Uniqueness uniqueness : Uniqueness.all()) {
            ItemStack carried = SealedArtifacts.carried(player, uniqueness.id());
            // one with no meter (The Fool's Mask, The Key With No Door) never has corruption: its downsides still hear
            // of the death while it is carried
            boolean noMeterCarried = uniqueness.hasNoMeter() && !carried.isEmpty();
            if (!uniqueness.hasModes() && !noMeterCarried && uniqueness.corruption(player) <= 0 && !uniqueness.bound(player)) continue;
            Wielder wielder = uniqueness.wielder(level, player, carried);
            for (UniquenessDrawback drawback : uniqueness.drawbacks()) {
                try {
                    if (drawback.appliesAt(wielder.corruptionLevel())) drawback.died(wielder);
                } catch (RuntimeException e) {
                    CircleOfInevitability.LOGGER.error("A {} downside failed on death", uniqueness.id(), e);
                }
            }
            uniqueness.reset(player);
        }
    }

    /** A boon may take the fall (The Night Lands With You). */
    @SubscribeEvent
    public static boolean onUniquenessFall(net.minecraftforge.event.entity.living.LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getDistance() <= 0) return false;
        boolean cancel = false;
        for (var boon : boons(player)) cancel |= boon.getValue().landed(boon.getKey(), event.getDistance());
        return cancel;
    }

    /** How well mobs see a wielder (Evernight). */
    @SubscribeEvent
    public static void onUniquenessVisibility(net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (var boon : boons(player)) {
            double multiplier = boon.getValue().visibility(boon.getKey(), event.getLookingEntity());
            if (multiplier != 1) event.modifyVisibility(multiplier);
        }
    }

    // ---------- the hooks downsides listen on

    @SubscribeEvent
    public static boolean onUniquenessHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || Healing.isSpellHealing()) return false;
        float amount = event.getAmount();
        for (Wielder wielder : suffering(player))
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.bites(drawback, wielder)) amount = drawback.healed(wielder, amount);
        if (amount <= 0) return true;
        event.setAmount(amount);
        return false;
    }

    @SubscribeEvent
    public static void onUniquenessSleep(PlayerSleepInBedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (Wielder wielder : suffering(player))
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks()) {
                if (!UniquenessItem.bites(drawback, wielder)) continue;
                Component refusal = drawback.refusesSleep(wielder);
                if (refusal != null) {
                    event.setResult(new Player.BedSleepingProblem(refusal));
                    return;
                }
            }
    }

    @SubscribeEvent
    public static void onUniquenessMenu(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (Wielder wielder : suffering(player))
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.bites(drawback, wielder) && drawback.refusesMenu(wielder, event.getContainer())) {
                    player.closeContainer();
                    return;
                }
    }

    /** Put in a chest while bound: it comes straight back out. */
    @SubscribeEvent
    public static void onUniquenessMenuClosed(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return;
        for (Uniqueness uniqueness : Uniqueness.all())
            if (uniqueness.bound(player) && SealedArtifacts.carried(player, uniqueness.id()).isEmpty())
                UniquenessItem.recall(uniqueness, level, player);
    }

    @SubscribeEvent
    public static boolean onUniquenessTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewTarget() instanceof ServerPlayer player) || !(event.getEntity() instanceof net.minecraft.world.entity.Mob mob)) return false;
        for (Predicate<Entity> own : OWN_ATTACKERS) if (own.test(mob)) return false;
        for (var boon : boons(player)) if (boon.getValue().refusesTarget(boon.getKey(), mob)) return true;
        return false;
    }

    @SubscribeEvent
    public static void onUniquenessShot(net.minecraftforge.event.entity.ProjectileImpactEvent event) {
        if (event.getProjectile().level().isClientSide()
                || !(event.getRayTraceResult() instanceof net.minecraft.world.phys.EntityHitResult hit)
                || !(hit.getEntity() instanceof ServerPlayer player)) return;
        for (var boon : boons(player))
            if (boon.getValue().deflects(boon.getKey(), event.getProjectile())) {
                event.setImpactResult(net.minecraftforge.event.entity.ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
                return;
            }
    }

    @SubscribeEvent
    public static boolean onUniquenessInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return false;
        for (var boon : boons(player)) if (boon.getValue().interact(boon.getKey(), event.getTarget(), event.getHand())) return true;
        return false;
    }

    @SubscribeEvent
    public static void onUniquenessAte(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (Wielder wielder : suffering(player))
            for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                if (UniquenessItem.active(drawback, wielder)) drawback.ate(wielder, event.getItem());
    }

    @SubscribeEvent
    public static boolean onUniquenessToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer tosser && !(event.getEntity().getItem().getItem() instanceof UniquenessItem)) {
            ItemStack stack = event.getEntity().getItem();
            for (Wielder wielder : suffering(tosser))
                for (UniquenessDrawback drawback : wielder.uniqueness().drawbacks())
                    if (UniquenessItem.bites(drawback, wielder) && drawback.refusesToss(wielder, stack)) {
                        tosser.getInventory().placeItemBackInInventory(stack.copy());
                        return true;
                    }
            return false;
        }
        if (!(event.getPlayer() instanceof ServerPlayer player)
                || !(event.getEntity().getItem().getItem() instanceof UniquenessItem item)
                || !item.uniqueness().bound(player)) return false;
        player.getInventory().placeItemBackInInventory(event.getEntity().getItem().copy());
        player.sendOverlayMessage(Component.literal(item.uniqueness().name() + " will not leave your hand."));
        return true;
    }

    @SubscribeEvent
    public static boolean onUniquenessAttack(AttackEntityEvent event) {
        return swallow(event.getEntity(), event.getTarget());
    }

    @SubscribeEvent
    public static boolean onUniquenessUseItem(PlayerInteractEvent.RightClickItem event) {
        return swallow(event.getEntity(), null);
    }

    @SubscribeEvent
    public static boolean onUniquenessUseBlock(PlayerInteractEvent.RightClickBlock event) {
        return swallow(event.getEntity(), null);
    }

    @SubscribeEvent
    public static boolean onUniquenessBreakBlock(PlayerInteractEvent.LeftClickBlock event) {
        return swallow(event.getEntity(), null);
    }

    /**
     * For testing (operators): /uniqueness meter <0-100> sets the meter (corruption, Disorder...) of every uniqueness the
     * player carries or wears, so its levels, gated abilities and downsides can be tried at once.
     */
    @SubscribeEvent
    public static void onUniquenessCommands(net.minecraftforge.event.RegisterCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("uniqueness")
                .requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
                .then(net.minecraft.commands.Commands.literal("meter")
                        .then(net.minecraft.commands.Commands.argument("value",
                                        com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0, Uniqueness.MAX))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    double value = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "value");
                                    int set = 0;
                                    for (Uniqueness u : Uniqueness.all()) {
                                        if (u.hasModes() || SealedArtifacts.carried(player, u.id()).isEmpty()) continue;
                                        u.setCorruption(player, value);
                                        ctx.getSource().sendSuccess(() -> Component.literal(u.name() + ": " + u.meter() + " " + (int) value), false);
                                        set++;
                                    }
                                    if (set == 0) ctx.getSource().sendFailure(Component.literal("You carry no uniqueness."));
                                    return set;
                                })))
                .then(net.minecraft.commands.Commands.literal("mode")
                        .then(net.minecraft.commands.Commands.argument("mode",
                                        com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 9))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int mode = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "mode");
                                    int set = 0;
                                    for (Uniqueness u : Uniqueness.all()) {
                                        ItemStack stack = SealedArtifacts.carried(player, u.id());
                                        if (!u.hasModes() || stack.isEmpty() || mode >= u.levels().size()) continue;
                                        if (u.turnsByItself()) u.turnTo(player.level(), player, stack, mode);   // as if it turned: redeems, marks...
                                        else u.setMode(stack, mode);
                                        ctx.getSource().sendSuccess(() -> Component.literal(u.name() + ": " + u.level(mode).name()), false);
                                        set++;
                                    }
                                    if (set == 0) ctx.getSource().sendFailure(Component.literal("You carry no uniqueness with that mode."));
                                    return set;
                                }))));
    }
}
