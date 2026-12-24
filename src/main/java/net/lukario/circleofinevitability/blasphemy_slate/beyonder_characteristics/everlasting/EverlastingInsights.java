package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.door.DoorHidden;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.List;

/**
 * The insights of the open gates (Heaven.insight): what an Initiator carries down from every heaven they have seen, on by itself for as
 * long as the gate stands open, and for a while with whoever a friend shared it with (Gates.lend). All of it asks Gates.hasInsight,
 * so a Beyonder mob of this Pathway has those of its own gates.
 */
final class EverlastingInsights implements EverlastingPart {

    // =========================
    // Numbers
    // =========================
    static final double LEAD_STANDS = 0.5, LEAD_TOUGHNESS = 2;
    static final float TIN_HEALING = 1.15f;
    /** A neutral creature stays calm unless they struck it within the last minute. */
    static final int TIN_FORGIVES = 1200;
    static final float BRONZE_SHELTER = 0.92f;
    static final double BRONZE_RANGE = 12;
    static final double IRON_SPEED = 0.10;
    static final float MIXED_BLOWS = 1.12f;
    /** Long enough that Night Vision never blinks. */
    static final int SILVER_SIGHT = 500;
    static final float GOLD_REGEN = 0.20f;
    static final double FORMLESS_SIGHT = 24;
    static final int FORMLESS_SHOWN = 30;

    private static final Identifier STANDS = Physique.id("everlasting_lead_stands"), TOUGH = Physique.id("everlasting_lead_tough"), FAST = Physique.id("everlasting_iron_fast");

    @Override
    public void setUp() {
        Slumber.addImmunity(one -> Gates.hasInsight(one, Heaven.SILVER));
        Blind.addImmunity(one -> Gates.hasInsight(one, Heaven.GOLD));
        Madness.addImmunity(one -> Gates.hasInsight(one, Heaven.FORMLESS));
    }

    // =========================
    // Once a second
    // =========================

    /** For every player, not only those of this Pathway: a friend may have been lent one, and what is over must come off. */
    @Override
    public void serverTick(long time) {
        if (time % 20 != 0 || ServerLifecycleHooks.getCurrentServer() == null) return;
        for (ServerPlayer player : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) {
            if (player.isAlive() && player.level() instanceof ServerLevel sl) keep(player, sl);
        }
    }

    static void keep(ServerPlayer player, ServerLevel sl) {
        boolean lead = Gates.hasInsight(player, Heaven.LEAD);
        Physique.keep(player, Attributes.KNOCKBACK_RESISTANCE, STANDS, LEAD_STANDS, AttributeModifier.Operation.ADD_VALUE, lead);
        Physique.keep(player, Attributes.ARMOR_TOUGHNESS, TOUGH, LEAD_TOUGHNESS, AttributeModifier.Operation.ADD_VALUE, lead);
        Physique.keep(player, Attributes.MOVEMENT_SPEED, FAST, IRON_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, Gates.hasInsight(player, Heaven.IRON));
        if (Gates.hasInsight(player, Heaven.SILVER)) seesInTheDark(player);
        if (Gates.hasInsight(player, Heaven.GOLD)) {
            player.removeEffect(MobEffects.BLINDNESS);
            player.removeEffect(MobEffects.DARKNESS);
            if (Beyonders.isBeyonder(player) && Spells.inDaylight(sl, player.blockPosition().above())) returns(player, GOLD_REGEN);
        }
        if (Gates.hasInsight(player, Heaven.FORMLESS)) for (LivingEntity one : hiding(player, sl)) EntitySight.show(player, one, FORMLESS_SHOWN);
    }

    /** Always there, so without the specks a potion makes: they would drift before their eyes for good. */
    private static void seesInTheDark(ServerPlayer player) {
        MobEffectInstance has = player.getEffect(MobEffects.NIGHT_VISION);
        if (has != null && (has.isInfiniteDuration() || has.getDuration() > SILVER_SIGHT / 2)) return;
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SILVER_SIGHT, 0, true, false, true));
    }

    /** One second of spirituality coming back faster by this share. */
    static void returns(ServerPlayer player, float share) {
        Spells.giveSpirituality(player, Spells.spiritualityRegenOf(player) * 20 * share);
    }

    /** Whoever near them hopes not to be seen. */
    static List<LivingEntity> hiding(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> found = Spells.livingAround(player, sl, player.position(), FORMLESS_SIGHT);
        found.removeIf(one -> DoorHidden.isHidden(one) || Information.blocked(player, one)
                || !one.isInvisible() && !Concealment.isHidden(one) && !Unnoticed.isUnnoticed(one));
        return found;
    }

    // =========================
    // Blows and healing
    // =========================

    @Override
    public void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim) {
            if (isNeutral(victim) && Gates.hasInsight(attacker, Heaven.TIN)) Provoked.by(victim, attacker);
            if (Spells.isMelee(event.getSource(), victim) && !Spells.isSpellHit(victim) && Gates.hasInsight(attacker, Heaven.MIXED)) event.setAmount(event.getAmount() * MIXED_BLOWS);
        }
        if (isSheltered(victim)) event.setAmount(event.getAmount() * BRONZE_SHELTER);
    }

    /** They have seen the empty throne, or stand near a friend who has. */
    static boolean isSheltered(LivingEntity victim) {
        if (Gates.hasInsight(victim, Heaven.BRONZE)) return true;
        if (!(victim.level() instanceof ServerLevel sl)) return false;
        for (ServerPlayer player : sl.players()) {
            if (player != victim && player.isAlive() && player.distanceToSqr(victim) <= BRONZE_RANGE * BRONZE_RANGE
                    && Gates.hasInsight(player, Heaven.BRONZE) && Spells.isFriend(player, victim)) return true;
        }
        return false;
    }

    @Override
    public boolean healed(LivingHealEvent event) {
        if (Gates.hasInsight(event.getEntity(), Heaven.TIN)) event.setAmount(event.getAmount() * TIN_HEALING);
        return false;
    }

    private static boolean isNeutral(LivingEntity one) {
        return one instanceof NeutralMob || one instanceof Piglin;
    }

    /** It would like to go for them, but why? They have done nothing to it, and nobody has set it on them. */
    static boolean staysCalm(LivingEntity creature, LivingEntity wanted) {
        return isNeutral(creature) && Gates.hasInsight(wanted, Heaven.TIN) && !Provoked.within(creature, wanted, TIN_FORGIVES) && Taunt.targetOf(creature) != wanted;
    }

    // =========================
    // Moments no Part is told of
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class InsightEvents {
        private InsightEvents() {}

        @SubscribeEvent
        public static boolean onEverlastingTargeted(LivingChangeTargetEvent event) {
            LivingEntity wanted = event.getNewTarget();
            return wanted != null && !event.getEntity().level().isClientSide() && staysCalm(event.getEntity(), wanted);
        }

        @SubscribeEvent
        public static void onEverlastingEffect(MobEffectEvent.Applicable event) {
            Holder<MobEffect> effect = event.getEffectInstance().getEffect();
            if (event.getEntity().level().isClientSide() || !effect.is(MobEffects.BLINDNESS) && !effect.is(MobEffects.DARKNESS)) return;
            if (Gates.hasInsight(event.getEntity(), Heaven.GOLD)) event.setResult(Result.DENY);
        }
    }
}
