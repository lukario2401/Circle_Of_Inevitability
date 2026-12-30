package net.lukario.circleofinevitability.structure;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/**
 * A guest of the Secret Gathering House: cloaked, masked, and willing to trade. Strike one and the whole gathering turns on you.
 *
 * What a trade ("arms", "apothecary", "informant") offers is a trade set, data only: data/.../trade_set/gathering/TRADE.json lists the
 * offers in data/.../villager_trade/gathering/. A new kind of trader: a trade set with a new name, a line in TRADES, its name in lang.
 */
public class MaskedBeyonder extends WanderingTrader {

    public static final List<String> TRADES = List.of("arms", "apothecary", "informant");
    /** How many masks there are to draw (client/structure/StructureFolk). */
    public static final int MASKS = 5;
    /** Their stock is full again after this many ticks. */
    private static final int RESTOCK = 24000;

    private static final EntityDataAccessor<Integer> MASK = SynchedEntityData.defineId(MaskedBeyonder.class, EntityDataSerializers.INT);

    private String trade = TRADES.getFirst();
    private long restocked;

    public MaskedBeyonder(EntityType<? extends MaskedBeyonder> type, Level level) {
        super(type, level);
        xpReward = 10;
        setPersistenceRequired();
        if (!level.isClientSide()) entityData.set(MASK, random.nextInt(MASKS));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, .5)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.ARMOR, 4);
    }

    /** What it sells, and the name that goes with it. Before anybody has traded with it. */
    public void setTrade(String trade) {
        this.trade = trade;
        setCustomName(Component.translatable("entity.circle_of_inevitability.masked_beyonder." + trade));
        offers = null;
    }

    public String trade() {
        return trade;
    }

    public int mask() {
        return entityData.get(MASK);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MASK, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, .75, true));
        goalSelector.addGoal(2, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(2, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, .4));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, .35, .0005f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (getTarget() != null) return InteractionResult.FAIL;                    // no deals in a fight
        return super.mobInteract(player, hand);
    }

    @Override
    protected void updateTrades(ServerLevel level) {
        ResourceKey<TradeSet> stock = ResourceKey.create(Registries.TRADE_SET, ModStructures.id("gathering/" + trade));
        MerchantOffers all = getOffers();
        addOffersFromTradeSet(level, all, stock);
        if (all.isEmpty()) CircleOfInevitability.LOGGER.warn("No trades for a masked Beyonder: trade_set/gathering/{}", trade);
        restocked = level.getGameTime();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (offers != null && !isTrading() && level.getGameTime() - restocked > RESTOCK) {
            offers.forEach(MerchantOffer::resetUses);
            restocked = level.getGameTime();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof MaskedBeyonder) && !attacker.isSpectator()
                && !(attacker instanceof Player player && player.isCreative())) {
            if (isTrading()) setTradingPlayer(null);
            for (MaskedBeyonder guest : level.getEntitiesOfClass(MaskedBeyonder.class, getBoundingBox().inflate(20), LivingEntity::isAlive)) guest.setTarget(attacker);
        }
        return hurt;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("Trade", trade);
        out.putInt("Mask", mask());
        out.putLong("Restocked", restocked);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        trade = in.getStringOr("Trade", trade);
        entityData.set(MASK, in.getIntOr("Mask", mask()));
        restocked = in.getLongOr("Restocked", 0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTrading() ? SoundEvents.EVOKER_AMBIENT : random.nextInt(3) == 0 ? SoundEvents.ILLUSIONER_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ILLUSIONER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ILLUSIONER_DEATH;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean valid) {
        return valid ? SoundEvents.ILLUSIONER_AMBIENT : SoundEvents.ILLUSIONER_HURT;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.ILLUSIONER_AMBIENT;
    }
}
