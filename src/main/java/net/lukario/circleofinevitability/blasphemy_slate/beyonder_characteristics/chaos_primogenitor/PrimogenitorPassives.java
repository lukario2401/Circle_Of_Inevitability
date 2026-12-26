package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * What a Chaos Primogenitor is without casting anything (a plain effect is in SequencePassives).
 *
 *   9 Robust            2 more hearts, 20% less knockback, 10% more damage in close combat
 *   8 Garden tools      shears, hoes, shovels, axes and maces do 30% more; thorns, berries and cactus do nothing to them
 *   8 Plants know you   creatures of wood and leaves are Cowed at the sight of them, a Creaking stands still (PrimogenitorVillain)
 *   7 Heretic Sight     whoever is cursed or bleeds within 24 blocks glows for them, and they are told what others lay on them, and who
 *   6 Green hands       crops within 8 blocks grow by themselves, animals follow them (not while they sneak)
 *   5 Regeneration      half a heart a second, 3 seconds after the last blow
 *   5 Beauty            villagers ask 10% less (a Nest Tonic adds a fifth: Herbs)
 *   4 Partial Godhood   4 more hearts, and Resistance I
 */
final class PrimogenitorPassives implements PrimogenitorPart {

    // 9: Robust
    static final int ROBUST_HEALTH = 4;
    static final double ROBUST_FOOTING = 0.2;
    static final float ROBUST_BLOWS = 1.1f;

    // 8: Garden tools
    static final float TOOL_BLOWS = 1.3f;
    private static final List<Predicate<ItemStack>> TOOLS = List.of(stack -> stack.is(Items.SHEARS), stack -> stack.is(ItemTags.HOES), stack -> stack.is(ItemTags.SHOVELS),
            stack -> stack.is(ItemTags.AXES), stack -> stack.is(Items.MACE));

    // 7: Heretic Sight
    static final double SIGHT = 24;
    private static final int SIGHT_SHOWN = 30;

    // 6: Green hands
    static final int GREEN = 8;
    private static final int GREEN_UP = 2, GREEN_SPOTS = 40;              // of the 1445 blocks in reach, looked at each second: a crop gets a stage about every 36 seconds
    private static final double FOLLOW_STOPS = 3.5, FOLLOW_SPEED = 1.1;

    // 5: Regeneration, Beauty
    static final float REGENERATES = 1;
    static final int REGENERATION_WAITS = 60;
    static final double BEAUTY = 0.1;
    private static final double TRADING = 16;

    // 4: Partial Godhood
    static final int GODHOOD_HEALTH = 8;

    private static final Identifier HEARTS_ID = Physique.id("chaos_primogenitor_hearts"), FOOTING_ID = Physique.id("chaos_primogenitor_footing");

    /** When each of them was last hurt. */
    private static final Map<UUID, Long> HURT = PlayerMap.untilLogout();
    /** What each of them knows is on them, so that it is said once. */
    private static final Map<UUID, Set<String>> KNOWN = PlayerMap.untilLogout();
    /** Who gave them each of their potion effects last. */
    private static final Map<UUID, Map<MobEffect, String>> GIVEN = PlayerMap.untilLogout();

