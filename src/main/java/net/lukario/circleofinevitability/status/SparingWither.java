package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * SparingWither: the game's own Wither, as a price and not as a weapon: it hurts like any other but never takes the last
 * half heart. For what a power or an artifact costs its user, a curse that must not finish anyone, a warning.
 *
 *   SparingWither.apply(player, 80, 0);      // Wither I for 4 seconds that can't kill. False: it didn't take
 *   SparingWither.isOn(player)               // the Wither on them now is one of these
 *
 * The tick that would kill never lands, so nothing that waits for a killing blow (a totem, a ward, a save) is spent on it.
 * Someone else's Wither is as deadly as ever: if one is on them already this adds nothing to it, and one that comes
 * while this runs takes over. Works on players and mobs; whoever can't wither is left alone. Saved with the effect.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SparingWither {

    /** The health it never takes: half a heart. */
    public static final float LEAVES = 1;

    /** On the entity: the Wither it has is a sparing one. Means nothing without the effect. */
    private static final String KEY = "circle_of_inevitability_sparing_wither";
    /** One of ours is being put on right now (server thread). */
    private static boolean laying;

    private SparingWither() {}

    /** Withers them for 'ticks' without ever killing them. A shorter one never cuts a longer one. True: such a Wither is on them now. */
    public static boolean apply(LivingEntity who, int ticks, int amplifier) {
        if (ticks <= 0 || who.level().isClientSide() || !who.isAlive()) return false;
        if (who.hasEffect(MobEffects.WITHER) && !isOn(who)) return false;              // someone else's: it stays what it is
        boolean had = laying;
        laying = true;
        try {
            // (whoever shakes effects off sooner gets the shorter one at once: put on a tick later it would be a real one)
            if (EffectDuration.add(who, new MobEffectInstance(MobEffects.WITHER, ticks, Math.max(0, amplifier))))
                who.getPersistentData().putBoolean(KEY, true);
        } finally {
            laying = had;
        }
        return isOn(who);
    }

    public static boolean isOn(LivingEntity who) {
        return who.hasEffect(MobEffects.WITHER) && who.getPersistentData().getBooleanOr(KEY, false);
    }

    private static boolean spares(LivingEntity who, DamageSource source) {
        return !who.level().isClientSide() && source.is(DamageTypes.WITHER) && isOn(who);
    }

    // =========================
    // Events
    // =========================

    /** Any other Wither, even while one of these runs, is a real one from now on. */
    @SubscribeEvent
    public static void onSparingWitherMixed(MobEffectEvent.Applicable event) {
        if (laying || event.getEntity().level().isClientSide() || !event.getEffectInstance().is(MobEffects.WITHER)) return;
        event.getEntity().getPersistentData().remove(KEY);
    }

    /** The tick that would go too far never lands: before anyone hears of a blow. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onSparingWitherTick(LivingAttackEvent event) {
        LivingEntity who = event.getEntity();
        return spares(who, event.getSource()) && who.getHealth() - event.getAmount() < LEAVES - 1e-4f;
    }

    /** ...nor one that something made worse on its way. LOW: before whoever looks out for a killing blow (LOWEST). */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onSparingWitherLands(LivingDamageEvent event) {
        LivingEntity who = event.getEntity();
        if (!spares(who, event.getSource())) return;
        float most = Math.max(0, who.getHealth() - LEAVES);
        if (event.getAmount() > most) event.setAmount(most);
    }
}
