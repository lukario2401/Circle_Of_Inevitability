package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.ClientPathwayData;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Enclosure;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.SleepingTimeCheckEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Loopholes in the world's law (WorldLaw): always on, for nothing. Where the game asks no event the mixins BlackEmperorAnvilMixin,
 * BlackEmperorBedMixin and BlackEmperorKeepsMixin ask finds(...).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WorldLoopholes {

    public static final int LEVELS = 30;
    private static final String KEPT = "black_emperor_kept";
    private static final int COIN_LASTS = 200;

    /** Offers a Black Emperor had opened again: by who trades, how many more they took. */
    private static final Map<UUID, Map<MerchantOffer, Integer>> REOPENED = new HashMap<>();
    /** The coin between two of Sequence 0: until when it lies, and whether the second one is free. */
    private record Coin(long until, boolean free) {}
    private static final Map<String, Coin> COINS = new HashMap<>();

    private WorldLoopholes() {}

    static void init() {
        Zone.addShelter((owner, one) -> owner instanceof LivingEntity whose && one instanceof LivingEntity you && above(you, whose));
        Enclosure.addImmunity(one -> one instanceof Player && one.level() instanceof ServerLevel && finds((Player) one, WorldLaw.FOR_EVERYONE));
    }

    /** This player has found the gap in this law, and the config leaves it open. On either side. */
    public static boolean finds(Player player, WorldLaw law) {
        if (!law.on || player == null) return false;
        if (player.level().isClientSide()) return ClientPathwayData.is(BlackEmperorPathway.PATHWAY) && ClientPathwayData.getSequence() <= law.sequence;
        return BlackEmperorPathway.isBlackEmperor(player, law.sequence);
    }

    // ---------- 8: you need the right tool ----------

    /** What a bare fist can mine: as iron, as diamond from Sequence 5. */
    private static boolean fistMines(Player player, BlockState state) {
        if (!player.getMainHandItem().isEmpty() || !finds(player, WorldLaw.RIGHT_TOOL)) return false;
        return !state.is(diamond(player) ? BlockTags.INCORRECT_FOR_DIAMOND_TOOL : BlockTags.INCORRECT_FOR_IRON_TOOL);
    }

    private static boolean diamond(Player player) {
        return player.level().isClientSide() ? ClientPathwayData.getSequence() <= BlackEmperorPathway.MENTOR : BlackEmperorPathway.isBlackEmperor(player, BlackEmperorPathway.MENTOR);
    }

    @SubscribeEvent
    public static void onBlackEmperorHarvest(PlayerEvent.HarvestCheck event) {
        if (!event.canHarvest() && fistMines(event.getEntity(), event.getTargetBlock())) event.setCanHarvest(true);
    }

    @SubscribeEvent
    public static void onBlackEmperorMines(PlayerEvent.BreakSpeed event) {
        BlockState state = event.getState();
        if (!fistMines(event.getEntity(), state)) return;
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.is(BlockTags.MINEABLE_WITH_HOE))
            event.setNewSpeed(event.getNewSpeed() * (diamond(event.getEntity()) ? 8 : 6));
    }

    // ---------- 7: sold out ----------

    @SubscribeEvent(priority = Priority.LOW)
    public static void onBlackEmperorSoldOut(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getContainer() instanceof MerchantMenu && finds(player, WorldLaw.SOLD_OUT)) {
            AbstractVillager trader = trader(player);
            if (trader != null && reopen(player, trader)) resend(player, trader);
        }
    }

    @SubscribeEvent
    public static void onBlackEmperorTrades(TradeWithVillagerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !finds(player, WorldLaw.SOLD_OUT)) return;
        if (reopen(player, event.getAbstractVillager())) resend(player, event.getAbstractVillager());
    }

    /** Everything sold out is there once more, for an emerald on top. */
    static boolean reopen(ServerPlayer player, AbstractVillager trader) {
        Map<MerchantOffer, Integer> mine = REOPENED.computeIfAbsent(player.getUUID(), id -> new IdentityHashMap<>());
        CompoundTagCounts counts = new CompoundTagCounts(trader);
        boolean any = false;
        for (int k = 0; k < trader.getOffers().size(); k++) {
            MerchantOffer offer = trader.getOffers().get(k);
            if (!offer.isOutOfStock()) {
                if (!mine.containsKey(offer)) counts.set(k, 0);                       // they have restocked
                continue;
            }
            int more = counts.of(k) + 1;
            counts.set(k, more);
            offer.addToSpecialPriceDiff(mine.containsKey(offer) ? 1 : more);
            offer.resetUses();
            for (int used = 1; used < offer.getMaxUses(); used++) offer.increaseUses();
            mine.merge(offer, 1, Integer::sum);
            any = true;
        }
        return any;
    }

    /** How often each offer was opened again: kept on the trader, so that shutting the window does not make it cheaper. */
    private record CompoundTagCounts(AbstractVillager trader) {
        int of(int k) { return trader.getPersistentData().getIntOr("black_emperor_more_" + k, 0); }
        void set(int k, int count) {
            if (count == 0) trader.getPersistentData().remove("black_emperor_more_" + k);
            else trader.getPersistentData().putInt("black_emperor_more_" + k, count);
        }
    }

    @SubscribeEvent
    public static void onBlackEmperorLeavesShop(PlayerContainerEvent.Close event) {
        Map<MerchantOffer, Integer> mine = REOPENED.remove(event.getEntity().getUUID());
        if (mine != null) mine.forEach((offer, more) -> {
            offer.setToOutOfStock();                                                  // for everybody else it is still sold out
            offer.resetSpecialPriceDiff();
        });
    }

    private static AbstractVillager trader(ServerPlayer player) {
        return Spells.nearest(player.level().getEntitiesOfClass(AbstractVillager.class, player.getBoundingBox().inflate(16), one -> one.getTradingPlayer() == player), player.position());
    }

    private static void resend(ServerPlayer player, AbstractVillager trader) {
        if (!(player.containerMenu instanceof MerchantMenu menu)) return;
        int level = trader instanceof Villager villager ? villager.getVillagerData().level() : 1;
        player.sendMerchantOffers(menu.containerId, trader.getOffers(), level, trader.getVillagerXp(), trader.showProgressBar(), trader.canRestock());
    }

    // ---------- 5: bedtime ----------

    @SubscribeEvent
    public static void onBlackEmperorBedtime(SleepingTimeCheckEvent event) {
        if (finds(event.getEntity(), WorldLaw.BEDTIME)) event.setResult(Result.ALLOW);
    }

    /** Where a bed would explode, it does not: you lie down. */
    @SubscribeEvent
    public static boolean onBlackEmperorBed(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND || player.isSecondaryUseActive() || !finds(player, WorldLaw.BEDTIME)) return false;
        BlockPos pos = event.getPos();
        BlockState state = player.level().getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock) || !player.level().environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, pos).explodes()) return false;
        if (state.getValue(BedBlock.PART) != BedPart.HEAD) pos = pos.relative(state.getValue(HorizontalDirectionalBlock.FACING));
        if (!(player.level().getBlockState(pos).getBlock() instanceof BedBlock)) return false;
        player.startSleepInBed(pos).ifLeft(problem -> { if (problem.message() != null) player.sendOverlayMessage(problem.message()); });
        event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
        return true;
    }

    // ---------- 4: falls ----------

    @SubscribeEvent
    public static boolean onBlackEmperorFalls(LivingFallEvent event) {
        return event.getEntity() instanceof ServerPlayer player && finds(player, WorldLaw.FALLING);
    }

    // ---------- 3: a Totem in any pocket ----------

    /** After Not Quite Fatal, which is HIGH. */
    @SubscribeEvent
    public static boolean onBlackEmperorPocket(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !finds(player, WorldLaw.TOTEM_IN_HAND) || !DeathSaves.check(player, event.getSource()).ok()) return false;
        Inventory inventory = player.getInventory();
        for (int k = 0; k < inventory.getContainerSize(); k++) {
            ItemStack stack = inventory.getItem(k);
            DeathProtection saves = stack.get(DataComponents.DEATH_PROTECTION);
            if (saves == null || !ForgeHooks.onLivingUseTotem(player, event.getSource(), stack, InteractionHand.OFF_HAND)) continue;
            ItemStack used = stack.copy();
            stack.shrink(1);
            player.setHealth(1);
            saves.applyEffects(used, player);
            player.level().broadcastEntityEvent(player, EntityEvent.PROTECTED_FROM_DEATH);
            return true;
        }
        return false;
    }

    // ---------- 2: death takes everything ----------

    /** Asked when they die: noted on them, because they are asked for it again when they come back. */
    public static boolean keeps(Player player) {
        boolean keeps = !player.isSpectator() && finds(player, WorldLaw.DEATH_TAKES);
        if (keeps) player.getPersistentData().putBoolean(KEPT, true);
        return keeps;
    }

    public static boolean kept(Player player) { return player.getPersistentData().getBooleanOr(KEPT, false); }

    @SubscribeEvent
    public static void onBlackEmperorComesBack(PlayerEvent.Clone event) {
        Oddities.comesBack(event.getOriginal(), event.getEntity());
        if (event.isWasDeath() && kept(event.getOriginal())) event.getEntity().giveExperienceLevels(-((event.getEntity().experienceLevel + 1) / 2));
    }

    // ---------- 1: below the world, and what never meant you ----------

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.getY() >= sl.getMinY() - 24 || player.isSpectator() || !finds(player, WorldLaw.ELEMENTS)) return;
        Vec3 moves = player.getKnownMovement();
        player.teleportTo(player.getX(), sl.getMaxY() + 16, player.getZ());
        player.setDeltaMovement(moves.x, 0, moves.z);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onBlackEmperorElements(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return false;
        DamageSource source = event.getSource();
        return (source.is(DamageTypeTags.IS_FIRE) && source.getEntity() == null || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FREEZING) && source.getEntity() == null
                || source.is(DamageTypes.STARVE)) && finds(player, WorldLaw.ELEMENTS);
    }

    // ---------- 0: the law holds for everyone ----------

    /** What this enemy sets up does not hold for you. Two of Sequence 0: a coin, and both see it. */
    static boolean above(LivingEntity you, LivingEntity whose) {
        if (you == whose || !(you instanceof Player player) || you.level().isClientSide() || !finds(player, WorldLaw.FOR_EVERYONE) || !Spells.isEnemy(whose, you)) return false;
        if (net.lukario.circleofinevitability.combat.SequenceGap.sequenceOf(whose) > 0) return true;
        long now = you.level().getGameTime();
        String pair = whose.getUUID() + "|" + you.getUUID();
        Coin coin = COINS.get(pair);
        if (coin == null || coin.until < now) {
            COINS.put(pair, coin = new Coin(now + COIN_LASTS, you.getRandom().nextBoolean()));
            for (LivingEntity one : new LivingEntity[]{you, whose}) if (one instanceof ServerPlayer sees)
                sees.sendOverlayMessage(Component.literal("The coin falls. " + (coin.free ? "The law does not hold for " : "The law holds for ") + (one == you ? "you." : you.getName().getString() + ".")));
        }
        return coin.free;
    }

    static void sweep(long now) { COINS.values().removeIf(coin -> coin.until < now); }

    static void stops() {
        COINS.clear();
        REOPENED.clear();
    }
}