    // =========================
    // Every tick and every second
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        EntitySight.tick(player);
    }

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (!player.isAlive() || player.isSpectator()) return;
        if (ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.SPELLMASTER)) see(player, sl);
        if (ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.SOWER)) {
            growCrops(player, sl);
            callAnimals(player, sl);
        }
        if (ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.BANSHEE)) regenerate(player, sl);
    }

    /** The body, for every player: it must also change back when somebody leaves the Pathway. */
    @Override public void serverTick(long time) {
        if (time % 20 != 0 || ServerLifecycleHooks.getCurrentServer() == null) return;
        for (ServerPlayer player : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) keepBody(player);
    }

    static void keepBody(ServerPlayer player) {
        boolean mine = ChaosPrimogenitor.PATHWAY.equals(SoulCore.getPathway(player));
        int health = mine ? healthOf(ChaosPrimogenitor.sequenceOf(player)) : 0;
        Physique.keep(player, Attributes.MAX_HEALTH, HEARTS_ID, health, Operation.ADD_VALUE, health > 0);
        Physique.keep(player, Attributes.KNOCKBACK_RESISTANCE, FOOTING_ID, ROBUST_FOOTING, Operation.ADD_VALUE, mine);
    }

    /** Two hearts from Sequence 9, four more from 4. */
    static int healthOf(int sequence) {
        return ROBUST_HEALTH + (sequence <= ChaosPrimogenitor.MADAME ? GODHOOD_HEALTH : 0);
    }

    // =========================
    // 9: Robust, 8: Garden tools
    // =========================

    /** Their own blows, not their abilities. */
    @Override public void hurt(LivingHurtEvent event) {
        LivingEntity struck = event.getEntity();
        if (!(event.getSource().getEntity() instanceof Player by) || !Spells.isMelee(event.getSource(), struck) || Spells.isSpellHit(struck)
                || !ChaosPrimogenitor.isPrimogenitor(by, ChaosPrimogenitor.VILLAIN)) return;
        boolean tool = ChaosPrimogenitor.isPrimogenitor(by, ChaosPrimogenitor.GARDENER) && isTool(by.getMainHandItem());
        event.setAmount(event.getAmount() * ROBUST_BLOWS * (tool ? TOOL_BLOWS : 1));
    }

    static boolean isTool(ItemStack stack) {
        for (Predicate<ItemStack> tool : TOOLS) if (tool.test(stack)) return true;
        return false;
    }

    /** No thorn hurts a Gardener. */
    @Override public boolean attacked(LivingAttackEvent event) {
        return isThorn(event.getSource()) && event.getEntity() instanceof Player && ChaosPrimogenitor.isPrimogenitor(event.getEntity(), ChaosPrimogenitor.GARDENER);
    }

    private static boolean isThorn(DamageSource source) {
        return source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH) || source.is(DamageTypes.THORNS);
    }

    // =========================
    // 7: Heretic Sight
    // =========================

    /** What makes somebody cursed. One line here adds another. */
    private static final List<Predicate<LivingEntity>> CURSED = List.of(PrimogenitorBlood::isOpen, one -> !Spells.harmfulEffects(one).isEmpty(), Corrosion::isCorroding, Decay::isDecaying,
            one -> Misfortune.level(one) > 0, one -> Vulnerable.extra(one) > 0, one -> Enfeebled.cut(one) > 0, one -> !Implanted.in(one).isEmpty(), Cases::isIll,
            PrimogenitorCurses::isCursed);

    static boolean isCursed(LivingEntity one) {
        for (Predicate<LivingEntity> curse : CURSED) if (curse.test(one)) return true;
        return false;
    }

    private static void see(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity one : Spells.livingAround(player, sl, player.position(), SIGHT)) if (isCursed(one)) EntitySight.show(player, one, SIGHT_SHOWN);
        Set<String> now = new HashSet<>(laidOn(player)), known = KNOWN.getOrDefault(player.getUUID(), Set.of());
        for (String one : now) if (!known.contains(one)) Spells.tell(player, Component.literal("On you: " + one));
        KNOWN.put(player.getUUID(), now);
    }

    /** What others have laid on them, and who: "Wither, from a Witch." */
    static List<String> laidOn(ServerPlayer player) {
        List<String> laid = new ArrayList<>();
        Map<MobEffect, String> given = GIVEN.getOrDefault(player.getUUID(), Map.of());
        for (MobEffectInstance effect : Spells.harmfulEffects(player)) {
            String by = given.get(effect.getEffect().value());
            if (by != null) laid.add(effect.getEffect().value().getDisplayName().getString() + ", from " + by + ".");
        }
        for (Implanted one : Implanted.in(player)) if (one.owner() != player) laid.add("something alive, from " + nameOf(one.owner()) + ".");
        Cases.of(player).forEach(one -> laid.add("a disease, from " + nameOf(one.owner()) + "."));
        if (Misfortune.level(player) > 0 && Misfortune.sourceId(player) != null && player.level().getEntity(Misfortune.sourceId(player)) instanceof LivingEntity by && by != player)
            laid.add("misfortune, from " + nameOf(by) + ".");
        for (PrimogenitorCurses.Laid curse : PrimogenitorCurses.laidOn(player)) if (curse.by() != player) laid.add(curse.what().replace('_', ' ') + ", from " + nameOf(curse.by()) + ".");
        return laid;
    }

    private static String nameOf(Entity one) {
        return one == null ? "somebody who is gone" : one.getName().getString();
    }

    // =========================
    // 6: Green hands
    // =========================

    /** A few spots around them each second: whatever stands there grows one stage. */
    private static void growCrops(ServerPlayer player, ServerLevel sl) {
        RandomSource random = player.getRandom();
        for (int spot = 0; spot < GREEN_SPOTS; spot++) {
            BlockPos pos = player.blockPosition().offset(random.nextIntBetweenInclusive(-GREEN, GREEN), random.nextIntBetweenInclusive(-GREEN_UP, GREEN_UP), random.nextIntBetweenInclusive(-GREEN, GREEN));
            if (sl.isLoaded(pos)) growCrop(sl, pos);
        }
    }

    static void growCrop(ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop) {
            if (!crop.isMaxAge(state)) sl.setBlockAndUpdate(pos, crop.getStateForAge(crop.getAge(state) + 1));
        } else if (state.is(BlockTags.CROPS)) state.randomTick(sl, pos, sl.getRandom());
    }

    /** Whatever grazes near walks along with them. Sneaking tells it to stay. */
    private static void callAnimals(ServerPlayer player, ServerLevel sl) {
        if (player.isShiftKeyDown()) return;
        for (Animal one : sl.getEntitiesOfClass(Animal.class, player.getBoundingBox().inflate(GREEN), PrimogenitorPassives::follows))
            if (one.distanceToSqr(player) > FOLLOW_STOPS * FOLLOW_STOPS) one.getNavigation().moveTo(player, FOLLOW_SPEED);
    }

    private static boolean follows(Animal one) {
        return one.isAlive() && !one.isNoAi() && !one.isLeashed() && !one.isVehicle() && !one.isPassenger() && one.getTarget() == null && !one.isInLove()
                && !(one instanceof TamableAnimal pet && pet.isTame()) && !PrimogenitorChildren.isChild(one);
    }

    // =========================
    // 5: Regeneration, Beauty
    // =========================

    private static void regenerate(ServerPlayer player, ServerLevel sl) {
        if (player.getHealth() < player.getMaxHealth() && sl.getGameTime() - HURT.getOrDefault(player.getUUID(), -(long) REGENERATION_WAITS) >= REGENERATION_WAITS) player.heal(REGENERATES);
    }

    @Override public void damaged(LivingDamageEvent event) {
        if (event.getAmount() > 0 && event.getEntity() instanceof Player player && ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.BANSHEE)) HURT.put(player.getUUID(), player.level().getGameTime());
    }

    /** What villagers ask this player less, as a share. */
    static double cheaper(Player player) {
        return (ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.BANSHEE) ? BEAUTY : 0) + Herbs.pricesOf(player);
    }

    /** How much comes off a price: at least one, as the game does it for a hero of the village. */
    static int off(int price, double share) {
        return share <= 0 ? 0 : Math.max(1, (int) Math.floor(price * share));
    }

    // =========================
    // Moments
    // =========================

    @Override public void clearState(Player player) {
        KNOWN.remove(player.getUUID());
        GIVEN.remove(player.getUUID());
        HURT.remove(player.getUUID());
        EntitySight.clear(player);
    }

    /** The two moments PrimogenitorPart does not have. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class PrimogenitorPassiveEvents {
        private PrimogenitorPassiveEvents() {}

        /** The offers are sent right after the screen opens, and a villager forgets special prices when it closes. */
        @SubscribeEvent
        public static void onPrimogenitorTrade(PlayerContainerEvent.Open event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getContainer() instanceof MerchantMenu)) return;
            double share = cheaper(player);
            if (share <= 0) return;
            for (Villager villager : player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(TRADING), one -> one.getTradingPlayer() == player))
                for (MerchantOffer offer : villager.getOffers()) offer.addToSpecialPriceDiff(-off(offer.getBaseCostA().getCount(), share));
        }

        @SubscribeEvent
        public static void onPrimogenitorEffect(MobEffectEvent.Added event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || event.getEffectSource() == player || event.getEffectInstance().getEffect().value().isBeneficial()
                    || !ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.SPELLMASTER)) return;
            MobEffect effect = event.getEffectInstance().getEffect().value();
            if (event.getEffectSource() != null) GIVEN.computeIfAbsent(player.getUUID(), id -> new HashMap<>()).put(effect, nameOf(event.getEffectSource()));
            else if (GIVEN.containsKey(player.getUUID())) GIVEN.get(player.getUUID()).remove(effect);
        }
    }
}
