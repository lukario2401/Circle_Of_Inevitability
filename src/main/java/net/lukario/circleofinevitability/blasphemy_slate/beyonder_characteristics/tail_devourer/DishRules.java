package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.InventoryCarrier;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * What a dish can change that is not a blow, a heal or an attribute (those a trait does by itself, status/Traits): prices, how far off
 * mobs notice somebody, experience, twins, sleep. Each trait says it once, where it is written:
 *
 *   DishRules.prices(TRAIT, 0.1)            // villagers ask 10% more of them (a minus: less)
 *   DishRules.noticed(TRAIT, 1.25, mob -> true)   // those mobs notice them from a quarter further
 *   DishRules.experience(TRAIT, 0.1)        // 10% more experience
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DishRules {

    /** How near the villager stands that somebody trades with. */
    private static final double TRADING = 10;
    /** What Error's dish gives: one kill in so many drops one thing more. */
    static final int ONE_MORE_IN = 5;
    /** Teacher's Pot Roast: this much of what enchanting costs comes back. */
    static final float ENCHANTING_BACK = 1f / 3;

    private record Notice(double times, Predicate<LivingEntity> who) {}

    private static final Map<Traits.Trait, Double> PRICES = new HashMap<>(), EXPERIENCE = new HashMap<>();
    private static final Map<Traits.Trait, Notice> NOTICED = new LinkedHashMap<>();

    private DishRules() {}

    static Traits.Trait prices(Traits.Trait trait, double more) {
        PRICES.put(trait, more);
        return trait;
    }

    static Traits.Trait experience(Traits.Trait trait, double more) {
        EXPERIENCE.put(trait, more);
        return trait;
    }

    static Traits.Trait noticed(Traits.Trait trait, double times, Predicate<LivingEntity> who) {
        NOTICED.put(trait, new Notice(times, who));
        return trait;
    }

    private static double sum(LivingEntity one, Map<Traits.Trait, Double> rules) {
        double sum = 0;
        for (var rule : rules.entrySet()) if (Traits.has(one, rule.getKey())) sum += rule.getValue();
        return sum;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onDishNoticed(LivingEvent.LivingVisibilityEvent event) {
        LivingEntity one = event.getEntity();
        if (one.level().isClientSide() || !(event.getLookingEntity() instanceof LivingEntity looker)) return;
        for (var rule : NOTICED.entrySet()) if (Traits.has(one, rule.getKey()) && rule.getValue().who.test(looker)) event.modifyVisibility(rule.getValue().times);
        double seen = event.getVisibilityModifier();
        if (seen > 0 && seen < 1 && Traits.has(one, Signatures.SMOKES)) event.modifyVisibility((1 + seen) / 2 / seen);
    }

    /** Ice Lemon Fish: the wild takes them for a child of the Great Mother. */
    @SubscribeEvent
    public static boolean onDishHunted(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewTarget();
        return target != null && event.getEntity() instanceof NeutralMob && Traits.has(target, Signatures.OF_THE_WILD);
    }

    /** The offers are sent right after the screen opens, and a villager forgets special prices when it closes. */
    @SubscribeEvent
    public static void onDishTrade(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getContainer() instanceof MerchantMenu)) return;
        double more = sum(player, PRICES);
        if (more == 0) return;
        for (Villager villager : player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(TRADING), one -> one.getTradingPlayer() == player))
            for (MerchantOffer offer : villager.getOffers()) offer.addToSpecialPriceDiff((int) Math.round(offer.getBaseCostA().getCount() * more));
    }

    @SubscribeEvent
    public static void onDishExperience(PlayerXpEvent.XpChange event) {
        if (event.getAmount() <= 0 || !(event.getEntity() instanceof ServerPlayer player)) return;
        double more = event.getAmount() * sum(player, EXPERIENCE);
        if (more == 0) return;
        int whole = Mth.floor(more);                            // one point at a time adds up as well
        event.setAmount(Math.max(0, event.getAmount() + whole + (player.getRandom().nextDouble() < more - whole ? 1 : 0)));
    }

    /** Teacher's Pot Roast: a third of the levels an enchantment takes comes back as experience. */
    @SubscribeEvent
    public static void onDishEnchants(PlayerXpEvent.LevelChange event) {
        if (event.getLevels() >= 0 || !(event.getEntity() instanceof ServerPlayer player) || !(player.containerMenu instanceof EnchantmentMenu)) return;
        if (!Traits.has(player, Signatures.LEARNED) || !(player.level() instanceof ServerLevel sl)) return;
        int paid = 0;
        for (int level = Math.max(0, player.experienceLevel + event.getLevels()); level < player.experienceLevel; level++) paid += pointsFor(level);
        int back = Math.round(paid * ENCHANTING_BACK);
        if (back > 0) Later.run(sl, 1, () -> player.giveExperiencePoints(back));
    }

    /** What it takes from this level to the next (the game's own rule). */
    static int pointsFor(int level) {
        return level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
    }

    @SubscribeEvent
    public static void onDishSleeps(PlayerSleepInBedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Traits.has(player, Signatures.NIGHTMARES))
            event.setResult(new Player.BedSleepingProblem(Component.literal("You close your eyes, and it starts again. There is no sleep for you.")));
    }

    /** Twins' Stew: another one, just like the first. */
    @SubscribeEvent
    public static void onDishTwins(BabyEntitySpawnEvent event) {
        if (!(event.getCausedByPlayer() instanceof ServerPlayer player) || !Traits.has(player, Signatures.TWINS)) return;
        if (!(event.getParentA() instanceof Animal mother) || !(event.getParentB() instanceof AgeableMob father) || !(mother.level() instanceof ServerLevel sl) || event.getChild() == null) return;
        AgeableMob twin = mother.getBreedOffspring(sl, father);
        if (twin == null) return;
        twin.setBaby(true);
        twin.snapTo(mother.getX(), mother.getY(), mother.getZ(), 0, 0);
        sl.addFreshEntityWithPassengers(twin);
    }

    /** Error's dish: now and then what they kill drops one thing more. */
    @SubscribeEvent
    public static void onDishDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !Traits.has(player, BeyonderDishes.LIGHT_FINGERS)) return;
        if (event.getEntity() instanceof Player || mayCarry(event.getEntity()) || player.getRandom().nextInt(ONE_MORE_IN) != 0) return;
        List<ItemEntity> worth = event.getDrops().stream().filter(drop -> drop.getItem().getMaxStackSize() > 1 && !drop.getItem().has(ModDataComponents.CHARACTERISTIC.get())).toList();
        if (worth.isEmpty()) return;
        ItemEntity one = worth.get(player.getRandom().nextInt(worth.size()));
        event.getDrops().add(new ItemEntity(one.level(), one.getX(), one.getY(), one.getZ(), one.getItem().copyWithCount(1)));
    }

    /** It can have things on it that somebody gave it: those would double. */
    private static boolean mayCarry(LivingEntity one) {
        return one instanceof InventoryCarrier || one instanceof AbstractHorse || one instanceof Mob mob && mob.canPickUpLoot();
    }
}
